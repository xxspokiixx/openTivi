package com.greatest.player.guide

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.greatest.player.core.domain.CatchupUrl
import com.greatest.player.core.guide.GuideLayout
import com.greatest.player.core.player.PlayerActivity

/** Guide grid body shared by the Guide tab and the standalone activity (S14). */
@Composable
fun GuideScreenContent(
    state: com.greatest.player.core.guide.GuideViewModel.UiState,
    onRecordProgramme: ((channelId: Long, name: String, url: String, startAt: Long, stopAt: Long) -> Unit)? = null,
) {
    val hScroll = rememberScrollState()

    Column {
        // Tick header over the blocks area: each label sits at its timeline offset,
        // with the next tick's gap as its cell width.
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
            val ticks = state.ticks
            if (ticks.isNotEmpty()) {
                Spacer(modifier = Modifier.width(CHANNEL_LABEL_DP.dp + ticks[0].offsetDp.dp))
                ticks.forEachIndexed { index, tick ->
                    val nextOffset = ticks.getOrNull(index + 1)?.offsetDp
                        ?: (tick.offsetDp + 90)
                    Box(modifier = Modifier.width((nextOffset - tick.offsetDp).dp)) {
                        Text(text = tick.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        state.rows.forEach { row ->
            GuideRowView(row, hScroll, onRecordProgramme)
        }
    }
}

const val CHANNEL_LABEL_DP = 96

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GuideRowView(
    row: GuideLayout.Row,
    hScroll: ScrollState,
    onRecordProgramme: ((channelId: Long, name: String, url: String, startAt: Long, stopAt: Long) -> Unit)?,
) {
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
                        .combinedClickable(
                            onClick = { PlayerActivity.start(context, row.channelUrl, row.channelId, row.channelName) },
                            onLongClick = {
                                val start = block.startMs
                                val stop = block.stopMs
                                if (start != null && stop != null) {
                                    val now = System.currentTimeMillis()
                                    if (stop < now) {
                                        // Catch-up (S2 v0.4): replay a past programme from
                                        // its start when the provider offers it.
                                        val url = CatchupUrl.resolve(
                                            channelUrl = row.channelUrl,
                                            catchupSource = row.catchupSource,
                                            catchupDays = row.catchupDays,
                                            startMs = start,
                                            nowMs = now,
                                            durationMs = stop - start,
                                        )
                                        if (url != null) {
                                            PlayerActivity.start(context, url, row.channelId, row.channelName)
                                        }
                                    } else if (onRecordProgramme != null) {
                                        onRecordProgramme(
                                            row.channelId,
                                            "${row.channelName} — ${block.title}",
                                            row.channelUrl,
                                            start,
                                            stop,
                                        )
                                    }
                                }
                            },
                        )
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
