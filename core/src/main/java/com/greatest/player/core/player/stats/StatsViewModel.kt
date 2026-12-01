package com.greatest.player.core.player.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.greatest.player.core.data.db.PlaybackStatsRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Shared stats dashboard state for mobile and TV (S2 v0.3). */
@HiltViewModel
class StatsViewModel @Inject constructor(
    repository: PlaybackStatsRepository,
) : ViewModel() {

    data class UiState(
        val rows: List<PlaybackStatsRow> = emptyList(),
        val summary: PlaybackStatsSummarizer.Summary =
            PlaybackStatsSummarizer.Summary(0, 0, 0, 0, emptyList(), emptyMap()),
    )

    val state: StateFlow<UiState> = repository.observeRecent()
        .map { rows -> UiState(rows, PlaybackStatsSummarizer.summary(rows.map { it.stats })) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())
}
