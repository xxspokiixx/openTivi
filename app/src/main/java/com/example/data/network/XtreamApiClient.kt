package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class XtreamCategoryDto(
  @Json(name = "category_id") val categoryId: String = "",
  @Json(name = "category_name") val categoryName: String = "",
)

@JsonClass(generateAdapter = true)
data class XtreamLiveStreamDto(
  @Json(name = "stream_id") val streamId: Long = 0L,
  val name: String = "",
  @Json(name = "stream_icon") val streamIcon: String? = null,
  @Json(name = "epg_channel_id") val epgChannelId: String? = null,
  @Json(name = "category_id") val categoryId: String? = null,
  @Json(name = "tv_archive") val tvArchive: Int = 0,
  @Json(name = "tv_archive_duration") val tvArchiveDuration: Int = 0,
)

@JsonClass(generateAdapter = true)
data class XtreamVodStreamDto(
  @Json(name = "stream_id") val streamId: Long = 0L,
  // Some providers send null names; a non-null String aborts parsing of the entire VOD list.
  val name: String? = null,
  @Json(name = "stream_icon") val streamIcon: String? = null,
  @Json(name = "category_id") val categoryId: String? = null,
  @Json(name = "container_extension") val containerExtension: String? = "mp4",
  val rating: String? = null,
  val added: String? = null,
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesDto(
  @Json(name = "series_id") val seriesId: Long = 0L,
  val name: String = "",
  val cover: String? = null,
  val plot: String? = null,
  val genre: String? = null,
  val cast: String? = null,
  val releaseDate: String? = null,
  val rating: String? = null,
  @Json(name = "category_id") val categoryId: String? = null,
)

@JsonClass(generateAdapter = true)
data class XtreamEpisodeInfoDto(
  val plot: String? = null,
  val overview: String? = null,
  val description: String? = null,
  @Json(name = "duration_secs") val durationSecs: String? = null,
  val duration: String? = null,
)

@JsonClass(generateAdapter = true)
data class XtreamEpisodeDto(
  val id: String = "",
  @Json(name = "episode_num") val episodeNum: Int = 1,
  val title: String = "",
  @Json(name = "container_extension") val containerExtension: String? = "mp4",
  val season: String? = null,
  val info: XtreamEpisodeInfoDto? = null,
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesInfoDto(
  val plot: String? = null,
  val description: String? = null,
  val overview: String? = null,
  val genre: String? = null,
  val cast: String? = null,
  @Json(name = "releaseDate") val releaseDate: String? = null,
  @Json(name = "release_date") val releaseDateSnake: String? = null,
  val rating: String? = null,
  val cover: String? = null,
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesInfoResponse(
  val info: XtreamSeriesInfoDto? = null,
  val episodes: Map<String, List<XtreamEpisodeDto>>? = null,
)

data class XtreamVodInfo(
  val plot: String = "",
  val title: String = "",
  val originalTitle: String = "",
  val genre: String = "",
  val cast: String = "",
  val director: String = "",
  val year: String = "",
  val durationMinutes: Int = 0,
  val rating: Double = 0.0,
  val trailerUrl: String = "",
  val image: String = "",
)

private fun JSONObject.firstNonBlank(vararg keys: String): String {
  for (key in keys) {
    val value = opt(key) ?: continue
    if (value == JSONObject.NULL) continue
    val text = value.toString().trim()
    if (text.isNotEmpty() && !text.equals("null", ignoreCase = true)) return text
  }
  return ""
}

internal fun xtreamDurationMinutes(secs: Any?, duration: Any?): Int {
  val seconds = when (secs) {
    is Number -> secs.toLong()
    is String -> secs.trim().toLongOrNull()
    else -> null
  }
  if (seconds != null && seconds > 0L) return ((seconds + 30L) / 60L).toInt()
  val text = (duration as? String)?.trim().orEmpty()
  if (text.isEmpty()) return 0
  Regex("^(\\d{1,2}):(\\d{2}):(\\d{2})$").find(text)?.let {
    val h = it.groupValues[1].toIntOrNull() ?: 0
    val m = it.groupValues[2].toIntOrNull() ?: 0
    val s = it.groupValues[3].toIntOrNull() ?: 0
    return h * 60 + m + if (s >= 30) 1 else 0
  }
  Regex("^(\\d+):(\\d{2})$").find(text)?.let {
    val m = it.groupValues[1].toIntOrNull() ?: 0
    val s = it.groupValues[2].toIntOrNull() ?: 0
    return m + if (s >= 30) 1 else 0
  }
  Regex("(\\d+)\\s*(?:min|m)\\b", RegexOption.IGNORE_CASE).find(text)?.let {
    return it.groupValues[1].toIntOrNull() ?: 0
  }
  return text.toIntOrNull()?.takeIf { it > 0 } ?: 0
}

internal fun xtreamYear(raw: String?): String {
  val value = raw?.trim().orEmpty()
  Regex("(\\d{4})").find(value)?.let { return it.groupValues[1] }
  return value.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) } ?: value
}

class XtreamApiClient(
  private val okHttpClient: OkHttpClient = defaultClient(),
  private val moshi: Moshi = Moshi.Builder().build(),
) {
  fun openStream(url: String, userAgent: String = ""): InputStream {
    val req = Request.Builder().url(url).apply {
      if (userAgent.isNotBlank()) header("User-Agent", userAgent)
    }.build()
    val resp = okHttpClient.newCall(req).execute()
    if (!resp.isSuccessful) {
      resp.close()
      throw IOException("HTTP ${resp.code} fetching $url")
    }
    return resp.body?.byteStream() ?: throw IOException("Empty body from $url")
  }

  private inline fun <reified T> fetchJsonList(url: String, userAgent: String): List<T> {
    val req = Request.Builder().url(url).apply {
      if (userAgent.isNotBlank()) header("User-Agent", userAgent)
    }.build()
    okHttpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
      val body = resp.body?.string().orEmpty()
      if (body.isBlank()) return emptyList()
      val listType = Types.newParameterizedType(List::class.java, T::class.java)
      val adapter = moshi.adapter<List<T>>(listType)
      return adapter.fromJson(body) ?: emptyList()
    }
  }

  fun fetchLiveCategories(server: String, user: String, pass: String, ua: String): List<XtreamCategoryDto> =
    fetchJsonList(apiUrl(server, user, pass, "get_live_categories"), ua)

  fun fetchLiveStreams(server: String, user: String, pass: String, ua: String): List<XtreamLiveStreamDto> =
    fetchJsonList(apiUrl(server, user, pass, "get_live_streams"), ua)

  fun fetchVodCategories(server: String, user: String, pass: String, ua: String): List<XtreamCategoryDto> =
    fetchJsonList(apiUrl(server, user, pass, "get_vod_categories"), ua)

  fun fetchVodStreams(server: String, user: String, pass: String, ua: String): List<XtreamVodStreamDto> =
    fetchJsonList(apiUrl(server, user, pass, "get_vod_streams"), ua)

  fun fetchSeriesCategories(server: String, user: String, pass: String, ua: String): List<XtreamCategoryDto> =
    fetchJsonList(apiUrl(server, user, pass, "get_series_categories"), ua)

  fun fetchSeries(server: String, user: String, pass: String, ua: String): List<XtreamSeriesDto> =
    fetchJsonList(apiUrl(server, user, pass, "get_series"), ua)

  fun fetchVodInfo(server: String, user: String, pass: String, vodId: Long, ua: String): XtreamVodInfo? {
    val url = "${apiUrl(server, user, pass, "get_vod_info")}&vod_id=$vodId"
    val req = Request.Builder().url(url).apply {
      if (ua.isNotBlank()) header("User-Agent", ua)
    }.build()
    return okHttpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return null
      val body = resp.body?.string().orEmpty()
      if (body.isBlank()) return null
      val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
      val info = root.optJSONObject("info") ?: return null
      val release = info.firstNonBlank("releasedate", "releaseDate", "release_date", "year")
      XtreamVodInfo(
        plot = info.firstNonBlank("plot", "description", "synopsis", "overview"),
        title = info.firstNonBlank("name"),
        originalTitle = info.firstNonBlank("o_name", "original_name", "originalName"),
        genre = info.firstNonBlank("genre", "genres"),
        cast = info.firstNonBlank("cast", "actors"),
        director = info.firstNonBlank("director"),
        year = xtreamYear(release),
        durationMinutes = xtreamDurationMinutes(info.opt("duration_secs"), info.opt("duration")).let { minutes ->
          if (minutes > 0) minutes else xtreamDurationMinutes(null, info.opt("episode_run_time"))
        },
        rating = info.firstNonBlank("rating").toDoubleOrNull() ?: 0.0,
        trailerUrl = info.firstNonBlank("youtube_trailer", "trailer"),
        image = info.firstNonBlank("movie_image", "cover_big", "cover"),
      )
    }
  }

  fun fetchSeriesInfo(server: String, user: String, pass: String, seriesId: Long, ua: String): XtreamSeriesInfoResponse? {
    val url = "${apiUrl(server, user, pass, "get_series_info")}&series_id=$seriesId"
    val req = Request.Builder().url(url).apply {
      if (ua.isNotBlank()) header("User-Agent", ua)
    }.build()
    return okHttpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return null
      val body = resp.body?.string().orEmpty()
      if (body.isBlank()) return null
      moshi.adapter(XtreamSeriesInfoResponse::class.java).fromJson(body)
    }
  }

  private fun apiUrl(server: String, user: String, pass: String, action: String): String {
    val base = server.trim().trimEnd('/')
    return "$base/player_api.php?username=$user&password=$pass&action=$action"
  }

  companion object {
    fun normalizeServer(raw: String): String {
      val trimmed = raw.trim().trimEnd('/')
      return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
    }

    fun defaultClient(): OkHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
  }
}
