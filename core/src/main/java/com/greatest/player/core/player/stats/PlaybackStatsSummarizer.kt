package com.greatest.player.core.player.stats

import com.greatest.player.core.data.db.PlaybackStatsEntity

/** Pure aggregation for the stats dashboard (S2 v0.3). */
object PlaybackStatsSummarizer {

    data class Summary(
        val sessions: Int,
        val totalWatchMs: Long,
        val totalBuffering: Int,
        val totalErrors: Int,
        /** Channel ids sorted by descending error count (top offenders first). */
        val worstChannelIds: List<Long>,
        val errorsByChannel: Map<Long, Int>,
    )

    fun summary(stats: List<PlaybackStatsEntity>): Summary {
        val errorsByChannel = stats
            .filter { it.errorCount > 0 }
            .groupBy { it.channelId }
            .mapValues { (_, rows) -> rows.sumOf { it.errorCount } }
        return Summary(
            sessions = stats.size,
            totalWatchMs = stats.sumOf { it.watchDurationMs },
            totalBuffering = stats.sumOf { it.bufferingCount },
            totalErrors = stats.sumOf { it.errorCount },
            worstChannelIds = errorsByChannel.entries
                .sortedByDescending { it.value }
                .map { it.key },
            errorsByChannel = errorsByChannel,
        )
    }
}
