package com.greatest.player.core.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greatest.player.core.playlists.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Guide grid state shared by mobile and TV: channel rows over a 4-hour timeline
 * (30 min before now), 30-minute tick header, tap a programme to play its channel.
 */
@HiltViewModel
class GuideViewModel @Inject constructor(repository: PlaylistRepository) : ViewModel() {

    private val windowStart = System.currentTimeMillis() - 30 * 60_000L
    private val windowEnd = windowStart + 4 * 60 * 60_000L

    data class UiState(
        val rows: List<GuideLayout.Row> = emptyList(),
        val ticks: List<GuideLayout.Tick> = emptyList(),
    )

    val state: StateFlow<UiState> =
        // The guide mirrors the playlist the user selected, not the first stored one.
        repository.observeActivePlaylistId()
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id == null) {
                    flowOf(UiState())
                } else {
                    repository.observeGuideForPlaylist(id, windowStart, windowEnd)
                        .map { (channels, programmes) ->
                            UiState(
                                rows = GuideLayout.buildRows(
                                    channels = channels,
                                    programmesByTvgId = programmes,
                                    windowStart = windowStart,
                                    windowEnd = windowEnd,
                                    now = System.currentTimeMillis(),
                                ),
                                ticks = GuideLayout.timeTicks(windowStart, windowEnd),
                            )
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())
}
