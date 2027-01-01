package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.RecordingEntity
import com.example.data.db.TvgProgramEntity
import com.example.data.prefs.ChannelSortOrder
import com.example.player.MpvRxController
import com.example.player.VideoPlayerSurface
import com.example.ui.ActiveOverlay
import com.example.ui.GroupSelection
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.theme.FocusableTvChip
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvGuideScreen(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  onRestoreBackup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val prefs = uiState.prefs
  val session = uiState.session
  val nowSec by viewModel.clockSeconds.collectAsStateWithLifecycle()

  if (uiState.playlists.isEmpty()) {
    if (session.playlistsLoaded) {
      EmptyPlaylistsHero(
        onAddPlaylist = { viewModel.openOverlay(ActiveOverlay.AddPlaylistWizard) },
        onRestoreBackup = onRestoreBackup,
        modifier = modifier,
      )
    } else {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          CircularProgressIndicator(color = palette.accent)
          Text("Loading playlists and catalog...", color = palette.textSecondary)
        }
      }
    }
    return
  }

  val visibleChannels = remember(
    uiState.channels,
    uiState.groups,
    uiState.history,
    session.groupSelection,
    prefs.globalChannelSorting,
    prefs.showFavoriteChannelsFirst,
    prefs.showChannelsFromHiddenGroups,
  ) {
    filterAndSortChannels(uiState)
  }

  val focusedChannel = remember(visibleChannels, session.selectedChannelId, session.playingChannelId) {
    visibleChannels.find { it.id == session.selectedChannelId }
      ?: visibleChannels.find { it.id == session.playingChannelId }
      ?: visibleChannels.firstOrNull()
  }

  val focusedPrograms = remember(focusedChannel, uiState.programsByChannelXmlId, uiState.epgMatchByChannelId) {
    val key = com.example.data.repo.epgKeyFor(focusedChannel, uiState.epgMatchByChannelId)
    if (key.isNullOrBlank()) emptyList() else uiState.programsByChannelXmlId[key].orEmpty()
  }

  val currentFocusedProgram = focusedPrograms.find {
    it.startEpochSeconds <= nowSec && nowSec < it.stopEpochSeconds
  }

  val activeRecording = uiState.recordings.find { rec ->
    rec.channelId == focusedChannel?.id &&
      (rec.status == "RECORDING" || rec.status == "SCHEDULED") &&
      (currentFocusedProgram == null || rec.programTitle == currentFocusedProgram.title)
  }

  val currentGroupLabel = when (val sel = session.groupSelection) {
    GroupSelection.AllChannels -> stringResource(R.string.all_channels)
    GroupSelection.Favorites -> stringResource(R.string.favorites)
    GroupSelection.History -> stringResource(R.string.history)
    is GroupSelection.CustomOrPlaylistGroup -> {
      val g = uiState.groups.find { it.id == sel.groupId }
      g?.customName?.takeIf { it.isNotBlank() } ?: g?.name ?: stringResource(R.string.all_channels)
    }
  }

  val player = remember(session.playingChannelId, prefs.bufferSize, prefs.videoDecoder) {
    if (session.playingChannelId > 0L) viewModel.playerController.getOrCreatePlayer(prefs) else null
  }

  val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
  val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

  // Timeline base anchored around today + dayOffset
  val timelineStartSec = remember(session.epgDayOffset, nowSec / 1800L) {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowSec * 1000L
    cal.add(Calendar.DAY_OF_YEAR, session.epgDayOffset)
    cal.set(Calendar.MINUTE, if (cal.get(Calendar.MINUTE) >= 30) 30 else 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.timeInMillis / 1000L - 1800L // start 30m earlier so current window is visible
  }
  val slotCount = 12 // 6 hours in 30-min intervals
  val slotWidthDp: Dp = 156.dp
  val gridScrollState = rememberScrollState()
  val guideDensity = LocalDensity.current
  val channelListState = rememberLazyListState()
  var fastScrollStep by remember { mutableStateOf(1) }
  // Returning from fullscreen restarts this screen: open the guide on the current channel.
  val currentChannelId = remember(session.playingChannelId, session.selectedChannelId, visibleChannels) {
    val playing = session.playingChannelId
    when {
      playing > 0L && visibleChannels.any { it.id == playing } -> playing
      session.selectedChannelId > 0L && visibleChannels.any { it.id == session.selectedChannelId } ->
        session.selectedChannelId
      else -> -1L
    }
  }
  val currentChannelIndex = remember(visibleChannels, currentChannelId) {
    if (currentChannelId > 0L) visibleChannels.indexOfFirst { it.id == currentChannelId } else -1
  }
  val currentChannelFocus = remember { FocusRequester() }
  var didInitialGuideScroll by remember { mutableStateOf(false) }
  LaunchedEffect(visibleChannels, currentChannelIndex) {
    if (didInitialGuideScroll || currentChannelIndex < 0) return@LaunchedEffect
    didInitialGuideScroll = true
    channelListState.scrollToItem(currentChannelIndex)
    delay(80L)
    runCatching { currentChannelFocus.requestFocus() }
  }
  LaunchedEffect(Unit) {
    viewModel.remoteUiEvents.collect { action ->
      if (action == com.example.data.prefs.RemoteAction.SCROLL_TO_NEXT_PROGRAMS) {
        val stepPx = with(guideDensity) { (slotWidthDp * 4).toPx().toInt() }
        gridScrollState.animateScrollTo((gridScrollState.value + stepPx).coerceAtMost(gridScrollState.maxValue))
      }
    }
  }
  LaunchedEffect(Unit) {
    viewModel.holdScrollEvents.collect { event ->
      val (dir, step) = event
      fastScrollStep = step
      val target = (channelListState.firstVisibleItemIndex + dir * step)
        .coerceIn(0, (visibleChannels.size - 1).coerceAtLeast(0))
      channelListState.animateScrollToItem(target)
    }
  }
  LaunchedEffect(fastScrollStep) {
    if (fastScrollStep > 1) {
      delay(700L)
      fastScrollStep = 1
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(palette.windowBg),
  ) {
    val isWide = maxWidth >= 700.dp
    if (fastScrollStep > 1) {
      Text(
        "×$fastScrollStep",
        color = palette.accentLight,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
      )
    }

    Row(modifier = Modifier.fillMaxSize()) {
      // Slide-in Groups Sidebar
      AnimatedVisibility(visible = session.isGroupsPanelOpen) {
        GroupsSidebarPanel(
          uiState = uiState,
          onSelectGroup = { viewModel.selectGroup(it) },
          onOpenGroupOptions = { viewModel.openGroupOptions(it) },
          onManageGroups = { viewModel.openOverlay(ActiveOverlay.ManageGroups) },
          onClose = { viewModel.setGroupsPanelOpen(false) },
        )
      }

      Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
        // Top Preview + Details Section
        if (isWide) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(148.dp)
              .background(palette.panelBg)
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            PreviewPlayerCard(
              player = player,
              mpvController = viewModel.playerController.mpvController,
              uiState = uiState,
              playingChannel = uiState.channels.find { it.id == session.playingChannelId },
              onToggleFullscreen = { viewModel.setFullscreen(true) },
              onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
              modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(16f / 9f),
            )
            ProgramDetailsSummaryCard(
              channel = focusedChannel,
              program = currentFocusedProgram,
              groupName = currentGroupLabel,
              nowSec = nowSec,
              hasReminder = currentFocusedProgram != null && uiState.reminders.any {
                it.channelId == focusedChannel?.id && it.programStartSeconds == currentFocusedProgram.startEpochSeconds
              },
              activeRecording = activeRecording,
              onWatch = { focusedChannel?.let { viewModel.playChannel(it, goFullscreen = true) } },
              onToggleFavorite = { focusedChannel?.let { viewModel.toggleChannelFavorite(it) } },
              onToggleReminder = {
                if (focusedChannel != null && currentFocusedProgram != null) {
                  val existing = uiState.reminders.find {
                    it.channelId == focusedChannel.id && it.programStartSeconds == currentFocusedProgram.startEpochSeconds
                  }
                  if (existing != null) viewModel.deleteReminder(existing.id)
                  else viewModel.addReminder(focusedChannel, currentFocusedProgram)
                }
              },
              onRecord = {
                val running = activeRecording
                if (running != null) {
                  viewModel.stopOrDeleteRecording(running)
                } else {
                  focusedChannel?.let { ch ->
                    viewModel.startRecording(
                      channel = ch,
                      programTitle = currentFocusedProgram?.title ?: ch.displayName,
                      startSec = currentFocusedProgram?.startEpochSeconds ?: (System.currentTimeMillis() / 1000L),
                      stopSec = currentFocusedProgram?.stopEpochSeconds ?: (System.currentTimeMillis() / 1000L + 3600L),
                    )
                  }
                }
              },
              onChannelOptions = { focusedChannel?.let { viewModel.openChannelOptions(it.id) } },
              modifier = Modifier.weight(1f).fillMaxHeight(),
              inlineActions = true,
            )
          }
        } else {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(palette.panelBg)
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PreviewPlayerCard(
              player = player,
              mpvController = viewModel.playerController.mpvController,
              uiState = uiState,
              playingChannel = uiState.channels.find { it.id == session.playingChannelId },
              onToggleFullscreen = { viewModel.setFullscreen(true) },
              onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
              modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            )
            ProgramDetailsSummaryCard(
              channel = focusedChannel,
              program = currentFocusedProgram,
              groupName = currentGroupLabel,
              nowSec = nowSec,
              hasReminder = currentFocusedProgram != null && uiState.reminders.any {
                it.channelId == focusedChannel?.id && it.programStartSeconds == currentFocusedProgram.startEpochSeconds
              },
              activeRecording = activeRecording,
              onWatch = { focusedChannel?.let { viewModel.playChannel(it, goFullscreen = true) } },
              onToggleFavorite = { focusedChannel?.let { viewModel.toggleChannelFavorite(it) } },
              onToggleReminder = {
                if (focusedChannel != null && currentFocusedProgram != null) {
                  val existing = uiState.reminders.find {
                    it.channelId == focusedChannel.id && it.programStartSeconds == currentFocusedProgram.startEpochSeconds
                  }
                  if (existing != null) viewModel.deleteReminder(existing.id)
                  else viewModel.addReminder(focusedChannel, currentFocusedProgram)
                }
              },
              onRecord = {
                val running = activeRecording
                if (running != null) {
                  viewModel.stopOrDeleteRecording(running)
                } else {
                  focusedChannel?.let { ch ->
                    viewModel.startRecording(
                      channel = ch,
                      programTitle = currentFocusedProgram?.title ?: ch.displayName,
                      startSec = currentFocusedProgram?.startEpochSeconds ?: (System.currentTimeMillis() / 1000L),
                      stopSec = currentFocusedProgram?.stopEpochSeconds ?: (System.currentTimeMillis() / 1000L + 3600L),
                    )
                  }
                }
              },
              onChannelOptions = { focusedChannel?.let { viewModel.openChannelOptions(it.id) } },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        HorizontalDivider(color = palette.dividerStrong)

        // Group + Day Controls Toolbar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(palette.panelHeaderBg)
            .padding(horizontal = 10.dp, vertical = 1.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { viewModel.toggleGroupsPanel() },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("toggle_groups_button"),
            ) {
              Icon(Icons.Default.Menu, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(currentGroupLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (session.groupSelection is GroupSelection.CustomOrPlaylistGroup) {
              IconButton(
                onClick = { viewModel.openGroupOptions(session.groupSelection.groupId) },
                modifier = Modifier.testTag("group_options_button"),
              ) {
                Icon(
                  Icons.Default.Tune,
                  contentDescription = stringResource(R.string.group_options),
                  tint = palette.textSecondary,
                )
              }
            }
            if (session.reorderModeGroupId != null) {
              Button(
                onClick = { viewModel.startReorderMode(null) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.testTag("finish_reorder_button"),
              ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.ok))
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val activeCal = Calendar.getInstance().apply {
              timeInMillis = nowSec * 1000L
              add(Calendar.DAY_OF_YEAR, session.epgDayOffset)
            }
            Text(
              text = dateFmt.format(activeCal.time),
              color = palette.activeDateText,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(end = 6.dp),
            )
            DayFilterChip(stringResource(R.string.yesterday), session.epgDayOffset == -1) { viewModel.shiftEpgDay(-1) }
            DayFilterChip(stringResource(R.string.today), session.epgDayOffset == 0) { viewModel.shiftEpgDay(0) }
            DayFilterChip(stringResource(R.string.tomorrow), session.epgDayOffset == 1) { viewModel.shiftEpgDay(1) }
          }
        }

        // Timeline Header Row
        val channelColWidth = if (isWide) 300.dp else 210.dp
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(palette.panelBg)
            .padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .width(channelColWidth)
              .padding(horizontal = 12.dp),
          ) {
            Text(
              text = "${visibleChannels.size} ${stringResource(R.string.channels_section)}",
              color = palette.textSecondary,
              style = MaterialTheme.typography.labelSmall,
            )
          }
          Row(
            modifier = Modifier
              .weight(1f)
              .horizontalScroll(gridScrollState),
          ) {
            repeat(slotCount) { idx ->
              val slotEpoch = timelineStartSec + idx * 1800L
              val isNowSlot = session.epgDayOffset == 0 &&
                slotEpoch <= nowSec && nowSec < slotEpoch + 1800L
              Box(
                modifier = Modifier
                  .width(slotWidthDp)
                  .padding(horizontal = 8.dp),
              ) {
                Text(
                  text = if (isNowSlot) stringResource(R.string.now).uppercase() else timeFmt.format(Date(slotEpoch * 1000L)),
                  color = if (isNowSlot) palette.accentLight else palette.textSecondary,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (isNowSlot) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }
        }
        HorizontalDivider(color = palette.dividerStrong)

        // Channels & Programs Grid
        if (visibleChannels.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(stringResource(R.string.no_channels), color = palette.textPrimary)
              Text("Try another group or refresh playlists", color = palette.textSecondary)
              TextButton(onClick = { viewModel.updateAllPlaylists() }) {
                Text("Update playlists")
              }
            }
          }
        } else {
          LazyColumn(
            state = channelListState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          ) {
            itemsIndexed(visibleChannels, key = { _, c -> c.id }) { index, channel ->
              val isPlaying = channel.id == session.playingChannelId
              val isSelected = channel.id == session.selectedChannelId
              val epgKey = com.example.data.repo.epgKeyFor(channel, uiState.epgMatchByChannelId).orEmpty()
              val allChannelProgs = uiState.programsByChannelXmlId[epgKey].orEmpty()
              val timelineEndSec = timelineStartSec + slotCount * 1800L
              val windowProgs = allChannelProgs.filter {
                it.stopEpochSeconds > timelineStartSec && it.startEpochSeconds < timelineEndSec
              }

              var rowFocused by remember { mutableStateOf(false) }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(
                    when {
                      rowFocused -> palette.focusHighlight
                      isPlaying && prefs.highlightCurrentChannelInColor -> palette.accentTranslucent.copy(alpha = 0.25f)
                      isSelected -> palette.selectedItemBg.copy(alpha = 0.92f)
                      else -> Color.Transparent
                    },
                  )
                  .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Channel Info Cell
                Row(
                  modifier = Modifier
                    .width(channelColWidth)
                    .minimumInteractiveComponentSize()
                    .then(
                      if (channel.id == currentChannelId) Modifier.focusRequester(currentChannelFocus) else Modifier,
                    )
                    .tvDpadActivate(rowFocused) {
                      if (isPlaying) viewModel.setFullscreen(true)
                      else {
                        viewModel.focusChannel(channel)
                        viewModel.playChannel(channel, goFullscreen = !prefs.stayOnTvGuideInPreview)
                      }
                    }
                    .tvFocusRing(rowFocused, 6.dp)
                    .onFocusChanged { rowFocused = it.isFocused }
                    .focusable()
                    .combinedClickable(
                      onClick = {
                        if (isPlaying) {
                          viewModel.setFullscreen(true)
                        } else {
                          viewModel.focusChannel(channel)
                          viewModel.playChannel(channel, goFullscreen = !prefs.stayOnTvGuideInPreview)
                        }
                      },
                      onLongClick = { viewModel.openChannelOptions(channel.id) },
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics { role = Role.Button }
                    .testTag("channel_row_${channel.id}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (prefs.showChannelNumbers && channel.tvgChNo > 0) {
                    Text(
                      text = channel.tvgChNo.toString(),
                      color = if (rowFocused || isSelected) palette.selectedItemText else if (isPlaying) palette.accentLight else palette.textSecondary,
                      style = MaterialTheme.typography.labelMedium,
                      modifier = Modifier.width(28.dp),
                    )
                  }
                  ChannelLogoThumb(logoUrl = channel.logo, title = channel.displayName)
                  if (prefs.showChannelNames) {
                    val singleLineName = !prefs.twoLineChannelTitles
                    Text(
                      text = channel.displayName,
                      color = if (rowFocused || isSelected) palette.selectedItemText else if (isPlaying && prefs.highlightCurrentChannelInColor) palette.accentLight else palette.textPrimary,
                      style = MaterialTheme.typography.bodyMedium,
                      maxLines = if (prefs.twoLineChannelTitles) 2 else 1,
                      softWrap = !singleLineName,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier
                        .weight(1f)
                        .then(
                          if (singleLineName && rowFocused) {
                            Modifier.basicMarquee(
                              iterations = Int.MAX_VALUE,
                              initialDelayMillis = 800,
                              repeatDelayMillis = 1200,
                              velocity = 40.dp,
                            )
                          } else Modifier,
                        ),
                    )
                  } else {
                    Spacer(Modifier.weight(1f))
                  }
                  if (channel.isFavorite) {
                    Icon(
                      Icons.Default.Star,
                      contentDescription = null,
                      tint = palette.warning,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                  if (channel.isBlocked) {
                    Icon(
                      Icons.Default.Lock,
                      contentDescription = null,
                      tint = palette.textSecondary,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                  if (session.reorderModeGroupId != null) {
                    Row {
                      IconButton(
                        onClick = {
                          if (index > 0) viewModel.moveChannelInGroup(channel, visibleChannels[index - 1])
                        },
                        enabled = index > 0,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                      }
                      IconButton(
                        onClick = {
                          if (index < visibleChannels.lastIndex) viewModel.moveChannelInGroup(channel, visibleChannels[index + 1])
                        },
                        enabled = index < visibleChannels.lastIndex,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                      }
                    }
                  } else {
                    IconButton(
                      onClick = { viewModel.openChannelOptions(channel.id) },
                      modifier = Modifier
                        .size(30.dp)
                        .testTag("channel_menu_${channel.id}"),
                    ) {
                      Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.channel_options),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }

                // Programs Timeline Cells
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(gridScrollState),
                ) {
                  if (windowProgs.isEmpty()) {
                    var emptyFocused by remember { mutableStateOf(false) }
                    Box(
                      modifier = Modifier
                        .width(slotWidthDp * 3)
                        .height(52.dp)
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(palette.panelBg.copy(alpha = 0.65f))
                        .tvDpadActivate(emptyFocused) {
                          viewModel.focusChannel(channel)
                          viewModel.openOverlay(ActiveOverlay.ProgramDetails(channel, null))
                        }
                        .tvFocusRing(emptyFocused, 4.dp)
                        .onFocusChanged { emptyFocused = it.isFocused }
                        .focusable()
                        .clickable {
                          viewModel.focusChannel(channel)
                          viewModel.openOverlay(ActiveOverlay.ProgramDetails(channel, null))
                        }
                        .padding(horizontal = 10.dp),
                      contentAlignment = Alignment.CenterStart,
                    ) {
                      Text(
                        text = stringResource(R.string.no_information),
                        color = palette.textDisabled,
                        style = MaterialTheme.typography.bodySmall,
                      )
                    }
                  } else {
                    windowProgs.forEach { prog ->
                      val clampedStart = prog.startEpochSeconds.coerceAtLeast(timelineStartSec)
                      val clampedStop = prog.stopEpochSeconds.coerceAtMost(timelineEndSec)
                      val mins = ((clampedStop - clampedStart) / 60f).coerceAtLeast(15f)
                      val widthDp = (slotWidthDp.value * (mins / 30f)).dp.coerceAtLeast(88.dp)
                      val isLive = prog.startEpochSeconds <= nowSec &&
                        nowSec < prog.stopEpochSeconds
                      val isPast = prog.stopEpochSeconds <= nowSec
                      val progress = if (isLive && prog.stopEpochSeconds > prog.startEpochSeconds) {
                        ((nowSec - prog.startEpochSeconds).toFloat() /
                          (prog.stopEpochSeconds - prog.startEpochSeconds).toFloat()).coerceIn(0f, 1f)
                      } else 0f

                      var progFocused by remember { mutableStateOf(false) }
                      val openProgram = {
                        viewModel.focusChannel(channel)
                        viewModel.openOverlay(ActiveOverlay.ProgramDetails(channel, prog))
                      }
                      Column(
                        modifier = Modifier
                          .width(widthDp)
                          .height(52.dp)
                          .padding(horizontal = 2.dp, vertical = 2.dp)
                          .clip(RoundedCornerShape(4.dp))
                          .background(
                            when {
                              isLive && prefs.highlightCurrentPrograms -> palette.activeProgramBg
                              else -> palette.panelBg
                            },
                          )
                          .alpha(if (isPast && prefs.dimPastProgramsInChannelsList) 0.55f else 1f)
                          .tvDpadActivate(progFocused, openProgram)
                          .tvFocusRing(progFocused, 4.dp)
                          .onFocusChanged { progFocused = it.isFocused }
                          .focusable()
                          .clickable(onClick = openProgram)
                          .padding(horizontal = 8.dp, vertical = 4.dp)
                          .testTag("program_cell_${prog.id}"),
                        verticalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          if (prefs.showCatchupIconInChannelsList && channel.catchupType > 0 && isPast) {
                            Icon(
                              Icons.Default.Replay,
                              contentDescription = stringResource(R.string.catchup),
                              tint = palette.accentLight,
                              modifier = Modifier.size(12.dp),
                            )
                          }
                          Text(
                            text = prog.title,
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isLive) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = if (prefs.twoLineProgramTitles) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                          )
                        }
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Text(
                            text = "${timeFmt.format(Date(prog.startEpochSeconds * 1000L))} - ${timeFmt.format(Date(prog.stopEpochSeconds * 1000L))}",
                            color = palette.textSecondary,
                            style = MaterialTheme.typography.labelSmall,
                          )
                        }
                        if (isLive && prefs.highlightProgressOnly) {
                          LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                              .fillMaxWidth()
                              .height(2.dp),
                            color = palette.accent,
                            trackColor = palette.dividerStrong,
                          )
                        }
                      }
                    }
                  }
                }
              }
              HorizontalDivider(color = palette.divider)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyPlaylistsHero(
  onAddPlaylist: () -> Unit,
  onRestoreBackup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(palette.windowBg)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 520.dp),
      colors = CardDefaults.cardColors(containerColor = palette.panelBg),
      shape = RoundedCornerShape(14.dp),
    ) {
      Column(
        modifier = Modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.brandDark),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Default.LiveTv,
            contentDescription = null,
            tint = palette.accentLight,
            modifier = Modifier.size(36.dp),
          )
        }
        Text(
          text = stringResource(R.string.empty_playlists_title),
          style = MaterialTheme.typography.headlineSmall,
          color = palette.textPrimary,
        )
        Text(
          text = stringResource(R.string.empty_playlists_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = palette.textSecondary,
        )
        Surface(
          color = palette.panelHeaderBg,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.disclaimer_no_content),
            style = MaterialTheme.typography.bodySmall,
            color = palette.accentLight,
            modifier = Modifier.padding(12.dp),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onAddPlaylist,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("empty_add_playlist_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.add_playlist), color = Color.White)
          }
          OutlinedButton(
            onClick = onRestoreBackup,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("empty_restore_backup_button"),
          ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.restore_data))
          }
        }
      }
    }
  }
}

