package com.example

import com.example.data.remote.XtreamClient
import com.example.model.AnimeSource
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeSourceTest {
    private val json = Json { isLenient = true }

    @Test
    fun `anime sources keep kurostream order and xtream experimental slot`() {
        assertEquals(
            listOf(AnimeSource.ANIMEFLV, AnimeSource.TIOANIME, AnimeSource.JKANIME),
            AnimeSource.animeSources,
        )
        assertEquals("Experimental", AnimeSource.EXPERIMENTAL.label)
        assertEquals(AnimeSource.JKANIME, AnimeSource.fromRaw("JKANIME"))
        assertEquals(AnimeSource.ANIMEFLV, AnimeSource.fromRaw("unknown"))
    }

    @Test
    fun `xtream anime filter keeps anime titles and builds kind slugs`() {
        val client = XtreamClient()
        val raw = json.parseToJsonElement(
            """
            [
              {"stream_id": 10, "name": "Naruto Shippuden", "category_id": "5", "stream_icon": "http://img/1.png"},
              {"series_id": 20, "name": "One Piece Anime", "category_id": "6", "cover": "http://img/2.png"},
              {"stream_id": 30, "name": "Noticias 24h", "category_id": "7"}
            ]
            """.trimIndent(),
        )
        val categories = mapOf("5" to "Anime", "6" to "Series", "7" to "News")
        val items = client.parseStreamItems(raw as kotlinx.serialization.json.JsonArray, categories, XtreamClient.STREAM_VOD)
        // kind is fixed for the whole call, so the series row is parsed as VOD only if it has stream_id/series_id.
        assertEquals(listOf("Naruto Shippuden", "One Piece Anime"), items.map { it.title })
        assertTrue(items.first().id.startsWith("xtream|vod|10"))
        assertEquals("Movie", items.first().typeLabel)
        assertFalse(client.isAnime("Noticias 24h", "News"))
    }

    @Test
    fun `xtream category kinds map live movies series`() {
        val client = XtreamClient()
        assertEquals(XtreamClient.STREAM_LIVE, client.kindForCategory("Live"))
        assertEquals(XtreamClient.STREAM_VOD, client.kindForCategory("Movies"))
        assertEquals(XtreamClient.STREAM_SERIES, client.kindForCategory("Series"))
        assertEquals(null, client.kindForCategory(null))
    }
}
