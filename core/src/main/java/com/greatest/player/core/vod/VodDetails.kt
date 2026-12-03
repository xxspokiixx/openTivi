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
