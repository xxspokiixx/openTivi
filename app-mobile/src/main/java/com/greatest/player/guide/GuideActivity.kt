package com.greatest.player.guide

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greatest.player.core.guide.GuideLayout
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.playlists.PlaylistRepository
import dagger.hilt.android.AndroidEntryPoint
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
 * Guide grid: channel rows over a shared 4-hour timeline (30 min before now),
 * 30-minute tick header, tap a programme to play its channel.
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
        repository.observePlaylists()
            .map { it.firstOrNull()?.id }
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

@AndroidEntryPoint
class GuideActivity : ComponentActivity() {

    private val viewModel: GuideViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                GuideScreen(viewModel)
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, GuideActivity::class.java))
        }
    }
}

private const val CHANNEL_LABEL_DP = 96

@Composable
private fun GuideScreen(viewModel: GuideViewModel) {
    val state by viewModel.state.collectAsState()
    val hScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Guide",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp),
        )

        // Tick header over the blocks area: each label sits at its timeline offset,
        // with the next tick's gap as its cell width.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll),
        ) {
            val ticks = state.ticks
            if (ticks.isNotEmpty()) {
                Spacer(modifier = Modifier.width(CHANNEL_LABEL_DP.dp + ticks[0].offsetDp.dp))
                ticks.forEachIndexed { index, tick ->
                    val nextOffset = ticks.getOrNull(index + 1)?.offsetDp
                        ?: (tick.offsetDp + 90)
                    Box(modifier = Modifier.width((nextOffset - tick.offsetDp).dp)) {
                        Text(
                            text = tick.label,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(state.rows) { row ->
                GuideRowView(row, hScroll)
            }
        }
    }
}

@Composable
private fun GuideRowView(row: GuideLayout.Row, hScroll: ScrollState) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.channelName,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .width(CHANNEL_LABEL_DP.dp)
                .padding(horizontal = 6.dp),
            maxLines = 2,
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(hScroll),
        ) {
            row.blocks.forEach { block ->
                Box(
                    modifier = Modifier
                        .width(block.widthDp.dp)
                        .height(56.dp)
                        .padding(horizontal = 1.dp)
                        .background(
                            if (block.isNow) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                        .clickable { PlayerActivity.start(context, row.channelUrl) }
                        .padding(6.dp),
                ) {
                    Column {
                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                        )
                        if (block.startLabel.isNotBlank()) {
                            Text(
                                text = block.startLabel,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
