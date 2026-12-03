package com.greatest.player.core.vod

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * IMDb metadata lookup (S3 v0.4-vod): the public suggestion endpoint needs no key and
 * supplies poster/year/cast; OMDb enriches plot/director/rating when the user supplies a
 * free API key. Failures are non-fatal — playback never depends on metadata.
 */
@Singleton
class MetadataClient @Inject constructor(private val client: OkHttpClient) {

    suspend fun lookup(
        title: String,
        year: String?,
        kind: String,
        omdbKey: String,
    ): ImdbMetadata? = withContext(Dispatchers.IO) {
        val suggestion = runCatching {
            val letter = title.trim().firstOrNull()?.lowercaseChar()
                ?.takeIf { it in 'a'..'z' } ?: 'a'
            val url = "https://v2.sg.media-imdb.com/suggestion/$letter/" +
                "${URLEncoder.encode(title.trim(), "UTF-8")}.json"
            fetch(url)?.let { MetadataParsers.suggestion(it, title, year, kind) }
        }.getOrNull()

        if (omdbKey.isBlank()) return@withContext suggestion
        val detailed = runCatching {
            val url = "https://www.omdbapi.com/?t=${URLEncoder.encode(title.trim(), "UTF-8")}" +
                "&y=${year.orEmpty()}&apikey=$omdbKey"
            fetch(url)?.let(MetadataParsers::omdb)
        }.getOrNull()

        when {
            detailed == null -> suggestion
            suggestion == null -> detailed
            else -> ImdbMetadata(
                imdbId = detailed.imdbId ?: suggestion.imdbId,
                poster = detailed.poster ?: suggestion.poster,
                cast = detailed.cast ?: suggestion.cast,
                plot = detailed.plot,
                director = detailed.director,
                rating = detailed.rating ?: suggestion.rating,
                year = detailed.year ?: suggestion.year,
            )
        }
    }

    private fun fetch(url: String): String? =
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()
        }
}
