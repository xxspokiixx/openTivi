package com.greatest.player.core

import com.greatest.player.core.data.network.XtreamVodParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** VOD/series parsing of the real Xtream panel shape (S1 v0.4-vod). */
class XtreamVodParserTest {

    private val categories = """
        [{"category_id":"36","category_name":"VOD ESTRENOS","parent_id":0},
         {"category_id":"57","category_name":"SERIES ACCION","parent_id":0}]
    """.trimIndent()

    private val movies = """
        [{"num":1,"name":"Mosquito Bowl","title":"Mosquito Bowl","year":"2026",
          "stream_type":"movie","stream_id":605526,
          "stream_icon":"http://panel/images/a.jpg","rating":7.5,
          "category_id":"36","category_ids":[36],"container_extension":"mkv"},
         {"num":2,"name":"Broken","stream_id":7,"category_id":"99"},
         {"broken":true},
         "not an object"]
    """.trimIndent()

    private val series = """
        [{"num":1,"name":"VisionQuest","series_id":2820,"year":"2026",
          "stream_type":"series","cover":"http://panel/images/b.jpg",
          "plot":"A story.","cast":"Paul Bettany, James Spader",
          "director":"Christopher J. Byrne","genre":"Sci-Fi, Drama","rating":"9",
          "backdrop_path":["http://panel/images/c.jpg"],"category_id":"57",
          "category_ids":[57]}]
    """.trimIndent()

    @Test
    fun `parses categories`() {
        val parsed = XtreamVodParser.categories(categories)
        assertEquals("VOD ESTRENOS", parsed["36"])
        assertEquals("SERIES ACCION", parsed["57"])
    }

    @Test
    fun `parses movie streams and skips malformed entries`() {
        val parsed = XtreamVodParser.movies(movies)
        assertEquals(2, parsed.size)
        assertEquals("Mosquito Bowl", parsed[0].title)
        assertEquals(605526L, parsed[0].id)
        assertEquals("2026", parsed[0].year)
        assertEquals("http://panel/images/a.jpg", parsed[0].icon)
        assertEquals("mkv", parsed[0].container)
        assertEquals("36", parsed[0].categoryId)
        assertEquals(7.5f, parsed[0].rating ?: 0f, 0.01f)
        assertNull(parsed[1].year)
    }

    @Test
    fun `parses series streams with plot cast and backdrop`() {
        val parsed = XtreamVodParser.series(series)
        assertEquals(1, parsed.size)
        assertEquals("VisionQuest", parsed[0].title)
        assertEquals(2820L, parsed[0].id)
        assertEquals("A story.", parsed[0].plot)
        assertEquals("Paul Bettany, James Spader", parsed[0].cast)
        assertEquals(listOf("http://panel/images/c.jpg"), parsed[0].backdrops)
    }

    @Test
    fun `malformed json never throws`() {
        assertTrue(XtreamVodParser.categories("not json").isEmpty())
        assertTrue(XtreamVodParser.movies("not json").isEmpty())
        assertTrue(XtreamVodParser.series("not json").isEmpty())
    }
}
