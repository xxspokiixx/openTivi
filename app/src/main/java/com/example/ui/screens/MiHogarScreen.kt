package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repo.MIHOGAR_LIVE_GROUP
import com.example.data.repo.isMihogarPlaylist
import com.example.ui.GroupSelection
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.trackTextInput

/** TV guide UI, scoped to the Mi Hogar playlist, with a local channel search. */
@Composable
fun MiHogarScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  modifier: Modifier = Modifier,
) {
  var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }

  val playlist = uiState.playlists.firstOrNull { isMihogarPlaylist(it) }
  val groups = remember(uiState.groups, playlist?.id) {
    playlist?.let { p -> uiState.groups.filter { it.playlistId == p.id } }.orEmpty()
  }

  // Start on the XuGar en vivo category once, and recover when a TV (Xtream) category is still selected
  // from the TV section. Later explicit taps on All channels/Favorites stay honored, including after
  // returning from fullscreen (this screen remounts, so the "applied" flag lives in the ViewModel).
  LaunchedEffect(playlist?.id, groups, uiState.session.groupSelection) {
    viewModel.refreshMihogarIfStale()
    if (playlist == null || groups.isEmpty()) return@LaunchedEffect
    val sel = uiState.session.groupSelection
    val foreignGroup = sel is GroupSelection.CustomOrPlaylistGroup && groups.none { it.id == sel.groupId }
    val firstEntry = !viewModel.mihogarDefaultApplied
    if (!firstEntry && !foreignGroup) return@LaunchedEffect
    viewModel.mihogarDefaultApplied = true
    if (firstEntry && !foreignGroup && sel != GroupSelection.AllChannels) return@LaunchedEffect
    val playingGroup = uiState.channels.find { it.id == uiState.session.playingChannelId }
      ?.groupId?.takeIf { gid -> groups.any { it.id == gid } }
    val live = groups.firstOrNull { it.id == playingGroup }
      ?: groups.firstOrNull { it.name == MIHOGAR_LIVE_GROUP }
      ?: groups.minByOrNull { it.positionInPlaylist }
    if (live != null) {
      viewModel.selectGroup(GroupSelection.CustomOrPlaylistGroup(live.id))
    }
  }

  val filteredState = remember(uiState.playlists, uiState.groups, uiState.channels, uiState.session, query) {
    val channels = playlist?.let { p -> uiState.channels.filter { it.playlistId == p.id } }.orEmpty()
      .filter { query.text.isBlank() || it.displayName.contains(query.text.trim(), true) }
    val channelIds = channels.map { it.id }.toSet()
    val selection = uiState.session.groupSelection
    // A search must cover the whole section, not just the currently selected category.
    val effectiveSelection = if (query.text.isNotBlank() ||
      (selection is GroupSelection.CustomOrPlaylistGroup && groups.none { it.id == selection.groupId })
    ) {
      GroupSelection.AllChannels
    } else selection
    uiState.copy(
      playlists = listOfNotNull(playlist),
      channels = channels,
      groups = groups,
      history = uiState.history.filter { it.channelId in channelIds },
      recordings = uiState.recordings.filter { it.channelId in channelIds },
      reminders = uiState.reminders.filter { it.channelId in channelIds },
      session = uiState.session.copy(
        groupSelection = effectiveSelection,
        isGroupsPanelOpen = uiState.session.isGroupsPanelOpen,
      ),
    )
  }

  Column(modifier = modifier) {
    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      singleLine = true,
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
      placeholder = { Text(stringResource(R.string.mihogar_search)) },
      keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
      ),
      trailingIcon = {
        if (query.text.isNotEmpty()) {
          IconButton(onClick = { query = TextFieldValue("") }) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search))
          }
        }
      },
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("mihogar_search").trackTextInput(),
    )
    TvGuideScreen(
      uiState = filteredState,
      viewModel = viewModel,
      onRestoreBackup = {},
      modifier = Modifier.weight(1f),
    )
  }
}
