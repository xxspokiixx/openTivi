package com.example.titan

import android.content.Context
import android.util.Log
import com.titan.ranger.NativeJni
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64

/** Bridges the Titan Ranger native proxy used to turn a VOD license into a playable local URL. */
object RangerVodBridge {
  private const val TAG = "RangerVodBridge"
  private val lock = Any()
  private var initialized = false

  fun call(command: String, payload: String): String? = try {
    val result = NativeJni.call(command, payload)
    Log.d(TAG, "$command -> ${result?.take(200)}")
    result
  } catch (t: Throwable) {
    Log.e(TAG, "$command failed", t)
    null
  }

  fun initialize(context: Context): Boolean {
    if (initialized) return true
    synchronized(lock) {
      if (initialized) return true
      try {
        val app = context.applicationContext
        val workPath = app.getDir("app_luna", Context.MODE_PRIVATE).absolutePath
        MihogarDirectClient.init(app)
        MihogarDirectClient.session()
        val env = JSONObject(app.assets.open("titan_env.json").bufferedReader().use { it.readText() })
        MihogarDirectClient.userIdValue()?.let { env.put("user_id", it) }
        env.put("dev_id", MihogarDirectClient.snValue())

        call("GetVersion", "{}")
        call("Init", JSONObject().put("work_path", workPath).toString())
        call("SetEnv", JSONObject().put("env", env.toString()).toString())
        val baseEntries = app.assets.open("titan_entries.json").bufferedReader().use { it.readText() }
        val entries = MihogarDirectClient.entries(baseEntries) ?: baseEntries
        call("SetEntries", JSONObject().put("entries", entries).toString())
        initialized = true
        Log.i(TAG, "initialized=true workPath=$workPath")
        return true
      } catch (t: Throwable) {
        Log.e(TAG, "initialize failed", t)
        return false
      }
    }
  }

  /** Gets a fresh license from the portal, hands it to the native SDK, and returns its local HLS URL. */
  suspend fun playVod(
    context: Context,
    contentId: String,
    fallbackTitle: String,
    seriesContentId: String = "",
  ): String? = withContext(Dispatchers.IO) {
    if (!initialize(context)) return@withContext null
    try {
      val (license, media) = MihogarDirectClient.license(contentId, seriesContentId) ?: return@withContext null
      val title = fallbackTitle
      val name = media

      val program = JSONObject().apply {
        put("buss", "vod")
        put("cause", "user")
        put("episode", "1")
        put("from", "masnew_movies01")
        put("media", media)
        put("medias", JSONArray().put(JSONObject().apply {
          put("format", "ts")
          put("lang", "spa,spa,eng")
          put("license", license)
          put("name", media)
          put("quality", "720p")
          put("vcodec", "h265")
        }))
        put("name", name)
        put("start", 0)
        put("title", title)
      }
      val payload = JSONObject().apply {
        put("instance", 0)
        put("name", name)
        put("program", program.toString())
        put("extra", "vod")
      }

      val url = prepareAndGetUrl(payload, name)
      Log.w(TAG, "playVod contentId=$contentId url=$url")
      url
    } catch (t: Throwable) {
      Log.e(TAG, "playVod failed", t)
      null
    }
  }

  private suspend fun prepareAndGetUrl(payload: JSONObject, name: String): String? {
    com.titan.ranger.JniHandler.lastPlayUrl = null
    com.titan.ranger.JniHandler.lastProgram = null
    call("SetPlayer", "{\"instance\":0,\"player\":\"ijk\",\"err\":-1}")
    call("PrepareProgram", payload.toString())
    repeat(40) {
      val candidate = com.titan.ranger.JniHandler.lastPlayUrl
      if (!candidate.isNullOrBlank() && com.titan.ranger.JniHandler.lastProgram == name) return@repeat
      delay(250)
    }
    val url = com.titan.ranger.JniHandler.lastPlayUrl?.takeIf {
      com.titan.ranger.JniHandler.lastProgram == name
    }?.takeIf { it.isNotBlank() } ?: run {
      val status = call("GetStatus", JSONObject().put("instance", 0).put("name", name).toString())
      JSONObject(JSONObject(status ?: "{}").optString("res")).optString("play_url")
    }
    return url.ifBlank { null }
  }

  /** Resolves a `titan://<code>?lic=...` channel through the SDK into a playable loopback URL. */
  suspend fun playLive(context: Context, url: String): String? = withContext(Dispatchers.IO) {
    if (!initialize(context)) {
      Log.e(TAG, "playLive: SDK initialization failed")
      return@withContext null
    }
    try {
      val uri = java.net.URI.create(url)
      val code = uri.host ?: return@withContext null
      val lic = Regex("(?:^|&)lic=([^&]+)").find(uri.rawQuery.orEmpty())?.groups?.get(1)?.value
        ?: return@withContext null
      val license = String(Base64.getUrlDecoder().decode(lic), Charsets.UTF_8)
      val program = JSONObject().apply {
        put("buss", "live"); put("cause", "user"); put("episode", "-1")
        put("from", "channellist"); put("media", code)
        put("medias", JSONArray().put(JSONObject().apply {
          put("format", "ts"); put("lang", ""); put("license", license)
          put("name", code); put("quality", "480p"); put("vcodec", "h264")
        }))
        put("name", code); put("start", 0); put("title", code)
      }
      val payload = JSONObject().apply {
        put("instance", 0); put("name", code)
        put("program", program.toString()); put("extra", "live")
      }
      val resolved = prepareAndGetUrl(payload, code)
      // The SDK's mem:// endpoint is its own loopback HTTP server serving raw TS.
      val playable = if (resolved?.startsWith("mem://") == true) {
        val loopback = java.net.URI.create(resolved)
        "http://${loopback.host}:${loopback.port}/live/0/${java.net.URLEncoder.encode(code, "UTF-8")}.ts"
      } else resolved
      Log.w(TAG, "playLive code=$code url=$resolved playable=$playable")
      playable
    } catch (t: Throwable) {
      Log.e(TAG, "playLive failed", t)
      null
    }
  }
}
