package com.greatest.player.core

import com.greatest.player.core.data.db.PlaybackStatsEntity
import com.greatest.player.core.player.stats.PlaybackStatsSummarizer
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackStatsSummarizerTest {

    private fun stat(
        channelId: Long = 1,
        engine: String = "EXOPLAYER",
        watchMs: Long = 60_000,
        buffering: Int = 0,
        errors: Int = 0,
    ) = PlaybackStatsEntity(
        id = 0,
        channelId = channelId,
        engine = engine,
        startedAt = 0,
        watchDurationMs = watchMs,
        bufferingCount = buffering,
        errorCount = errors,
    )

    @Test
    fun `empty stats summarize to zeroed dashboard`() {
        val summary = PlaybackStatsSummarizer.summary(emptyList())
        assertEquals(0, summary.sessions)
        assertEquals(0, summary.totalWatchMs)
        assertEquals(0, summary.totalBuffering)
        assertEquals(0, summary.totalErrors)
    }

    @Test
    fun `summary aggregates sessions watch buffering and errors`() {
        val summary = PlaybackStatsSummarizer.summary(
            listOf(
                stat(watchMs = 120_000, buffering = 3, errors = 1),
                stat(engine = "VLC", watchMs = 60_000, buffering = 1),
                stat(errors = 2),
            ),
        )
        assertEquals(3, summary.sessions)
        assertEquals(240_000, summary.totalWatchMs)
        assertEquals(4, summary.totalBuffering)
        assertEquals(3, summary.totalErrors)
    }

    @Test
    fun `worst channels are ranked by error count`() {
        val summary = PlaybackStatsSummarizer.summary(
            listOf(
                stat(channelId = 7, errors = 4),
                stat(channelId = 9, errors = 2),
                stat(channelId = 7, errors = 1),
            ),
        )
        assertEquals(listOf(7L, 9L), summary.worstChannelIds.take(2))
        assertEquals(5, summary.errorsByChannel[7L])
    }
}
