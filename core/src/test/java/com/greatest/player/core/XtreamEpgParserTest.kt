package com.greatest.player.core

import com.greatest.player.core.data.network.XtreamEpgParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.tukaani.xz.XZOutputStream

class XtreamEpgParserTest {

    private val xmltv = """
        <?xml version="1.0" encoding="UTF-8"?>
        <tv generator-info-name="fake">
          <channel id="ch.sports"><display-name>Sports</display-name></channel>
          <programme start="20261126120000 -0600" stop="20261126130000 -0600" channel="ch.sports">
            <title>Match</title>
            <desc>Game 1</desc>
          </programme>
          <programme start="20261126130000 -0600" channel="ch.sports">
            <title>Post Game</title>
          </programme>
          <programme channel="ch.news"><title>Missing start</title></programme>
          <programme start="garbage" stop="also" channel="ch.news"><title>Bad timestamps</title></programme>
        </tv>
    """.trimIndent().toByteArray(Charsets.UTF_8)

    /** 20261126120000 -0600 == 2026-11-26T18:00:00Z */
    private val expectedStart = java.time.OffsetDateTime
        .parse("2026-11-26T18:00:00Z").toInstant().toEpochMilli()

    @Test
    fun `parses programmes, skips malformed entries`() {
        val programmes = XtreamEpgParser.parse(ByteArrayInputStream(xmltv))
        assertEquals(2, programmes.size)

        val first = programmes[0]
        assertEquals("ch.sports", first.tvgId)
        assertEquals(expectedStart, first.start)
        assertEquals(expectedStart + 3_600_000, first.stop)
        assertEquals("Match", first.title)
        assertEquals("Game 1", first.desc)

        val second = programmes[1]
        assertEquals("Post Game", second.title)
        assertNull(second.desc)
        assertNull(second.stop)
    }

    @Test
    fun `accepts gzip input by magic bytes`() {
        val bytes = ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(xmltv) }
        }.toByteArray()
        val programmes = XtreamEpgParser.parse(ByteArrayInputStream(bytes))
        assertEquals(2, programmes.size)
        assertEquals("Match", programmes[0].title)
    }

    @Test
    fun `accepts xz input by magic bytes`() {
        val bytes = ByteArrayOutputStream().also { out ->
            XZOutputStream(out, org.tukaani.xz.LZMA2Options()).use { it.write(xmltv) }
        }.toByteArray()
        val programmes = XtreamEpgParser.parse(ByteArrayInputStream(bytes))
        assertEquals(2, programmes.size)
        assertEquals("Post Game", programmes[1].title)
    }

    @Test
    fun `garbage input never throws`() {
        assertTrue(XtreamEpgParser.parse(ByteArrayInputStream("not xml".toByteArray())).isEmpty())
        assertTrue(XtreamEpgParser.parse(ByteArrayInputStream(ByteArray(0))).isEmpty())
    }
}
