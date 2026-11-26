package com.greatest.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.playlists.PlaylistViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: PlaylistViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                PlaylistScreen(viewModel)
            }
        }
    }
}

@Composable
private fun PlaylistScreen(viewModel: PlaylistViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Greatest", style = MaterialTheme.typography.headlineMedium)

            if (state.playlists.isEmpty()) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Playlist URL (M3U)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            viewModel.addPlaylist(url)
                            url = ""
                        },
                        enabled = url.isNotBlank() && !state.busy,
                    ) {
                        Text("Load playlist")
                    }
                    if (state.busy) CircularProgressIndicator()
                }
            }

            state.message?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }

            Text(
                text = "Channels (${state.channels.size})",
                style = MaterialTheme.typography.titleMedium,
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.channels, key = { it.id }) { channel ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        Text(text = channel.name, style = MaterialTheme.typography.bodyLarge)
                        channel.groupName?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = { PlayerActivity.start(context, channel.url) }) {
                            Text("Watch")
                        }
                    }
                }
            }
        }
    }
}
