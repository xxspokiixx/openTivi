package com.greatest.player.vod

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greatest.player.core.data.db.VodEntity
import com.greatest.player.core.playlists.PlaylistRepository
import com.greatest.player.core.playlists.VodRepository
import com.greatest.player.core.vod.SeriesInfo
import com.greatest.player.core.vod.VodDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Mobile VOD state; catalog streams follow the same active playlist as live TV and guide. */
@HiltViewModel
class VodViewModel @Inject constructor(
    private val repository: VodRepository,
    playlists: PlaylistRepository,
) : ViewModel() {

    val activePlaylistId: StateFlow<Long?> = playlists.observeActivePlaylistId()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val movies: StateFlow<List<VodEntity>> = repository.observe("movie")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val series: StateFlow<List<VodEntity>> = repository.observe("series")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val movieCategories: StateFlow<List<String>> = repository.observeCategories("movie")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val seriesCategories: StateFlow<List<String>> = repository.observeCategories("series")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun fetchDetails(item: VodEntity): VodDetails? = repository.fetchDetails(item)

    suspend fun seriesInfo(item: VodEntity): SeriesInfo? = repository.seriesInfo(item)

    suspend fun streamUrl(item: VodEntity, season: Int = 1, episode: Int = 1): String? =
        repository.streamUrl(item, season, episode)

    suspend fun episodeUrl(item: VodEntity, episodeId: Long): String? =
        repository.episodeUrl(item, episodeId)

    suspend fun syncCatalog(): Result<Int> = repository.syncCatalog()
}
