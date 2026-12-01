package com.greatest.player.core

import com.greatest.player.core.recording.HlsPlaylists
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsPlaylistsTest {

    private val media = """
        #EXTM3U
        #EXT-X-VERSION:3
        #EXT-X-TARGETDURATION:6
        #EXTINF:5.76,
        segment_0.ts
        #EXTINF:5.76,
        segment_1.ts
        #EXT-X-ENDLIST
    """.trimIndent()

    private val master = """
        #EXTM3U
        #EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=720x480
        720p.m3u8
        #EXT-X-STREAM-INF:BANDWIDTH=5120000,RESOLUTION=1920x1080
        1080p.m3u8
    """.trimIndent()

    @Test
    fun `detects master vs media playlists`() {
        assertTrue(HlsPlaylists.isMaster(master))
        assertFalse(HlsPlaylists.isMaster(media))
    }

    @Test
    fun `picks the highest bandwidth variant resolved against base url`() {
        val variant = HlsPlaylists.firstVariant(master, "http://s/v/master.m3u8")
        assertEquals("http://s/v/1080p.m3u8", variant)
    }

    @Test
    fun `returns null variant for a media playlist`() {
        assertNull(HlsPlaylists.firstVariant(media, "http://s/live.m3u8"))
    }

    @Test
    fun `enumerates segments in order resolved against base url`() {
        val segments = HlsPlaylists.segments(media, "http://s/live/media.m3u8")
        assertEquals(
            listOf("http://s/live/segment_0.ts", "http://s/live/segment_1.ts"),
            segments,
        )
    }

    @Test
    fun `enumerates absolute segment urls unchanged`() {
        val text = "#EXTM3U\n#EXTINF:4.0,\nhttp://cdn/s0.ts\n#EXT-X-ENDLIST"
        assertEquals(listOf("http://cdn/s0.ts"), HlsPlaylists.segments(text, "http://s/x.m3u8"))
    }

    @Test
    fun `empty playlist yields no segments`() {
        assertEquals(emptyList<String>(), HlsPlaylists.segments("", "http://s/x.m3u8"))
    }
}
