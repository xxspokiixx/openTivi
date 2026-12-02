package com.greatest.player.core

import com.greatest.player.core.data.network.XtreamParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XtreamParserTest {

    private val streamsJson = """
        [
          {
            "num": 1,
            "name": "Sports HD",
            "stream_type": "live",
            "stream_id": 101,
            "stream_icon": "http://panel.example/logo101.png",
            "epg_channel_id": "ch.sports",
            "category_id": "4"
          },
          {
            "num": 2,
            "name": "News 24",
            "stream_id": 202,
            "category_id": 5
          },
          {
            "num": 3,
            "name": "",
            "stream_id": 303
          },
          {"broken": true},
          "not an object",
          {
            "num": 6,
            "name": "Movies",
            "stream_id": "606",
            "epg_channel_id": null
          },
          {
            "num": 7,
            "name": "Archive One",
            "stream_id": 707,
            "tv_archive": 1,
            "tv_archive_duration": "5"
          },
          {
            "num": 8,
            "name": "Archive Off",
            "stream_id": 808,
            "tv_archive": 0,
            "tv_archive_duration": 0
          }
        ]
    """.trimIndent()

    private val categoriesJson = """
        [
          {"category_id": "4", "category_name": "Sports"},
          {"category_id": "5", "category_name": "News"},
          {"category_id": "9", "category_name": "Unused"}
        ]
    """.trimIndent()

    private fun parse() = XtreamParser.parseLiveStreams(
        json = streamsJson,
        host = "http://panel.example",
        user = "u",
        pass = "p",
        categories = XtreamParser.parseCategories(categoriesJson),
        streamUrlBuilder = { id -> "http://panel.example/live/u/p/$id.m3u8" },
    )

    @Test
    fun `parses channels, skips malformed entries and maps categories`() {
        val channels = parse()
        assertEquals(5, channels.size)

        val first = channels[0]
        assertEquals("Sports HD", first.name)
        assertEquals("http://panel.example/live/u/p/101.m3u8", first.url)
        assertEquals("http://panel.example/logo101.png", first.logo)
        assertEquals("ch.sports", first.tvgId)
        assertEquals("Sports", first.group)

        val second = channels[1]
        assertEquals("News 24", second.name)
        assertEquals("News", second.group)
        assertNull(second.logo)
        assertNull(second.tvgId)
    }

    @Test
    fun `handles numeric stream ids sent as strings`() {
        val movies = parse().first { it.name == "Movies" }
        assertEquals("http://panel.example/live/u/p/606.m3u8", movies.url)
        assertNull(movies.tvgId)
    }

    @Test
    fun `maps xtream tv_archive into catchup days and skips disabled archive`() {
        val channels = parse()

        val archiveOn = channels.first { it.name == "Archive One" }
        assertEquals(5, archiveOn.catchupDays)
        assertNull(archiveOn.catchupSource)

        val archiveOff = channels.first { it.name == "Archive Off" }
        assertNull(archiveOff.catchupDays)
    }

    @Test
    fun `malformed json never throws`() {
        assertTrue(XtreamParser.parseLiveStreams("not json", "h", "u", "p", emptyMap()) { "" }.isEmpty())
        assertTrue(XtreamParser.parseCategories("not json").isEmpty())
    }
}
