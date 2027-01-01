package com.example.ui.screens

import com.example.data.db.MovieEntity
import com.example.data.db.SeriesEntity
import com.example.strorrent.StremioMeta

/** Picks same-playlist/same-category movies for the "More like this" row. */
internal fun similarMovies(current: MovieEntity, all: List<MovieEntity>, limit: Int = 12): List<MovieEntity> {
  val samePlaylist = all.asSequence().filter { it.id != current.id && it.playlistId == current.playlistId }
  val sameCategory = samePlaylist.filter { it.categoryId == current.categoryId }.toList()
  val pool = if (sameCategory.isNotEmpty()) sameCategory else samePlaylist.toList()
  return pool.sortedWith(compareByDescending<MovieEntity> { it.rating }.thenBy { it.name.lowercase() })
    .distinctBy { it.id }
    .take(limit)
}

/** Picks same-playlist/same-category series for the "More like this" row. */
internal fun similarSeries(current: SeriesEntity, all: List<SeriesEntity>, limit: Int = 12): List<SeriesEntity> {
  val samePlaylist = all.asSequence().filter { it.id != current.id && it.playlistId == current.playlistId }
  val sameCategory = samePlaylist.filter { it.categoryId == current.categoryId }.toList()
  val pool = if (sameCategory.isNotEmpty()) sameCategory else samePlaylist.toList()
  return pool.sortedWith(compareByDescending<SeriesEntity> { it.rating }.thenBy { it.name.lowercase() })
    .distinctBy { it.id }
    .take(limit)
}

private fun xugarSeriesKey(label: String): String =
  label.replace(Regex("\\s*(?:S|T|Season|Temporada)\\s*\\d+.*$", RegexOption.IGNORE_CASE), "").trim().lowercase()

/** Same-type/same-category XuGar items; series are collapsed to one entry and the current title is excluded. */
internal fun similarXugar(current: XugarVodItem, all: List<XugarVodItem>, limit: Int = 12): List<XugarVodItem> {
  val currentKey = if (current.type == "teleplay") xugarSeriesKey(current.alias.ifBlank { current.name }) else ""
  val sameType = all.asSequence()
    .filter { it.type == current.type && it.id != current.id }
    .filter { current.type != "teleplay" || xugarSeriesKey(it.alias.ifBlank { it.name }) != currentKey }
  val sameCategory = sameType.filter { it.category.equals(current.category, ignoreCase = true) }.toList()
  val pool = if (sameCategory.isNotEmpty()) sameCategory else sameType.toList()
  return pool
    .sortedByDescending { it.score.toDoubleOrNull() ?: 0.0 }
    .distinctBy { if (it.type == "teleplay") xugarSeriesKey(it.alias.ifBlank { it.name }) else it.id }
    .take(limit)
}

/** Uses the catalog(s) that contain the title (same type), falling back to search results or other catalogs. */
internal fun similarStremio(
  current: StremioMeta,
  catalogPools: List<List<StremioMeta>>,
  searchResults: List<StremioMeta> = emptyList(),
  limit: Int = 12,
): List<StremioMeta> {
  val containing = catalogPools.filter { pool -> pool.any { it.imdbId == current.imdbId } }
  val pool = when {
    containing.isNotEmpty() -> containing.flatten()
    searchResults.any { it.imdbId == current.imdbId } -> searchResults
    else -> catalogPools.flatten()
  }
  return pool.asSequence()
    .filter { it.imdbId.isNotBlank() && it.imdbId != current.imdbId && it.type.equals(current.type, ignoreCase = true) }
    .distinctBy { it.imdbId }
    .take(limit)
    .toList()
}