@Composable
private fun GroupsSidebarPanel(
  uiState: TvPlayerScreenState,
  onSelectGroup: (GroupSelection) -> Unit,
  onOpenGroupOptions: (Long) -> Unit,
  onManageGroups: () -> Unit,
  onClose: () -> Unit,
) {
  val palette = LocalTvPalette.current
  val prefs = uiState.prefs
  val session = uiState.session
  val groups = remember(uiState.groups, uiState.playlists, prefs.showChannelsFromHiddenGroups) {
    val playlistIds = uiState.playlists.map { it.id }.toSet()
    uiState.groups.filter {
      it.playlistId in playlistIds && (prefs.showChannelsFromHiddenGroups || it.isVisible)
    }
  }
  val focusManager = LocalFocusManager.current
  val firstRowFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(150)
    focusManager.clearFocus()
    runCatching { firstRowFocus.requestFocus() }
  }

  Column(
    modifier = Modifier
      .width(248.dp)
      .fillMaxHeight()
      .background(palette.panelBg)
      .border(1.dp, palette.dividerStrong),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(palette.panelHeaderBg)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.appearance_groups),
        style = MaterialTheme.typography.titleMedium,
        color = palette.textPrimary,
      )
      IconButton(onClick = onManageGroups, modifier = Modifier.testTag("manage_groups_button")) {
        Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.manage_groups), tint = palette.accentLight)
      }
    }

    LazyColumn(modifier = Modifier.weight(1f)) {
      if (prefs.showFavorites) {
        item {
          GroupSidebarRow(
            title = stringResource(R.string.favorites),
            selected = session.groupSelection == GroupSelection.Favorites,
            isBlocked = false,
            tag = "group_favorites",
            onClick = { onSelectGroup(GroupSelection.Favorites) },
            onOptions = null,
          )
        }
      }
      if (prefs.showAllChannels) {
        item {
          GroupSidebarRow(
            title = stringResource(R.string.all_channels),
            selected = session.groupSelection == GroupSelection.AllChannels,
            isBlocked = false,
            tag = "group_all_channels",
            focusRequester = firstRowFocus,
            onClick = { onSelectGroup(GroupSelection.AllChannels) },
            onOptions = null,
          )
        }
      }
      if (prefs.showHistoryButton) {
        item {
          GroupSidebarRow(
            title = stringResource(R.string.history),
            selected = session.groupSelection == GroupSelection.History,
            isBlocked = false,
            tag = "group_history",
            onClick = { onSelectGroup(GroupSelection.History) },
            onOptions = null,
          )
        }
      }
      item { HorizontalDivider(color = palette.dividerStrong, modifier = Modifier.padding(vertical = 4.dp)) }

      items(groups, key = { it.id }) { grp ->
        val label = grp.customName?.takeIf { it.isNotBlank() } ?: grp.name
        GroupSidebarRow(
          title = label,
          selected = session.groupSelection == GroupSelection.CustomOrPlaylistGroup(grp.id),
          isBlocked = grp.isBlocked,
          tag = "group_row_${grp.id}",
          onClick = { onSelectGroup(GroupSelection.CustomOrPlaylistGroup(grp.id)) },
          onOptions = { onOpenGroupOptions(grp.id) },
        )
      }
    }

    TextButton(
      onClick = onClose,
      modifier = Modifier.fillMaxWidth().testTag("close_groups_button"),
    ) {
      Text(stringResource(R.string.close), color = palette.textSecondary)
    }
  }
}

