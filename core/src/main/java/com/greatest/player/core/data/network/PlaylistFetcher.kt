package com.greatest.player.core.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Downloads playlist/EPG text over HTTP(S). */
@Singleton
class PlaylistFetcher @Inject constructor(private val client: OkHttpClient) {

    /** Fetches the playlist body as text. Fails with [IOException] on network/HTTP errors. */
    suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "GreatestPlayer/0.1")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} fetching playlist")
            }
            response.body?.string() ?: throw IOException("Empty playlist body")
        }
    }
}
