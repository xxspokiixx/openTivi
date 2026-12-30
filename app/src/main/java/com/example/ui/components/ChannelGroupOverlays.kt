package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.db.ChannelEntity
import com.example.data.db.TvgProgramEntity
import com.example.data.prefs.ChannelSortOrder
import com.example.data.repo.isMihogarPlaylist
import com.example.ui.ActiveOverlay
import com.example.ui.MainSection
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.theme.LocalTvPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.trackTextInput

@Composable
fun ChannelOptionsSheet(
  channel: ChannelEntity,
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var showRename by remember { mutableStateOf(false) }
  var showAssignEpg by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 440.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg), shape = RoundedCornerShape(12.dp)) {
      Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(channel.displayName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text(stringResource(R.string.channel_options), style = MaterialTheme.typography.bodySmall, color = palette.accentLight)
        HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 6.dp))

        TvSelectableRow(stringResource(R.string.watch), leadingIcon = Icons.Default.PlayArrow, tag = "ch_opt_play") {
          onDismiss(); viewModel.playChannel(channel, goFullscreen = true)
        }
        TvSelectableRow("Add to Multiview", leadingIcon = Icons.Default.GridView, tag = "ch_opt_multiview") {
          onDismiss(); viewModel.startMultiviewFromChannel(channel)
        }
        TvSelectableRow(
          title = stringResource(if (channel.isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites),
          leadingIcon = Icons.Default.Star,
          tag = "ch_opt_fav",
        ) {
          viewModel.toggleChannelFavorite(channel); onDismiss()
        }
        TvSelectableRow(
          title = stringResource(if (channel.isVisible) R.string.hide_channel else R.string.show_channel),
          leadingIcon = Icons.Default.Visibility,
          tag = "ch_opt_hide",
        ) {
          viewModel.setChannelVisible(channel.id, !channel.isVisible); onDismiss()
        }
        TvSelectableRow(
          title = stringResource(if (channel.isBlocked) R.string.unblock_channel else R.string.block_channel),
          leadingIcon = Icons.Default.Block,
          tag = "ch_opt_block",
        ) {
          viewModel.setChannelBlocked(channel.id, !channel.isBlocked); onDismiss()
        }
        TvSelectableRow(stringResource(R.string.edit_channel_name), leadingIcon = Icons.Default.Edit, tag = "ch_opt_rename") {
          showRename = true
        }
        TvSelectableRow(stringResource(R.string.assign_epg), leadingIcon = Icons.Default.Link, tag = "ch_opt_epg") {
          showAssignEpg = true
        }
        TvSwitchRow(
          title = stringResource(R.string.use_external_player),
          checked = channel.useExternalPlayer,
          tag = "ch_opt_ext_switch",
        ) { viewModel.setChannelExternalPlayer(channel.id, it) }
        TvSelectableRow(stringResource(R.string.open_in_external_player), leadingIcon = Icons.AutoMirrored.Filled.OpenInNew, tag = "ch_opt_open_ext") {
          if (!viewModel.playerController.openInExternalPlayer(channel.url, channel.displayName)) {
            viewModel.showStatus("No external players found for this format")
          }
          onDismiss()
        }
        TvSelectableRow(stringResource(R.string.custom_recording), leadingIcon = Icons.Default.FiberManualRecord, tag = "ch_opt_record") {
          viewModel.openOverlay(ActiveOverlay.CustomRecording(channel))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }

  if (showRename) {
    RenameTextDialog(
      title = stringResource(R.string.edit_channel_name),
      initial = channel.customName ?: channel.name,
      resetLabel = stringResource(R.string.reset_channel_name),
      onConfirm = { viewModel.renameChannel(channel.id, it); showRename = false; onDismiss() },
      onReset = { viewModel.renameChannel(channel.id, null); showRename = false; onDismiss() },
      onDismiss = { showRename = false },
    )
  }

  if (showAssignEpg) {
    var filter by remember { mutableStateOf("") }
    Dialog(onDismissRequest = { showAssignEpg = false }) {
      Card(modifier = Modifier.widthIn(max = 440.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(stringResource(R.string.assign_epg), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          OutlinedTextField(value = filter, onValueChange = { filter = it }, label = { Text("XMLTV ID / Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().trackTextInput())
          LazyColumn(modifier = Modifier.height(260.dp)) {
            val matches = uiState.session.allTvgChannels.filter {
              filter.isBlank() || it.displayName.contains(filter, true) || it.xmltvChannelId.contains(filter, true)
            }
            items(matches, key = { it.id }) { tvg ->
              TvSelectableRow(
                title = tvg.displayName.ifBlank { tvg.xmltvChannelId },
                subtitle = tvg.xmltvChannelId,
                tag = "assign_epg_${tvg.id}",
              ) {
                viewModel.assignChannelEpg(channel.id, tvg.xmltvChannelId)
                showAssignEpg = false
                onDismiss()
              }
            }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { showAssignEpg = false }) { Text(stringResource(R.string.cancel), color = palette.textSecondary) }
          }
        }
      }
    }
  }
}

@Composable
fun GroupOptionsSheet(
  groupId: Long,
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val group = uiState.groups.find { it.id == groupId } ?: return
  var showSort by remember { mutableStateOf(false) }
  var showRename by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }
  var showCreateGroup by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 440.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg), shape = RoundedCornerShape(12.dp)) {
      Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(group.customName ?: group.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text(stringResource(R.string.group_options), style = MaterialTheme.typography.bodySmall, color = palette.accentLight)
        HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 6.dp))

        TvSelectableRow(stringResource(R.string.channels_sorting), leadingIcon = Icons.AutoMirrored.Filled.Sort, tag = "grp_opt_sort") { showSort = true }
        TvSelectableRow(stringResource(R.string.reorder_channels), leadingIcon = Icons.Default.Reorder, tag = "grp_opt_reorder") {
          viewModel.setGroupSorting(groupId, ChannelSortOrder.MANUAL)
          viewModel.startReorderMode(groupId)
        }
        TvSelectableRow(stringResource(R.string.copy_channels), leadingIcon = Icons.AutoMirrored.Filled.DriveFileMove, tag = "grp_opt_copy") {
          viewModel.openOverlay(ActiveOverlay.CopyMoveChannels(groupId))
        }
        TvSelectableRow(stringResource(R.string.create_group), leadingIcon = Icons.Default.Add, tag = "grp_opt_create") { showCreateGroup = true }
        TvSelectableRow(
          title = stringResource(if (group.isVisible) R.string.hide_group else R.string.show_group),
          leadingIcon = Icons.Default.Visibility,
          tag = "grp_opt_hide",
        ) { viewModel.setGroupVisible(groupId, !group.isVisible); onDismiss() }
        TvSelectableRow(
          title = stringResource(if (group.isBlocked) R.string.unblock_group else R.string.block_group),
          leadingIcon = Icons.Default.Block,
          tag = "grp_opt_block",
        ) { viewModel.setGroupBlocked(groupId, !group.isBlocked); onDismiss() }
        TvSelectableRow(stringResource(R.string.edit_group_name), leadingIcon = Icons.Default.Edit, tag = "grp_opt_rename") { showRename = true }
        TvSelectableRow(stringResource(R.string.reset_positions), leadingIcon = Icons.Default.RestartAlt, tag = "grp_opt_reset") { showResetConfirm = true }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }

  if (showSort) {
    Dialog(onDismissRequest = { showSort = false }) {
      Card(colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(stringResource(R.string.channels_sorting), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
          ChannelSortOrder.entries.forEach { ord ->
            TvSelectableRow(
              title = ord.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
              selected = group.sorting == ord.id,
              tag = "grp_sort_${ord.id}",
            ) {
              viewModel.setGroupSorting(groupId, ord)
              showSort = false
            }
          }
        }
      }
    }
  }

  if (showRename) {
    RenameTextDialog(
      title = stringResource(R.string.edit_group_name),
      initial = group.customName ?: group.name,
      resetLabel = stringResource(R.string.reset_group_name),
      onConfirm = { viewModel.renameGroup(groupId, it); showRename = false; onDismiss() },
      onReset = { viewModel.renameGroup(groupId, null); showRename = false; onDismiss() },
      onDismiss = { showRename = false },
    )
  }

  if (showCreateGroup) {
    RenameTextDialog(
      title = stringResource(R.string.create_group),
      initial = "",
      resetLabel = null,
      onConfirm = { viewModel.createCustomGroup(it); showCreateGroup = false; onDismiss() },
      onReset = {},
      onDismiss = { showCreateGroup = false },
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text(stringResource(R.string.reset_positions_question)) },
      text = { Text(stringResource(R.string.reset_positions_warning)) },
      confirmButton = {
        TextButton(onClick = { viewModel.resetGroupPositions(groupId); showResetConfirm = false; onDismiss() }) {
          Text(stringResource(R.string.yes), color = palette.accentLight)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }
}

@Composable
fun ManageGroupsDialog(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var newGroupName by remember { mutableStateOf("") }
  val scopedGroups = remember(uiState.groups, uiState.playlists, uiState.session.section) {
    if (uiState.session.section == MainSection.MIHOGAR) {
      val miHogarId = uiState.playlists.firstOrNull { isMihogarPlaylist(it) }?.id
      uiState.groups.filter { it.playlistId == miHogarId }
    } else {
      val excluded = uiState.playlists.filter { isMihogarPlaylist(it) }.map { it.id }.toSet()
      uiState.groups.filter { it.playlistId !in excluded }
    }
  }
  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 520.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.manage_groups), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = newGroupName,
            onValueChange = { newGroupName = it },
            label = { Text(stringResource(R.string.create_group)) },
            singleLine = true,
            modifier = Modifier.weight(1f).trackTextInput(),
          )
          Button(
            onClick = { viewModel.createCustomGroup(newGroupName); newGroupName = "" },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
          ) {
            Text(stringResource(R.string.ok), color = Color.White)
          }
        }
        LazyColumn(modifier = Modifier.height(280.dp)) {
          items(scopedGroups, key = { it.id }) { g ->
            TvSwitchRow(
              title = g.customName ?: g.name,
              checked = g.isVisible,
              tag = "manage_grp_${g.id}",
              onCheckedChange = { viewModel.setGroupVisible(g.id, it) },
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }
}

@Composable
fun CopyMoveChannelsDialog(
  sourceGroupId: Long,
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val sourceChannels = remember(uiState.channels, sourceGroupId) { uiState.channels.filter { it.groupId == sourceGroupId } }
  var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
  val targets = remember(uiState.groups, sourceGroupId) { uiState.groups.filter { it.id != sourceGroupId } }
  var targetGroupId by remember(targets) { mutableStateOf(targets.firstOrNull()?.id ?: -1L) }

  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 520.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.copy_channels), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = { selectedIds = sourceChannels.map { it.id }.toSet() }) { Text(stringResource(R.string.select_all)) }
          TextButton(onClick = { selectedIds = emptySet() }) { Text(stringResource(R.string.unselect_all)) }
        }
        LazyColumn(modifier = Modifier.height(170.dp)) {
          items(sourceChannels, key = { it.id }) { ch ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
              Checkbox(
                checked = ch.id in selectedIds,
                onCheckedChange = { checked ->
                  selectedIds = if (checked) selectedIds + ch.id else selectedIds - ch.id
                },
              )
              Text(ch.displayName, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
        HorizontalDivider(color = palette.dividerStrong)
        Text("Target group:", color = palette.accentLight, style = MaterialTheme.typography.labelLarge)
        LazyColumn(modifier = Modifier.height(120.dp)) {
          items(targets, key = { it.id }) { grp ->
            TvSelectableRow(
              title = grp.customName ?: grp.name,
              selected = targetGroupId == grp.id,
              tag = "copy_target_${grp.id}",
            ) { targetGroupId = grp.id }
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
          Spacer(Modifier.width(6.dp))
          Button(
            onClick = { if (targetGroupId > 0 && selectedIds.isNotEmpty()) viewModel.copyOrMoveChannels(selectedIds, targetGroupId, move = false) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
          ) { Text(stringResource(R.string.copy_channels), color = Color.White) }
          Spacer(Modifier.width(6.dp))
          Button(
            onClick = { if (targetGroupId > 0 && selectedIds.isNotEmpty()) viewModel.copyOrMoveChannels(selectedIds, targetGroupId, move = true) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
          ) { Text(stringResource(R.string.move_channels), color = Color.White) }
        }
      }
    }
  }
}

@Composable
fun CustomRecordingDialog(
  initialChannel: ChannelEntity?,
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val channel = initialChannel ?: uiState.channels.firstOrNull()
  var title by remember { mutableStateOf(channel?.displayName ?: "Recording") }
  var delayMinutes by remember { mutableIntStateOf(0) }
  var durationMinutes by remember { mutableIntStateOf(60) }
  var repeatDaily by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 440.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.custom_recording), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        if (channel == null) {
          Text(stringResource(R.string.no_channels), color = palette.textSecondary)
        } else {
          Text(channel.displayName, color = palette.accentLight, style = MaterialTheme.typography.labelLarge)
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().trackTextInput())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 15, 30, 60).forEach { d ->
              TextButton(onClick = { delayMinutes = d }) {
                Text(if (d == 0) "Now" else "+${d}m", color = if (delayMinutes == d) palette.accentLight else palette.textSecondary)
              }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 120).forEach { dur ->
              TextButton(onClick = { durationMinutes = dur }) {
                Text("${dur}m", color = if (durationMinutes == dur) palette.accentLight else palette.textSecondary)
              }
            }
          }
          TvSwitchRow(title = "Record every episode (repeat daily)", checked = repeatDaily, tag = "rec_repeat_daily") { repeatDaily = it }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
          if (channel != null) {
            Button(
              onClick = {
                val startSec = System.currentTimeMillis() / 1000L + delayMinutes * 60L
                val stopSec = startSec + durationMinutes * 60L
                viewModel.startRecording(channel, title, startSec, stopSec, repeatDaily)
                onDismiss()
              },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            ) { Text(stringResource(R.string.record), color = Color.White) }
          }
        }
      }
    }
  }
}

