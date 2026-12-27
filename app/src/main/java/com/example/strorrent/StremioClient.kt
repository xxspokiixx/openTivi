package com.example.strorrent

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class StremioMeta(
  val imdbId: String,
  val name: String,
  val year: String,
  val type: String,
  val poster: String,
  val plot: String = "",
  val backdrop: String = "",
)

data class StremioEpisode(
  val id: String,
  val season: Int,
  val number: Int,
  val title: String,
  val description: String = "",
)

enum class StremioAddon(val label: String, val baseUrl: String) {
  TORRENTIO("Torrentio", "https://torrentio.strem.fun"),
  REAL_DEBRID("Real-Debrid", "https://torrentio.strem.fun"),
  SPANISH_STREAMS("Spanish Streams", "https://965d83ef8484-stremio-latino.baby-beamup.club"),
  ENOROZCO("Addon Latam", "https://addonlatam.duckdns.org/Gi-Ipl_szz0ltFgZvyLWfWjp"),
}

data class StremioStream(
  val name: String,
  val title: String,
  val infoHash: String?,
  val fileIdx: Int?,
  val url: String?,
  val sources: List<String>,
  val bingeGroup: String,
  val addon: StremioAddon,
)

/** Intro/outro timestamps from the public IntroDB API (Netflix-style skip markers). */
data class IntroSegment(val startMs: Long, val endMs: Long)

/** Reads Cinemeta metadata and the allowed Stremio addons. */
object StremioClient {
  private const val TAG = "StremioClient"
  private const val CINEMETA = "https://v3-cinemeta.strem.io"
  private const val INTRODB = "https://api.introdb.app"
  private val introCache = mutableMapOf<String, IntroSegment?>()

  /** Returns an intro segment, a (0,-1) sentinel when verified no-intro, or null when unknown. */
  fun introSegment(imdbId: String, season: Int, episode: Int): IntroSegment? {
    if (imdbId.isBlank()) return null
    val key = "$imdbId:$season:$episode"
    synchronized(introCache) { introCache[key]?.let { return it } }
    val json = get("$INTRODB/segments?imdb_id=$imdbId&season=$season&episode=$episode") ?: return null
    val result = when {
      json.optBoolean("no_intro") -> IntroSegment(0L, -1L)
      else -> json.optJSONObject("intro")?.let { intro ->
        val start = intro.optLong("start_ms", (intro.optDouble("start_sec", -1.0) * 1000).toLong())
        val end = intro.optLong("end_ms", (intro.optDouble("end_sec", -1.0) * 1000).toLong())
        IntroSegment(start, end).takeIf { it.endMs > it.startMs && it.endMs > 0L }
      }
    }
    synchronized(introCache) { introCache[key] = result }
    return result
  }

  val GENRES = listOf(
    "Acción" to "Action", "Aventura" to "Adventure", "Animación" to "Animation",
    "Biografía" to "Biography", "Comedia" to "Comedy", "Crimen" to "Crime",
    "Documental" to "Documentary", "Drama" to "Drama", "Familia" to "Family",
    "Fantasía" to "Fantasy", "Historia" to "History", "Terror" to "Horror",
    "Misterio" to "Mystery", "Romance" to "Romance", "Ciencia ficción" to "Sci-Fi",
    "Deportes" to "Sport", "Suspenso" to "Thriller", "Guerra" to "War",
    "Western" to "Western",
  )

