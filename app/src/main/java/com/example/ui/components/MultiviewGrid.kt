package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.R
import com.example.data.db.ChannelEntity
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.DisplayMode
import com.example.data.prefs.PlayerEngine
import com.example.player.MpvRxController
import com.example.player.VideoPlayerSurface
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing

@Composable
fun MultiviewGrid(
  channelIds: List<Long>,
  channelsById: Map<Long, ChannelEntity>,
  activeSlot: Int,
  enlargedSlot: Int?,
  isLandscape: Boolean,
  showControls: Boolean,
  primaryPlayer: Player?,
  primaryEngine: PlayerEngine,
  mpvController: MpvRxController,
  prefs: AppPreferences,
  primaryDisplayMode: DisplayMode,
  isPrimaryBuffering: Boolean,
  primaryError: String?,
  clockText: String?,
  slotPlayerProvider: (Int) -> Player?,
  onSelectSlot: (Int) -> Unit,
  slotIsPlaying: (Int) -> Boolean,
  onToggleSlotPlay: (Int) -> Unit,
  onToggleEnlarge: (Int) -> Unit,
  onRequestChangeChannel: (Int) -> Unit,
  onPromoteFullscreen: (Int) -> Unit,
  onRemoveSlot: (Int) -> Unit,
  onRequestAddScreen: () -> Unit,
  onExitMultiview: () -> Unit,
  menuVisible: Boolean = false,
  menuFocusIndex: Int = -1,
  onMenuClick: (Int) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val slots = channelIds.indices.toList()
  val gridFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) { runCatching { gridFocus.requestFocus() } }

  Box(modifier = modifier.fillMaxSize().background(palette.videoBlack)) {
    // Invisible anchor: DPAD then reaches the tiles and their action buttons.
    Box(modifier = Modifier.size(1.dp).focusable().focusRequester(gridFocus))
    if (menuVisible) {
      val menuFocus = remember { List(5) { FocusRequester() } }
      LaunchedEffect(menuFocusIndex) {
        if (menuFocusIndex in 0..4) runCatching { menuFocus[menuFocusIndex].requestFocus() }
      }
      Row(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 96.dp)
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("Add screen", "Change channel", "Enlarge screen", "Full screen", "Exit multiview")
          .forEachIndexed { index, label ->
            val selected = index == menuFocusIndex
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) palette.focusHighlight else palette.panelBg)
                .focusRequester(menuFocus[index])
                .tvDpadActivate(selected) { onMenuClick(index) }
                .tvFocusRing(selected, 16.dp)
                .focusable()
                .clickable { onMenuClick(index) }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text(
                label,
                color = if (selected) palette.selectedItemText else Color.White,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
      }
    }
    if (enlargedSlot != null && enlargedSlot in slots) {
      val otherSlots = slots.filter { it != enlargedSlot }
      if (isLandscape) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          MultiviewTile(
            slot = enlargedSlot,
            channel = channelsById[channelIds[enlargedSlot]],
            isActive = activeSlot == enlargedSlot,
            isEnlarged = true,
            showControls = showControls,
            player = if (enlargedSlot == 0) primaryPlayer else slotPlayerProvider(enlargedSlot),
            engine = if (enlargedSlot == 0) primaryEngine else PlayerEngine.EXOPLAYER,
            mpvController = mpvController,
            prefs = prefs,
            displayMode = if (enlargedSlot == 0) primaryDisplayMode else DisplayMode.NORMAL,
            isBuffering = enlargedSlot == 0 && isPrimaryBuffering,
            errorMessage = if (enlargedSlot == 0) primaryError else null,
            clockText = if (enlargedSlot == 0) clockText else null,
            onSelect = { onSelectSlot(enlargedSlot) },
            isPlaying = slotIsPlaying(enlargedSlot),
            onTogglePlay = { onToggleSlotPlay(enlargedSlot) },
            onToggleEnlarge = { onToggleEnlarge(enlargedSlot) },
            onChangeChannel = { onRequestChangeChannel(enlargedSlot) },
            onPromoteFullscreen = { onPromoteFullscreen(enlargedSlot) },
            onRemove = { onRemoveSlot(enlargedSlot) },
            modifier = Modifier.weight(2.3f).fillMaxHeight(),
          )
          Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            otherSlots.forEach { s ->
              MultiviewTile(
                slot = s,
                channel = channelsById[channelIds[s]],
                isActive = activeSlot == s,
                isEnlarged = false,
                showControls = showControls,
                player = if (s == 0) primaryPlayer else slotPlayerProvider(s),
                engine = if (s == 0) primaryEngine else PlayerEngine.EXOPLAYER,
                mpvController = mpvController,
                prefs = prefs,
                displayMode = if (s == 0) primaryDisplayMode else DisplayMode.NORMAL,
                isBuffering = s == 0 && isPrimaryBuffering,
                errorMessage = if (s == 0) primaryError else null,
                clockText = if (s == 0) clockText else null,
                onSelect = { onSelectSlot(s) },
                isPlaying = slotIsPlaying(s),
                onTogglePlay = { onToggleSlotPlay(s) },
                onToggleEnlarge = { onToggleEnlarge(s) },
                onChangeChannel = { onRequestChangeChannel(s) },
                onPromoteFullscreen = { onPromoteFullscreen(s) },
                onRemove = { onRemoveSlot(s) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
              )
            }
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          MultiviewTile(
            slot = enlargedSlot,
            channel = channelsById[channelIds[enlargedSlot]],
            isActive = activeSlot == enlargedSlot,
            isEnlarged = true,
            showControls = showControls,
            player = if (enlargedSlot == 0) primaryPlayer else slotPlayerProvider(enlargedSlot),
            engine = if (enlargedSlot == 0) primaryEngine else PlayerEngine.EXOPLAYER,
            mpvController = mpvController,
            prefs = prefs,
            displayMode = if (enlargedSlot == 0) primaryDisplayMode else DisplayMode.NORMAL,
            isBuffering = enlargedSlot == 0 && isPrimaryBuffering,
            errorMessage = if (enlargedSlot == 0) primaryError else null,
            clockText = if (enlargedSlot == 0) clockText else null,
            onSelect = { onSelectSlot(enlargedSlot) },
            isPlaying = slotIsPlaying(enlargedSlot),
            onTogglePlay = { onToggleSlotPlay(enlargedSlot) },
            onToggleEnlarge = { onToggleEnlarge(enlargedSlot) },
            onChangeChannel = { onRequestChangeChannel(enlargedSlot) },
            onPromoteFullscreen = { onPromoteFullscreen(enlargedSlot) },
            onRemove = { onRemoveSlot(enlargedSlot) },
            modifier = Modifier.weight(2.2f).fillMaxWidth(),
          )
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            otherSlots.forEach { s ->
              MultiviewTile(
                slot = s,
                channel = channelsById[channelIds[s]],
                isActive = activeSlot == s,
                isEnlarged = false,
                showControls = showControls,
                player = if (s == 0) primaryPlayer else slotPlayerProvider(s),
                engine = if (s == 0) primaryEngine else PlayerEngine.EXOPLAYER,
                mpvController = mpvController,
                prefs = prefs,
                displayMode = if (s == 0) primaryDisplayMode else DisplayMode.NORMAL,
                isBuffering = s == 0 && isPrimaryBuffering,
                errorMessage = if (s == 0) primaryError else null,
                clockText = if (s == 0) clockText else null,
                onSelect = { onSelectSlot(s) },
                isPlaying = slotIsPlaying(s),
                onTogglePlay = { onToggleSlotPlay(s) },
                onToggleEnlarge = { onToggleEnlarge(s) },
                onChangeChannel = { onRequestChangeChannel(s) },
                onPromoteFullscreen = { onPromoteFullscreen(s) },
                onRemove = { onRemoveSlot(s) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
            }
          }
        }
      }
    } else {
      val rows: List<List<Int>> = when (slots.size) {
        2 -> if (isLandscape) listOf(listOf(0, 1)) else listOf(listOf(0), listOf(1))
        3 -> if (isLandscape) listOf(listOf(0, 1), listOf(2)) else listOf(listOf(0), listOf(1, 2))
        else -> listOf(slots.take(2), slots.drop(2))
      }
      Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        rows.forEach { rowSlots ->
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            rowSlots.forEach { s ->
              MultiviewTile(
                slot = s,
                channel = channelsById[channelIds[s]],
                isActive = activeSlot == s,
                isEnlarged = false,
                showControls = showControls,
                player = if (s == 0) primaryPlayer else slotPlayerProvider(s),
                engine = if (s == 0) primaryEngine else PlayerEngine.EXOPLAYER,
                mpvController = mpvController,
                prefs = prefs,
                displayMode = if (s == 0) primaryDisplayMode else DisplayMode.NORMAL,
                isBuffering = s == 0 && isPrimaryBuffering,
                errorMessage = if (s == 0) primaryError else null,
                clockText = if (s == 0) clockText else null,
                onSelect = { onSelectSlot(s) },
                isPlaying = slotIsPlaying(s),
                onTogglePlay = { onToggleSlotPlay(s) },
                onToggleEnlarge = { onToggleEnlarge(s) },
                onChangeChannel = { onRequestChangeChannel(s) },
                onPromoteFullscreen = { onPromoteFullscreen(s) },
                onRemove = { onRemoveSlot(s) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
            }
          }
        }
      }
    }

    if (showControls) {
      Surface(
        color = Color.Black.copy(alpha = 0.82f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 56.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (channelIds.size < 4) {
            TextButton(
              onClick = onRequestAddScreen,
              modifier = Modifier.testTag("multiview_add_screen_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = palette.accentLight, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.add_screen), color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
          }
          TextButton(
            onClick = { onRequestChangeChannel(activeSlot) },
            modifier = Modifier.testTag("multiview_change_channel_button"),
          ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.change_channel), color = Color.White, style = MaterialTheme.typography.labelMedium)
          }
          TextButton(
            onClick = { onToggleEnlarge(activeSlot) },
            modifier = Modifier.testTag("multiview_enlarge_button"),
          ) {
            Icon(
              if (enlargedSlot == activeSlot) Icons.Default.FullscreenExit else Icons.Default.ZoomOutMap,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              stringResource(if (enlargedSlot == activeSlot) R.string.reduce_screen else R.string.enlarge_screen),
              color = Color.White,
              style = MaterialTheme.typography.labelMedium,
            )
          }
          TextButton(
            onClick = { onPromoteFullscreen(activeSlot) },
            modifier = Modifier.testTag("multiview_fullscreen_button"),
          ) {
            Icon(Icons.Default.Fullscreen, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.full_screen), color = Color.White, style = MaterialTheme.typography.labelMedium)
          }
          TextButton(
            onClick = onExitMultiview,
            modifier = Modifier.testTag("multiview_exit_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.exit_multiview), color = palette.danger, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MultiviewTile(
  slot: Int,
  channel: ChannelEntity?,
  isActive: Boolean,
  isPlaying: Boolean,
  isEnlarged: Boolean,
  showControls: Boolean,
  player: Player?,
  engine: PlayerEngine,
  mpvController: MpvRxController,
  prefs: AppPreferences,
  displayMode: DisplayMode,
  isBuffering: Boolean,
  errorMessage: String?,
  clockText: String?,
  onSelect: () -> Unit,
  onTogglePlay: () -> Unit,
  onToggleEnlarge: () -> Unit,
  onChangeChannel: () -> Unit,
  onPromoteFullscreen: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  var isFocused by remember { mutableStateOf(false) }
  var menuOpen by remember { mutableStateOf(false) }
  val borderColor = when {
    isFocused -> palette.focusHighlight
    isActive -> palette.accentLight
    else -> palette.dividerStrong
  }

  Box(
    modifier = modifier
      .border(BorderStroke(if (isFocused) 3.dp else if (isActive) 2.5.dp else 1.dp, if (isFocused) Color.White else borderColor))
      .onFocusChanged {
        isFocused = it.isFocused
        if (it.isFocused && !isActive) onSelect()
      }
      .focusable()
      .combinedClickable(
        onClick = { onSelect(); menuOpen = false },
        onLongClick = { menuOpen = !menuOpen },
      )
      .testTag("multiview_tile_$slot"),
  ) {
    VideoPlayerSurface(
      player = player,
      displayMode = displayMode,
      isBuffering = isBuffering,
      errorMessage = errorMessage,
      showBlackScreen = prefs.showBlackScreen,
      clockText = clockText,
      showClockOverlay = slot == 0 && prefs.isPlayerClockEnabled,
      engine = engine,
      mpvController = mpvController,
      prefs = prefs,
      modifier = Modifier.fillMaxSize(),
    )

    Surface(
      color = Color.Black.copy(alpha = 0.68f),
      shape = RoundedCornerShape(6.dp),
      modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        if (isActive) {
          Icon(
            Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = null,
            tint = palette.accentLight,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(4.dp))
        }
        Text(
          text = channel?.displayName ?: "Screen ${slot + 1}",
          color = Color.White,
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (showControls || menuOpen) {
          TvTileIcon(onTogglePlay, "multiview_tile_${slot}_play_pause") {
            Icon(
              if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
          Spacer(Modifier.width(4.dp))
          TvTileIcon(onToggleEnlarge, "multiview_tile_${slot}_enlarge") {
            Icon(
              if (isEnlarged) Icons.Default.FullscreenExit else Icons.Default.ZoomOutMap,
              contentDescription = stringResource(if (isEnlarged) R.string.reduce_screen else R.string.enlarge_screen),
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
          TvTileIcon(onChangeChannel, "multiview_tile_${slot}_change") {
            Icon(
              Icons.Default.SwapHoriz,
              contentDescription = stringResource(R.string.change_channel),
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
          TvTileIcon(onPromoteFullscreen, "multiview_tile_${slot}_fullscreen") {
            Icon(
              Icons.Default.Fullscreen,
              contentDescription = stringResource(R.string.full_screen),
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
          TvTileIcon(onRemove, "multiview_tile_${slot}_remove") {
            Icon(
              Icons.Default.Close,
              contentDescription = stringResource(R.string.remove_screen),
              tint = palette.danger,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TvTileIcon(
  onClick: () -> Unit,
  tag: String,
  content: @Composable () -> Unit,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(22.dp)
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused, 4.dp)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .background(if (focused) palette.focusHighlight else Color.Transparent, RoundedCornerShape(4.dp))
      .testTag(tag),
  ) {
    content()
  }
}
