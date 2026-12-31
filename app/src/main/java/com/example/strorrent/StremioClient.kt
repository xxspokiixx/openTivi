package com.example.strorrent

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Reads Cinemeta metadata and the enabled Stremio addons over OkHttp. */
object StremioClient {
  private const val TAG = "StremioClient"
  private const val CINEMETA = "https://v3-cinemeta.strem.io"
  private const val INTRODB = "https://api.introdb.app"
  private const val USER_AGENT = "openTivi/1.0"
  private const val MEMORY_TTL_MS = 30_000L

  @Volatile private var appContext: Context? = null
  private val memoryCache = ConcurrentHashMap<String, Pair<Long, JSONObject>>()

  /** Warms up the OkHttp client (pool, cache dir) off the main thread at Strorrent startup. */
  fun warmUp(context: Context) {
    init(context)
    runCatching { client }
  }

  fun init(context: Context) {
    appContext = context.applicationContext
  }

  val client: OkHttpClient by lazy {
    val builder = OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .callTimeout(25, TimeUnit.SECONDS)
      .dispatcher(Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 12
      })
      .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
    val cacheRoot = appContext?.cacheDir
    if (cacheRoot != null) {
      val cache = runCatching { Cache(File(cacheRoot, "strorrent_http"), 12L * 1024 * 1024) }.getOrNull()
      if (cache != null) builder.cache(cache)
    }
    builder.build()
  }

  private suspend fun requestJson(url: String, timeoutSec: Long): JSONObject? =
    suspendCancellableCoroutine { cont ->
      val call: Call = client.newBuilder()
        .callTimeout(timeoutSec, TimeUnit.SECONDS)
        .build()
        .newCall(Request.Builder().url(url).header("User-Agent", USER_AGENT).build())
      cont.invokeOnCancellation { runCatching { call.cancel() } }
      call.enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
          if (!call.isCanceled()) Log.w(TAG, "GET $url failed: ${e.message}")
          if (cont.isActive) cont.resume(null)
        }

        override fun onResponse(call: Call, response: Response) {
          val text = runCatching {
            response.use { if (it.isSuccessful) it.body?.string() else null }
          }.getOrNull()
          val json = runCatching { text?.let { JSONObject(it) } }.getOrNull()
          if (json == null && !call.isCanceled()) {
            Log.w(TAG, "GET $url returned no JSON (text=${text?.length ?: 0})")
          }
          if (cont.isActive) cont.resume(json)
        }
      })
    }

  internal suspend fun getJsonAsync(url: String, timeoutSec: Long = 25L): JSONObject? {
    val now = System.currentTimeMillis()
    memoryCache[url]?.let { (at, json) -> if (now - at < MEMORY_TTL_MS) return json }
    val json = requestJson(url, timeoutSec) ?: return null
    memoryCache[url] = now to json
    return json
  }

  private fun parseMetas(array: JSONArray?, fallbackType: String): List<StremioMeta> {
    array ?: return emptyList()
    return (0 until array.length()).mapNotNull { i ->
      val o = array.optJSONObject(i) ?: return@mapNotNull null
      val imdbId = o.optString("imdb_id").ifBlank { o.optString("id") }
      if (imdbId.isBlank()) return@mapNotNull null
      StremioMeta(
        imdbId = imdbId,
        name = o.optString("name"),
        year = o.optString("releaseInfo"),
        type = o.optString("type").ifBlank { fallbackType },
        poster = o.optString("poster"),
        plot = o.optString("description").ifBlank { o.optString("synopsis") },
        backdrop = o.optString("background"),
      )
    }
  }

  private suspend fun catalog(path: String, type: String): List<StremioMeta> =
    parseMetas(getJsonAsync("$CINEMETA/catalog/$path.json")?.optJSONArray("metas"), type)

  private suspend fun popular(type: String): List<StremioMeta> = catalog("$type/top", type)
  private suspend fun newReleases(type: String): List<StremioMeta> = catalog("$type/year/2026", type)
  private suspend fun byGenre(type: String, genre: String): List<StremioMeta> = catalog("$type/top/genre=$genre", type)

  val GENRES = listOf(
    "Acción" to "Action", "Aventura" to "Adventure", "Animación" to "Animation",
    "Biografía" to "Biography", "Comedia" to "Comedy", "Crimen" to "Crime",
    "Documental" to "Documentary", "Drama" to "Drama", "Familia" to "Family",
    "Fantasía" to "Fantasy", "Historia" to "History", "Terror" to "Horror",
    "Misterio" to "Mystery", "Romance" to "Romance", "Ciencia ficción" to "Sci-Fi",
    "Deportes" to "Sport", "Suspenso" to "Thriller", "Guerra" to "War",
    "Western" to "Western",
  )

  /** All category catalogs, fetched in parallel. Order: Popular, Estrenos, then genres A-Z. */
  suspend fun fetchCatalogs(type: String): List<Pair<String, List<StremioMeta>>> = coroutineScope {
    val popularTitle = if (type == "series") "Popular series" else "Popular movies"
    val jobs = mutableListOf<kotlinx.coroutines.Deferred<Pair<String, List<StremioMeta>>>>()
    jobs += async(Dispatchers.IO) { popularTitle to popular(type) }
    jobs += async(Dispatchers.IO) { "Estrenos" to newReleases(type) }
    GENRES.forEach { (label, genre) ->
      jobs += async(Dispatchers.IO) { label to byGenre(type, genre) }
    }
    jobs.awaitAll().filter { it.second.isNotEmpty() }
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
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        val items = o.optJSONArray("items") ?: return@mapNotNull null
        val metas = (0 until items.length()).mapNotNull { j ->
          val m = items.optJSONObject(j) ?: return@mapNotNull null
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

  /** Writes atomically (tmp file + rename) so a killed process never leaves a half JSON cache. */
  fun writeCache(context: Context, type: String, catalogs: List<Pair<String, List<StremioMeta>>>) {
    runCatching {
      val arr = JSONArray()
      catalogs.forEach { (title, items) ->
        val itemArr = JSONArray()
        items.forEach { m ->
          itemArr.put(
            JSONObject()
              .put("imdbId", m.imdbId).put("name", m.name).put("year", m.year)
              .put("type", m.type).put("poster", m.poster)
              .put("plot", m.plot).put("backdrop", m.backdrop),
          )
        }
        arr.put(JSONObject().put("title", title).put("items", itemArr))
      }
      val file = cacheFile(context, type)
      val tmp = File(file.parentFile, "${file.name}.tmp")
      tmp.writeText(JSONObject().put("catalogs", arr).toString())
      if (!tmp.renameTo(file)) {
        file.writeText(tmp.readText())
        tmp.delete()
      }
    }.onFailure { Log.w(TAG, "catalog cache write failed", it) }
  }

  suspend fun search(query: String, type: String): List<StremioMeta> {
    val path = "$CINEMETA/catalog/$type/top/search=${URLEncoder.encode(query.trim(), "UTF-8")}.json"
    return parseMetas(getJsonAsync(path, timeoutSec = 20L)?.optJSONArray("metas"), type)
  }

  /** Season/episode list for a series, from Cinemeta meta. */
  suspend fun episodes(imdbId: String): List<StremioEpisode> {
    val videos = getJsonAsync("$CINEMETA/meta/series/$imdbId.json")
      ?.optJSONObject("meta")?.optJSONArray("videos")
      ?: return emptyList()
    return (0 until videos.length()).mapNotNull { i ->
      val o = videos.optJSONObject(i) ?: return@mapNotNull null
      val s = o.optInt("season", -1)
      val e = o.optInt("episode", -1)
      val id = o.optString("id")
      if (s < 1 || e < 1 || id.isBlank()) null
      else StremioEpisode(
        id, s, e,
        o.optString("title").ifBlank { "Episode $e" },
        o.optString("description"),
        o.optString("thumbnail"),
      )
    }.sortedWith(compareBy({ it.season }, { it.number }))
  }

  /** Fills in synopsis/backdrop from the full Cinemeta meta when the catalog entry omits them. */
  suspend fun details(meta: StremioMeta): StremioMeta = withContext(Dispatchers.IO) {
    if (meta.plot.isNotBlank() && meta.backdrop.isNotBlank()) return@withContext meta
    val o = getJsonAsync("$CINEMETA/meta/${meta.type}/${meta.imdbId}.json")
      ?.optJSONObject("meta") ?: return@withContext meta
    meta.copy(
      plot = meta.plot.ifBlank {
        o.optString("description").ifBlank { o.optString("synopsis") }
      },
      backdrop = meta.backdrop.ifBlank { o.optString("background").ifBlank { o.optString("poster") } },
    )
  }

  /** Returns an intro segment, a (0,-1) sentinel when verified no-intro, or null when unknown. */
  suspend fun introSegment(imdbId: String, season: Int, episode: Int): IntroSegment? {
    if (imdbId.isBlank()) return null
    val json = getJsonAsync("$INTRODB/segments?imdb_id=$imdbId&season=$season&episode=$episode", timeoutSec = 12L)
      ?: return null
    return when {
      json.optBoolean("no_intro") -> IntroSegment(0L, -1L)
      else -> json.optJSONObject("intro")?.let { intro ->
        val start = intro.optLong("start_ms", (intro.optDouble("start_sec", -1.0) * 1000).toLong())
        val end = intro.optLong("end_ms", (intro.optDouble("end_sec", -1.0) * 1000).toLong())
        IntroSegment(start, end).takeIf { it.endMs > it.startMs && it.endMs > 0L }
      }
    }
  }

  internal fun parseStreams(array: JSONArray?, addon: StremioAddon): List<StremioStream> {
    array ?: return emptyList()
    val seen = HashSet<String>()
    return (0 until array.length()).mapNotNull { i ->
      val o = array.optJSONObject(i) ?: return@mapNotNull null
      val name = o.optString("name")
      val title = o.optString("title")
      val description = o.optString("description")
      // Torrentio returns a fake playable stream when the debrid key is invalid; Comet prefixes
      // per-service configuration errors with "❌" and explains them in the description.
      if (name.contains("RD error", true) || title.contains("Invalid RealDebrid", true) ||
        name.contains("TB error", true) || title.contains("Invalid TorBox", true) ||
        name.contains("❌") || description.contains("Invalid API key", true)
      ) return@mapNotNull null
      val sources = mutableListOf<String>()
      o.optJSONArray("sources")?.let { arr ->
        for (j in 0 until arr.length()) sources += arr.optString(j)
      }
      val raw = StremioStream(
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
      val s = StreamClassifier.enrich(raw)
      if (!StreamClassifier.languageAllowed(s) || (s.url == null && s.infoHash == null)) return@mapNotNull null
      if (!seen.add(s.infoHash ?: s.url ?: s.title)) return@mapNotNull null
      s
    }
  }

  /** Ranks streams for playback reliability: direct URLs, single episodes, weak-TV-safe codecs, health. */  internal fun rankStreams(
    streams: List<StremioStream>,
    lowRam: Boolean,
    knownGoodHashes: Set<String> = emptySet(),
  ): List<StremioStream> {
    fun score(s: StremioStream): Int {
      val text = "${s.name} ${s.title}".lowercase()
      var p = if (s.url != null) 100 else 0
      val isSeasonPack = StreamClassifier.isSeasonPackText(text)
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
      if (s.health?.ok == true) {
        p += 10
        p -= (s.health.latencyMs / 400L).toInt().coerceIn(0, 6)
      }
      if (s.infoHash != null && s.infoHash.lowercase() in knownGoodHashes) p += 8
      return p
    }
    return streams.sortedByDescending { score(it) }
  }

  /** Refreshes an expiring Real-Debrid OAuth token before the addons use it. */
  private suspend fun freshRealDebridKey(debridKey: String): String {
    val ctx = appContext ?: return debridKey
    val stored = runCatching { StrorrentPrefs(ctx) }.getOrNull() ?: return debridKey
    if (stored.realdebridKey.isBlank() && debridKey.isBlank()) return debridKey
    return runCatching { RealDebridAuth.ensureFreshAccessToken(stored) }.getOrNull()
      ?.takeIf { it.isNotBlank() } ?: debridKey
  }

  /** Falls back to the stored TorBox key when the caller did not pass one. */
  private fun effectiveTorboxKey(torboxKey: String): String {
    if (torboxKey.isNotBlank()) return torboxKey
    val ctx = appContext ?: return torboxKey
    return runCatching { StrorrentPrefs(ctx).torboxKey }.getOrDefault(torboxKey)
  }

  internal fun streamBaseFor(addon: StremioAddon, debridKey: String, torboxKey: String): String? = when (addon.id) {
    StremioAddon.REAL_DEBRID.id -> {
      val parts = buildList {
        add("limit=3")
        if (debridKey.isNotBlank()) add("realdebrid=${debridKey.trim()}")
        if (torboxKey.isNotBlank()) add("torbox=${torboxKey.trim()}")
      }
      if (parts.size > 1) "${addon.streamBaseUrl}/${parts.joinToString("|")}" else null
    }
    StremioAddon.COMET.id -> BuiltinAddonConfig.cometStreamBase(debridKey, torboxKey)
    StremioAddon.JACKETTIO.id -> BuiltinAddonConfig.jackettioStreamBase(debridKey, torboxKey)
    StremioAddon.LATINOBOX.id -> BuiltinAddonConfig.latinoBoxStreamBase(torboxKey)
    else -> addon.streamBaseUrl.takeIf { it.isNotBlank() }
  }

  /**
   * Resolves the IMDb id for a title that lacks one (XuGar/Xtream VOD) through Cinemeta search.
   * Tries each candidate title (localized name, alias) and prefers exact title + matching year.
   */
  suspend fun resolveImdbId(titles: List<String>, year: String, type: String): String? {
    val candidates = titles.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (candidates.isEmpty()) return null
    for (raw in candidates) {
      if (raw.startsWith("tt") && raw.drop(2).all { it.isDigit() } && raw.length > 2) return raw
      val hits = runCatching { search(raw, type) }.getOrDefault(emptyList())
      pickImdbId(hits, raw, year)?.let { return it }
    }
    return null
  }

  /** Picks the closest Cinemeta hit for a title/year pair; null when no title resembles the query. */
  internal fun pickImdbId(hits: List<StremioMeta>, rawTitle: String, year: String): String? {
    val want = normalizeTitle(rawTitle)
    if (want.isEmpty()) return null
    fun titleScore(name: String): Int {
      val got = normalizeTitle(name)
      return when {
        got == want -> 100
        got.startsWith(want) || want.startsWith(got) -> 60
        got.contains(want) || want.contains(got) -> 40
        else -> 0
      }
    }
    val best = hits.maxByOrNull { meta ->
      var score = titleScore(meta.name)
      if (year.isNotBlank() && meta.year.isNotBlank()) {
        score += if (meta.year.startsWith(year) || year.startsWith(meta.year)) 25 else -15
      }
      if (meta.imdbId.startsWith("tt")) score += 5
      score
    } ?: return null
    return best.imdbId.takeIf { titleScore(best.name) >= 40 && it.startsWith("tt") }
  }

  private fun normalizeTitle(raw: String): String =
    raw.lowercase().filter { it.isLetterOrDigit() }

  /** Catalog rows from enabled catalog-only addons (e.g. Eastframe); skips catalogs with required extras. */
  suspend fun fetchAddonCatalogs(
    addons: List<StremioAddon>,
    type: String,
  ): List<Pair<String, List<StremioMeta>>> = coroutineScope {
    addons.filter { it.enabled && it.supports(StremioAddon.RES_CATALOG) && !it.supports(StremioAddon.RES_STREAM) }
      .map { addon ->
        async(Dispatchers.IO) {
          val manifest = getJsonAsync(addon.transportUrl, timeoutSec = 15L) ?: return@async emptyList()
          val cats = manifest.optJSONArray("catalogs") ?: return@async emptyList()
          val base = addon.streamBaseUrl
          val rows = (0 until cats.length()).mapNotNull { i ->
            val cat = cats.optJSONObject(i) ?: return@mapNotNull null
            val id = cat.optString("id")
            if (cat.optString("type") != type || id.isBlank()) return@mapNotNull null
            val extra = cat.optJSONArray("extra")
            if (extra != null && (0 until extra.length()).any {
                extra.optJSONObject(it)?.optBoolean("isRequired") == true
              }
            ) return@mapNotNull null
            cat.optString("name").ifBlank { id } to id
          }
          rows.map { (name, id) ->
            val json = getJsonAsync("$base/catalog/$type/$id.json", timeoutSec = 20L)
            name to parseMetas(json?.optJSONArray("metas"), type)
          }.filter { it.second.isNotEmpty() }
        }
      }.awaitAll().flatten()
  }

  /**
   * Streams from every enabled addon (parallel). With [checkHealth] direct URLs are probed
   * (HEAD/Range), 401/403/404 links are dropped and working links get a ranking boost.
   */
  suspend fun streams(
    meta: StremioMeta,
    season: Int,
    episode: Int,
    debridKey: String = "",
    torboxKey: String = "",
    lowRam: Boolean = false,
    addons: List<StremioAddon> = StremioAddon.BUILTINS,
    checkHealth: Boolean = false,
    healthStore: HealthRecordStore? = null,
  ): List<StremioStream> = withContext(Dispatchers.IO) {
    val resource = if (meta.type == "series") "series/${meta.imdbId}:$season:$episode" else "movie/${meta.imdbId}"
    val enabled = addons.filter { it.enabled && it.supports(StremioAddon.RES_STREAM) }
    val effectiveKey = freshRealDebridKey(debridKey)
    val effectiveTorbox = effectiveTorboxKey(torboxKey)
    val fetched = coroutineScope {
      enabled.map { addon ->
        async {
          val base = streamBaseFor(addon, effectiveKey, effectiveTorbox)
          if (base == null) emptyList()
          else parseStreams(getJsonAsync("$base/stream/$resource.json")?.optJSONArray("streams"), addon)
        }
      }.awaitAll().flatten()
    }
    val checked = if (checkHealth) {
      StreamHealthChecker.checkAll(fetched, client, store = healthStore)
    } else {
      fetched
    }
    val knownGood = checked.mapNotNull { s ->
      if (s.health?.ok == true) s.infoHash?.lowercase() else null
    }.toSet()
    rankStreams(checked, lowRam, knownGood)
  }

  /** Fetches and parses an addon manifest; resource entries may be strings or `{name: ...}` objects. */
  suspend fun fetchManifest(transportUrl: String): AddonManifest? {
    val json = getJsonAsync(transportUrl, timeoutSec = 15L) ?: return null
    val name = json.optString("name").ifBlank { "Addon" }
    val types = json.optJSONArray("types").stringList().ifEmpty { listOf("movie", "series") }
    val resources = mutableListOf<String>()
    json.optJSONArray("resources")?.let { arr ->
      for (i in 0 until arr.length()) {
        val entry = arr.opt(i)
        val res = when (entry) {
          is String -> entry
          is JSONObject -> entry.optString("name")
          else -> ""
        }
        if (res.isNotBlank() && res !in resources) resources += res
      }
    }
    return AddonManifest(
      name = name,
      logo = json.optString("logo"),
      types = types,
      resources = resources.ifEmpty { listOf("catalog", "meta", "stream") },
    )
  }

  private fun JSONArray?.stringList(): List<String> {
    this ?: return emptyList()
    return (0 until length()).mapNotNull { i -> optString(i).trim().takeIf { it.isNotEmpty() } }
  }
}
