package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import com.example.R
import com.example.data.db.ChannelEntity
import com.example.data.prefs.DisplayMode
import com.example.player.PlaybackUiState
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.screens.StrorrentSubtitlesPanel
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.trackTextInput

enum class FullscreenModal {
  NONE,
  AUDIO_TRACKS,
  VIDEO_TRACKS,
  SUBTITLE_TRACKS,
  DISPLAY_MODE,
  SPEED,
  SLEEP_TIMER,
  MULTIVIEW_ADD_PICKER,
  MULTIVIEW_SWAP_PICKER,
  MPVRX_FILTERS,
  STRORRENT_SUBTITLES,
}

@Composable
fun FullscreenModalHost(
  modal: FullscreenModal,
  swapTargetSlot: Int,
  uiState: TvPlayerScreenState,
  playback: PlaybackUiState,
  allChannels: List<ChannelEntity>,
  viewModel: TvPlayerViewModel,
  onDismiss: () -> Unit,
) {
  if (modal == FullscreenModal.NONE) return
  var pickerQuery by remember { mutableStateOf("") }
  var pickerGroup by remember { mutableStateOf<Long?>(null) }
  val pickerGroups = remember(uiState.groups) {
    uiState.groups.map { it.id to (it.customName?.takeIf { n -> n.isNotBlank() } ?: it.name) }
      .distinctBy { it.first }
  }
  val pickerChannels = remember(pickerQuery, pickerGroup, allChannels) {
    val q = pickerQuery.trim()
    allChannels.filter { ch ->
      (pickerGroup == null || ch.groupId == pickerGroup) &&
        (q.isBlank() || ch.displayName.contains(q, ignoreCase = true))
    }
  }
  if (modal == FullscreenModal.MPVRX_FILTERS) {
    MpvRxFiltersDialog(
      uiState = uiState,
      viewModel = viewModel,
      onDismiss = onDismiss,
    )
    return
  }

  val palette = LocalTvPalette.current
  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier.widthIn(max = 420.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      shape = RoundedCornerShape(12.dp),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val modalTitle = when (modal) {
          FullscreenModal.AUDIO_TRACKS -> stringResource(R.string.audio_tracks)
          FullscreenModal.VIDEO_TRACKS -> stringResource(R.string.video_tracks)
          FullscreenModal.SUBTITLE_TRACKS -> stringResource(R.string.closed_captions)
          FullscreenModal.DISPLAY_MODE -> stringResource(R.string.display_mode)
          FullscreenModal.SPEED -> stringResource(R.string.playback_speed)
          FullscreenModal.SLEEP_TIMER -> stringResource(R.string.sleep_timer)
          FullscreenModal.MULTIVIEW_ADD_PICKER -> stringResource(R.string.add_screen)
          FullscreenModal.MULTIVIEW_SWAP_PICKER -> stringResource(R.string.change_channel)
          FullscreenModal.STRORRENT_SUBTITLES -> stringResource(R.string.strorrent_subtitles)
          FullscreenModal.MPVRX_FILTERS, FullscreenModal.NONE -> ""
        }
        Text(modalTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        HorizontalDivider(color = palette.dividerStrong)

        when (modal) {
          FullscreenModal.AUDIO_TRACKS -> {
            TvSelectableRow(
              title = stringResource(R.string.auto),
              tag = "track_audio_auto",
              onClick = { viewModel.selectTrack(C.TRACK_TYPE_AUDIO, null); onDismiss() },
            )
            playback.audioTracks.forEachIndexed { i, opt ->
              TvSelectableRow(
                title = opt.label,
                selected = opt.isSelected,
                tag = "track_audio_$i",
                onClick = { viewModel.selectTrack(C.TRACK_TYPE_AUDIO, opt); onDismiss() },
              )
            }
          }
          FullscreenModal.VIDEO_TRACKS -> {
            TvSelectableRow(
              title = stringResource(R.string.auto),
              tag = "track_video_auto",
              onClick = { viewModel.selectTrack(C.TRACK_TYPE_VIDEO, null); onDismiss() },
            )
            playback.videoTracks.forEachIndexed { i, opt ->
              TvSelectableRow(
                title = opt.label,
                selected = opt.isSelected,
                tag = "track_video_$i",
                onClick = { viewModel.selectTrack(C.TRACK_TYPE_VIDEO, opt); onDismiss() },
              )
            }
          }
          FullscreenModal.SUBTITLE_TRACKS -> {
            TvSelectableRow(
              title = stringResource(R.string.none),
              tag = "track_sub_none",
              onClick = { viewModel.selectTrack(C.TRACK_TYPE_TEXT, null); onDismiss() },
            )
            playback.subtitleTracks.forEachIndexed { i, opt ->
              TvSelectableRow(
                title = opt.label,
                selected = opt.isSelected,
                tag = "track_sub_$i",
                onClick = { viewModel.selectTrack(C.TRACK_TYPE_TEXT, opt); onDismiss() },
              )
            }
          }
          FullscreenModal.DISPLAY_MODE -> {
            val labels = mapOf(
              DisplayMode.NORMAL to stringResource(R.string.display_normal),
              DisplayMode.FULL to stringResource(R.string.display_full),
              DisplayMode.ZOOM to stringResource(R.string.display_zoom),
              DisplayMode.RATIO_16_9 to stringResource(R.string.display_16_9),
              DisplayMode.RATIO_4_3 to stringResource(R.string.display_4_3),
            )
            DisplayMode.entries.forEach { mode ->
              TvSelectableRow(
                title = labels[mode] ?: mode.name,
                selected = playback.displayMode == mode,
                tag = "display_mode_${mode.name}",
                onClick = { viewModel.setDisplayMode(mode); onDismiss() },
              )
            }
          }
          FullscreenModal.SPEED -> {
            listOf(0.25f, 0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
              TvSelectableRow(
                title = "${spd}x",
                selected = playback.playbackSpeed == spd,
                tag = "speed_$spd",
                onClick = { viewModel.setPlaybackSpeed(spd); onDismiss() },
              )
            }
          }
          FullscreenModal.SLEEP_TIMER -> {
            val options = listOf(
              null to stringResource(R.string.sleep_timer_off),
              10 to stringResource(R.string.sleep_timer_10m),
              30 to stringResource(R.string.sleep_timer_30m),
              60 to stringResource(R.string.sleep_timer_1h),
              120 to stringResource(R.string.sleep_timer_2h),
            )
            options.forEach { (mins, lbl) ->
              TvSelectableRow(
                title = lbl,
                selected = playback.sleepRemainingMinutes == mins,
                tag = "sleep_${mins ?: 0}",
                onClick = { viewModel.setSleepTimer(mins); onDismiss() },
              )
            }
          }
          FullscreenModal.MULTIVIEW_ADD_PICKER, FullscreenModal.MULTIVIEW_SWAP_PICKER -> {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf(null to "All").plus(pickerGroups).forEach { (id, label) ->
                FocusableTvChip(
                  selected = pickerGroup == id,
                  label = label,
                  tag = "multiview_group_${id ?: "all"}",
                  onClick = { pickerGroup = id },
                )
              }
            }
            OutlinedTextField(
              value = pickerQuery,
              onValueChange = { pickerQuery = it },
              label = { Text(stringResource(R.string.search_hint)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("multiview_picker_search").trackTextInput(),
            )
            LazyColumn(modifier = Modifier.height(280.dp)) {
              items(pickerChannels, key = { it.id }) { ch ->
                TvSelectableRow(
                  title = ch.displayName,
                  subtitle = uiState.groups.find { it.id == ch.groupId }?.name,
                  tag = if (modal == FullscreenModal.MULTIVIEW_ADD_PICKER) "multiview_add_ch_${ch.id}" else "multiview_swap_ch_${ch.id}",
                  onClick = {
                    if (modal == FullscreenModal.MULTIVIEW_ADD_PICKER) viewModel.addMultiviewScreen(ch)
                    else viewModel.changeMultiviewSlotChannel(swapTargetSlot, ch)
                    onDismiss()
                  },
                )
              }
            }
          }
          FullscreenModal.STRORRENT_SUBTITLES -> {
            StrorrentSubtitlesPanel(viewModel = viewModel, onDismiss = onDismiss)
          }
          FullscreenModal.MPVRX_FILTERS, FullscreenModal.NONE -> Unit
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss, modifier = Modifier.testTag("modal_close_button")) {
            Text(stringResource(R.string.close), color = palette.textSecondary)
          }
        }
      }
    }
  }
}
