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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.guide.GuideActivity
import com.greatest.player.playlists.PlaylistsActivity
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

private enum class SetupMode { M3U, XTREAM }

@Composable
private fun PlaylistScreen(viewModel: PlaylistViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mode by remember { mutableStateOf(SetupMode.M3U) }
    var url by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == SetupMode.M3U,
                        onClick = { mode = SetupMode.M3U },
                        label = { Text("M3U URL") },
                    )
                    FilterChip(
                        selected = mode == SetupMode.XTREAM,
                        onClick = { mode = SetupMode.XTREAM },
                        label = { Text("Xtream Codes") },
                    )
                }

                when (mode) {
                    SetupMode.M3U -> {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text("Playlist URL (M3U)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    SetupMode.XTREAM -> {
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it },
                            label = { Text("Server (e.g. mypanel.tv:8080)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = user,
                            onValueChange = { user = it },
                            label = { Text("Username") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = pass,
                            onValueChange = { pass = it },
                            label = { Text("Password") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            when (mode) {
                                SetupMode.M3U -> viewModel.addPlaylist(url)
                                SetupMode.XTREAM -> viewModel.addXtreamPlaylist(host, user, pass)
                            }
                            url = ""
                            host = ""
                            user = ""
                            pass = ""
                        },
                        enabled = !state.busy && when (mode) {
                            SetupMode.M3U -> url.isNotBlank()
                            SetupMode.XTREAM -> host.isNotBlank() && user.isNotBlank()
                        },
                    ) {
                        Text("Load playlist")
                    }
                    if (state.busy) CircularProgressIndicator()
                }
            }

            state.message?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Channels (${state.channels.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { PlaylistsActivity.start(context) }) {
                        Text("Playlists")
                    }
                    TextButton(onClick = { GuideActivity.start(context) }) {
                        Text("Guide")
                    }
                }
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.channels, key = { it.id }) { channel ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        Text(text = channel.name, style = MaterialTheme.typography.bodyLarge)
                        state.epgNow[channel.tvgId]?.let {
                            Text(
                                text = "Now: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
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
