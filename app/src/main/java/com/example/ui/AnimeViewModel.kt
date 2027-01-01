package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AnimeRepository
import com.example.model.AnimeDetail
import com.example.model.AnimeItem
import com.example.model.AnimeSource
import com.example.model.EpisodeSummary
import com.example.model.VideoServerOption
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnimeUiState(
    val sources: List<AnimeSource> = AnimeSource.animeSources,
    val xtreamLabel: String? = null,
    val selectedSource: AnimeSource = AnimeSource.ANIMEFLV,
    val xtreamCategory: String = "Live",
    val feed: List<AnimeItem> = emptyList(),
    val feedLoading: Boolean = false,
    val feedError: String? = null,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val feedPage: Int = 1,
    val searchQuery: String = "",
    val searching: Boolean = false,
    val searchResults: List<AnimeItem> = emptyList(),
    val searchError: String? = null,
    val detailOpen: Boolean = false,
    val detailSource: AnimeSource = AnimeSource.ANIMEFLV,
    val detailItem: AnimeItem? = null,
    val detail: AnimeDetail? = null,
    val detailLoading: Boolean = false,
    val detailError: String? = null,
    val selectedEpisode: EpisodeSummary? = null,
    val episodeServers: List<VideoServerOption> = emptyList(),
    val serversLoading: Boolean = false,
    val serversError: String? = null,
    val resolvingServer: Boolean = false,
    val playError: String? = null,
) {
    val isSearchMode: Boolean get() = searchQuery.isNotBlank()
    fun labelFor(source: AnimeSource): String =
        if (source == AnimeSource.EXPERIMENTAL) xtreamLabel ?: "Xtream" else source.label
}

data class AnimePlayRequest(
    val url: String,
    val title: String,
    val headers: Map<String, String>,
    val source: AnimeSource,
    val server: VideoServerOption,
    val episodes: List<EpisodeSummary>,
    val episodeIndex: Int,
    val showTitle: String,
    val showImage: String,
)

class AnimeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AnimeRepository(application)
    private val _state = MutableStateFlow(AnimeUiState())
    val state = _state.asStateFlow()
    private var feedJob: Job? = null
    private var searchJob: Job? = null
    private var reopenDetailPending = false

    init {
        refreshSources()
    }

    fun refreshSources() {
        viewModelScope.launch {
            val sources = repository.availableSources()
            val playlist = repository.xtreamPlaylist()
            val label = playlist?.name?.takeIf { it.isNotBlank() }
            _state.update { s ->
                val current = if (s.selectedSource in sources) s.selectedSource else sources.firstOrNull() ?: AnimeSource.ANIMEFLV
                s.copy(
                    sources = sources,
                    xtreamLabel = label,
                    selectedSource = current,
                )
            }
            loadFeed(reset = true)
        }
    }

    fun selectSource(source: AnimeSource) {
        _state.update { s ->
            val isXtream = source == AnimeSource.EXPERIMENTAL
            s.copy(
                selectedSource = source,
                xtreamCategory = if (isXtream) s.xtreamCategory.ifBlank { "Live" } else "",
                searchQuery = "",
                searchResults = emptyList(),
                searchError = null,
            )
        }
        loadFeed(reset = true)
    }

    fun selectXtreamCategory(category: String) {
        _state.update { it.copy(selectedSource = AnimeSource.EXPERIMENTAL, xtreamCategory = category, searchQuery = "") }
        loadFeed(reset = true)
    }

    fun search(query: String) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (trimmed.isBlank()) {
            _state.update { it.copy(searchQuery = "", searchResults = emptyList(), searchError = null, searching = false) }
            return
        }
        _state.update { it.copy(searchQuery = trimmed, searching = true, searchError = null) }
        searchJob = viewModelScope.launch {
            val result = repository.searchAll(trimmed)
            result.onSuccess { items ->
                _state.update { if (it.searchQuery == trimmed) it.copy(searchResults = items, searching = false) else it }
            }.onFailure { err ->
                _state.update {
                    if (it.searchQuery == trimmed) it.copy(searching = false, searchError = err.message ?: "Search failed") else it
                }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _state.update { it.copy(searchQuery = "", searchResults = emptyList(), searchError = null, searching = false) }
    }

    fun loadFeed(reset: Boolean) {
        val s = _state.value
        if (s.isSearchMode) return
        feedJob?.cancel()
        val page = if (reset) 1 else s.feedPage + 1
        _state.update { it.copy(feedLoading = reset, loadingMore = !reset, feedError = null) }
        feedJob = viewModelScope.launch {
            val source = _state.value.selectedSource
            if (source == AnimeSource.EXPERIMENTAL) repository.refreshXtream()
            val category = if (source == AnimeSource.EXPERIMENTAL) _state.value.xtreamCategory.ifBlank { "Live" } else null
            repository.loadFeed(source, page = page, category = category).onSuccess { items ->
                _state.update { cur ->
                    if (cur.selectedSource != source) return@update cur
                    val merged = if (reset) items else (cur.feed + items).distinctBy { it.id }
                    cur.copy(
                        feed = merged,
                        feedPage = page,
                        feedLoading = false,
                        loadingMore = false,
                        hasMore = source != AnimeSource.EXPERIMENTAL && items.isNotEmpty() && merged.size > (if (reset) 0 else cur.feed.size),
                        feedError = if (reset && items.isEmpty()) "No anime found in ${cur.labelFor(source)}" else null,
                    )
                }
            }.onFailure { err ->
                _state.update { cur ->
                    if (cur.selectedSource != source) cur else cur.copy(
                        feedLoading = false,
                        loadingMore = false,
                        feedError = err.message ?: "Unable to load ${cur.labelFor(source)}",
                    )
                }
            }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.feedLoading || s.loadingMore || !s.hasMore || s.isSearchMode) return
        loadFeed(reset = false)
    }

    fun openDetail(item: AnimeItem) {
        val source = AnimeSource.fromRaw(item.source)
        _state.update {
            it.copy(
                detailOpen = true,
                detailSource = source,
                detailItem = item,
                detail = null,
                detailLoading = true,
                detailError = null,
                selectedEpisode = null,
                episodeServers = emptyList(),
                serversError = null,
                playError = null,
            )
        }
        viewModelScope.launch {
            repository.fetchDetail(source, item.id).onSuccess { detail ->
                _state.update { cur ->
                    if (cur.detailItem?.id != item.id || cur.detailSource != source) cur
                    else cur.copy(detail = detail.ifBlankCover(item.coverUrl), detailLoading = false)
                }
            }.onFailure { err ->
                _state.update { cur ->
                    if (cur.detailItem?.id != item.id || cur.detailSource != source) cur
                    else cur.copy(detailLoading = false, detailError = err.message ?: "Failed to load anime details")
                }
            }
        }
    }

    private fun AnimeDetail.ifBlankCover(fallback: String): AnimeDetail =
        if (coverUrl.isBlank() && fallback.isNotBlank()) copy(coverUrl = fallback) else this

    fun selectEpisode(episode: EpisodeSummary, onAutoPlay: (AnimePlayRequest) -> Unit = {}) {
        val source = _state.value.detailSource
        _state.update {
            it.copy(
                selectedEpisode = episode,
                episodeServers = emptyList(),
                serversLoading = true,
                serversError = null,
                playError = null,
            )
        }
        viewModelScope.launch {
            repository.fetchEpisodeServers(source, episode.episodeSlug).onSuccess { servers ->
                _state.update { cur ->
                    if (cur.selectedEpisode?.episodeSlug != episode.episodeSlug) cur
                    else cur.copy(episodeServers = servers, serversLoading = false, serversError = if (servers.isEmpty()) "No servers found" else null)
                }
                // autoPlay on episode select: pick the first resolved server (like animeKingdom);
                // if none resolved, still try the first server (WebView fallback handles HTML embeds).
                val autoServer = servers.firstOrNull { !it.directStreamUrl.isNullOrBlank() } ?: servers.firstOrNull()
                if (autoServer != null && _state.value.selectedEpisode?.episodeSlug == episode.episodeSlug) {
                    playServer(autoServer, onAutoPlay)
                }
            }.onFailure { err ->
                _state.update { cur ->
                    if (cur.selectedEpisode?.episodeSlug != episode.episodeSlug) cur
                    else cur.copy(serversLoading = false, serversError = err.message ?: "Failed to load servers")
                }
            }
        }
    }

    fun playServer(server: VideoServerOption, onPlay: (AnimePlayRequest) -> Unit) {
        val s = _state.value
        if (s.resolvingServer) return
        val source = s.detailSource
        val detail = s.detail
        val episodes = detail?.episodes.orEmpty()
        val selected = s.selectedEpisode
        val episodeIndex = if (selected != null) episodes.indexOfFirst { it.episodeSlug == selected.episodeSlug } else -1
        val showTitle = detail?.title ?: s.detailItem?.title.orEmpty()
        val showImage = detail?.coverUrl?.ifBlank { s.detailItem?.coverUrl.orEmpty() } ?: s.detailItem?.coverUrl.orEmpty()
        val title = buildString {
            append(showTitle)
            selected?.let { ep ->
                if (ep.title.isNotBlank() && ep.title != "Episode ${ep.episodeNumber}") append(" - ${ep.title}")
                else append(" - E${ep.episodeNumber}")
            }
        }.ifBlank { "Anime" }
        _state.update { it.copy(resolvingServer = true, playError = null) }
        viewModelScope.launch {
            val url = repository.resolveDirectStream(server, source)
            _state.update { it.copy(resolvingServer = false) }
            val referer = server.streamReferer?.takeIf { it.isNotBlank() }
                ?: source.baseUrl.takeIf { it.isNotBlank() }
            if (url.isNullOrBlank()) {
                if (server.embedUrl.startsWith("http", ignoreCase = true)) {
                    // JS/captcha-protected hosts (Byse, Voe, StreamSB, Okru...): let their own
                    // web player run inside the app; keep the detail dialog for returning.
                    _state.update { it.copy(playError = null) }
                    runCatching {
                        com.example.AnimeWebPlayerActivity.start(getApplication(), server.embedUrl, referer)
                    }.onFailure { err ->
                        _state.update { it.copy(playError = "Could not resolve a direct stream for ${server.serverName}: ${err.message}") }
                    }
                } else {
                    _state.update { it.copy(playError = "Could not resolve a direct stream for ${server.serverName}") }
                }
            } else {
                // ExoPlayer/mpv already set their own User-Agent; comma-containing UA breaks mpv's
                // comma-separated http-header-fields option and causes HTTP 400 on some CDNs.
                val headers = buildMap {
                    if (referer != null) put("Referer", referer)
                }
                reopenDetailPending = true
                _state.update { it.copy(detailOpen = false) }
                onPlay(
                    AnimePlayRequest(
                        url = url,
                        title = title,
                        headers = headers,
                        source = source,
                        server = server,
                        episodes = episodes,
                        episodeIndex = episodeIndex,
                        showTitle = showTitle,
                        showImage = showImage,
                    ),
                )
            }
        }
    }

    /** Called when the fullscreen player closes: return to this anime's detail/server dialog. */
    fun reopenDetailAfterPlayback() {
        if (!reopenDetailPending) return
        reopenDetailPending = false
        if (_state.value.detailItem != null || _state.value.detail != null) {
            _state.update { it.copy(detailOpen = true) }
        }
    }

    fun closeDetail() {
        reopenDetailPending = false
        _state.update { it.copy(detailOpen = false, detail = null, detailItem = null, selectedEpisode = null, episodeServers = emptyList()) }
    }

    companion object {
        const val FEED_PAGE_SIZE = 24
    }
}
