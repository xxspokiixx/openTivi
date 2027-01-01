package com.example.data.network

import android.content.Context
import android.os.Build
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

internal fun updatePercent(downloaded: Long, total: Long): Int =
  if (total <= 0L) 0 else ((downloaded * 100L) / total).toInt().coerceIn(0, 100)

/** Prefers the release APK built for the device ABI so 32-bit TVs download half the bytes. */
internal fun chooseApkAsset(assets: List<Pair<String, String?>>, supportedAbis: List<String>): String? {
  val apks = assets.filter { it.first.endsWith(".apk", ignoreCase = true) && !it.second.isNullOrBlank() }
  for (abi in supportedAbis) {
    apks.firstOrNull { it.first.contains(abi, ignoreCase = true) }?.let { return it.second }
  }
  return apks.firstOrNull { !it.first.contains("arm64-v8a", ignoreCase = true) && !it.first.contains("armeabi-v7a", ignoreCase = true) }
    ?.second
    ?: apks.firstOrNull()?.second
}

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
      val assetList = mutableListOf<Pair<String, String?>>()
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          assetList += asset.optString("name") to asset.optString("browser_download_url").takeIf { it.isNotBlank() }
        }
      }
      val apkUrl = chooseApkAsset(assetList, Build.SUPPORTED_ABIS.toList())
      AppUpdate(
        version = version,
        apkUrl = apkUrl,
        pageUrl = release.optString("html_url").ifBlank { "https://github.com/xxspokiixx/openTivi/releases" },
      )
    }
  }

  companion object {
    /** Removes leftover update APKs from app-private directories on startup and before a new download. */
    fun deleteStaleApks(context: Context): Int {
      var deleted = 0
      val dirs = listOfNotNull(context.cacheDir, context.filesDir, context.getExternalFilesDir(null))
      for (dir in dirs) {
        dir.walkTopDown().maxDepth(3)
          .filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
          .forEach { if (it.delete()) deleted++ }
      }
      return deleted
    }
  }

  suspend fun downloadApk(
    context: Context,
    url: String,
    onProgress: (Float) -> Unit = {},
  ): File = withContext(Dispatchers.IO) {
    deleteStaleApks(context)
    val request = Request.Builder().url(url).header("User-Agent", "openTivi").build()
    val file = File(context.cacheDir, "openTivi-update.apk")
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) error("HTTP ${response.code}")
      val body = response.body ?: error("Empty update response")
      val total = body.contentLength()
      var downloaded = 0L
      var lastReported = -1
      body.byteStream().use { input ->
        file.outputStream().use { out ->
          val buffer = ByteArray(64 * 1024)
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            out.write(buffer, 0, read)
            downloaded += read
            if (total > 0L) {
              val percent = updatePercent(downloaded, total)
              if (percent != lastReported) {
                lastReported = percent
                onProgress(percent / 100f)
              }
            }
          }
        }
      }
      if (total > 0L) onProgress(1f)
    }
    file
  }
}
