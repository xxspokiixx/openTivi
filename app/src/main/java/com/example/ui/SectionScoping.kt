package com.example.ui

import com.example.data.repo.isMihogarPlaylist

/** TV/Xtream and XuGar TV must never share playlists, channels, groups or VOD categories. */
fun TvPlayerScreenState.excludingMihogar(): TvPlayerScreenState {
  val excluded = playlists.filter { isMihogarPlaylist(it) }.map { it.id }.toSet()
  if (excluded.isEmpty()) return this
  val channelIds = channels.filter { it.playlistId !in excluded }.map { it.id }.toSet()
  val movieCatIds = movieCategories.filter { it.playlistId !in excluded }.map { it.id }.toSet()
  val seriesCatIds = seriesCategories.filter { it.playlistId !in excluded }.map { it.id }.toSet()
  return copy(
    playlists = playlists.filter { it.id !in excluded },
    channels = channels.filter { it.playlistId !in excluded },
    groups = groups.filter { it.playlistId !in excluded },
    epgSources = epgSources.filter { it.playlistId !in excluded },
    movieCategories = movieCategories.filter { it.id !in movieCatIds },
    movies = movies.filter { it.playlistId !in excluded && it.categoryId in movieCatIds },
    seriesCategories = seriesCategories.filter { it.id !in seriesCatIds },
    series = series.filter { it.playlistId !in excluded && it.categoryId in seriesCatIds },
    history = history.filter { it.channelId in channelIds },
    recordings = recordings.filter { it.channelId in channelIds },
    reminders = reminders.filter { it.channelId in channelIds },
  )
}

fun TvPlayerScreenState.onlyMihogar(): TvPlayerScreenState {
  val included = playlists.filter { isMihogarPlaylist(it) }.map { it.id }.toSet()
  val channelIds = channels.filter { it.playlistId in included }.map { it.id }.toSet()
  val movieCatIds = movieCategories.filter { it.playlistId in included }.map { it.id }.toSet()
  val seriesCatIds = seriesCategories.filter { it.playlistId in included }.map { it.id }.toSet()
  return copy(
    playlists = playlists.filter { it.id in included },
    channels = channels.filter { it.playlistId in included },
    groups = groups.filter { it.playlistId in included },
    movieCategories = movieCategories.filter { it.id in movieCatIds },
    movies = movies.filter { it.playlistId in included && it.categoryId in movieCatIds },
    seriesCategories = seriesCategories.filter { it.id in seriesCatIds },
    series = series.filter { it.playlistId in included && it.categoryId in seriesCatIds },
    history = history.filter { it.channelId in channelIds },
    recordings = recordings.filter { it.channelId in channelIds },
    reminders = reminders.filter { it.channelId in channelIds },
  )
}
