package com.example.strorrent

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Device-code login data shown on the TV so the user can approve it from a phone or PC. */
data class RealDebridDeviceLogin(
  val deviceCode: String,
  val userCode: String,
  val verificationUrl: String,
  val intervalSec: Int,
  val expiresInSec: Int,
)

data class RealDebridTokens(
  val accessToken: String,
  val refreshToken: String,
  val expiresInSec: Long,
)

data class RealDebridAccount(
  val username: String,
  val premium: Boolean,
  val expiration: String,
)

/** Real-Debrid OAuth device flow for TV/mobile + refresh-token handling. */
object RealDebridAuth {
  // Public client id used by open-source Real-Debrid clients for the device flow.
  const val CLIENT_ID = "X245A4XAIBGVM"
  private const val OAUTH = "https://api.real-debrid.com/oauth/v2"
  private const val API = "https://api.real-debrid.com/rest/1.0"
  private const val DEVICE_GRANT = "http://oauth.net/grant_type/device/1.0"
  private const val USER_AGENT = "openTivi/1.0"

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .callTimeout(25, TimeUnit.SECONDS)
      .build()
  }

  suspend fun startDeviceLogin(): RealDebridDeviceLogin? = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url("$OAUTH/device/code?client_id=$CLIENT_ID&new_credentials=yes")
        .header("User-Agent", USER_AGENT)
        .header("Cache-Control", "no-cache")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val json = JSONObject(resp.body?.string().orEmpty())
        val device = json.optString("device_code")
        val user = json.optString("user_code")
        if (device.isBlank() || user.isBlank()) return@use null
        RealDebridDeviceLogin(
          deviceCode = device,
          userCode = user,
          verificationUrl = json.optString("verification_url").ifBlank { "https://real-debrid.com/device" },
          intervalSec = json.optInt("interval", 5).coerceAtLeast(2),
          expiresInSec = json.optInt("expires_in", 600).coerceAtLeast(60),
        )
      }
    }.getOrNull()
  }

  /** Returns the client id/secret bound to the device once the user approved it; null while pending. */
  suspend fun pollCredentials(deviceCode: String): Pair<String, String>? = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder()
        .url("$OAUTH/device/credentials?client_id=$CLIENT_ID&code=$deviceCode")
        .header("User-Agent", USER_AGENT)
        .header("Cache-Control", "no-cache")
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val json = JSONObject(resp.body?.string().orEmpty())
        val id = json.optString("client_id")
        val secret = json.optString("client_secret")
        if (id.isBlank() || secret.isBlank()) null else id to secret
      }
    }.getOrNull()
  }

  /** Exchanges the approved device code or a refresh token for a new access token. */
  suspend fun requestToken(clientId: String, clientSecret: String, code: String): RealDebridTokens? =
    withContext(Dispatchers.IO) {
      runCatching {
        val body = FormBody.Builder()
          .add("client_id", clientId)
          .add("client_secret", clientSecret)
          .add("code", code)
          .add("grant_type", DEVICE_GRANT)
          .build()
        val req = Request.Builder().url("$OAUTH/token")
          .header("User-Agent", USER_AGENT)
          .post(body)
          .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@use null
          val json = JSONObject(resp.body?.string().orEmpty())
          val access = json.optString("access_token")
          if (access.isBlank()) return@use null
          RealDebridTokens(
            accessToken = access,
            refreshToken = json.optString("refresh_token"),
            expiresInSec = json.optLong("expires_in", 3600L),
          )
        }
      }.getOrNull()
    }

  /** Returns the stored access token, refreshing it first when it is close to expiring. */
  suspend fun ensureFreshAccessToken(prefs: StrorrentPrefs): String? = withContext(Dispatchers.IO) {
    val current = prefs.realdebridKey
    val refreshToken = prefs.realdebridRefreshToken
    val clientId = prefs.realdebridOauthClientId
    val clientSecret = prefs.realdebridOauthClientSecret
    if (refreshToken.isBlank() || clientId.isBlank() || clientSecret.isBlank()) {
      return@withContext current.takeIf { it.isNotBlank() }
    }
    val expiresAt = prefs.realdebridTokenExpiresAt
    if (current.isNotBlank() && expiresAt > System.currentTimeMillis() + 5 * 60_000L) {
      return@withContext current
    }
    val tokens = requestToken(clientId, clientSecret, refreshToken)
      ?: return@withContext current.takeIf { it.isNotBlank() }
    prefs.saveRealDebridOauth(
      tokens.accessToken,
      tokens.refreshToken.ifBlank { refreshToken },
      clientId,
      clientSecret,
      tokens.expiresInSec,
    )
    prefs.realdebridKey.takeIf { it.isNotBlank() }
  }

  suspend fun accountInfo(accessToken: String): RealDebridAccount? = withContext(Dispatchers.IO) {
    runCatching {
      val req = Request.Builder().url("$API/user")
        .header("Authorization", "Bearer $accessToken")
        .header("User-Agent", USER_AGENT)
        .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val json = JSONObject(resp.body?.string().orEmpty())
        RealDebridAccount(
          username = json.optString("username"),
          premium = json.optLong("premium", 0L) > 0L,
          expiration = json.optString("expiration"),
        )
      }
    }.getOrNull()
  }
}
