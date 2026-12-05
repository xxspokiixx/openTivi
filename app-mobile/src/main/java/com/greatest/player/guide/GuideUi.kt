package com.greatest.player.guide

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.greatest.player.R
import com.greatest.player.core.domain.CatchupUrl
import com.greatest.player.core.guide.GuideLayout
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.reminders.Reminder
import com.greatest.player.core.reminders.ReminderScheduler
import com.greatest.player.core.reminders.ReminderStore
import java.util.UUID

/** Guide grid body shared by the Guide tab and the standalone activity (S14). */
@Composable
fun GuideScreenContent(
    state: com.greatest.player.core.guide.GuideViewModel.UiState,
    onRecordProgramme: ((
        channelId: Long, name: String, url: String,
        startAt: Long, stopAt: Long, beforeMin: Int, afterMin: Int,
    ) -> Unit)? = null,
    tvgIdByChannelId: Map<Long, String> = emptyMap(),
    activePlaylistId: Long = -1L,
    guidePrefs: com.greatest.player.core.guide.GuidePrefs? = null,
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs? = null,
) {
    val context = LocalContext.current
    val effectiveGuide = remember(guidePrefs) {
        guidePrefs ?: com.greatest.player.core.guide.GuidePrefs(context)
    }
    val effectiveParental = remember(parentalPrefs, effectiveGuide) {
        parentalPrefs ?: com.greatest.player.core.parental.ParentalPrefs(context, effectiveGuide)
    }
    val hScroll = rememberScrollState()
    var remindTarget by remember { mutableStateOf<ReminderDraft?>(null) }
    var recordTarget by remember { mutableStateOf<RecordDraft?>(null) }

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
            GuideRowView(
                row = row,
                hScroll = hScroll,
                onRecordProgramme = onRecordProgramme,
                tvgId = tvgIdByChannelId[row.channelId] ?: row.channelName,
                onRemind = { remindTarget = it },
                onRecordRequest = { recordTarget = it },
            )
        }
    }

    recordTarget?.let { draft ->
        RecordMarginsDialog(
            title = stringResource(R.string.guide_record_title, draft.name),
            onDismiss = { recordTarget = null },
            onConfirm = { before, after ->
                onRecordProgramme?.invoke(
                    draft.channelId, draft.name, draft.url, draft.startAt, draft.stopAt,
                    before, after,
                )
                recordTarget = null
            },
        )
    }

    remindTarget?.let { draft ->
        ReminderDialog(
            draft = draft,
            playlistId = activePlaylistId,
            requirePin = effectiveGuide.requiresPin("remind") &&
                !effectiveParental.sessionUnlocked.value,
            parental = effectiveParental,
            onDismiss = { remindTarget = null },
        )
    }
}

const val CHANNEL_LABEL_DP = 96

private data class ReminderDraft(
    val tvgId: String,
    val title: String,
    val startAt: Long,
    val channelName: String,
)

private data class RecordDraft(
    val channelId: Long,
    val name: String,
    val url: String,
    val startAt: Long,
    val stopAt: Long,
)

/** Before/after margin picker shared by guide scheduling and the live record dialog. */
@Composable
internal fun RecordMarginsRow(
    before: Int,
    after: Int,
    onBefore: (Int) -> Unit,
    onAfter: (Int) -> Unit,
) {
    val choices = listOf(0, 5, 10)
    Text(
        text = stringResource(R.string.record_before),
        style = MaterialTheme.typography.labelSmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { value ->
            FilterChip(
                selected = before == value,
                onClick = { onBefore(value) },
                label = { Text("$value") },
            )
        }
    }
    Text(
        text = stringResource(R.string.record_after),
        style = MaterialTheme.typography.labelSmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { value ->
            FilterChip(
                selected = after == value,
                onClick = { onAfter(value) },
                label = { Text("$value") },
            )
        }
    }
}

@Composable
private fun RecordMarginsDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (before: Int, after: Int) -> Unit,
) {
    var before by remember { mutableStateOf(0) }
    var after by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { RecordMarginsRow(before, after, { before = it }, { after = it }) },
        confirmButton = {
            TextButton(onClick = { onConfirm(before, after) }) {
                Text(stringResource(R.string.guide_record_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.guide_remind_cancel)) }
        },
    )
}

/** Minutes-before chooser; writes through ReminderStore and arms the exact alarm. */
@Composable
private fun ReminderDialog(
    draft: ReminderDraft,
    playlistId: Long,
    requirePin: Boolean = false,
    parental: com.greatest.player.core.parental.ParentalPrefs? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var minutes by remember { mutableStateOf(10) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.guide_remind_title, draft.title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.guide_remind_minutes),
                    style = MaterialTheme.typography.labelSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { value ->
                        FilterChip(
                            selected = minutes == value,
                            onClick = { minutes = value },
                            label = { Text("$value") },
                        )
                    }
                }
                if (requirePin) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text(stringResource(R.string.pin_label)) },
                        singleLine = true,
                    )
                    if (pinError) {
                        Text(stringResource(R.string.pin_wrong_simple), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (requirePin && parental != null && !parental.verify(pinInput)) {
                    pinError = true
                    return@TextButton
                }
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                val reminder = Reminder(
                    id = "rem-${UUID.randomUUID().toString().take(8)}",
                    playlistId = playlistId,
                    tvgId = draft.tvgId,
                    title = draft.title,
                    startAt = draft.startAt,
                    minutesBefore = minutes,
                    channelName = draft.channelName,
                )
                ReminderStore(context).add(reminder)
                ReminderScheduler(context).schedule(reminder.id, reminder.fireAt)
                onDismiss()
            }) { Text(stringResource(R.string.guide_remind_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.guide_remind_cancel)) }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GuideRowView(
    row: GuideLayout.Row,
    hScroll: ScrollState,
    onRecordProgramme: ((
        channelId: Long, name: String, url: String,
        startAt: Long, stopAt: Long, beforeMin: Int, afterMin: Int,
    ) -> Unit)?,
    tvgId: String,
    onRemind: (ReminderDraft) -> Unit,
    onRecordRequest: (RecordDraft) -> Unit,
) {
    val context = LocalContext.current
    val now = System.currentTimeMillis()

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
                                        onRecordRequest(
                                            RecordDraft(
                                                channelId = row.channelId,
                                                name = "${row.channelName} — ${block.title}",
                                                url = row.channelUrl,
                                                startAt = start,
                                                stopAt = stop,
                                            ),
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
                        val start = block.startMs
                        if (start != null && start > now) {
                            Text(
                                text = stringResource(R.string.guide_remind),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    onRemind(
                                        ReminderDraft(
                                            tvgId = tvgId,
                                            title = block.title,
                                            startAt = start,
                                            channelName = row.channelName,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