@Composable
private fun GroupSidebarRow(
  title: String,
  selected: Boolean,
  isBlocked: Boolean,
  tag: String,
  onClick: () -> Unit,
  onOptions: (() -> Unit)?,
  focusRequester: FocusRequester? = null,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  val bg = if (focused) palette.focusHighlight else if (selected) palette.selectedItemBg else Color.Transparent
  val fg = if (focused || selected) palette.selectedItemText else palette.textPrimary
  val requester = focusRequester ?: FocusRequester()

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .background(bg)
      .tvDpadActivate(focused, onClick)
      .tvFocusRing(focused)
      .focusRequester(requester)
      .onFocusChanged { focused = it.isFocused }
      .focusable()
      .clickable { onClick() }
      .padding(horizontal = 14.dp, vertical = 10.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      color = fg,
      style = MaterialTheme.typography.bodyMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (isBlocked) {
      Icon(Icons.Default.Lock, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
    }
    if (onOptions != null) {
      IconButton(onClick = onOptions, modifier = Modifier.size(28.dp)) {
        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.group_options), tint = fg, modifier = Modifier.size(16.dp))
      }
    }
  }
}

@Composable
private fun PreviewPlayerCard(
  player: androidx.media3.common.Player?,
  mpvController: MpvRxController,
  uiState: TvPlayerScreenState,
  playingChannel: ChannelEntity?,
  onToggleFullscreen: () -> Unit,
  onTogglePlayPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val playback = uiState.playback
  val clockFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(palette.videoBlack)
      .border(1.dp, palette.dividerStrong, RoundedCornerShape(8.dp))
      .clickable { if (playingChannel != null) onToggleFullscreen() }
      .testTag("preview_player_surface"),
  ) {
    if (playingChannel != null) {
      VideoPlayerSurface(
        player = player,
        displayMode = playback.displayMode,
        isBuffering = playback.isBuffering,
        errorMessage = playback.errorMessage,
        showBlackScreen = uiState.prefs.showBlackScreen,
        clockText = clockFmt.format(Date()),
        showClockOverlay = uiState.prefs.isPlayerClockEnabled,
        engine = playback.activeEngine,
        mpvController = mpvController,
        prefs = uiState.prefs,
        showNoSignal = uiState.session.channelNoSignal,
        modifier = Modifier.fillMaxSize(),
      )
      Row(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(6.dp)
          .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
      ) {
        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(34.dp)) {
          Icon(
            imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = stringResource(R.string.play),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(34.dp)) {
          Icon(
            imageVector = Icons.Default.Fullscreen,
            contentDescription = stringResource(R.string.toggle_fullscreen),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(Icons.Default.LiveTv, contentDescription = null, tint = palette.accentLight, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.press_ok_to_play),
          color = palette.textSecondary,
          style = MaterialTheme.typography.bodySmall,
        )
      }
    }
  }
}

