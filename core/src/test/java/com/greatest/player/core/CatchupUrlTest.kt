package com.greatest.player.core

import com.greatest.player.core.domain.CatchupUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Catch-up replay URL rules (S2 v0.4): provider template with placeholders, or the
 * standard Xtream timeshift pattern derived from a `/live/u/p/<id>.m3u8` channel URL.
 */
class CatchupUrlTest {

    private val nowMs = 1_700_000_000_000L
    private val dayMs = 86_400_000L

    @Test
    fun `no capability resolves to null`() {
        assertNull(
            CatchupUrl.resolve(
                channelUrl = "http://s.example/live/u/p/1.m3u8",
                catchupSource = null,
                catchupDays = null,
                startMs = nowMs - 3_600_000,
                nowMs = nowMs,
                durationMs = 3_600_000,
            )
        )
    }

    @Test
    fun `explicit template substitutes utc lutc and duration in seconds`() {
        val url = CatchupUrl.resolve(
            channelUrl = "http://s.example/live/u/p/1.m3u8",
            catchupSource = "/streaming/timeshift.php?u={utc}&l={lutc}&d={duration}",
            catchupDays = 7,
            startMs = nowMs - 3_600_000,
            nowMs = nowMs,
            durationMs = 3_600_000,
        )

        assertEquals(
            "http://s.example/streaming/timeshift.php?u=${(nowMs - 3_600_000) / 1000}" +
                "&l=${nowMs / 1000}&d=3600",
            url,
        )
    }

    @Test
    fun `xtream default builds timeshift url with minutes duration`() {
        val url = CatchupUrl.resolve(
            channelUrl = "http://panel.example:8080/live/user/pass/101.m3u8",
            catchupSource = null,
            catchupDays = 5,
            startMs = nowMs - 1_800_000,
            nowMs = nowMs,
            durationMs = 1_800_000,
        )

        assertEquals(
            "http://panel.example:8080/streaming/timeshift.php?username=user&password=pass" +
                "&stream=101&utc=${(nowMs - 1_800_000) / 1000}&duration=30",
            url,
        )
    }

    @Test
    fun `xtream default with ts channel keeps extension-free stream id`() {
        val url = CatchupUrl.resolve(
            channelUrl = "https://panel.example/live/user/pass/77.ts",
            catchupSource = null,
            catchupDays = 1,
            startMs = nowMs - 60_000,
            nowMs = nowMs,
            durationMs = 60_000,
        )

        assertEquals(
            "https://panel.example/streaming/timeshift.php?username=user&password=pass" +
                "&stream=77&utc=${(nowMs - 60_000) / 1000}&duration=1",
            url,
        )
    }

    @Test
    fun `programme older than the catch-up window resolves to null`() {
        assertNull(
            CatchupUrl.resolve(
                channelUrl = "http://panel.example:8080/live/u/p/1.m3u8",
                catchupSource = null,
                catchupDays = 1,
                startMs = nowMs - 2 * dayMs,
                nowMs = nowMs,
                durationMs = 3_600_000,
            )
        )
    }

    @Test
    fun `non-xtream url without a template resolves to null`() {
        assertNull(
            CatchupUrl.resolve(
                channelUrl = "http://s.example/hls/stream.m3u8",
                catchupSource = null,
                catchupDays = 7,
                startMs = nowMs - 3_600_000,
                nowMs = nowMs,
                durationMs = 3_600_000,
            )
        )
    }

    @Test
    fun `programme inside the window resolves on a live-look stream`() {
        val url = CatchupUrl.resolve(
            channelUrl = "http://panel.example:8080/live/u/p/9.m3u8",
            catchupSource = null,
            catchupDays = 7,
            startMs = nowMs - dayMs,
            nowMs = nowMs,
            durationMs = 3_600_000,
        )

        assertEquals(
            "http://panel.example:8080/streaming/timeshift.php?username=u&password=p" +
                "&stream=9&utc=${(nowMs - dayMs) / 1000}&duration=60",
            url,
        )
    }
}
