package com.example

import com.example.data.db.MovieEntity
import com.example.data.db.SeriesEntity
import com.example.data.repo.ImdbSimilar
import com.example.data.repo.SimilarTitle
import com.example.strorrent.StremioMeta
import com.example.ui.screens.XugarVodItem
import com.example.ui.screens.normalizeSimilarTitle
import com.example.ui.screens.similarMovies
import com.example.ui.screens.similarMoviesOnline
import com.example.ui.screens.similarSeries
import com.example.ui.screens.similarSeriesOnline
import com.example.ui.screens.similarStremio
import com.example.ui.screens.similarXugar
import com.example.ui.screens.similarXugarOnline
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

  @Test
  fun `titles normalize accents articles punctuation and year suffixes`() {
    assertEquals("green mile", normalizeSimilarTitle("The Green Mile (1999)"))
    assertEquals("amelie", normalizeSimilarTitle("Amélie"))
    assertEquals("simpson", normalizeSimilarTitle("Los Simpson"))
    assertEquals("spider man no way home", normalizeSimilarTitle("Spider-Man: No Way Home"))
  }

  @Test
  fun `movies online picks IMDb suggestions in order across categories and skips series types`() {
    val current = movie(1, categoryId = 1, name = "Shawshank")
    val all = listOf(
      current,
      movie(2, categoryId = 9, name = "The Green Mile", rating = 1.0),
      movie(3, categoryId = 9, name = "Seven", rating = 1.0),
      movie(4, categoryId = 9, name = "Other Movie"),
      movie(5, categoryId = 9, name = "Dexter"),
    )
    val suggestions = listOf(
      SimilarTitle("Seven", "movie", "1995"),
      SimilarTitle("Dexter", "tvSeries", "2006"),
      SimilarTitle("The Green Mile", "movie", "1999"),
    )
    assertEquals(listOf(3L, 2L), similarMoviesOnline(current, all, suggestions).map { it.id })
  }

  @Test
  fun `movies online prefers the matching release year when titles repeat`() {
    val current = movie(1, name = "Base")
    val all = listOf(
      current,
      MovieEntity(id = 2, playlistId = 1, categoryId = 1, name = "Frozen", url = "u2", year = "2013"),
      MovieEntity(id = 3, playlistId = 1, categoryId = 1, name = "Frozen", url = "u3", year = "2003"),
    )
    val suggestions = listOf(SimilarTitle("Frozen", "movie", "2003"))
    assertEquals(listOf(3L), similarMoviesOnline(current, all, suggestions).map { it.id })
  }

  @Test
  fun `series online matches only series suggestions in the same playlist`() {
    val current = SeriesEntity(id = 1, playlistId = 1, categoryId = 1, name = "Breaking Bad")
    val all = listOf(
      current,
      SeriesEntity(id = 2, playlistId = 1, categoryId = 8, name = "Better Call Saul", year = "2015"),
      SeriesEntity(id = 3, playlistId = 1, categoryId = 8, name = "El Camino", year = "2019"),
      SeriesEntity(id = 4, playlistId = 2, categoryId = 8, name = "Dexter", year = "2006"),
    )
    val suggestions = listOf(
      SimilarTitle("Better Call Saul", "tvSeries", "2015"),
      SimilarTitle("El Camino", "movie", "2019"),
      SimilarTitle("Dexter", "tvSeries", "2006"),
    )
    assertEquals(listOf(2L), similarSeriesOnline(current, all, suggestions).map { it.id })
  }

  @Test
  fun `xugar online matches alias and name and keeps the current type`() {
    val current = xugar("1", "Tulsa King", "teleplay", "Action", "Tulsa King S1")
    val all = listOf(
      current,
      xugar("2", "Tulsa King", "teleplay", "Action", "Tulsa King S2"),
      xugar("3", "Better Call Saul", "teleplay", "Drama", "Better Call Saul S1"),
      xugar("4", "El Camino: A Breaking Bad Movie", "movie", "Drama", "El Camino"),
      xugar("5", "Dexter", "teleplay", "Drama", "Dexter S1"),
    )
    val suggestions = listOf(
      SimilarTitle("Better Call Saul", "tvSeries", "2015"),
      SimilarTitle("El Camino: A Breaking Bad Movie", "movie", "2019"),
      SimilarTitle("Dexter", "tvSeries", "2006"),
    )
    assertEquals(listOf("3", "5"), similarXugarOnline(current, all, suggestions).map { it.id })
  }

  @Test
  fun `stremio similar ranks IMDb matches first and keeps the rest as filler`() {
    val current = StremioMeta(imdbId = "tt0903747", name = "Breaking Bad", year = "2008", type = "series", poster = "")
    val catalog = listOf(
      current,
      StremioMeta(imdbId = "tt2", name = "Dexter", year = "2006", type = "series", poster = ""),
      StremioMeta(imdbId = "tt3", name = "Filler Show", year = "2020", type = "series", poster = ""),
      StremioMeta(imdbId = "tt4", name = "Better Call Saul", year = "2015", type = "series", poster = ""),
    )
    val suggestions = listOf(
      SimilarTitle("Better Call Saul", "tvSeries", "2015"),
      SimilarTitle("Dexter", "tvSeries", "2006"),
    )
    assertEquals(
      listOf("tt4", "tt2", "tt3"),
      similarStremio(current, listOf(catalog), suggestions = suggestions, limit = 3).map { it.imdbId },
    )
  }

  @Test
  fun `imdb graphql payload parses suggestions`() {
    val body = """
      {"data":{"title":{"id":"tt0903747","moreLikeThisTitles":{"edges":[
        {"node":{"titleText":{"text":"Better Call Saul"},"titleType":{"id":"tvSeries"},"releaseYear":{"year":2015}}},
        {"node":{"titleText":{"text":"El Camino"},"titleType":{"id":"movie"},"releaseYear":{"year":2019}}}
      ]}}}}
    """.trimIndent()
    val parsed = ImdbSimilar.parseSimilarTitles(body)
    assertEquals(listOf("Better Call Saul", "El Camino"), parsed.map { it.title })
    assertEquals(listOf("tvSeries", "movie"), parsed.map { it.type })
    assertEquals(listOf("2015", "2019"), parsed.map { it.year })
    assertTrue(ImdbSimilar.parseSimilarTitles("{\"errors\":[]}").isEmpty())
  }
}
