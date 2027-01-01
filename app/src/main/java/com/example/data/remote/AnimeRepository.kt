package com.example.data.remote

import android.content.Context
import com.example.data.db.PlaylistEntity
import com.example.data.db.TvPlayerDatabase
import com.example.model.AnimeCatalogFilters
import com.example.model.AnimeDetail
import com.example.model.AnimeItem
import com.example.model.AnimeSource
import com.example.model.AnimeXtreamCredentials
import com.example.model.AnimeXtreamRuntime
import com.example.model.VideoServerOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Anime catalog/search repository backing the Anime section (KuroStream sources + openTivi Xtream). */
class AnimeRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = TvPlayerDatabase.getInstance(appContext)
    private val tioAnimeScraper = TioAnimeScraper()
    private val jkAnimeScraper = JkAnimeScraper()
    private val animeFlvScraper = AnimeFlvScraper()
    private val xtreamClient = XtreamClient()

    init {
        HttpClientProvider.init(appContext)
    }

    suspend fun xtreamPlaylist(): PlaylistEntity? = withContext(Dispatchers.IO) {
        db.playlistDao().getAll().firstOrNull { playlist ->
            playlist.playlistType == "XTREAM" && playlist.isEnabled &&
                playlist.xtreamServer.ifBlank { playlist.url }.isNotBlank() &&
                playlist.xtreamUsername.isNotBlank() && playlist.xtreamPassword.isNotBlank()
        }
    }

    /** Refreshes AnimeXtreamRuntime from the user's openTivi Xtream playlist and returns it when present. */
    suspend fun refreshXtream(): PlaylistEntity? {
        val playlist = xtreamPlaylist()
        AnimeXtreamRuntime.credentials = playlist?.let {
            AnimeXtreamCredentials(
                url = it.xtreamServer.ifBlank { it.url },
                user = it.xtreamUsername,
                password = it.xtreamPassword,
                name = it.name.ifBlank { "Xtream" },
            )
        }
        return playlist
    }

    suspend fun availableSources(): List<AnimeSource> {
        refreshXtream()
        return AnimeSource.animeSources + if (AnimeXtreamRuntime.credentials != null) listOf(AnimeSource.EXPERIMENTAL) else emptyList()
    }

    suspend fun loadFeed(
        source: AnimeSource,
        page: Int = 1,
        category: String? = null,
        genre: String? = null,
        status: String? = null,
        sort: String? = null,
    ): Result<List<AnimeItem>> = runCatching {
        refreshXtream()
        when (source) {
            AnimeSource.TIOANIME -> tioAnimeScraper.fetchCatalog(page, category, genre, status, sort)
            AnimeSource.JKANIME -> jkAnimeScraper.fetchCatalog(page, category, genre, status, sort)
            AnimeSource.EXPERIMENTAL -> xtreamClient.fetchCatalog(page, category, genre, status, sort)
            else -> animeFlvScraper.fetchCatalog(page, category, genre, status, sort)
        }
    }

    suspend fun loadFilters(source: AnimeSource): AnimeCatalogFilters = runCatching {
        refreshXtream()
        when (source) {
            AnimeSource.TIOANIME -> tioAnimeScraper.fetchFilters()
            AnimeSource.JKANIME -> jkAnimeScraper.fetchFilters()
            AnimeSource.EXPERIMENTAL -> xtreamClient.fetchFilters()
            else -> animeFlvScraper.fetchFilters()
        }
    }.getOrDefault(AnimeCatalogFilters())

    suspend fun searchAnime(source: AnimeSource, query: String): Result<List<AnimeItem>> = runCatching {
        refreshXtream()
        when (source) {
            AnimeSource.TIOANIME -> tioAnimeScraper.searchAnime(query)
            AnimeSource.JKANIME -> jkAnimeScraper.searchAnime(query)
            AnimeSource.EXPERIMENTAL -> xtreamClient.searchAnime(query)
            else -> animeFlvScraper.searchAnime(query)
        }
    }

    /** Anime section search: queries every available source, not only the selected tab. */
    suspend fun searchAll(query: String): Result<List<AnimeItem>> = runCatching {
        val sources = availableSources()
        val perSource = coroutineScope {
            sources.map { source -> async { searchAnime(source, query).getOrDefault(emptyList()) } }.awaitAll()
        }
        perSource.flatten().distinctBy { it.source to it.id }
    }

    suspend fun fetchDetail(source: AnimeSource, slug: String): Result<AnimeDetail> = runCatching {
        refreshXtream()
        when (source) {
            AnimeSource.TIOANIME -> tioAnimeScraper.fetchAnimeDetail(slug)
            AnimeSource.JKANIME -> jkAnimeScraper.fetchAnimeDetail(slug)
            AnimeSource.EXPERIMENTAL -> xtreamClient.fetchDetail(slug)
            else -> animeFlvScraper.fetchAnimeDetail(slug)
        }
    }

    suspend fun fetchEpisodeServers(source: AnimeSource, episodeSlug: String): Result<List<VideoServerOption>> = runCatching {
        refreshXtream()
        when (source) {
            AnimeSource.TIOANIME -> tioAnimeScraper.fetchEpisodeServers(episodeSlug)
            AnimeSource.JKANIME -> jkAnimeScraper.fetchEpisodeServers(episodeSlug)
            AnimeSource.EXPERIMENTAL -> xtreamClient.fetchEpisodeServers(episodeSlug)
            else -> animeFlvScraper.fetchEpisodeServers(episodeSlug)
        }
    }

    suspend fun resolveDirectStream(server: VideoServerOption, source: AnimeSource): String? {
        if (!server.directStreamUrl.isNullOrBlank()) return server.directStreamUrl
        if (server.embedUrl.isBlank()) return null
        val referer = server.streamReferer ?: source.baseUrl.ifBlank { server.embedUrl }
        return runCatching { StreamExtractor.extractDirectStream(server.embedUrl, referer).directUrl }.getOrNull()
    }
}
