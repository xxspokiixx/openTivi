package com.greatest.player.core.data.network

import com.google.gson.JsonParser
import com.greatest.player.core.domain.ChannelDraft

/**
 * Parses Xtream Codes API JSON into channel drafts. Tolerant by design: entries with
 * missing/unparseable fields are skipped, never throws. Xtream sends numbers as strings
 * or numbers depending on panel, so fields are read leniently.
 */
object XtreamParser {

    /** Maps category_id -> category_name from a get_live_categories response. */
    fun parseCategories(json: String): Map<String, String> {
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

    /**
     * Parses a get_live_streams response. Stream URLs are built fully-formed
     * (`host/live/user/pass/{id}.m3u8`) so playback needs no player changes.
     */
    fun parseLiveStreams(
        json: String,
        host: String,
        user: String,
        pass: String,
        categories: Map<String, String>,
        streamUrlBuilder: (Long) -> String,
    ): List<ChannelDraft> {
        val channels = mutableListOf<ChannelDraft>()
        runCatching {
            for (element in JsonParser.parseString(json).asJsonArray) {
                runCatching {
                    val obj = element.asJsonObject
                    val streamId = obj.get("stream_id")?.asLongSafe() ?: return@runCatching
                    val name = obj.get("name")?.asStringSafe()?.takeIf { it.isNotBlank() }
                        ?: return@runCatching
                    channels += ChannelDraft(
                        name = name,
                        url = streamUrlBuilder(streamId),
                        tvgId = obj.get("epg_channel_id")?.asStringSafe(),
                        tvgName = null,
                        logo = obj.get("stream_icon")?.asStringSafe(),
                        group = obj.get("category_id")?.asStringSafe()?.let { categories[it] },
                        // Panel-side catch-up signal (S2 v0.4): tv_archive=1 + duration days.
                        catchupDays = obj.get("tv_archive")?.let { archive ->
                            if (archive.asStringSafe() == "1" || archive.asStringSafe()?.toIntOrNull() == 1
                            ) {
                                obj.get("tv_archive_duration")?.asStringSafe()?.toIntOrNull()
                                    ?.takeIf { it > 0 }
                            } else {
                                null
                            }
                        },
                    )
                }
            }
        }
        return channels
    }

    private fun com.google.gson.JsonElement.asStringSafe(): String? =
        if (isJsonNull) null else asString

    private fun com.google.gson.JsonElement.asLongSafe(): Long? =
        if (isJsonNull) null else asLong
}
