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
) : ViewModel() {

    data class UiState(
        val playlists: List<PlaylistEntity> = emptyList(),
        val activePlaylistId: Long? = null,
        val channelCounts: Map<Long, Int> = emptyMap(),
        val channels: List<ChannelEntity> = emptyList(),
        /** channel tvgId -> current programme title (start <= now < stop). */
        val epgNow: Map<String, String> = emptyMap(),
        val busy: Boolean = false,
        val message: String? = null,
    )

    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val meta = combine(
        repository.observePlaylists(),
        repository.observeActivePlaylistId(),
        repository.observeChannelCounts(),
    ) { playlists, activeId, counts -> Triple(playlists, activeId, counts) }

    val uiState: StateFlow<UiState> = combine(
        meta,
        repository.observeActivePlaylistId().flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeChannels(id)
        },
        repository.observeActivePlaylistId().flatMapLatest { id ->
            if (id == null) flowOf(emptyMap()) else repository.observeEpgNowForPlaylist(id)
        },
        busy,
        message,
    ) { (playlists, activeId, counts), channels, epgNow, busyValue, messageValue ->
        UiState(
            playlists = playlists,
            activePlaylistId = activeId,
            channelCounts = counts,
            channels = channels,
            epgNow = epgNow,
            busy = busyValue,
            message = messageValue,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun setActivePlaylist(id: Long) = repository.setActivePlaylist(id)

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { repository.deletePlaylist(id) }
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
