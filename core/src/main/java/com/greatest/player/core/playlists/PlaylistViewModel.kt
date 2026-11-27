package com.greatest.player.core.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.PlaylistEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Shared state for both UIs (mobile and TV): everything derives from the persisted
 * active playlist selection, so playlist switching updates every screen.
 */
@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val repository: PlaylistRepository,
    private val playbackRepository: PlaybackRepository,
) : ViewModel() {

    data class UiState(
        val playlists: List<PlaylistEntity> = emptyList(),
        val activePlaylistId: Long? = null,
        val channelCounts: Map<Long, Int> = emptyMap(),
        val channels: List<ChannelEntity> = emptyList(),
        /** channel tvgId -> current programme title (start <= now < stop). */
        val epgNow: Map<String, String> = emptyMap(),
        /** channelId -> playback fraction (0f..1f) for progress indicators. */
        val progress: Map<Long, Float> = emptyMap(),
        val busy: Boolean = false,
        val message: String? = null,
    )

    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private data class Meta(
        val playlists: List<PlaylistEntity>,
        val activeId: Long?,
        val counts: Map<Long, Int>,
    )

    private val meta = combine(
        repository.observePlaylists(),
        repository.observeActivePlaylistId(),
        repository.observeChannelCounts(),
    ) { playlists, activeId, counts -> Meta(playlists, activeId, counts) }

    private data class Live(
        val channels: List<ChannelEntity>,
        val epgNow: Map<String, String>,
        val progress: Map<Long, Float>,
    )

    private val live = repository.observeActivePlaylistId()
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(Live(emptyList(), emptyMap(), emptyMap()))
            } else {
                combine(
                    repository.observeChannels(id),
                    repository.observeEpgNowForPlaylist(id),
                    playbackRepository.observeProgressForPlaylist(id),
                ) { channels, epgNow, progress -> Live(channels, epgNow, progress) }
            }
        }

    val uiState: StateFlow<UiState> = combine(
        meta,
        live,
        busy,
        message,
    ) { meta, live, busyValue, messageValue ->
        UiState(
            playlists = meta.playlists,
            activePlaylistId = meta.activeId,
            channelCounts = meta.counts,
            channels = live.channels,
            epgNow = live.epgNow,
            progress = live.progress,
            busy = busyValue,
            message = messageValue,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun setActivePlaylist(id: Long) = repository.setActivePlaylist(id)

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { repository.deletePlaylist(id) }
    }

    fun setFavorite(channelId: Long, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(channelId, favorite) }
    }

    fun addPlaylist(url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            busy.value = true
            message.value = null
            val name = trimmed.substringBefore('?').substringAfterLast('/').ifEmpty { "Playlist" }
            repository.addPlaylist(name = name, url = trimmed)
                .onSuccess { message.value = null }
                .onFailure { message.value = "Could not load playlist: ${it.message}" }
            busy.value = false
        }
    }

    fun addXtreamPlaylist(host: String, user: String, pass: String) {
        if (host.isBlank() || user.isBlank()) return
        viewModelScope.launch {
            busy.value = true
            message.value = null
            repository.addXtreamPlaylist(host.trim(), user.trim(), pass.trim())
                .onSuccess { id ->
                    // Guide sync is best-effort (S8): a failure keeps the playlist and
                    // only surfaces a message.
                    repository.syncEpg(id)
                        .onSuccess { message.value = null }
                        .onFailure { message.value = "Guide could not be loaded: ${it.message}" }
                }
                .onFailure { message.value = "Could not load Xtream playlist: ${it.message}" }
            busy.value = false
        }
    }
}
