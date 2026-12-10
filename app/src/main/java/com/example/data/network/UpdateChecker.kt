package com.example.data.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File

data class AppUpdate(
  val version: String,
  val apkUrl: String?,
  val pageUrl: String,
)

object AppVersion {
  /** Returns true when [latest] is newer than [current], ignoring a leading "v". */
  fun isNewer(latest: String, current: String): Boolean {
    val a = latest.trim().removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
    val b = current.trim().removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
    val size = maxOf(a.size, b.size)
    for (i in 0 until size) {
      val left = a.getOrElse(i) { 0 }
      val right = b.getOrElse(i) { 0 }
      if (left != right) return left > right
    }
    return false
  }
}

class UpdateChecker(
  private val client: OkHttpClient = XtreamApiClient.defaultClient(),
) {
  suspend fun latest(): AppUpdate? = withContext(Dispatchers.IO) {
    val request = Request.Builder()
      .url("https://api.github.com/repos/xxspokiixx/openTivi/releases/latest")
      .header("Accept", "application/vnd.github+json")
      .header("User-Agent", "openTivi")
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return@withContext null
      val body = response.body?.string().orEmpty()
      if (body.isBlank()) return@withContext null
      val release = JSONObject(body)
      val version = release.optString("tag_name").removePrefix("v")
      if (version.isBlank()) return@withContext null
      val assets = release.optJSONArray("assets")
      var apkUrl: String? = null
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name")
          if (name.endsWith(".apk", ignoreCase = true)) {
            apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
            break
          }
        }
      }
      AppUpdate(
        version = version,
        apkUrl = apkUrl,
        pageUrl = release.optString("html_url").ifBlank { "https://github.com/xxspokiixx/openTivi/releases" },
      )
    }
  }

  suspend fun downloadApk(context: Context, url: String): File = withContext(Dispatchers.IO) {
    val request = Request.Builder().url(url).header("User-Agent", "openTivi").build()
    val file = File(context.cacheDir, "openTivi-update.apk")
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) error("HTTP ${response.code}")
      val body = response.body ?: error("Empty update response")
      file.outputStream().use { out -> body.byteStream().use { it.copyTo(out) } }
    }
    file
  }
}
