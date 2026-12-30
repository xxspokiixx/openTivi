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

/** OpenSubtitles v3 Stremio addon base; queried directly, never listed as a Strorrent addon tab. */
const val OPENSUBTITLES_V3_BASE = "https://opensubtitles-v3.strem.io"
private const val OPENSUBTITLES_V3_ID = "opensubtitles_v3"

object SubtitleLanguages {
  /** Maps ISO 639-2/B codes returned by Stremio subtitle addons to the app's two-letter tags. */
  fun normalize(raw: String): String {
    val code = raw.trim().lowercase().substringBefore("-").substringBefore("_")
    return when (code) {
      "eng", "en" -> "en"
      "spa", "spl", "es" -> "es"
      else -> code
    }
  }

  fun label(raw: String): String = when (normalize(raw)) {
    "en" -> "English"
    "es" -> "Spanish"
    else -> normalize(raw).uppercase()
  }
}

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
      val rawLang = o.optString("lang").ifBlank { o.optString("language") }
      val lang = SubtitleLanguages.normalize(rawLang).ifBlank { "und" }
      val sid = o.optString("id").trim()
      val release = o.optString("subtitleFileName").trim()
        .ifBlank { o.optString("movieReleaseName").trim() }
        .ifBlank { o.optString("releaseGroup").trim() }
      StrorrentSubtitle(
        id = sid.ifBlank { url },
        language = lang,
        label = buildString {
          append(SubtitleLanguages.label(rawLang))
          if (release.isNotBlank()) append(" • ").append(release.take(48))
          else if (sid.isNotBlank()) append(" • ").append(sid)
        },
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

  /**
   * Subtitle search for a VOD playback context. Uses the known IMDb id when available, otherwise
   * resolves it from the candidate titles through Cinemeta search (XuGar/Xtream VOD).
   */
  suspend fun searchFor(
    titles: List<String>,
    year: String,
    type: String,
    imdbId: String,
    season: Int,
    episode: Int,
    prefs: StrorrentPrefs,
  ): List<StrorrentSubtitle> {
    val resolved = imdbId.trim().takeIf { it.startsWith("tt") }
      ?: StremioClient.resolveImdbId(titles, year, type)
      ?: return emptyList()
    val meta = StremioMeta(
      imdbId = resolved,
      name = titles.firstOrNull().orEmpty(),
      year = year,
      type = if (type == "series") "series" else "movie",
      poster = "",
    )
    return search(meta, season, episode, prefs)
  }

  /**
   * Searches the built-in OpenSubtitles v3 addon (English/Spanish only), any enabled subtitle
   * addons (Stremio protocol) and the OpenSubtitles REST API when an API key is set.
   */
  suspend fun search(
    meta: StremioMeta,
    season: Int,
    episode: Int,
    prefs: StrorrentPrefs,
  ): List<StrorrentSubtitle> = coroutineScope {
    if (!meta.imdbId.startsWith("tt")) return@coroutineScope emptyList()
    val preferred = prefs.subtitleLanguage
    val jobs = mutableListOf<kotlinx.coroutines.Deferred<List<StrorrentSubtitle>>>()
    jobs += async(Dispatchers.IO) { searchOpenSubtitlesV3(meta, season, episode) }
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
      .filter { it.language == "en" || it.language == "es" }
      .distinctBy { "${it.provider}|${it.url}|${it.fileId}|${it.language}" }
      .sortedWith(compareByDescending<StrorrentSubtitle> { it.language == preferred }
        .thenByDescending { it.language == "es" })
  }

  private suspend fun searchOpenSubtitlesV3(
    meta: StremioMeta,
    season: Int,
    episode: Int,
  ): List<StrorrentSubtitle> {
    val resourceId = if (meta.type == "series") "${meta.imdbId}:$season:$episode" else meta.imdbId
    val json = StremioClient.getJsonAsync(
      "$OPENSUBTITLES_V3_BASE/subtitles/${meta.type}/$resourceId.json",
      timeoutSec = 12L,
    ) ?: return emptyList()
    return SubtitleCodec.parseAddon(json)
      .filter { it.language == "en" || it.language == "es" }
      .map { it.copy(provider = StrorrentSubtitle.PROVIDER_STREMIO, addonId = OPENSUBTITLES_V3_ID) }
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
