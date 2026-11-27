package com.greatest.player.tv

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Surface
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.playlists.PlaylistViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TvMainActivity : ComponentActivity() {

    private val viewModel: PlaylistViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                ChannelGrid(viewModel)
            }
        }
    }
}

@Composable
private fun darkColorScheme() = androidx.compose.material3.darkColorScheme()

private enum class SetupMode { M3U, XTREAM }

@Composable
private fun ChannelGrid(viewModel: PlaylistViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mode by remember { mutableStateOf(SetupMode.M3U) }
    var url by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = "Greatest TV", style = MaterialTheme.typography.headlineMedium)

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
                        modifier = Modifier.width(560.dp),
                        singleLine = true,
                    )
                }

                SetupMode.XTREAM -> {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Server (e.g. mypanel.tv:8080)") },
                        modifier = Modifier.width(560.dp),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = user,
                            onValueChange = { user = it },
                            label = { Text("Username") },
                            modifier = Modifier.width(270.dp),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = pass,
                            onValueChange = { pass = it },
                            label = { Text("Password") },
                            modifier = Modifier.width(270.dp),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
        }

        state.message?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Text(
            text = "Channels (${state.channels.size})",
            style = MaterialTheme.typography.titleMedium,
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.channels, key = { it.id }) { channel ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { PlayerActivity.start(context, channel.url, channel.id) },
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                        )
                        state.epgNow[channel.tvgId]?.let {
                            Text(
                                text = "Now: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                        channel.groupName?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
