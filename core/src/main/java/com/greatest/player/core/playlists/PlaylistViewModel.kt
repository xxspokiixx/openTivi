package com.greatest.player.core.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.ChannelHealthEntity
import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.data.db.RecordingEntity
import com.greatest.player.core.data.db.RecordingStatus
import com.greatest.player.core.health.ChannelHealthChecker
import com.greatest.player.core.health.ChannelHealthRepository
import com.greatest.player.core.health.HealthSummary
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
    private val healthRepository: ChannelHealthRepository,
    private val recordingRepository: com.greatest.player.core.recording.RecordingRepository,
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
        /** channelId -> last probe result (S1 v0.2). */
        val health: Map<Long, ChannelHealthEntity> = emptyMap(),
        val healthBusy: Boolean = false,
        /** All recordings, newest first (S1 v0.3). */
        val recordings: List<RecordingEntity> = emptyList(),
        val busy: Boolean = false,
        val message: String? = null,
    ) {
        /** Derived badge data: total counts every channel, the rest only probed ones. */
        val healthSummary: HealthSummary
            get() = HealthSummary(
                total = channels.size,
                ok = health.values.count { it.status == ChannelHealthChecker.STATUS_OK },
                dead = health.values.count { it.status == ChannelHealthChecker.STATUS_DEAD },
                timeout = health.values.count { it.status == ChannelHealthChecker.STATUS_TIMEOUT },
                error = health.values.count { it.status == ChannelHealthChecker.STATUS_ERROR },
            )
    }

    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)
    private val healthBusy = MutableStateFlow(false)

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
        val health: Map<Long, ChannelHealthEntity>,
        val recordings: List<RecordingEntity>,
    )

    private val live = repository.observeActivePlaylistId()
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(Live(emptyList(), emptyMap(), emptyMap(), emptyMap(), emptyList()))
            } else {
                combine(
                    repository.observeChannels(id),
                    repository.observeEpgNowForPlaylist(id),
                    playbackRepository.observeProgressForPlaylist(id),
                    healthRepository.observeHealth(id),
                    recordingRepository.observeAll(),
                ) { channels, epgNow, progress, health, recordings ->
                    Live(channels, epgNow, progress, health, recordings)
                }
            }
        }

    val uiState: StateFlow<UiState> = combine(
        meta,
        live,
        busy,
        message,
        healthBusy,
    ) { meta, live, busyValue, messageValue, healthBusyValue ->
        UiState(
            playlists = meta.playlists,
            activePlaylistId = meta.activeId,
            channelCounts = meta.counts,
            channels = live.channels,
            epgNow = live.epgNow,
            progress = live.progress,
            health = live.health,
            recordings = live.recordings,
            healthBusy = healthBusyValue,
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

    /** Probes every channel of the active playlist (S1 v0.2). One run at a time. */
    fun checkChannelHealth() {
        val id = uiState.value.activePlaylistId ?: return
        if (healthBusy.value) return
        viewModelScope.launch {
            healthBusy.value = true
            message.value = null
            healthRepository.checkPlaylist(id)
                .onSuccess { summary ->
                    val failed = summary.dead + summary.timeout + summary.error
                    message.value = "Health check: ${summary.ok} ok, $failed failed " +
                        "(${summary.unchecked} unchecked)"
                }
                .onFailure { message.value = "Health check failed: ${it.message}" }
            healthBusy.value = false
        }
    }

    /** Records a channel starting now for [minutes] (S1 v0.3). */
    fun recordChannel(channelId: Long, name: String, url: String, minutes: Int) {
        viewModelScope.launch {
            recordingRepository.schedule(
                channelId = channelId,
                name = name,
                url = url,
                startAt = System.currentTimeMillis(),
                durationMs = minutes * 60_000L,
            )
            message.value = "Recording scheduled ($minutes min)"
        }
    }

    /** Records a guide programme at its start time; a running one starts now. */
    fun recordProgramme(
        channelId: Long,
        name: String,
        url: String,
        startAt: Long,
        stopAt: Long,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val effectiveStart = maxOf(startAt, now)
            recordingRepository.schedule(
                channelId = channelId,
                name = name,
                url = url,
                startAt = effectiveStart,
                durationMs = (stopAt - effectiveStart).coerceAtLeast(60_000L),
            )
            message.value = "Recording scheduled"
        }
    }

    fun cancelRecording(id: Long) {
        viewModelScope.launch { recordingRepository.cancel(id) }
    }

    fun deleteRecording(id: Long) {
        viewModelScope.launch { recordingRepository.delete(id) }
    }

    fun addPlaylist(url: String, name: String? = null) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            busy.value = true
            message.value = null
            val resolvedName = name
                ?: trimmed.substringBefore('?').substringAfterLast('/').ifEmpty { "Playlist" }
            repository.addPlaylist(name = resolvedName, url = trimmed)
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
