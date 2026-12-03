package com.greatest.player.core.data.network

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.greatest.player.core.domain.VodDraft

/**
 * Tolerant parser for Xtream VOD endpoints (S1 v0.4-vod): category maps, movie and
 * series stream arrays. Panels send numbers as strings or numbers; bad entries are
 * skipped, never thrown.
 */
object XtreamVodParser {

    fun categories(json: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        runCatching {
            for (element in JsonParser.parseString(json).asJsonArray) {
                val obj = element.asJsonObject
                val id = obj.get("category_id")?.asStringSafe() ?: continue
                val name = obj.get("category_name")?.asStringSafe() ?: continue
                result[id] = name
            }
        }
        return result
    }

    fun movies(json: String): List<VodDraft> = streams(json, "movie")

    fun series(json: String): List<VodDraft> = streams(json, "series")

    private fun streams(json: String, kind: String): List<VodDraft> {
        val result = mutableListOf<VodDraft>()
        runCatching {
            for (element in JsonParser.parseString(json).asJsonArray) {
                runCatching {
                    val obj = element.asJsonObject
                    val idField = if (kind == "movie") "stream_id" else "series_id"
                    val id = obj.get(idField)?.asLongSafe() ?: return@runCatching
                    val title = (obj.get("title")?.asStringSafe()
                        ?: obj.get("name")?.asStringSafe())?.takeIf { it.isNotBlank() }
                        ?: return@runCatching
                    val icon = if (kind == "movie") obj.get("stream_icon")?.asStringSafe()
                    else obj.get("cover")?.asStringSafe()
                    val backdrops = obj.get("backdrop_path")?.let { element ->
                        runCatching {
                            if (element.isJsonArray) {
                                element.asJsonArray.mapNotNull { it.asStringSafe() }
                            } else {
                                listOfNotNull(element.asStringSafe())
                            }
                        }.getOrDefault(emptyList())
                    }.orEmpty()
                    result += VodDraft(
                        id = id,
                        title = title,
                        kind = kind,
                        year = obj.get("year")?.asStringSafe(),
                        icon = icon,
                        rating = obj.get("rating")?.asFloatSafe(),
                        categoryId = obj.get("category_id")?.asStringSafe(),
                        container = obj.get("container_extension")?.asStringSafe(),
                        plot = obj.get("plot")?.asStringSafe(),
                        cast = obj.get("cast")?.asStringSafe(),
                        director = obj.get("director")?.asStringSafe(),
                        genre = obj.get("genre")?.asStringSafe(),
                        backdrops = backdrops,
                    )
                }
            }
        }
        return result
    }

    private fun JsonElement.asStringSafe(): String? =
        if (isJsonNull) null else runCatching { asString }.getOrNull()

    private fun JsonElement.asLongSafe(): Long? =
        if (isJsonNull) null else runCatching { asString.toLongOrNull() ?: asLong }.getOrNull()

    private fun JsonElement.asFloatSafe(): Float? =
        if (isJsonNull) null else runCatching { asString.toFloatOrNull() ?: asFloat }.getOrNull()
}
