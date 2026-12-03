package com.greatest.player.core.vod

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Detail fields from Xtream `get_vod_info` / `get_series_info` (S2 v0.4-vod). */
data class VodDetails(
    val plot: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val genre: String? = null,
    val year: String? = null,
    val backdrops: List<String> = emptyList(),
)

object VodDetailsParser {

    fun parse(json: String): VodDetails? = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val info = root.getAsJsonObject("info") ?: return null
        VodDetails(
            plot = info.text("plot"),
            cast = info.text("cast"),
            director = info.text("director"),
            genre = info.text("genre"),
            year = info.text("year"),
            backdrops = info.get("backdrop_path")?.let { element ->
                runCatching {
                    if (element.isJsonArray) {
                        element.asJsonArray.mapNotNull { it.takeIf { e -> !e.isJsonNull }?.asString }
                    } else {
                        listOfNotNull(element.takeIf { e -> !e.isJsonNull }?.asString)
                    }
                }.getOrDefault(emptyList())
            }.orEmpty(),
        )
    }.getOrNull()

    private fun JsonObject.text(key: String): String? = get(key)?.takeIf { !it.isJsonNull }
        ?.asString?.takeIf { it.isNotBlank() && it != "N/A" }
}

/** One playable episode from Xtream `get_series_info`. */
data class SeriesEpisode(
    val id: Long,
    val number: Int,
    val title: String,
    val overview: String? = null,
    val season: Int,
    val image: String? = null,
    val aired: String? = null,
)

/** Season numbers and episodes from Xtream `get_series_info`. */
data class SeriesInfo(
    val seasons: List<Int> = emptyList(),
    val episodes: List<SeriesEpisode> = emptyList(),
)

object SeriesInfoParser {

    fun parse(json: String): SeriesInfo? = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        val groups = root.getAsJsonObject("episodes") ?: return null
        val seasons = root.getAsJsonArray("seasons")
            ?.mapNotNull { runCatching { it.asJsonObject.get("season_number")?.asInt }.getOrNull() }
            ?.sorted()
            .orEmpty()
        val episodes = mutableListOf<SeriesEpisode>()
        groups.entrySet().forEach { (key, value) ->
            val season = key.toIntOrNull() ?: return@forEach
            val list = value.takeIf { it.isJsonArray }?.asJsonArray ?: return@forEach
            list.forEach { element ->
                val obj = element.asJsonObject
                val info = obj.getAsJsonObject("info")
                val id = obj.txt("id")?.toLongOrNull() ?: return@forEach
                val number = obj.txt("episode_num")?.toIntOrNull() ?: return@forEach
                episodes += SeriesEpisode(
                    id = id,
                    number = number,
                    title = cleanEpisodeTitle(obj.txt("title"), number),
                    overview = obj.txt("overview") ?: info?.txt("plot"),
                    season = season,
                    image = info?.txt("movie_image") ?: obj.txt("movie_image"),
                    aired = obj.txt("aired") ?: info?.txt("release_date"),
                )
            }
        }
        SeriesInfo(seasons, episodes.sortedWith(compareBy({ it.season }, { it.number })))
    }.getOrNull()

    private fun JsonObject.txt(key: String): String? = get(key)?.takeIf { !it.isJsonNull }
        ?.asString?.takeIf { it.isNotBlank() }

    /** Panel titles often repeat "S01E02 - " inside the title; show only the episode name. */
    private fun cleanEpisodeTitle(title: String?, number: Int): String {
        val raw = title ?: return "Episode $number"
        val marker = Regex("S\\d{1,2}E\\d{1,3}\\s*-\\s*").find(raw)
        return if (marker != null) raw.substring(marker.range.last + 1).trim() else raw
    }
}

/** Resolves a concrete episode id from Xtream `get_series_info` for playable URLs. */
object SeriesEpisodeResolver {

    fun episodeId(json: String, season: Int, episode: Int): Long? = runCatching {
        val episodes = JsonParser.parseString(json).asJsonObject.getAsJsonObject("episodes")
            ?: return null
        val list = episodes.get(season.toString())?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return null
        list.firstOrNull { entry ->
            entry.asJsonObject.get("episode_num")?.takeIf { !it.isJsonNull }
                ?.asString?.toIntOrNull() == episode
        }?.asJsonObject?.get("id")?.takeIf { !it.isJsonNull }?.asString?.toLongOrNull()
    }.getOrNull()
}
