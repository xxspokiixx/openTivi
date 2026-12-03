package com.greatest.player.core

import com.greatest.player.core.vod.SeriesEpisodeResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeriesEpisodeResolverTest {

    private val info = """
        {
          "seasons": [{"season_number": 0, "episode_count": 24},
                      {"season_number": 1, "episode_count": 2}],
          "episodes": {
            "1": [
              {"id": "200233", "episode_num": 1, "title": "S01E01"},
              {"id": 200234, "episode_num": "2", "title": "S01E02"}
            ],
            "2": [{"id": "300001", "episode_num": 1, "title": "S02E01"}]
          }
        }
    """.trimIndent()

    @Test
    fun `resolves episode id by season and number`() {
        assertEquals(200233L, SeriesEpisodeResolver.episodeId(info, 1, 1))
        assertEquals(200234L, SeriesEpisodeResolver.episodeId(info, 1, 2))
        assertEquals(300001L, SeriesEpisodeResolver.episodeId(info, 2, 1))
    }

    @Test
    fun `missing season or episode yields null`() {
        assertNull(SeriesEpisodeResolver.episodeId(info, 9, 1))
        assertNull(SeriesEpisodeResolver.episodeId(info, 1, 9))
        assertNull(SeriesEpisodeResolver.episodeId("not json", 1, 1))
    }
}
