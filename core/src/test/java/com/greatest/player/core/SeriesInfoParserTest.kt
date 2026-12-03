package com.greatest.player.core

import com.greatest.player.core.vod.SeriesInfoParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeriesInfoParserTest {

    private val json = """
        {
          "seasons": [{"season_number": 2, "episode_count": 1},
                      {"season_number": 1, "episode_count": 2}],
          "episodes": {
            "1": [
              {"id": "200233", "episode_num": 1, "title": "El muchacho en el iceberg",
               "info": {"movie_image": "http://panel/img/ep1.jpg", "plot": "Aang despierta",
                        "release_date": "2005-02-21"}},
              {"id": 200234, "episode_num": "2", "title": "Avatar: La leyenda de Aang - S01E02 - El regreso del avatar"}
            ],
            "2": [{"id": "300001", "episode_num": 1, "title": "El Norte"}]
          }
        }
    """.trimIndent()

    @Test
    fun `parses seasons and episodes sorted by season and number`() {
        val info = SeriesInfoParser.parse(json)!!
        assertEquals(listOf(1, 2), info.seasons)
        assertEquals(3, info.episodes.size)
        assertEquals(200233L, info.episodes[0].id)
        assertEquals("El muchacho en el iceberg", info.episodes[0].title)
        assertEquals("Aang despierta", info.episodes[0].overview)
        assertEquals("http://panel/img/ep1.jpg", info.episodes[0].image)
        assertEquals("2005-02-21", info.episodes[0].aired)
        assertEquals("El regreso del avatar", info.episodes[1].title)
        assertEquals(300001L, info.episodes[2].id)
        assertEquals(2, info.episodes[2].season)
    }

    @Test
    fun `missing or malformed episodes yields null or empty`() {
        assertNull(SeriesInfoParser.parse("not json"))
        assertEquals(emptyList<Int>(), SeriesInfoParser.parse("""{"episodes": {}}""")!!.seasons)
    }
}
