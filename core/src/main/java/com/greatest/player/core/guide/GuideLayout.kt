package com.greatest.player.core.guide

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.EpgEntity
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure layout math for the guide grid: window clamping, block widths and tick marks.
 * JVM-testable (no Android types); the Composable only renders its output.
 */
object GuideLayout {

    const val DP_PER_MINUTE = 3
    const val MIN_BLOCK_DP = 64
    private const val TICK_MINUTES = 30L

    data class Block(
        val title: String,
        val startLabel: String,
        val widthDp: Int,
        val isNow: Boolean,
        /** Programme epoch window when known; null for the "No guide data" filler. */
        val startMs: Long? = null,
        val stopMs: Long? = null,
    )

    data class Row(
        val channelId: Long,
        val channelName: String,
        val channelUrl: String,
        /** Playlist group, used by the TV guide's category sidebar. */
        val groupName: String? = null,
        val blocks: List<Block>,
        /** Catch-up capability of the channel (S2 v0.4); null when unsupported. */
        val catchupSource: String? = null,
        val catchupDays: Int? = null,
    )

    data class Tick(val offsetDp: Int, val label: String)

    fun buildRows(
        channels: List<ChannelEntity>,
        programmesByTvgId: Map<String, List<EpgEntity>>,
        windowStart: Long,
        windowEnd: Long,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Row> = channels.map { channel ->
        val programmes = programmesByTvgId[channel.tvgId].orEmpty()
        Row(
            channelId = channel.id,
            channelName = channel.name,
            channelUrl = channel.url,
            groupName = channel.groupName,
            catchupSource = channel.catchupSource,
            catchupDays = channel.catchupDays,
            blocks = if (programmes.isEmpty()) {
                listOf(Block("No guide data", "", MIN_BLOCK_DP, isNow = false))
            } else {
                programmes
                    .mapNotNull { programme -> block(programme, windowStart, windowEnd, now, zone) }
                    .sortedBy { it.startLabel } // stable visual order inside the window
            },
        )
    }

    private fun block(
        programme: EpgEntity,
        windowStart: Long,
        windowEnd: Long,
        now: Long,
        zone: ZoneId,
    ): Block? {
        val effectiveStop = programme.stop ?: windowEnd
        val clampedStart = maxOf(programme.start, windowStart)
        val clampedStop = minOf(effectiveStop, windowEnd)
        if (clampedStart >= clampedStop) return null
        val minutes = (clampedStop - clampedStart + 59_999) / 60_000
        return Block(
            title = programme.title,
            startLabel = format(clampedStart, zone),
            widthDp = maxOf(MIN_BLOCK_DP, (minutes * DP_PER_MINUTE).toInt()),
            isNow = programme.start <= now && (programme.stop == null || now < programme.stop),
            startMs = programme.start,
            stopMs = effectiveStop,
        )
    }

    /** Ticks every 30 minutes, first one at the next aligned boundary from [windowStart]. */
    fun timeTicks(
        windowStart: Long,
        windowEnd: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Tick> {
        val start = ZonedDateTime.ofInstant(Instant.ofEpochMilli(windowStart), zone)
        val aligned = start
            .withMinute(if (start.minute < TICK_MINUTES) 0 else TICK_MINUTES.toInt())
            .withSecond(0)
            .withNano(0)
            .let { if (it.isBefore(start)) it.plusMinutes(TICK_MINUTES) else it }
        val ticks = mutableListOf<Tick>()
        var current = aligned
        while (current.toInstant().toEpochMilli() < windowEnd) {
            val offsetMinutes =
                (current.toInstant().toEpochMilli() - windowStart) / 60_000
            ticks += Tick(
                offsetDp = (offsetMinutes * DP_PER_MINUTE).toInt(),
                label = "%02d:%02d".format(current.hour, current.minute),
            )
            current = current.plusMinutes(TICK_MINUTES)
        }
        return ticks
    }

    private fun format(millis: Long, zone: ZoneId): String {
        val time = ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)
        return "%02d:%02d".format(time.hour, time.minute)
    }
}
