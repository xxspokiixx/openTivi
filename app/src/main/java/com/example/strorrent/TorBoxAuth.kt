package com.example.strorrent

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Device-code login data shown on the TV so the user can approve it from a phone or PC. */
data class TorBoxDeviceLogin(
  val deviceCode: String,
  val userCode: String,
  val verificationUrl: String,
  val intervalSec: Int,
  val expiresInSec: Int,
  val expiresAtMillis: Long = 0L,
)

data class TorBoxAccount(
  val email: String,
  val plan: Int,
  val subscribed: Boolean,
)

/** One device-token poll: approved API key, still waiting for approval, or a terminal error. */
data class TorBoxPoll(
  val apiKey: String? = null,
  val pending: Boolean = false,
  val error: String = "",
)

sealed interface TorBoxLoginState {
  data object Idle : TorBoxLoginState
  data class Waiting(val login: TorBoxDeviceLogin) : TorBoxLoginState
  data class Connected(val email: String?) : TorBoxLoginState
  data class Failed(val error: String?) : TorBoxLoginState
}

/** TorBox OAuth device flow (TV login) and account lookup. The access token is the user's API key. */
object TorBoxAuth {
  private const val API = "https://api.torbox.app/v1/api"
  private const val USER_AGENT = "openTivi/1.0"
  private const val APP_NAME = "openTivi"
  private const val FALLBACK_URL = "https://tor.box/link"
  private val JSON = "application/json; charset=utf-8".toMediaType()

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .callTimeout(25, TimeUnit.SECONDS)
      .build()
  }

  suspend fun startDeviceLogin(): TorBoxDeviceLogin? = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url("$API/user/auth/device/start?app=$APP_NAME")
        .header("User-Agent", USER_AGENT)
        .header("Cache-Control", "no-cache")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        parseDeviceLogin(resp.body?.string().orEmpty())
      }
    }.getOrNull()
  }

  internal fun parseDeviceLogin(body: String): TorBoxDeviceLogin? = runCatching {
    val json = JSONObject(body)
    if (!json.optBoolean("success")) return null
    val data = json.optJSONObject("data") ?: return null
    val device = data.optString("device_code")
    val code = data.optString("code")
    if (device.isBlank() || code.isBlank()) return null
    val expiresIn = data.optInt("expires_in", 600).coerceAtLeast(60)
    TorBoxDeviceLogin(
      deviceCode = device,
      userCode = code,
      verificationUrl = data.optString("friendly_verification_url")
        .ifBlank { data.optString("verification_url") }
        .ifBlank { FALLBACK_URL },
      intervalSec = data.optInt("interval", 5).coerceAtLeast(2),
      expiresInSec = expiresIn,
      expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000L,
    )
  }.getOrNull()

  /** Polls once; [TorBoxPoll.pending] stays true while TorBox answers DEVICE_CODE_NOT_USED. */
  suspend fun pollToken(deviceCode: String): TorBoxPoll = withContext(Dispatchers.IO) {
    runCatching {
      val body = JSONObject().put("device_code", deviceCode).toString().toRequestBody(JSON)
      val req = Request.Builder()
        .url("$API/user/auth/device/token")
        .header("User-Agent", USER_AGENT)
        .post(body)
        .build()
      client.newCall(req).execute().use { resp ->
        parseTokenResponse(resp.code, resp.body?.string().orEmpty())
      }
    }.getOrElse { TorBoxPoll(error = it.message.orEmpty()) }
  }

  internal fun parseTokenResponse(httpCode: Int, body: String): TorBoxPoll {
    val json = runCatching { JSONObject(body) }.getOrNull()
    if (httpCode in 200..299 && json?.optBoolean("success") == true) {
      val token = json.optJSONObject("data")?.optString("access_token").orEmpty()
      return if (token.isNotBlank()) TorBoxPoll(apiKey = token) else TorBoxPoll(error = "empty token")
    }
    val code = json?.optString("error").orEmpty()
    if (code == "DEVICE_CODE_NOT_USED") return TorBoxPoll(pending = true)
    // Rate limit and transient server replies keep polling; other errors are terminal.
    if (httpCode == 429 || httpCode >= 500) return TorBoxPoll(pending = true)
    return TorBoxPoll(error = json?.optString("detail").orEmpty().ifBlank { code.ifBlank { "http $httpCode" } })
  }

  suspend fun accountInfo(apiKey: String): TorBoxAccount? = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url("$API/user/me")
        .header("Authorization", "Bearer $apiKey")
        .header("User-Agent", USER_AGENT)
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        parseAccount(resp.body?.string().orEmpty())
      }
    }.getOrNull()
  }

  internal fun parseAccount(body: String): TorBoxAccount? = runCatching {
    val json = JSONObject(body)
    if (!json.optBoolean("success")) return null
    val data = json.optJSONObject("data") ?: return null
    TorBoxAccount(
      email = data.optString("email"),
      plan = data.optInt("plan", 0),
      subscribed = data.optBoolean("is_subscribed", false),
    )
  }.getOrNull()
}

/**
 * App-scoped TorBox device login: keeps polling after the settings dialog closes or the app goes
 * to the background, and resumes a pending code from prefs if the process was restarted.
 */
object TorBoxLogin {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val _state = MutableStateFlow<TorBoxLoginState>(TorBoxLoginState.Idle)
  val state: StateFlow<TorBoxLoginState> = _state.asStateFlow()
  private var job: Job? = null

  fun start(context: Context) {
    val app = context.applicationContext
    job?.cancel()
    _state.value = TorBoxLoginState.Idle
    job = scope.launch {
      val login = TorBoxAuth.startDeviceLogin()
      if (login == null) {
        _state.value = TorBoxLoginState.Failed(null)
        return@launch
      }
      StrorrentPrefs(app).saveTorboxPending(login)
      _state.value = TorBoxLoginState.Waiting(login)
      poll(app, login)
    }
  }

  /** Resumes polling a pending device code saved before the dialog closed or the app restarted. */
  fun resume(context: Context) {
    if (job?.isActive == true) return
    val app = context.applicationContext
    val prefs = StrorrentPrefs(app)
    val pending = prefs.torboxPending() ?: return
    if (pending.expiresAtMillis <= System.currentTimeMillis()) {
      prefs.clearTorboxPending()
      return
    }
    job = scope.launch {
      _state.value = TorBoxLoginState.Waiting(pending)
      poll(app, pending)
    }
  }

  fun cancel(context: Context) {
    job?.cancel()
    job = null
    StrorrentPrefs(context).clearTorboxPending()
    _state.value = TorBoxLoginState.Idle
  }

  private suspend fun poll(app: Context, login: TorBoxDeviceLogin) {
    val prefs = StrorrentPrefs(app)
    while (currentCoroutineContext().isActive && System.currentTimeMillis() < login.expiresAtMillis) {
      delay(login.intervalSec * 1000L)
      val poll = TorBoxAuth.pollToken(login.deviceCode)
      if (!poll.pending && poll.apiKey.isNullOrBlank() && poll.error.isNotBlank()) {
        prefs.clearTorboxPending()
        _state.value = TorBoxLoginState.Failed(poll.error)
        return
      }
      val token = poll.apiKey ?: continue
      prefs.torboxKey = token
      prefs.clearTorboxPending()
      val account = TorBoxAuth.accountInfo(token)
      _state.value = TorBoxLoginState.Connected(account?.email?.takeIf { it.isNotBlank() })
      return
    }
    if (_state.value is TorBoxLoginState.Waiting) {
      prefs.clearTorboxPending()
      _state.value = TorBoxLoginState.Failed(null)
    }
  }
}
