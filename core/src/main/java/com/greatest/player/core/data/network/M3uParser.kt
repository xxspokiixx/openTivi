package com.greatest.player.core.data.network

import com.greatest.player.core.domain.ChannelDraft

/**
 * Parses M3U/M3U8 IPTV playlists (#EXTM3U / #EXTINF / #EXTGRP).
 *
 * Tolerant by design: malformed lines are skipped, never throws.
 */
object M3uParser {

    private val attributeRegex = Regex("""([\w-]+)="([^"]*)"""")

    private val urlRegex = Regex("""^\w+://\S+""")

    fun parse(text: String): List<ChannelDraft> {
        val channels = mutableListOf<ChannelDraft>()

        var pendingName: String? = null
        var pendingTvgId: String? = null
        var pendingTvgName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String? = null

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTINF:") -> {
                    val comma = line.indexOf(',')
                    val title = if (comma >= 0) line.substring(comma + 1).trim() else ""
                    val attributes = attributeRegex.findAll(line.substringBefore(','))
                        .associate { it.groupValues[1] to it.groupValues[2] }
                    pendingName = title.ifEmpty { attributes["tvg-name"] }
                    pendingTvgId = attributes["tvg-id"]
                    pendingTvgName = attributes["tvg-name"]
                    pendingLogo = attributes["tvg-logo"]
                    // group-title wins over a preceding #EXTGRP when both are present.
                    pendingGroup = attributes["group-title"] ?: pendingGroup
                }

                line.startsWith("#EXTGRP:") -> {
                    pendingGroup = line.removePrefix("#EXTGRP:").trim().ifEmpty { null }
                }

                line.startsWith("#") -> {
                    // Other directives (#EXTVLCOPT, #KODIPROP, comments...) are ignored.
                }

                else -> {
                    if (urlRegex.containsMatchIn(line)) {
                        channels += ChannelDraft(
                            name = pendingName ?: line.substringAfterLast('/'),
                            url = line,
                            tvgId = pendingTvgId,
                            tvgName = pendingTvgName,
                            logo = pendingLogo,
                            group = pendingGroup,
                        )
                    }
                    // A non-URL line with no URL meaning (garbage) is skipped; the pending
                    // EXTINF is kept so the URL that follows still binds to it.
                    if (pendingName != null && urlRegex.containsMatchIn(line)) {
                        pendingName = null
                        pendingTvgId = null
                        pendingTvgName = null
                        pendingLogo = null
                    }
                    if (urlRegex.containsMatchIn(line)) {
                        // Group only applies to the channel it preceded.
                        pendingGroup = null
                    }
                }
            }
        }
        return channels
    }
}
