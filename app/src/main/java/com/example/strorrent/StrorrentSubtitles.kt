package com.example.strorrent

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class StrorrentSubtitle(
  val id: String,
  val language: String,
  val label: String,
  val url: String = "",
  val addonId: String = "",
  val provider: String = PROVIDER_STREMIO,
  val fileId: Int? = null,
) {
  companion object {
    const val PROVIDER_STREMIO = "stremio"
    const val PROVIDER_OPENSUBTITLES = "opensubtitles"
  }
}

object SubtitleCodec {
  /** Stremio addon protocol: `{subtitles:[{id, url, lang}]}`. */
  fun parseAddon(json: JSONObject?): List<StrorrentSubtitle> {
    val arr = json?.optJSONArray("subtitles") ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
      val o = arr.optJSONObject(i) ?: return@mapNotNull null
      val url = o.optString("url").trim()
      if (url.isEmpty()) return@mapNotNull null
      val rawLang = o.optString("lang").ifBlank { o.optString("language") }.lowercase()
      val lang = rawLang.substringBefore("-").ifBlank { "und" }
      val sid = o.optString("id").trim()
      StrorrentSubtitle(
        id = sid.ifBlank { url },
        language = lang,
        label = lang.uppercase() + if (sid.isNotBlank()) " • $sid" else "",
        url = url,
      )
    }
  }

  /** OpenSubtitles REST v1: `{data:[{attributes:{language, release, files:[{file_id}], url?}}]}`. */
  fun parseOpenSubtitles(json: JSONObject?): List<StrorrentSubtitle> {
    val arr = json?.optJSONArray("data") ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
      val attrs = arr.optJSONObject(i)?.optJSONObject("attributes") ?: return@mapNotNull null
      val lang = attrs.optString("language").lowercase().substringBefore("-").ifBlank { "und" }
      val release = attrs.optString("release").trim()
      val url = attrs.optString("url").trim()
      val fileId = attrs.optJSONArray("files")?.optJSONObject(0)?.optInt("file_id", -1)?.takeIf { it > 0 }
      if (fileId == null && url.isEmpty()) return@mapNotNull null
      val label = buildString {
        append("OpenSubtitles • ").append(lang.uppercase())
        if (release.isNotBlank()) append(" • ").append(release.take(40))
      }
      StrorrentSubtitle(
        id = "os_${fileId ?: url.hashCode()}",
        language = lang,
        label = label,
        url = url,
        provider = StrorrentSubtitle.PROVIDER_OPENSUBTITLES,
        fileId = fileId,
      )
    }
  }
}

object SrtConverter {
  /** Converts SRT to WebVTT (CRLF/BOM tolerant); VTT/ASS inputs pass through with a trailing newline. */
  fun srtToVtt(input: String): String {
    val text = input.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').trim()
    if (text.startsWith("WEBVTT")) return "$text\n"
    if (text.contains("[Script Info]") || text.contains("[Events]")) return "$text\n"
    val converted = text.lines().joinToString("\n") { line ->
      if (line.contains("-->")) line.replace(',', '.') else line
    }
    return "WEBVTT\n\n$converted\n"
  }

  fun mimeTypeFor(file: File): String = when (file.extension.lowercase()) {
    "vtt" -> "text/vtt"
    "srt" -> "application/x-subrip"
    "ass", "ssa" -> "text/x-ssa"
    "ttml" -> "application/ttml+xml"
    else -> "text/vtt"
  }
}

class SubtitleRepository(context: Context) {
  private val appContext = context.applicationContext
  private val client = StremioClient.client
  private val dir = File(appContext.filesDir, "strorrent/subs")

  /** Searches subtitle addons (Stremio protocol) plus OpenSubtitles when an API key is set. */
  suspend fun search(
    meta: StremioMeta,
    season: Int,
    episode: Int,
    prefs: StrorrentPrefs,
  ): List<StrorrentSubtitle> = coroutineScope {
    val preferred = prefs.subtitleLanguage
    val jobs = mutableListOf<kotlinx.coroutines.Deferred<List<StrorrentSubtitle>>>()
    val addons = prefs.addons().filter { it.enabled && it.supports(StremioAddon.RES_SUBTITLES) }
    val resourceId = if (meta.type == "series") "${meta.imdbId}:$season:$episode" else meta.imdbId
    addons.forEach { addon ->
      jobs += async(Dispatchers.IO) {
        val json = StremioClient.getJsonAsync(
          "${addon.streamBaseUrl}/subtitles/${meta.type}/$resourceId.json",
          timeoutSec = 12L,
        )
        SubtitleCodec.parseAddon(json).map { it.copy(addonId = addon.id) }
      }
    }
    val apiKey = prefs.opensubtitlesApiKey
    if (apiKey.isNotBlank()) {
      jobs += async(Dispatchers.IO) { searchOpenSubtitles(meta, season, episode, apiKey, preferred) }
    }
    jobs.awaitAll().flatten()
      .distinctBy { "${it.provider}|${it.url}|${it.fileId}|${it.language}" }
      .sortedByDescending { it.language == preferred }
  }