@Composable
private fun ProgramDetailsSummaryCard(
  channel: ChannelEntity?,
  program: TvgProgramEntity?,
  groupName: String,
  nowSec: Long,
  hasReminder: Boolean,
  activeRecording: RecordingEntity?,
  onWatch: () -> Unit,
  onToggleFavorite: () -> Unit,
  onToggleReminder: () -> Unit,
  onRecord: () -> Unit,
  onChannelOptions: () -> Unit,
  modifier: Modifier = Modifier,
  inlineActions: Boolean = false,
) {
  val palette = LocalTvPalette.current
  val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
  // Narrow layouts stack the actions under the text; the wide header keeps them beside it so a
  // program description can never push the Watch button out of the fixed-height card.
  val info: @Composable (Modifier) -> Unit = { infoModifier ->
    Column(modifier = infoModifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = channel?.displayName ?: stringResource(R.string.tv_guide),
          color = palette.accentLight,
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .basicMarquee(
              iterations = Int.MAX_VALUE,
              initialDelayMillis = 700,
              repeatDelayMillis = 1200,
              velocity = 40.dp,
            ),
        )
        Text(
          text = groupName,
          color = palette.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = program?.title ?: stringResource(R.string.no_information),
        color = palette.textPrimary,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (program != null) {
        val mins = ((program.stopEpochSeconds - program.startEpochSeconds) / 60).toInt().coerceAtLeast(1)
        val pct = if (program.stopEpochSeconds > program.startEpochSeconds) {
          ((nowSec - program.startEpochSeconds).toFloat() /
            (program.stopEpochSeconds - program.startEpochSeconds).toFloat()).coerceIn(0f, 1f)
        } else 0f
        Text(
          text = "${timeFmt.format(Date(program.startEpochSeconds * 1000L))} - ${timeFmt.format(Date(program.stopEpochSeconds * 1000L))} • ${stringResource(R.string.minutes_short, mins)}",
          color = palette.textSecondary,
          style = MaterialTheme.typography.labelSmall,
        )
        LinearProgressIndicator(
          progress = { pct },
          modifier = Modifier.fillMaxWidth().height(3.dp),
          color = palette.accent,
          trackColor = palette.dividerStrong,
        )
      }
      if (program != null && program.description.isNotBlank()) {
        Text(
          text = program.description,
          color = palette.textSecondary,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
  val actions: @Composable () -> Unit = {
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = onWatch,
        enabled = channel != null,
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier.testTag("guide_watch_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.watch), color = Color.White)
      }
      IconButton(onClick = onToggleFavorite, enabled = channel != null, modifier = Modifier.testTag("guide_fav_button")) {
        Icon(
          imageVector = if (channel?.isFavorite == true) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = stringResource(R.string.add_to_favorites),
          tint = if (channel?.isFavorite == true) palette.warning else palette.textSecondary,
        )
      }
      IconButton(onClick = onToggleReminder, enabled = channel != null && program != null, modifier = Modifier.testTag("guide_remind_button")) {
        Icon(
          imageVector = Icons.Default.NotificationsActive,
          contentDescription = stringResource(R.string.remind),
          tint = if (hasReminder) palette.accentLight else palette.textSecondary,
        )
      }
      IconButton(onClick = onRecord, enabled = channel != null, modifier = Modifier.testTag("guide_record_button")) {
        Icon(
          imageVector = if (activeRecording != null) Icons.Default.Stop else Icons.Default.FiberManualRecord,
          contentDescription = stringResource(if (activeRecording != null) R.string.stop_recording else R.string.record),
          tint = palette.danger,
        )
      }
      IconButton(onClick = onChannelOptions, enabled = channel != null, modifier = Modifier.testTag("guide_options_button")) {
        Icon(
          imageVector = Icons.Default.MoreVert,
          contentDescription = stringResource(R.string.channel_options),
          tint = palette.textSecondary,
        )
      }
    }
  }
  val cardModifier = modifier
    .clip(RoundedCornerShape(8.dp))
    .background(palette.panelHeaderBg.copy(alpha = 0.7f))
    .padding(12.dp)
  if (inlineActions) {
    Row(modifier = cardModifier, verticalAlignment = Alignment.CenterVertically) {
      info(Modifier.weight(1f))
      Spacer(Modifier.width(12.dp))
      actions()
    }
  } else {
    Column(modifier = cardModifier, verticalArrangement = Arrangement.SpaceBetween) {
      info(Modifier.fillMaxWidth())
      actions()
    }
  }
}

@Composable
fun ChannelLogoThumb(logoUrl: String?, title: String, size: Dp = 32.dp) {
  val palette = LocalTvPalette.current
  val monogram = title.trim().take(2).uppercase().ifBlank { "TV" }
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(6.dp))
      .background(palette.panelHeaderBg),
    contentAlignment = Alignment.Center,
  ) {
    if (!logoUrl.isNullOrBlank()) {
      AsyncImage(
        model = logoUrl,
        contentDescription = title,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().padding(2.dp),
      )
    } else {
      Text(
        text = monogram,
        color = palette.accentLight,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun DayFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
  FocusableTvChip(
    selected = selected,
    label = label,
    tag = "epg_day_$label",
    onClick = onClick,
  )
}

fun filterAndSortChannels(uiState: TvPlayerScreenState): List<ChannelEntity> {
  val prefs = uiState.prefs
  val session = uiState.session
  val groupsById = uiState.groups.associateBy { it.id }
  // A playlist sync recreates groups with new ids; a stale selection must not blank the guide.
  val sel = session.groupSelection.let {
    if (it is GroupSelection.CustomOrPlaylistGroup && groupsById[it.groupId] == null) GroupSelection.AllChannels else it
  }

  val base = when (sel) {
    GroupSelection.AllChannels -> uiState.channels.filter { ch ->
      ch.isVisible && (prefs.showChannelsFromHiddenGroups || (groupsById[ch.groupId]?.isVisible != false))
    }
    GroupSelection.Favorites -> uiState.channels.filter { it.isVisible && it.isFavorite }
    GroupSelection.History -> {
      val histIds = uiState.history.map { it.channelId }.distinct()
      val byId = uiState.channels.associateBy { it.id }
      histIds.mapNotNull { byId[it] }
    }
    is GroupSelection.CustomOrPlaylistGroup -> {
      uiState.channels.filter { it.groupId == sel.groupId && it.isVisible }
    }
  }

  if (sel == GroupSelection.History) return base

  val sortOrder = when (sel) {
    is GroupSelection.CustomOrPlaylistGroup -> {
      val groupSort = groupsById[sel.groupId]?.sorting ?: 0
      ChannelSortOrder.entries.find { it.id == groupSort } ?: prefs.globalChannelSorting
    }
    else -> prefs.globalChannelSorting
  }

  val sorted = when (sortOrder) {
    ChannelSortOrder.NAME -> base.sortedBy { it.displayName.lowercase() }
    ChannelSortOrder.WATCH_TIME -> base.sortedByDescending { it.watchTimeSeconds }
    ChannelSortOrder.DATE_ADDED -> base.sortedByDescending { it.addedTime }
    ChannelSortOrder.MANUAL -> base.sortedBy { it.positionInGroup }
    ChannelSortOrder.PLAYLIST_ORDER -> base.sortedBy { it.positionInPlaylist }
  }

  return if (prefs.showFavoriteChannelsFirst) {
    sorted.sortedByDescending { it.isFavorite }
  } else {
    sorted
  }
}
