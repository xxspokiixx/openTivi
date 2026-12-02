package com.greatest.player.core

import com.greatest.player.core.data.network.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M3uParserTest {

    private val playlist = """
        #EXTM3U
        #EXTINF:-1 tvg-id="ch1" tvg-name="Channel 1 HD" tvg-logo="http://logo/1.png" group-title="Sports",Channel 1 HD
        http://stream.example/1.m3u8
        #EXTGRP:Movies
        #EXTINF:-1,Movie Channel
        http://stream.example/2.ts
        this line is garbage
        #EXTINF:-1 tvg-logo="http://logo/3.png",Cool Channel
        https://stream.example/3?token=x
    """.trimIndent()

    @Test
    fun `parses catchup attributes when present and leaves them absent otherwise`() {
        val text = """
            #EXTM3U
            #EXTINF:-1 tvg-id="c1" catchup="default" catchup-days="7" catchup-source="/ts.php?u={utc}&d={duration}",Catchup Chan
            http://stream.example/1.m3u8
            #EXTINF:-1 tvg-id="c2",Plain Chan
            http://stream.example/2.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(text)

        assertEquals(2, channels.size)
        assertEquals(7, channels[0].catchupDays)
        assertEquals("/ts.php?u={utc}&d={duration}", channels[0].catchupSource)
        assertNull(channels[1].catchupDays)
        assertNull(channels[1].catchupSource)
    }

    @Test
    fun `parses attributes, EXTGRP and skips malformed lines`() {
        val channels = M3uParser.parse(playlist)

        assertEquals(3, channels.size)

        val first = channels[0]
        assertEquals("Channel 1 HD", first.name)
        assertEquals("http://stream.example/1.m3u8", first.url)
        assertEquals("ch1", first.tvgId)
        assertEquals("Channel 1 HD", first.tvgName)
        assertEquals("http://logo/1.png", first.logo)
        assertEquals("Sports", first.group)

        val second = channels[1]
        assertEquals("Movie Channel", second.name)
        assertEquals("http://stream.example/2.ts", second.url)
        assertEquals("Movies", second.group)
        assertNull(second.logo)

        val third = channels[2]
        assertEquals("Cool Channel", third.name)
        assertEquals("http://logo/3.png", third.logo)
        assertNull(third.group)
    }

    @Test
    fun `empty and header-only inputs produce no channels`() {
        assertEquals(0, M3uParser.parse("").size)
        assertEquals(0, M3uParser.parse("#EXTM3U\n").size)
    }

    @Test
    fun `channel without EXTINF falls back to URL filename as name`() {
        val text = "http://stream.example/fallback.m3u8"
        val channels = M3uParser.parse(text)
        assertEquals(1, channels.size)
        assertEquals("fallback.m3u8", channels[0].name)
    }
}