@Composable
fun ProgramDetailsDialog(
  channel: ChannelEntity,
  program: TvgProgramEntity?,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val fmt = remember { SimpleDateFormat("EEE HH:mm", Locale.getDefault()) }
  Dialog(onDismissRequest = onDismiss) {
    Card(modifier = Modifier.widthIn(max = 460.dp), colors = CardDefaults.cardColors(containerColor = palette.panelBg)) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(channel.displayName, color = palette.accentLight, style = MaterialTheme.typography.labelLarge)
        Text(program?.title ?: stringResource(R.string.no_information), color = palette.textPrimary, style = MaterialTheme.typography.titleLarge)
        if (program != null) {
          Text("${fmt.format(Date(program.startEpochSeconds * 1000L))} - ${fmt.format(Date(program.stopEpochSeconds * 1000L))}", color = palette.textSecondary)
          if (program.description.isNotBlank()) Text(program.description, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { viewModel.playChannel(channel, goFullscreen = true); onDismiss() },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
          ) { Text(stringResource(R.string.watch), color = Color.White) }
          if (program != null) {
            TextButton(onClick = { viewModel.addReminder(channel, program); onDismiss() }) {
              Text(stringResource(R.string.remind), color = palette.accentLight)
            }
          }
          TextButton(onClick = {
            viewModel.startRecording(
              channel,
              program?.title ?: channel.displayName,
              program?.startEpochSeconds ?: (System.currentTimeMillis() / 1000L),
              program?.stopEpochSeconds ?: (System.currentTimeMillis() / 1000L + 3600L),
            )
            onDismiss()
          }) {
            val isPastProgram = program != null &&
              program.stopEpochSeconds < System.currentTimeMillis() / 1000L &&
              (channel.catchupType > 0 || !channel.catchupSource.isNullOrBlank())
            Text(if (isPastProgram) "Save catch-up" else stringResource(R.string.record), color = palette.danger)
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = palette.textSecondary) }
        }
      }
    }
  }
}

@Composable
private fun RenameTextDialog(
  title: String,
  initial: String,
  resetLabel: String?,
  onConfirm: (String) -> Unit,
  onReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTvPalette.current
  var text by remember { mutableStateOf(initial) }
  Dialog(onDismissRequest = onDismiss) {
    Card(
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 440.dp),
    ) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth().trackTextInput())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          if (resetLabel != null) {
            TextButton(onClick = onReset) { Text(resetLabel, color = palette.danger) }
          } else Spacer(Modifier.width(1.dp))
          Row {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            Button(
              onClick = { onConfirm(text) },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            ) { Text(stringResource(R.string.save), color = Color.White) }
          }
        }
      }
    }
  }
}
