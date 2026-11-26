package com.greatest.player.core.data.network

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds Xtream Codes API URLs and fetches their JSON. URL scheme follows the widely
 * used player_api.php convention; hosts without scheme default to http (most IPTV
 * panels are plain http).
 */
@Singleton
class XtreamClient @Inject constructor(private val fetcher: PlaylistFetcher) {

    fun apiBase(host: String, user: String, pass: String): String {
        val base = normalizeHost(host)
        return "$base/player_api.php?username=$user&password=$pass"
    }

    fun streamUrl(host: String, user: String, pass: String, streamId: Long): String {
        val base = normalizeHost(host)
        return "$base/live/$user/$pass/$streamId.m3u8"
    }

    suspend fun fetchLiveStreams(host: String, user: String, pass: String): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_live_streams")

    suspend fun fetchLiveCategories(host: String, user: String, pass: String): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_live_categories")

    private fun normalizeHost(host: String): String {
        val trimmed = host.trim().removeSuffix("/")
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }
}
