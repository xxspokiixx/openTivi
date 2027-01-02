package com.example.ui.screens

import com.example.data.db.MovieEntity
import com.example.data.db.SeriesEntity
import com.example.data.repo.SimilarTitle
import com.example.strorrent.StremioMeta
import java.text.Normalizer
import kotlin.math.abs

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
  suggestions: List<SimilarTitle> = emptyList(),
  limit: Int = 12,
): List<StremioMeta> {
  val containing = catalogPools.filter { pool -> pool.any { it.imdbId == current.imdbId } }
  val pool = when {
    containing.isNotEmpty() -> containing.flatten()
    searchResults.any { it.imdbId == current.imdbId } -> searchResults
    else -> catalogPools.flatten()
  }
  val base = pool.asSequence()
    .filter { it.imdbId.isNotBlank() && it.imdbId != current.imdbId && it.type.equals(current.type, ignoreCase = true) }
    .distinctBy { it.imdbId }
    .toList()
  if (suggestions.isEmpty()) return base.take(limit)
  val accept: (SimilarTitle) -> Boolean = if (current.type.equals("series", ignoreCase = true)) {
    { similarAcceptsSeriesType(it.type) }
  } else {
    { similarAcceptsMovieType(it.type) }
  }
  val ranked = rankBySimilarTitles(base, suggestions, { listOf(it.name) }, { it.year }, accept, limit = limit)
  if (ranked.isEmpty()) return base.take(limit)
  val rankedIds = ranked.map { it.imdbId }.toSet()
  return (ranked + base.filter { it.imdbId !in rankedIds }).take(limit)
}

private val SIMILAR_ARTICLES = setOf(
  "the", "a", "an", "el", "la", "los", "las", "un", "una", "le", "les", "il", "lo", "der", "die", "das",
)

/** Lowercases, strips accents/articles/punctuation/year suffixes so IMDb titles match playlist titles. */
internal fun normalizeSimilarTitle(raw: String): String {
  val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
  val ascii = decomposed.replace(Regex("\\p{M}+"), "")
  val base = ascii.substringBefore("(").substringBefore("[").trim()
  val tokens = base.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
  val trimmed = if (tokens.size > 1 && tokens.first() in SIMILAR_ARTICLES) tokens.drop(1) else tokens
  return trimmed.joinToString(" ")
}

private fun similarTitleCompatible(want: String, candidate: String): Boolean {
  if (want == candidate) return true
  val shorter = if (want.length <= candidate.length) want else candidate
  val longer = if (want.length <= candidate.length) candidate else want
  if (shorter.length < 8 || shorter.count { it == ' ' } < 1) return false
  if (shorter.length * 100 < longer.length * 65) return false
  return Regex("(^| )" + Regex.escape(shorter) + "( |$)").containsMatchIn(longer)
}

private fun similarYearCompatible(suggestionYear: String, itemYear: String): Boolean {
  val a = suggestionYear.take(4).toIntOrNull() ?: return true
  val b = itemYear.take(4).toIntOrNull() ?: return true
  return abs(a - b) <= 1
}

internal fun similarAcceptsMovieType(type: String): Boolean {
  val t = type.trim().lowercase()
  return t.isEmpty() || t.contains("movie") || t == "short" || t == "video" || t == "tvshort"
}

internal fun similarAcceptsSeriesType(type: String): Boolean {
  val t = type.trim().lowercase()
  return t.isEmpty() || t.contains("series") || t == "tvepisode"
}

/** Picks items in the order IMDb suggests them, matching by normalized title (and year when known). */
internal fun <T> rankBySimilarTitles(
  candidates: List<T>,
  suggestions: List<SimilarTitle>,
  titlesOf: (T) -> List<String>,
  yearOf: (T) -> String,
  acceptType: (SimilarTitle) -> Boolean = { true },
  limit: Int = 12,
): List<T> {
  if (candidates.isEmpty() || suggestions.isEmpty()) return emptyList()
  val normalized = candidates.map { item ->
    item to titlesOf(item).map { normalizeSimilarTitle(it) }.filter { it.isNotEmpty() }
  }
  val picked = LinkedHashSet<T>()
  for (suggestion in suggestions) {
    if (picked.size >= limit) break
    if (!acceptType(suggestion)) continue
    val want = normalizeSimilarTitle(suggestion.title)
    if (want.isEmpty()) continue
    val titleHits = normalized.filter { (item, names) ->
      item !in picked && names.any { similarTitleCompatible(want, it) }
    }
    if (titleHits.isEmpty()) continue
    val chosen = titleHits.firstOrNull { similarYearCompatible(suggestion.year, yearOf(it.first)) } ?: titleHits.first()
    picked += chosen.first
  }
  return picked.toList()
}

/** Movies from the current playlist matching IMDb "More like this" titles (empty when nothing matches). */
internal fun similarMoviesOnline(
  current: MovieEntity,
  all: List<MovieEntity>,
  suggestions: List<SimilarTitle>,
  limit: Int = 12,
): List<MovieEntity> {
  val pool = all.filter { it.playlistId == current.playlistId && it.id != current.id }
  return rankBySimilarTitles(
    candidates = pool,
    suggestions = suggestions,
    titlesOf = { listOf(it.name) },
    yearOf = { it.year },
    acceptType = { similarAcceptsMovieType(it.type) },
    limit = limit,
  )
}

/** Series from the current playlist matching IMDb "More like this" titles (empty when nothing matches). */
internal fun similarSeriesOnline(
  current: SeriesEntity,
  all: List<SeriesEntity>,
  suggestions: List<SimilarTitle>,
  limit: Int = 12,
): List<SeriesEntity> {
  val pool = all.filter { it.playlistId == current.playlistId && it.id != current.id }
  return rankBySimilarTitles(
    candidates = pool,
    suggestions = suggestions,
    titlesOf = { listOf(it.name) },
    yearOf = { it.year },
    acceptType = { similarAcceptsSeriesType(it.type) },
    limit = limit,
  )
}

/** XuGar items matching IMDb "More like this" titles (by name or alias), same type, seasons collapsed. */
internal fun similarXugarOnline(
  current: XugarVodItem,
  all: List<XugarVodItem>,
  suggestions: List<SimilarTitle>,
  limit: Int = 12,
): List<XugarVodItem> {
  val isSeries = current.type == "teleplay"
  val currentKey = if (isSeries) xugarSeriesKey(current.alias.ifBlank { current.name }) else ""
  val pool = all.asSequence()
    .filter { it.type == current.type && it.id != current.id }
    .filter { !isSeries || xugarSeriesKey(it.alias.ifBlank { it.name }) != currentKey }
    .distinctBy { if (isSeries) xugarSeriesKey(it.alias.ifBlank { it.name }) else it.id }
    .toList()
  return rankBySimilarTitles(
    candidates = pool,
    suggestions = suggestions,
    titlesOf = { listOf(it.name, it.alias) },
    yearOf = { it.year },
    acceptType = if (isSeries) {
      { s: SimilarTitle -> similarAcceptsSeriesType(s.type) }
    } else {
      { s: SimilarTitle -> similarAcceptsMovieType(s.type) }
    },
    limit = limit,
  )
}
