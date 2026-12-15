package com.example.strorrent

import android.util.Log
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

data class StremioMeta(
  val imdbId: String,
  val name: String,
  val year: String,
  val type: String,
  val poster: String,
)

data class StremioEpisode(
  val id: String,
  val season: Int,
  val number: Int,
  val title: String,
)

data class StremioStream(
  val name: String,
  val title: String,
  val infoHash: String?,
  val fileIdx: Int?,
  val url: String?,
  val sources: List<String>,
  val bingeGroup: String,
)

/** Reads Cinemeta metadata and the two allowed Stremio addons. */
object StremioClient {
  private const val TAG = "StremioClient"
  private const val CINEMETA = "https://v3-cinemeta.strem.io"
  private const val SPANISH_STREAMS = "https://965d83ef8484-stremio-latino.baby-beamup.club"
  private const val TORRENTIO = "https://torrentio.strem.fun"

  private fun get(path: String): JSONObject? = try {
    val text = URL(path).openStream().bufferedReader().use { it.readText() }
    JSONObject(text)
  } catch (t: Throwable) {
    Log.e(TAG, "GET $path failed", t)
    null
  }

  private fun parseMetas(array: org.json.JSONArray?, fallbackType: String): List<StremioMeta> {
    array ?: return emptyList()
    return (0 until array.length()).map { i ->
      val o = array.getJSONObject(i)
      StremioMeta(
        imdbId = o.optString("imdb_id"),
        name = o.optString("name"),
        year = o.optString("releaseInfo"),
        type = o.optString("type").ifBlank { fallbackType },
        poster = o.optString("poster"),
      )
    }.filter { it.imdbId.isNotBlank() }
  }

  fun popular(type: String): List<StremioMeta> =
    parseMetas(get("$CINEMETA/catalog/$type/top.json")?.optJSONArray("metas"), type)

  fun newReleases(type: String): List<StremioMeta> =
    parseMetas(get("$CINEMETA/catalog/$type/year/2026.json")?.optJSONArray("metas"), type)

  fun byGenre(type: String, genre: String): List<StremioMeta> =
    parseMetas(get("$CINEMETA/catalog/$type/top/genre=$genre.json")?.optJSONArray("metas"), type)

  fun search(query: String, type: String): List<StremioMeta> {
    val path = "$CINEMETA/catalog/$type/top/search=${URLEncoder.encode(query.trim(), "UTF-8")}.json"
    return parseMetas(get(path)?.optJSONArray("metas"), type)
  }

  /** Season/episode list for a series, from Cinemeta meta. */
  fun episodes(imdbId: String): List<StremioEpisode> {
    val videos = get("$CINEMETA/meta/series/$imdbId.json")?.optJSONObject("meta")?.optJSONArray("videos")
      ?: return emptyList()
    return (0 until videos.length()).mapNotNull { i ->
      val o = videos.getJSONObject(i)
      val s = o.optInt("season", -1)
      val e = o.optInt("episode", -1)
      val id = o.optString("id")
      if (s < 1 || e < 1 || id.isBlank()) null
      else StremioEpisode(id, s, e, o.optString("title").ifBlank { "Episode $e" })
    }.sortedWith(compareBy({ it.season }, { it.number }))
  }

  /** Spanish/Latino/Mexican and English only, for audio and subtitles. */
  private fun languageAllowed(stream: StremioStream): Boolean {
    val text = (stream.name + " " + stream.title + " " + stream.bingeGroup).lowercase()
    val wanted = listOf(
      "latino", "castellano", "español", "espanol", "mexic", "multi",
      "english", "inglés", "ingles", "\uD83C\uDDEA\uD83C\uDDF8", "\uD83C\uDDF2\uD83C\uDDFD",
      "\uD83C\uDDEC\uD83C\uDDE7", "\uD83C\uDDFA\uD83C\uDDF8", "\uD83C\uDDF7\uD83C\uDDFA",
    )
    val otherLanguages = listOf("français", "francais", "portugu", "deutsch", "italiano", "russian", "рус", "japonés", "coreano")
    val hasWanted = wanted.any { text.contains(it) }
    val hasOther = otherLanguages.any { text.contains(it) }
    // Unmarked streams are treated as English, the addon default.
    return hasWanted || !hasOther
  }

  fun streams(meta: StremioMeta, season: Int, episode: Int, debridKey: String = ""): List<StremioStream> {
    val resource = if (meta.type == "series") "series/${meta.imdbId}:$season:$episode" else "movie/${meta.imdbId}"
    val bases = mutableListOf(SPANISH_STREAMS)
    bases += if (debridKey.isBlank()) TORRENTIO else "$TORRENTIO/limit=3|realdebrid=$debridKey"
    val out = mutableListOf<StremioStream>()
    bases.forEach { base ->
      val array = get("$base/stream/$resource.json")?.optJSONArray("streams") ?: return@forEach
      for (i in 0 until array.length()) {
        val o = array.getJSONObject(i)
        val sources = mutableListOf<String>()
        o.optJSONArray("sources")?.let { arr ->
          for (j in 0 until arr.length()) sources += arr.optString(j)
        }
        val s = StremioStream(
          name = o.optString("name"),
          title = o.optString("title"),
          infoHash = o.optString("infoHash").ifBlank { null },
          fileIdx = o.optInt("fileIdx", -1).takeIf { it >= 0 },
          url = o.optString("url").ifBlank { null },
          sources = sources,
          bingeGroup = o.optString("behaviorHints").let { hints ->
            runCatching { JSONObject(hints).optString("bingeGroup") }.getOrDefault("")
          },
        )
        if (languageAllowed(s) && (s.url != null || s.infoHash != null)) out += s
      }
    }
    return out
  }
}
