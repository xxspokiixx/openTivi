package com.greatest.player.core.playlists

import com.greatest.player.core.data.db.PlaylistDao
import com.greatest.player.core.data.db.VodDao
import com.greatest.player.core.data.db.VodEntity
import com.greatest.player.core.data.network.XtreamClient
import com.greatest.player.core.data.network.XtreamVodParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Xtream VOD catalog cache (S1 v0.4-vod): movies and series grouped by panel categories. */
@Singleton
class VodRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val playlists: PlaylistRepository,
    private val vodDao: VodDao,
    private val xtream: XtreamClient,
) {

    fun observe(kind: String): Flow<List<VodEntity>> =
        playlists.observeActivePlaylistId().flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else vodDao.observeForPlaylist(id, kind)
        }

    fun observeCategories(kind: String): Flow<List<String>> =
        playlists.observeActivePlaylistId().flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else vodDao.observeCategories(id, kind)
        }

    suspend fun syncCatalog(): Result<Int> = runCatching {
        val id = playlists.observeActivePlaylistId().first()
            ?: error("No active playlist")
        val playlist = playlistDao.byId(id) ?: error("Playlist not found")
        check(XtreamClient.isApiBase(playlist.url)) { "Active playlist is not Xtream" }
        val (host, user, pass) = XtreamClient.credentialsFromApiBase(playlist.url)
            ?: error("Stored playlist URL is not a Xtream API base")

        withContext(Dispatchers.IO) {
            val movieCategories = XtreamVodParser.categories(
                xtream.fetchVodCategories(host, user, pass)
            )
            val seriesCategories = XtreamVodParser.categories(
                xtream.fetchSeriesCategories(host, user, pass)
            )
            val movies = XtreamVodParser.movies(xtream.fetchVodStreams(host, user, pass))
            val series = XtreamVodParser.series(xtream.fetchSeries(host, user, pass))

            val items = (movies + series).map { draft ->
                VodEntity(
                    playlistId = id,
                    remoteId = draft.id,
                    kind = draft.kind,
                    title = draft.title,
                    year = draft.year,
                    icon = draft.icon,
                    rating = draft.rating,
                    categoryId = draft.categoryId,
                    categoryName = (if (draft.kind == "movie") movieCategories[draft.categoryId]
                    else seriesCategories[draft.categoryId]) ?: "Other",
                    container = draft.container,
                    plot = draft.plot,
                    cast = draft.cast,
                    director = draft.director,
                    genre = draft.genre,
                    backdrops = draft.backdrops.joinToString(","),
                )
            }
            vodDao.deleteForPlaylist(id, "movie")
            vodDao.deleteForPlaylist(id, "series")
            vodDao.insertAll(items)
            items.size
        }
    }

    /** Playable URL for a cached item; series need season/episode from the info endpoint. */
    suspend fun streamUrl(item: VodEntity, season: Int = 1, episode: Int = 1): String? {
        val playlist = playlistDao.byId(item.playlistId) ?: return null
        val credentials = XtreamClient.credentialsFromApiBase(playlist.url) ?: return null
        val (host, user, pass) = credentials
        return if (item.kind == "movie") {
            xtream.movieUrl(host, user, pass, item.remoteId, item.container.orEmpty())
        } else {
            val info = xtream.fetchSeriesInfo(host, user, pass, item.remoteId)
            val episodeId = com.greatest.player.core.vod.SeriesEpisodeResolver
                .episodeId(info, season, episode) ?: return null
            xtream.seriesUrl(host, user, pass, episodeId, item.container.orEmpty())
        }
    }

    /** Seasons and episodes for a series detail screen. */
    suspend fun seriesInfo(item: VodEntity): com.greatest.player.core.vod.SeriesInfo? {
        if (item.kind != "series") return null
        val playlist = playlistDao.byId(item.playlistId) ?: return null
        val credentials = XtreamClient.credentialsFromApiBase(playlist.url) ?: return null
        val (host, user, pass) = credentials
        val json = xtream.fetchSeriesInfo(host, user, pass, item.remoteId)
        return com.greatest.player.core.vod.SeriesInfoParser.parse(json)
    }

    /** Playable URL for a specific episode id resolved from get_series_info. */
    suspend fun episodeUrl(item: VodEntity, episodeId: Long): String? {
        val playlist = playlistDao.byId(item.playlistId) ?: return null
        val credentials = XtreamClient.credentialsFromApiBase(playlist.url) ?: return null
        val (host, user, pass) = credentials
        return xtream.seriesUrl(host, user, pass, episodeId, item.container.orEmpty())
    }

    /** Panel-provided synopsis/cast/director for a detail screen. */
    suspend fun fetchDetails(item: VodEntity): com.greatest.player.core.vod.VodDetails? {
        val playlist = playlistDao.byId(item.playlistId) ?: return null
        val credentials = XtreamClient.credentialsFromApiBase(playlist.url) ?: return null
        val (host, user, pass) = credentials
        return withContext(Dispatchers.IO) {
            val json = if (item.kind == "movie") {
                xtream.fetchVodInfo(host, user, pass, item.remoteId)
            } else {
                xtream.fetchSeriesInfo(host, user, pass, item.remoteId)
            }
            com.greatest.player.core.vod.VodDetailsParser.parse(json)
        }
    }

    suspend fun saveMetadata(
        item: VodEntity,
        imdbId: String?,
        poster: String?,
        rating: Float?,
        plot: String?,
    ) = vodDao.updateMetadata(item.id, imdbId, poster, rating, plot, System.currentTimeMillis())
}
