package com.example

import com.example.data.db.MovieEntity
import com.example.data.db.SeriesEntity
import com.example.strorrent.StremioMeta
import com.example.ui.screens.XugarVodItem
import com.example.ui.screens.similarMovies
import com.example.ui.screens.similarSeries
import com.example.ui.screens.similarStremio
import com.example.ui.screens.similarXugar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VodSimilarTest {

  private fun movie(id: Long, categoryId: Long = 1L, playlistId: Long = 1L, rating: Double = 0.0, name: String = "M$id") =
    MovieEntity(id = id, playlistId = playlistId, categoryId = categoryId, name = name, url = "u$id", rating = rating)

  @Test
  fun `movies pick same playlist and category and exclude the current one`() {
    val current = movie(1, rating = 5.0)
    val all = listOf(
      current,
      movie(2, rating = 7.0),
      movie(3, categoryId = 2, rating = 9.0),
      movie(4, playlistId = 2, rating = 9.0),
      movie(5, rating = 8.0),
    )
    assertEquals(listOf(5L, 2L), similarMovies(current, all, limit = 2).map { it.id })
  }

  @Test
  fun `movies fall back to same playlist when the category has no peers`() {
    val current = movie(1, categoryId = 99)
    val all = listOf(current, movie(2, categoryId = 2), movie(3, playlistId = 2))
    assertEquals(listOf(2L), similarMovies(current, all).map { it.id })
  }

  @Test
  fun `series pick same category and exclude the current one`() {
    val current = SeriesEntity(id = 1, playlistId = 1, categoryId = 1, name = "A", rating = 5.0)
    val all = listOf(
      current,
      SeriesEntity(id = 2, playlistId = 1, categoryId = 1, name = "B", rating = 9.0),
      SeriesEntity(id = 3, playlistId = 1, categoryId = 1, name = "C", rating = 7.0),
      SeriesEntity(id = 4, playlistId = 2, categoryId = 1, name = "D", rating = 9.9),
      SeriesEntity(id = 5, playlistId = 1, categoryId = 2, name = "E", rating = 9.9),
    )
    assertEquals(listOf(2L, 3L), similarSeries(current, all).map { it.id })
  }

  private fun xugar(
    id: String,
    name: String,
    type: String = "movie",
    category: String = "Action",
    alias: String = "",
    score: String = "",
  ) = XugarVodItem(
    id = id, name = name, alias = alias, type = type, category = category, score = score,
    year = "2026", director = "", cast = "", plot = "", icon = "", backdrop = "", added = "",
  )

  @Test
  fun `xugar similar keeps type and category and collapses other seasons of the same series`() {
    val current = xugar("1", "Tulsa King", "teleplay", "Action", "Tulsa King S1")
    val all = listOf(
      current,
      xugar("2", "Tulsa King", "teleplay", "Action", "Tulsa King S2"),
      xugar("3", "Other Show", "teleplay", "Drama", "Other Show S1"),
      xugar("4", "Peer Show", "teleplay", "Action", "Peer Show S1", score = "8.1"),
      xugar("5", "Movie", "movie", "Action", "Movie"),
    )
    val result = similarXugar(current, all)
    assertEquals(listOf("4"), result.map { it.id })
  }

  private fun meta(id: String, type: String = "movie") =
    StremioMeta(imdbId = id, name = id, year = "2026", type = type, poster = "")

  @Test
  fun `stremio similar uses catalogs containing the title and keeps the same type`() {
    val current = meta("tt1")
    val action = listOf(current, meta("tt2"), meta("tt3", type = "series"))
    val popular = listOf(meta("tt4"), meta("tt5"))
    val result = similarStremio(current, listOf(action, popular), limit = 5)
    assertEquals(listOf("tt2"), result.map { it.imdbId })
    assertTrue(result.none { it.imdbId == current.imdbId })
  }

  @Test
  fun `stremio similar falls back to search results when the title is not in cached catalogs`() {
    val current = meta("tt9")
    val results = listOf(current, meta("tt10"), meta("tt11", type = "series"))
    assertEquals(listOf("tt10"), similarStremio(current, listOf(listOf(meta("tt1"))), results).map { it.imdbId })
  }
}
