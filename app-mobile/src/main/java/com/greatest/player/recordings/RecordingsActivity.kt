package com.greatest.player.recordings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.greatest.player.R
import com.greatest.player.core.data.db.RecordingEntity
import com.greatest.player.core.data.db.RecordingStatus
import com.greatest.player.core.playlists.PlaylistViewModel
import com.greatest.player.ui.GreatestTheme
import dagger.hilt.android.AndroidEntryPoint
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

/** Recording list: status, schedule time and cancel/delete actions (S1 v0.3). */
@AndroidEntryPoint
class RecordingsActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: com.greatest.player.core.theme.ThemePrefs

    private val viewModel: PlaylistViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GreatestTheme(themePrefs) {
                RecordingsScreen(
                    viewModel = viewModel,
                    onClose = { finish() },
                )
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, RecordingsActivity::class.java))
        }
    }
}

@Composable
private fun RecordingsScreen(viewModel: PlaylistViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var pendingDelete by remember { mutableStateOf<RecordingEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
    ) {
        Row {
            Text(
                text = stringResource(R.string.recordings_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).padding(bottom = 12.dp),
            )
            TextButton(onClick = onClose) { Text(stringResource(R.string.common_close)) }
        }

        if (state.recordings.isEmpty()) {
            Text(
                text = stringResource(R.string.recordings_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(state.recordings, key = { it.id }) { recording ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recording.name,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = recordingSubtitle(recording),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (recording.status == RecordingStatus.SCHEDULED ||
                            recording.status == RecordingStatus.RECORDING
                        ) {
                            TextButton(onClick = { viewModel.cancelRecording(recording.id) }) {
                                Text(stringResource(R.string.guide_remind_cancel))
                            }
                        }
                        IconButton(onClick = { pendingDelete = recording }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(
                                    R.string.recordings_delete_cd,
                                    recording.name,
                                ),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { recording ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.recordings_delete_title)) },
            text = {
                Text(stringResource(R.string.recordings_delete_text, recording.name))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRecording(recording.id)
                    pendingDelete = null
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.guide_remind_cancel))
                }
            },
        )
    }
}

private fun recordingSubtitle(recording: RecordingEntity): String {
    val start = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        .format(Date(recording.startAt))
    val durationMin = recording.durationMs / 60_000
    return "$start · ${durationMin} min · ${recording.status}"
}
