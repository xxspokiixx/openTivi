package com.greatest.player.core.domain

import java.net.URI
import java.net.URLDecoder

/** `player://` deep links (S4 v0.2): direct playback or playlist addition. */
sealed interface DeepLink {
    /** Plays a stream URL directly, outside any playlist. */
    data class Play(val url: String, val name: String?) : DeepLink

    /** Adds an M3U playlist. */
    data class Add(val url: String, val name: String?) : DeepLink
}

/** Pure parser for `player://play?url=...[&name=...]` and `player://add?url=...` URIs. */
object DeepLinks {

    private const val SCHEME = "player"

    fun parse(uriString: String?): DeepLink? {
        if (uriString.isNullOrBlank()) return null
        return try {
            val uri = URI(uriString)
            if (uri.scheme != SCHEME) return null
            val params = uri.rawQuery.orEmpty().split('&').mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    pair.substring(0, eq) to URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                } else {
                    null
                }
            }.toMap()
            val url = params["url"]?.takeIf { it.isNotBlank() } ?: return null
            val name = params["name"]?.takeIf { it.isNotBlank() }
            when (uri.host) {
                "play" -> DeepLink.Play(url, name)
                "add" -> DeepLink.Add(url, name)
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
}