  private fun get(path: String): JSONObject? = try {
    val conn = URL(path).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 20_000
    conn.setRequestProperty("User-Agent", "openTivi/1.0")
    val text = conn.inputStream.bufferedReader().use { it.readText() }
    conn.disconnect()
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
        plot = o.optString("description").ifBlank { o.optString("synopsis") },
        backdrop = o.optString("background"),
      )
    }.filter { it.imdbId.isNotBlank() }
  }

  fun popular(type: String): List<StremioMeta> =
    parseMetas(get("$CINEMETA/catalog/$type/top.json")?.optJSONArray("metas"), type)

  fun newReleases(type: String): List<StremioMeta> =
    parseMetas(get("$CINEMETA/catalog/$type/year/2026.json")?.optJSONArray("metas"), type)

  fun byGenre(type: String, genre: String): List<StremioMeta> =
    parseMetas(get("$CINEMETA/catalog/$type/top/genre=$genre.json")?.optJSONArray("metas"), type)

  /** All category catalogs, fetched in parallel. Order: Popular, Estrenos, then genres A-Z. */
  suspend fun fetchCatalogs(type: String): List<Pair<String, List<StremioMeta>>> = coroutineScope {
    val jobs = mutableListOf<kotlinx.coroutines.Deferred<Pair<String, List<StremioMeta>>>>()
    val popularTitle = if (type == "series") "Popular series" else "Popular movies"
    jobs += async(Dispatchers.IO) { popularTitle to popular(type) }
    jobs += async(Dispatchers.IO) { "Estrenos" to newReleases(type) }
    GENRES.forEach { (label, genre) ->
      jobs += async(Dispatchers.IO) { label to byGenre(type, genre) }
    }
    jobs.mapNotNull { runCatching { it.await() }.getOrNull() }.filter { it.second.isNotEmpty() }
  }

  private fun cacheFile(context: Context, type: String) =
    File(context.filesDir, "strorrent_catalogs_$type.json")

  /** Cached catalogs younger than 12 h, or null. */
  fun readCache(context: Context, type: String): List<Pair<String, List<StremioMeta>>>? {
    val file = cacheFile(context, type)
    if (!file.exists() || System.currentTimeMillis() - file.lastModified() > 12 * 3600_000L) return null
    return runCatching {
      val root = JSONObject(file.readText())
      val arr = root.optJSONArray("catalogs") ?: return null
      (0 until arr.length()).mapNotNull { i ->
        val o = arr.getJSONObject(i)
        val items = o.optJSONArray("items") ?: return@mapNotNull null
        val metas = (0 until items.length()).map { j ->
          val m = items.getJSONObject(j)
          StremioMeta(
            m.optString("imdbId"), m.optString("name"), m.optString("year"),
            m.optString("type"), m.optString("poster"),
            m.optString("plot"), m.optString("backdrop"),
          )
        }
        o.optString("title") to metas
      }
    }.getOrNull()
  }

  fun writeCache(context: Context, type: String, catalogs: List<Pair<String, List<StremioMeta>>>) {
    runCatching {
      val arr = JSONArray()
      catalogs.forEach { (title, items) ->
        val o = JSONObject().put("title", title)
        val itemArr = JSONArray()
        items.forEach { m ->
          itemArr.put(
            JSONObject()
              .put("imdbId", m.imdbId).put("name", m.name).put("year", m.year)
              .put("type", m.type).put("poster", m.poster)
              .put("plot", m.plot).put("backdrop", m.backdrop),
          )
        }
        arr.put(o.put("items", itemArr))
      }
      cacheFile(context, type).writeText(JSONObject().put("catalogs", arr).toString())
    }
  }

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
      else StremioEpisode(
        id, s, e,
        o.optString("title").ifBlank { "Episode $e" },
        o.optString("description"),
      )
    }.sortedWith(compareBy({ it.season }, { it.number }))
  }

  /** Fills in synopsis/backdrop from the full Cinemeta meta when the catalog entry omits them. */
  suspend fun details(meta: StremioMeta): StremioMeta = withContext(Dispatchers.IO) {
    if (meta.plot.isNotBlank() && meta.backdrop.isNotBlank()) return@withContext meta
    val o = get("$CINEMETA/meta/${meta.type}/${meta.imdbId}.json")?.optJSONObject("meta") ?: return@withContext meta
    meta.copy(
      plot = meta.plot.ifBlank {
        o.optString("description").ifBlank { o.optString("synopsis") }
      },
      backdrop = meta.backdrop.ifBlank { o.optString("background").ifBlank { o.optString("poster") } },
    )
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

  internal fun parseStreams(array: JSONArray?, addon: StremioAddon): List<StremioStream> {
    array ?: return emptyList()
    val seen = HashSet<String>()
    return (0 until array.length()).mapNotNull { i ->
      val o = array.getJSONObject(i)
      val name = o.optString("name")
      val title = o.optString("title")
      // Torrentio returns a fake playable stream when the RD key is invalid.
      if (name.contains("RD error", true) || title.contains("Invalid RealDebrid", true)) return@mapNotNull null
      val sources = mutableListOf<String>()
      o.optJSONArray("sources")?.let { arr ->
        for (j in 0 until arr.length()) sources += arr.optString(j)
      }
      val s = StremioStream(
        name = name,
        title = title,
        infoHash = o.optString("infoHash").ifBlank { null },
        fileIdx = o.optInt("fileIdx", -1).takeIf { it >= 0 },
        url = o.optString("url").ifBlank { null },
        sources = sources,
        bingeGroup = o.optString("behaviorHints").let { hints ->
          runCatching { JSONObject(hints).optString("bingeGroup") }.getOrDefault("")
        },
        addon = addon,
      )
      if (!languageAllowed(s) || (s.url == null && s.infoHash == null)) return@mapNotNull null
      if (!seen.add(s.infoHash ?: s.title)) return@mapNotNull null
      s
    }
  }

  /** Ranks streams for playback reliability: direct URLs, single episodes, and weak-TV-safe codecs. */
  internal fun rankStreams(streams: List<StremioStream>, lowRam: Boolean): List<StremioStream> {
    fun score(s: StremioStream): Int {
      val text = "${s.name} ${s.title}".lowercase()
      var p = if (s.url != null) 100 else 0
      val isSeasonPack = text.contains("complete") || text.contains("season") || text.contains("s01.e")
      if (!isSeasonPack) p += 40
      if (lowRam) {
        if (text.contains("2160") || text.contains("4k") || text.contains("dolby vision") ||
          text.contains("hdr") || text.contains("x265") || text.contains("hevc")
        ) p -= 120
        if (text.contains("720") || text.contains("480")) p += 35
        else if (text.contains("1080")) p += 10
      } else {
        if (text.contains("720") || text.contains("480")) p += 35
        else if (text.contains("1080")) p += 25
        if (text.contains("2160") || text.contains("4k")) p -= 10
      }
      if (s.infoHash != null) p -= 15
      return p
    }
    return streams.sortedByDescending { score(it) }
  }

  suspend fun streams(
    meta: StremioMeta,
    season: Int,
    episode: Int,
    debridKey: String = "",
    lowRam: Boolean = false,
  ): List<StremioStream> =
    withContext(Dispatchers.IO) {
      val resource = if (meta.type == "series") "series/${meta.imdbId}:$season:$episode" else "movie/${meta.imdbId}"
      val requests = listOfNotNull(
        StremioAddon.TORRENTIO to StremioAddon.TORRENTIO.baseUrl,
        StremioAddon.REAL_DEBRID.takeIf { debridKey.isNotBlank() }?.let {
          it to "${StremioAddon.TORRENTIO.baseUrl}/limit=3|realdebrid=$debridKey"
        },
        StremioAddon.SPANISH_STREAMS to StremioAddon.SPANISH_STREAMS.baseUrl,
        StremioAddon.ENOROZCO to StremioAddon.ENOROZCO.baseUrl,
      )
      coroutineScope {
        requests.map { (addon, base) ->
          async { parseStreams(get("$base/stream/$resource.json")?.optJSONArray("streams"), addon) }
        }.flatMap { runCatching { it.await() }.getOrDefault(emptyList()) }
      }.let { rankStreams(it, lowRam) }
    }
}
