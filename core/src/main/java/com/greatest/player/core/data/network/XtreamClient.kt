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

    // VOD catalog (S1 v0.4-vod): the panel uses get_series (not get_series_streams).
    suspend fun fetchVodCategories(host: String, user: String, pass: String): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_vod_categories")

    suspend fun fetchVodStreams(host: String, user: String, pass: String): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_vod_streams")

    suspend fun fetchSeriesCategories(host: String, user: String, pass: String): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_series_categories")

    suspend fun fetchSeries(host: String, user: String, pass: String): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_series")

    suspend fun fetchVodInfo(host: String, user: String, pass: String, id: Long): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_vod_info&vod_id=$id")

    suspend fun fetchSeriesInfo(host: String, user: String, pass: String, id: Long): String =
        fetcher.fetchText("${apiBase(host, user, pass)}&action=get_series_info&series_id=$id")

    fun movieUrl(host: String, user: String, pass: String, id: Long, container: String): String =
        "${normalizeHost(host)}/movie/$user/$pass/$id.${container.ifBlank { "mkv" }}"

    /** Series episodes are addressed by their episode id, resolved from get_series_info. */
    fun seriesUrl(host: String, user: String, pass: String, episodeId: Long, container: String): String =
        "${normalizeHost(host)}/series/$user/$pass/$episodeId.${container.ifBlank { "mp4" }}"

    private fun normalizeHost(host: String): String {
        val trimmed = host.trim().removeSuffix("/")
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    companion object {
        /** True when a stored playlist URL is a Xtream player_api base. */
        fun isApiBase(url: String): Boolean = url.contains("player_api.php")

        private fun queryParams(apiBase: String): Map<String, String> {
            val uri = java.net.URI(apiBase)
            return uri.rawQuery.orEmpty().split('&').mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    pair.substring(0, eq) to java.net.URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                } else {
                    null
                }
            }.toMap()
        }

        /**
         * Rebuilds the XMLTV guide URL from a stored `player_api.php?username=U&password=P`
         * base, so later guide refreshes need no credential re-entry. Null when the stored
         * URL is not parseable or lacks credentials.
         */
        fun epgUrlFromApiBase(apiBase: String): String? = try {
            val uri = java.net.URI(apiBase)
            val params = queryParams(apiBase)
            val user = params["username"] ?: return null
            val pass = params["password"] ?: return null
            "${uri.scheme}://${uri.authority}/xmltv.php?username=$user&password=$pass"
        } catch (e: Exception) {
            null
        }

        /** (scheme://authority, user, pass) from a stored api base, or null. */
        fun credentialsFromApiBase(apiBase: String): Triple<String, String, String>? = try {
            val uri = java.net.URI(apiBase)
            val params = queryParams(apiBase)
            val user = params["username"] ?: return null
            val pass = params["password"] ?: return null
            Triple("${uri.scheme}://${uri.authority}", user, pass)
        } catch (e: Exception) {
            null
        }
    }
}
