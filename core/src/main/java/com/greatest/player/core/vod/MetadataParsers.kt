package com.greatest.player.core.vod

import com.google.gson.JsonParser

/** Pure parsing of the two metadata responses (S3 v0.4-vod). Never throws. */
object MetadataParsers {

    fun suggestion(json: String, title: String, year: String?, kind: String): ImdbMetadata? =
        runCatching {
            val array = JsonParser.parseString(json).asJsonObject.getAsJsonArray("d") ?: return null
            val candidates = array.mapNotNull { element ->
                runCatching {
                    val obj = element.asJsonObject
                    val id = obj.get("id")?.asString ?: return@runCatching null
                    val label = obj.get("l")?.asString ?: return@runCatching null
                    val qid = obj.get("qid")?.asString.orEmpty()
                    val itemYear = obj.get("y")?.takeIf { !it.isJsonNull }?.asString
                    val poster = obj.getAsJsonObject("i")?.get("imageUrl")?.asString
                    val cast = obj.get("s")?.takeIf { !it.isJsonNull }?.asString
                    Triple(
                        ImdbMetadata(id, poster, cast, year = itemYear),
                        qid,
                        label,
                    )
                }.getOrNull()
            }
            if (candidates.isEmpty()) return null
            val isSeries = kind == "series"
            val kindMatches = { qid: String ->
                if (isSeries) qid.contains("Series") else qid !in setOf("tvSeries", "tvMiniSeries")
            }
            val titleMatches = { label: String ->
                label.equals(title, ignoreCase = true) || label.startsWith(title, ignoreCase = true)
            }
            val chosen = candidates.firstOrNull { (meta, qid, label) ->
                kindMatches(qid) && titleMatches(label) && year != null && meta.year == year
            } ?: candidates.firstOrNull { (_, qid, _) -> kindMatches(qid) }
            ?: candidates[0]

            chosen.first.copy(year = chosen.first.year ?: year)
        }.getOrNull()

    fun omdb(json: String): ImdbMetadata? = runCatching {
        val obj = JsonParser.parseString(json).asJsonObject
        if (obj.get("Response")?.asString != "True") return null
        ImdbMetadata(
            imdbId = obj.get("imdbID")?.asString,
            poster = obj.get("Poster")?.takeIf { it.asString != "N/A" }?.asString,
            cast = obj.get("Actors")?.takeIf { it.asString != "N/A" }?.asString,
            plot = obj.get("Plot")?.takeIf { it.asString != "N/A" }?.asString,
            director = obj.get("Director")?.takeIf { it.asString != "N/A" }?.asString,
            rating = obj.get("imdbRating")?.takeIf { it.asString != "N/A" }
                ?.asString?.toFloatOrNull(),
            year = obj.get("Year")?.asString,
        )
    }.getOrNull()
}
