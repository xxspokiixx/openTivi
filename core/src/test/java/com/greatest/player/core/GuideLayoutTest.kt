package com.greatest.player.core

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.EpgEntity
import com.greatest.player.core.guide.GuideLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class GuideLayoutTest {

    private val utc = ZoneOffset.UTC
    private val windowStart = epoch(2026, 11, 26, 14, 0)
    private val windowEnd = windowStart + 4 * 60 * 60_000L
    private val now = windowStart + 45 * 60_000L

    private val channel = ChannelEntity(
        id = 1, playlistId = 1, name = "Sports HD",
        url = "http://panel/live/u/p/1.m3u8", tvgId = "fx.1",
    )

    @Test
    fun `rows carry the channel group for guide categories`() {
        val grouped = channel.copy(groupName = "Sports")
        val rows = GuideLayout.buildRows(
            channels = listOf(grouped),
            programmesByTvgId = emptyMap(),
            windowStart = windowStart,
            windowEnd = windowEnd,
            now = now,
            zone = utc,
        )
        assertEquals("Sports", rows[0].groupName)
    }

    @Test
    fun `clamps programmes to window and marks the current one`() {
        val programmes = listOf(
            // Starts 30 min before the window: clamped to the window edge -> 30 min wide.
            epg("Early Show", windowStart - 30 * 60_000L, windowStart + 30 * 60_000L),
            // 2 hours inside the window -> 360dp, and it contains `now`.
            epg("Main Event", windowStart + 30 * 60_000L, windowStart + 150 * 60_000L),
            // Completely outside the window -> dropped.
            epg("Late Night", windowEnd + 60 * 60_000L, windowEnd + 120 * 60_000L),
        )
        val rows = GuideLayout.buildRows(
            channels = listOf(channel),
            programmesByTvgId = mapOf("fx.1" to programmes),
            windowStart = windowStart,
            windowEnd = windowEnd,
            now = now,
            zone = utc,
        )

        assertEquals(1, rows.size)
        assertEquals(1L, rows[0].channelId)
        val blocks = rows[0].blocks
        assertEquals(2, blocks.size)

        assertEquals("Early Show", blocks[0].title)
        assertEquals(90, blocks[0].widthDp)
        assertFalse(blocks[0].isNow)
        assertEquals(label(windowStart), blocks[0].startLabel)

        assertEquals("Main Event", blocks[1].title)
        assertEquals(360, blocks[1].widthDp)
        assertTrue(blocks[1].isNow)
        assertEquals(label(windowStart + 30 * 60_000L), blocks[1].startLabel)
    }

    @Test
    fun `missing stop is treated as window end`() {
        val rows = GuideLayout.buildRows(
            channels = listOf(channel),
            programmesByTvgId = mapOf("fx.1" to listOf(epg("Open Ended", windowStart, null))),
            windowStart = windowStart,
            windowEnd = windowEnd,
            now = now,
            zone = utc,
        )
        val block = rows[0].blocks.single()
        assertEquals(4 * 60 * GuideLayout.DP_PER_MINUTE, block.widthDp)
        assertTrue(block.isNow)
    }

    @Test
    fun `channel without guide data gets a placeholder block`() {
        val rows = GuideLayout.buildRows(
            channels = listOf(channel),
            programmesByTvgId = emptyMap(),
            windowStart = windowStart,
            windowEnd = windowEnd,
            now = now,
            zone = utc,
        )
        val block = rows[0].blocks.single()
        assertEquals(GuideLayout.MIN_BLOCK_DP, block.widthDp)
        assertFalse(block.isNow)
        assertTrue(block.title.isNotBlank())
    }

    @Test
    fun `header ticks every 30 minutes from the aligned window start`() {
        val ticks = GuideLayout.timeTicks(windowStart, windowEnd, utc)
        assertEquals(8, ticks.size)
        assertEquals(0, ticks[0].offsetDp)
        assertEquals(label(windowStart), ticks[0].label)
        assertEquals(90, ticks[1].offsetDp) // +30 min at 3dp/min
        assertEquals(label(windowStart + 30 * 60_000L), ticks[1].label)
    }

    private fun epg(title: String, start: Long, stop: Long?) = EpgEntity(
        playlistId = 1, tvgId = "fx.1", start = start, stop = stop, title = title,
    )

    private fun epoch(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime
        .of(y, mo, d, h, mi).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun label(millis: Long): String {
        val t = java.time.Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC)
        return "%02d:%02d".format(t.hour, t.minute)
    }
}