  private suspend fun searchOpenSubtitles(
    meta: StremioMeta,
    season: Int,
    episode: Int,
    apiKey: String,
    language: String,
  ): List<StrorrentSubtitle> {
    val imdbNumber = meta.imdbId.removePrefix("tt").trimStart('0').ifEmpty { "0" }
    val langs = listOf(language, "en").filter { it.isNotBlank() }.distinct().joinToString(",")
    val url = buildString {
      append("https://api.opensubtitles.com/api/v1/subtitles?imdb_id=").append(imdbNumber)
      append("&languages=").append(langs)
      if (meta.type == "series") append("&season_number=").append(season).append("&episode_number=").append(episode)
      append("&per_page=20")
    }
    val json = runCatching {
      withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url)
          .header("Api-Key", apiKey)
          .header("User-Agent", "openTivi/1.0")
          .build()
        client.newBuilder().callTimeout(15, TimeUnit.SECONDS).build().newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) null else JSONObject(resp.body?.string().orEmpty())
        }
      }
    }.getOrNull() ?: return emptyList()
    return SubtitleCodec.parseOpenSubtitles(json)
  }

  private suspend fun requestOpenSubtitlesLink(fileId: Int, apiKey: String): String? =
    runCatching {
      withContext(Dispatchers.IO) {
        val req = Request.Builder().url("https://api.opensubtitles.com/api/v1/download")
          .header("Api-Key", apiKey)
          .header("User-Agent", "openTivi/1.0")
          .post("{\"file_id\":$fileId}".toRequestBody("application/json".toMediaType()))
          .build()
        client.newBuilder().callTimeout(15, TimeUnit.SECONDS).build().newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@use null
          JSONObject(resp.body?.string().orEmpty()).optString("link").takeIf { it.isNotBlank() }
        }
      }
    }.getOrNull()

  private suspend fun fetchText(url: String): String? = runCatching {
    withContext(Dispatchers.IO) {
      val req = Request.Builder().url(url).header("User-Agent", "openTivi/1.0").build()
      client.newBuilder().callTimeout(25, TimeUnit.SECONDS).build().newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) null else resp.body?.string()
      }
    }
  }.getOrNull()

  /** Downloads, converts SRT→VTT, caches on disk and returns the playable local file. */
  suspend fun download(sub: StrorrentSubtitle, prefs: StrorrentPrefs): File? = withContext(Dispatchers.IO) {
    runCatching {
      val sourceUrl = when {
        sub.provider == StrorrentSubtitle.PROVIDER_OPENSUBTITLES && sub.fileId != null ->
          requestOpenSubtitlesLink(sub.fileId, prefs.opensubtitlesApiKey)
        sub.url.isNotBlank() -> sub.url
        else -> null
      } ?: return@runCatching null
      val body = fetchText(sourceUrl) ?: return@runCatching null
      store(sub, body)
    }.getOrNull()
  }

  private fun store(sub: StrorrentSubtitle, body: String): File {
    dir.mkdirs()
    val rawExt = sub.url.substringBefore('?').substringAfterLast('.', "").lowercase()
    val isVttSource = body.trimStart('\uFEFF', '\n', '\r', ' ', '\t').startsWith("WEBVTT")
    val isAss = body.contains("[Script Info]") || body.contains("[Events]")
    val ext = when {
      isAss -> "ass"
      isVttSource || rawExt == "vtt" -> "vtt"
      rawExt == "ass" || rawExt == "ssa" -> "ass"
      else -> "vtt"
    }
    val content = if (ext == "vtt") SrtConverter.srtToVtt(body) else body
    val key = StreamHealthKeys.sha1("${sub.provider}|${sub.url}|${sub.fileId}|${sub.language}|${sub.id}").take(16)
    val file = File(dir, "${key}_${sub.language}.$ext")
    file.writeText(content)
    // Keep the subtitle cache bounded: prune files unused for more than 7 days.
    val cutoff = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
    dir.listFiles()?.forEach { if (it.lastModified() < cutoff && it != file) runCatching { it.delete() } }
    return file
  }
}
