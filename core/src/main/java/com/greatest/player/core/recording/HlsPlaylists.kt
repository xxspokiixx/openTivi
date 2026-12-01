package com.greatest.player.core.recording

import java.net.URI

/** Pure HLS playlist inspection for recordings (S1 v0.3). Never throws on odd input. */
object HlsPlaylists {

    fun isMaster(playlistText: String): Boolean =
        playlistText.contains("#EXT-X-STREAM-INF")

    /** Highest-bandwidth variant URI of a master playlist resolved against its URL. */
    fun firstVariant(playlistText: String, baseUrl: String): String? {
        if (!isMaster(playlistText)) return null
        val lines = playlistText.lines()
        var bestUri: String? = null
        var bestBandwidth = -1L
        lines.forEachIndexed { index, line ->
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                val bandwidth = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)
                    ?.toLongOrNull() ?: 0L
                val uri = lines.getOrNull(index + 1)?.trim()
                    ?.takeIf { it.isNotEmpty() && !it.startsWith("#") }
                if (bandwidth >= bestBandwidth && uri != null) {
                    bestBandwidth = bandwidth
                    bestUri = uri
                }
            }
        }
        return bestUri?.let { resolve(it, baseUrl) }
    }

    /** Absolute segment URIs of a media playlist, in playlist order. */
    fun segments(playlistText: String, baseUrl: String): List<String> =
        playlistText.lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.trim() }
            .map { resolve(it, baseUrl) }

    private fun resolve(uri: String, baseUrl: String): String = runCatching {
        URI(baseUrl).resolve(uri).toString()
    }.getOrDefault(uri)
}
