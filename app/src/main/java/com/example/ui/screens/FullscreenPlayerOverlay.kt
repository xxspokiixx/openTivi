package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auto.DrivingGuard
import com.example.auto.VideoMotionGuard
import com.example.data.db.ChannelEntity
import com.example.data.prefs.HoldGestures
import com.example.data.prefs.MultiViewSpec
import com.example.data.prefs.RemoteAction
import com.example.data.prefs.PlayerEngine
import com.example.player.VideoPlayerSurface
import com.example.strorrent.StrorrentPrefs
import com.example.ui.TvPlayerScreenState
import com.example.ui.TvPlayerViewModel
import com.example.ui.components.FullscreenModal
import com.example.ui.components.FullscreenModalHost
import com.example.ui.components.MultiviewGrid
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.tvDpadActivate
import com.example.ui.theme.tvFocusRing
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun PlaybackControlButton(
  onClick: () -> Unit,
  contentDescription: String,
  label: String = contentDescription,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val palette = LocalTvPalette.current
  var focused by remember { mutableStateOf(false) }
  val compact = com.example.ui.theme.rememberFormFactor() == com.example.ui.theme.FormFactor.PHONE
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = if (compact) 48.dp else 68.dp)) {
    IconButton(
      onClick = onClick,
      modifier = modifier
        .tvDpadActivate(focused, onClick)
        .tvFocusRing(focused, 8.dp)
        .onFocusChanged { focused = it.isFocused }
        .focusable()
        .background(if (focused) palette.accent else Color.Transparent, RoundedCornerShape(8.dp)),
    ) { content() }
    Text(
      text = label,
      color = if (focused) Color.White else palette.textSecondary,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun FullscreenPlayerOverlay(
  uiState: TvPlayerScreenState,
  viewModel: TvPlayerViewModel,
  visibleChannels: List<ChannelEntity>,
  allChannels: List<ChannelEntity>,
  onEnterPip: () -> Unit,
  onSystemBarsVisibility: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val palette = LocalTvPalette.current
  val prefs = uiState.prefs
  val session = uiState.session
  val playback = uiState.playback
  val progress by viewModel.playerController.progress.collectAsStateWithLifecycle()
  val nowSec by viewModel.clockSeconds.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val strorrentPrefs = remember(context) { StrorrentPrefs(context) }
  val isStrorrentPlayback = session.isStrorrentPlayback
  val strorrentSeekSec = if (isStrorrentPlayback) strorrentPrefs.seekStepSec else prefs.skipStepFfSeconds
  val strorrentRwSec = if (isStrorrentPlayback) strorrentPrefs.seekStepSec else prefs.skipStepRwSeconds
  val drivingGuardActive = DrivingGuard.isGuarded(prefs)
  var dismissedNextKey by remember { mutableStateOf("") }
  val nextUpKey = "${session.currentVodUrl}:${session.nextEpisodeLabel}"
  val showNextUpCard = com.example.strorrent.shouldShowUpNextCard(
    isVodFullscreen = session.isVodFullscreen,
    hasNextEpisode = session.nextEpisodeLabel.isNotBlank(),
    durationMs = progress.durationMs,
    positionMs = progress.positionMs,
    windowSec = strorrentPrefs.nextVideoNotificationSec,
    dismissed = dismissedNextKey == nextUpKey,
    guarded = drivingGuardActive,
  )
  val introEnd = if (progress.durationMs > 0L) minOf(session.introEndMs, progress.durationMs / 3) else 0L
  var introDismissedKey by remember { mutableStateOf("") }
  val introKey = "${session.currentVodUrl}:${session.introEndMs}"
  val showSkipIntroButton = session.isVodFullscreen && introEnd > 0L && !session.introSkipped &&
    progress.positionMs >= 1_000L && progress.positionMs < introEnd && introDismissedKey != introKey
  val guardedSeek: (Long) -> Unit = { deltaMs ->
    if (prefs.isTimeshiftEnabled && deltaMs < 0L && !viewModel.playerController.timeshiftBufferAvailable()) {
      viewModel.showStatus("Timeshift buffer not ready")
    } else {
      viewModel.playerController.seekBy(deltaMs)
    }
  }

  BackHandler {
    when {
      session.isMultiview -> viewModel.exitMultiview()
      session.isVodFullscreen -> viewModel.exitVodPlayback()
      else -> viewModel.setFullscreen(false)
    }
  }

  val showOsd = session.isPlayerOsdVisible
  val setShowOsd: (Boolean) -> Unit = { viewModel.setPlayerOsdVisible(it) }
  LaunchedEffect(Unit) { viewModel.setPlayerOsdVisible(true) }
  var modal by remember { mutableStateOf(FullscreenModal.NONE) }
  var swapTargetSlot by remember { mutableIntStateOf(0) }
  var interactionNonce by remember { mutableIntStateOf(0) }
  var secondaryControlsOpen by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    viewModel.remoteUiEvents.collect { action ->
      when (action) {
        RemoteAction.AUDIO_TRACKS -> { modal = FullscreenModal.AUDIO_TRACKS; setShowOsd(true) }
        RemoteAction.CLOSED_CAPTIONS_ON_OFF -> { modal = FullscreenModal.SUBTITLE_TRACKS; setShowOsd(true) }
        RemoteAction.SHOW_MENU,
        RemoteAction.SHOW_INFO_PANEL,
        RemoteAction.SHOW_INFO_PANEL_AND_CONTROL_PANEL,
        RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL,
        RemoteAction.SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL,
        RemoteAction.SHOW_CONTROL_PANEL,
        RemoteAction.SHOW_PROGRAM_DESCRIPTION,
        RemoteAction.SHOW_CHANNEL_LIST_IN_OVERLAY_MODE,
        RemoteAction.SHOW_CHANNEL_LIST_IN_PREVIEW_MODE,
        RemoteAction.SHOW_TV_GUIDE_GROUPS_IN_OVERLAY_MODE,
        RemoteAction.CHANNEL_OPTIONS,
        RemoteAction.GROUP_OPTIONS,
        RemoteAction.HISTORY,
        RemoteAction.ENTER_CHANNEL_NUMBERS,
        -> { setShowOsd(true); interactionNonce++ }
        else -> Unit
      }
    }
  }
  val compactControls = com.example.ui.theme.rememberFormFactor() == com.example.ui.theme.FormFactor.PHONE
  LaunchedEffect(showOsd, modal) {
    if (!showOsd || modal != FullscreenModal.NONE) secondaryControlsOpen = false
  }

  LaunchedEffect(session.pendingMultiviewMenuAction) {
    when (session.pendingMultiviewMenuAction) {
      0 -> { swapTargetSlot = session.activeMultiviewSlot; modal = FullscreenModal.MULTIVIEW_ADD_PICKER }
      1 -> { swapTargetSlot = session.activeMultiviewSlot; modal = FullscreenModal.MULTIVIEW_SWAP_PICKER }
      else -> Unit
    }
    if (session.pendingMultiviewMenuAction != null) viewModel.clearMultiviewMenuAction()
  }
  // Multiview menu/controls auto-hide together with the player OSD.
  // The first OSD state is the initial one; only later toggles mean the user asked for the bars.
  var osdInitialized by remember { mutableStateOf(false) }
  LaunchedEffect(showOsd) {
    if (!osdInitialized) {
      osdInitialized = true
      return@LaunchedEffect
    }
    onSystemBarsVisibility(showOsd)
  }
  val playerControlsFocus = remember { FocusRequester() }
  LaunchedEffect(showOsd, modal) {
    if (showOsd && modal == FullscreenModal.NONE && !session.isMultiview) {
      runCatching { playerControlsFocus.requestFocus() }
    }
  }

  LaunchedEffect(showOsd, interactionNonce, prefs.infoPanelTimeoutSec) {
    if (showOsd && modal == FullscreenModal.NONE) {
      delay(prefs.infoPanelTimeoutSec.coerceAtLeast(3) * 1000L)
      setShowOsd(false)
    }
  }

  val playingChannel = uiState.channels.find { it.id == session.playingChannelId }
  val channelsById = remember(uiState.channels) { uiState.channels.associateBy { it.id } }
  val activeProgram = if (!session.isVodFullscreen && playingChannel != null) {
    viewModel.currentProgramFor(playingChannel)
  } else null
  val activeRecording = uiState.recordings.find { rec ->
    rec.channelId == playingChannel?.id &&
      (rec.status == "RECORDING" || rec.status == "SCHEDULED") &&
      (activeProgram == null || rec.programTitle == activeProgram.title)
  }
  val activeVodRecording = if (session.isVodFullscreen && session.vodRecordingId > 0L) {
    uiState.recordings.firstOrNull { it.id == session.vodRecordingId && it.status == "RECORDING" }
  } else null
  val groupName = playingChannel?.let { ch ->
    uiState.groups.find { it.id == ch.groupId }?.let { it.customName ?: it.name }
  }.orEmpty()
  val playlistName = playingChannel?.let { ch ->
    uiState.playlists.find { it.id == ch.playlistId }?.name
  }.orEmpty()

  val primaryPlayer = remember(prefs.bufferSize, prefs.videoDecoder) {
    viewModel.playerController.getOrCreatePlayer(prefs)
  }

  val clockFmt = remember(prefs.showDateOnClockInInfoPanel) {
    SimpleDateFormat(if (prefs.showDateOnClockInInfoPanel) "EEE, MMM d  HH:mm" else "HH:mm", Locale.getDefault())
  }
  val smallClockFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(palette.videoBlack)
      .onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type != KeyEventType.KeyDown || modal != FullscreenModal.NONE) return@onPreviewKeyEvent false
        val code = keyEvent.nativeKeyEvent.keyCode
        val native = keyEvent.nativeKeyEvent
        val heldMs = (native.eventTime - native.downTime).coerceAtLeast(0L)
        val ffMs = if (native.repeatCount > 0) HoldGestures.holdSeekMs(heldMs, strorrentSeekSec * 1000L)
        else strorrentSeekSec * 1000L
        val rwMs = if (native.repeatCount > 0) HoldGestures.holdSeekMs(heldMs, strorrentRwSec * 1000L)
        else strorrentRwSec * 1000L
        val seek = guardedSeek
        val osdVisible = session.isPlayerOsdVisible
        interactionNonce++
        if (code == KeyEvent.KEYCODE_S && showSkipIntroButton && !drivingGuardActive) {
          viewModel.skipIntro()
          return@onPreviewKeyEvent true
        }
        if (code == KeyEvent.KEYCODE_MENU) {
          setShowOsd(!osdVisible)
          interactionNonce++
          return@onPreviewKeyEvent true
        }
        val isOk = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER ||
          code == KeyEvent.KEYCODE_NUMPAD_ENTER
        if (isOk && !osdVisible) {
          // Player without controls: OK only restores the controls (Hold OK keeps its binding).
          setShowOsd(true)
          interactionNonce++
          return@onPreviewKeyEvent true
        }
        // Controls visible: D-pad and OK navigate/activate the focused controls; only media keys act here.
        if (osdVisible) {
          return@onPreviewKeyEvent when (code) {
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            -> {
              viewModel.playerController.togglePlayPause()
              interactionNonce++
              true
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_MEDIA_NEXT -> {
              seek(ffMs)
              interactionNonce++
              true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
              seek(-rwMs)
              interactionNonce++
              true
            }
            else -> false
          }
        }
        // Controls hidden: UP/DOWN/RIGHT channel bindings are executed by the Activity remote engine.
        when (code) {
          KeyEvent.KEYCODE_MEDIA_PLAY,
          KeyEvent.KEYCODE_MEDIA_PAUSE,
          KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
          -> {
            viewModel.playerController.togglePlayPause()
            interactionNonce++
            true
          }
          KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_MEDIA_NEXT -> {
            seek(ffMs)
            true
          }
          KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
            seek(-rwMs)
            true
          }
          KeyEvent.KEYCODE_DPAD_LEFT -> {
            if (prefs.useLeftRightForVideoSeeking || session.isVodFullscreen) {
              seek(-rwMs)
            } else {
              setShowOsd(true)
              interactionNonce++
            }
            true
          }
          else -> false
        }
      }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) {
        setShowOsd(!session.isPlayerOsdVisible)
        interactionNonce++
      },
  ) {
    val isLandscape = maxWidth >= maxHeight
    val overlayFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { overlayFocus.requestFocus() } }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .focusable()
        .focusRequester(overlayFocus)
        .onPreviewKeyEvent { event ->
          if (event.type != KeyEventType.KeyDown || modal != FullscreenModal.NONE) return@onPreviewKeyEvent false
          if (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_S && showSkipIntroButton && !drivingGuardActive) {
            viewModel.skipIntro()
            return@onPreviewKeyEvent true
          }
          if (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MENU) {
            setShowOsd(true)
            interactionNonce++
            return@onPreviewKeyEvent true
          }
          false
        },
    )

    if (session.isMultiview && session.multiviewChannelIds.size >= 2) {
      MultiviewGrid(
        channelIds = session.multiviewChannelIds,
        channelsById = channelsById,
        activeSlot = session.activeMultiviewSlot,
        enlargedSlot = session.enlargedMultiviewSlot,
        isLandscape = isLandscape,
        showControls = session.isPlayerOsdVisible,
        primaryPlayer = primaryPlayer,
        primaryEngine = playback.activeEngine,
        mpvController = viewModel.playerController.mpvController,
        prefs = prefs,
        primaryDisplayMode = playback.displayMode,
        isPrimaryBuffering = playback.isBuffering,
        primaryError = playback.errorMessage,
        clockText = smallClockFmt.format(Date()),
        slotPlayerProvider = { slot -> viewModel.playerController.getOrCreateMultiviewPlayer(slot, prefs) },
        onSelectSlot = { viewModel.selectMultiviewSlot(it); interactionNonce++ },
        slotIsPlaying = { viewModel.playerController.isMultiviewSlotPlaying(it) },
        onToggleSlotPlay = { viewModel.toggleMultiviewSlotPlay(it); interactionNonce++ },
        onToggleEnlarge = { viewModel.toggleEnlargeMultiviewSlot(it); interactionNonce++ },
        onRequestChangeChannel = { slot ->
          swapTargetSlot = slot
          modal = FullscreenModal.MULTIVIEW_SWAP_PICKER
        },
        onPromoteFullscreen = { viewModel.promoteMultiviewSlotToFullscreen(it, uiState.channels) },
        onRemoveSlot = { viewModel.removeMultiviewScreen(it); interactionNonce++ },
        onRequestAddScreen = { modal = FullscreenModal.MULTIVIEW_ADD_PICKER },
        onExitMultiview = { viewModel.exitMultiview() },
        onMenuClick = { index ->
          when (index) {
            0, 1 -> viewModel.requestMultiviewMenuAction(index)
            2 -> viewModel.toggleEnlargeMultiviewSlot(session.activeMultiviewSlot)
            3 -> viewModel.promoteMultiviewSlotToFullscreen(session.activeMultiviewSlot, uiState.channels)
            4 -> { viewModel.exitMultiview(); viewModel.setFullscreen(false) }
            5 -> viewModel.handleMultiviewCommand(MultiViewSpec.CMD_MOVE_TO_CORNER)
            6 -> viewModel.handleMultiviewCommand(MultiViewSpec.CMD_MOVE_TO_ANOTHER_CORNER)
            7 -> viewModel.handleMultiviewCommand(MultiViewSpec.CMD_KEEP_SOUND_MODE)
            8 -> viewModel.handleMultiviewCommand(MultiViewSpec.CMD_RESTORE_LAST)
          }
        },
        isCornerLayout = session.isCornerLayout,
        multiViewCorner = session.multiViewCorner,
        onCommand = { viewModel.handleMultiviewCommand(it) },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      VideoPlayerSurface(
        player = primaryPlayer,
        displayMode = playback.displayMode,
        isBuffering = playback.isBuffering,
        errorMessage = playback.errorMessage,
        showBlackScreen = prefs.showBlackScreen,
        clockText = smallClockFmt.format(Date()),
        showClockOverlay = prefs.isPlayerClockEnabled,
        engine = playback.activeEngine,
        mpvController = viewModel.playerController.mpvController,
        prefs = prefs,
        showNoSignal = session.channelNoSignal,
        onErrorBack = {
          if (session.isVodFullscreen) viewModel.exitVodPlayback()
          else viewModel.setFullscreen(false)
        },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (!session.isVodFullscreen && !session.isMultiview && !session.channelNoSignal &&
      session.channelAttempt > 0 && !drivingGuardActive
    ) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(
            end = 24.dp,
            bottom = if (session.isPlayerOsdVisible) 132.dp else 24.dp,
          )
          .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
          .padding(horizontal = 14.dp, vertical = 8.dp)
          .testTag("channel_attempt_banner"),
      ) {
        Text(
          text = stringResource(
            R.string.channel_attempt_banner,
            session.channelAttempt,
            session.channelAttemptSecondsLeft,
          ),
          color = Color.White,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }

    if (drivingGuardActive) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.video_disabled_while_driving),
          color = Color.White,
        )
      }
    }

    // OSD Info & Controls Overlay
    AnimatedVisibility(
      visible = showOsd,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlaybackControlButton(
              onClick = {
                when {
                  session.isMultiview -> viewModel.exitMultiview()
                  session.isVodFullscreen -> viewModel.exitVodPlayback()
                  else -> viewModel.setFullscreen(false)
                }
              },
              contentDescription = stringResource(R.string.back),
              modifier = Modifier.testTag("fullscreen_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
            }
            Column {
              Text(
                text = if (session.isVodFullscreen) session.currentVodTitle
                else "${playingChannel?.tvgChNo?.takeIf { it > 0 }?.let { "$it. " } ?: ""}${playingChannel?.displayName.orEmpty()}",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (prefs.showPlaylistAndGroupNameInInfoPanel && !session.isVodFullscreen && groupName.isNotBlank()) {
                Text(
                  text = listOf(playlistName, groupName).filter { it.isNotBlank() }.joinToString(" • "),
                  color = palette.textSecondary,
                  style = MaterialTheme.typography.labelSmall,
                )
              }
              if (isStrorrentPlayback && strorrentPrefs.showEndsAt && progress.durationMs > 0L) {
                val remainingMs = (progress.durationMs - progress.positionMs).coerceAtLeast(0L)
                val endAt = smallClockFmt.format(Date(System.currentTimeMillis() + remainingMs))
                Text(
                  text = stringResource(R.string.strorrent_ends_at, "$endAt (${formatDurationMs(remainingMs)})"),
                  color = palette.textSecondary,
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OsDBadge(
              when (playback.activeEngine) {
                PlayerEngine.MPVRX -> "mpvRx"
                PlayerEngine.JUSTPLAYER -> "JustPlayer"
                else -> "Exo"
              },
            )
            if (prefs.showMediaPropertiesInInfoPanel) {
              val resBadge = playback.resolutionBadge(prefs.showVideoResolution)
              val audBadge = playback.audioBadge()
              if (resBadge.isNotBlank()) OsDBadge(resBadge)
              if (audBadge.isNotBlank()) OsDBadge(audBadge)
            }
            if (prefs.showBitrate && playback.videoBitrateKbps > 0) {
              OsDBadge("${playback.videoBitrateKbps} kbps")
            }
            playback.sleepRemainingMinutes?.let { mins ->
              OsDBadge(stringResource(R.string.sleep_timer_min_left, mins))
            }
            if (prefs.showClockInInfoPanel) {
              Text(text = clockFmt.format(Date()), color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        // Info & Transport Card
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (activeProgram != null) {
            Text(
              text = activeProgram.title,
              color = palette.accentLight,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val pct = if (activeProgram.stopEpochSeconds > activeProgram.startEpochSeconds) {
              ((nowSec - activeProgram.startEpochSeconds).toFloat() /
                (activeProgram.stopEpochSeconds - activeProgram.startEpochSeconds).toFloat()).coerceIn(0f, 1f)
            } else 0f
            LinearProgressIndicator(
              progress = { pct },
              modifier = Modifier.fillMaxWidth().height(3.dp),
              color = palette.accent,
              trackColor = palette.dividerStrong,
            )
            if (prefs.showProgramDescriptionInInfoPanel && activeProgram.description.isNotBlank()) {
              Text(
                text = activeProgram.description,
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (progress.durationMs > 0L) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(formatDurationMs(progress.positionMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
              Slider(
                value = progress.positionMs.toFloat().coerceIn(0f, progress.durationMs.toFloat()),
                onValueChange = { viewModel.playerController.seekTo(it.toLong()) },
                valueRange = 0f..progress.durationMs.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                modifier = Modifier.weight(1f).onPreviewKeyEvent { ev ->
                  val code = ev.nativeKeyEvent.keyCode
                  val isSeekKey = code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT
                  val isFocusKey = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                  if (!isSeekKey && !isFocusKey) return@onPreviewKeyEvent false
                  if (ev.type == KeyEventType.KeyDown) {
                    when (code) {
                      KeyEvent.KEYCODE_DPAD_LEFT -> guardedSeek(-prefs.skipStepTimeBarBackwardSeconds * 1000L)
                      KeyEvent.KEYCODE_DPAD_RIGHT -> guardedSeek(prefs.skipStepTimeBarForwardSeconds * 1000L)
                      KeyEvent.KEYCODE_DPAD_UP -> focusManager.moveFocus(FocusDirection.Up)
                      KeyEvent.KEYCODE_DPAD_DOWN -> focusManager.moveFocus(FocusDirection.Down)
                    }
                  }
                  // Consume KeyUp as well: Up/Down must move focus, never change the timeline value.
                  true
                },
              )
              Text(formatDurationMs(progress.durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
          }

          val secondaryControls: @Composable () -> Unit = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            ) {
              PlaybackControlButton(
                onClick = { modal = FullscreenModal.MPVRX_FILTERS },
                contentDescription = stringResource(R.string.mpvrx_filters),
                label = "Filters",
                modifier = Modifier.testTag("player_mpvrx_filters_button"),
              ) {
                Icon(
                  Icons.Default.Tune,
                  contentDescription = null,
                  tint = if (playback.activeEngine == PlayerEngine.MPVRX) palette.accentLight else Color.White,
                )
              }
              PlaybackControlButton(onClick = { modal = FullscreenModal.AUDIO_TRACKS }, contentDescription = stringResource(R.string.audio_tracks), label = "Audio") {
                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = Color.White)
              }
              PlaybackControlButton(onClick = { modal = FullscreenModal.VIDEO_TRACKS }, contentDescription = stringResource(R.string.video_tracks), label = "Video") {
                Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White)
              }
              PlaybackControlButton(onClick = { modal = FullscreenModal.SUBTITLE_TRACKS }, contentDescription = stringResource(R.string.closed_captions), label = "CC") {
                Icon(Icons.Default.ClosedCaption, contentDescription = null, tint = Color.White)
              }
              if (session.isVodFullscreen) {
                PlaybackControlButton(
                  onClick = { modal = FullscreenModal.STRORRENT_SUBTITLES; interactionNonce++ },
                  contentDescription = stringResource(R.string.strorrent_subtitles),
                  label = stringResource(R.string.strorrent_subtitles),
                  modifier = Modifier.testTag("player_strorrent_subtitles_button"),
                ) {
                  Icon(Icons.Default.Subtitles, contentDescription = null, tint = Color.White)
                }
                if (session.currentRecordingId <= 0L) {
                  PlaybackControlButton(
                    onClick = {
                      if (activeVodRecording != null) viewModel.stopVodRecording()
                      else viewModel.startVodRecording()
                      interactionNonce++
                    },
                    contentDescription = stringResource(
                      if (activeVodRecording != null) R.string.stop_recording else R.string.record,
                    ),
                    label = if (activeVodRecording != null) "Stop rec" else "Record",
                    modifier = Modifier.testTag("player_vod_record_button"),
                  ) {
                    Icon(
                      imageVector = if (activeVodRecording != null) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                      contentDescription = null,
                      tint = palette.danger,
                    )
                  }
                }
              }
              PlaybackControlButton(onClick = { modal = FullscreenModal.DISPLAY_MODE }, contentDescription = stringResource(R.string.display_mode), label = "Display") {
                Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color.White)
              }
              PlaybackControlButton(onClick = { modal = FullscreenModal.SPEED }, contentDescription = stringResource(R.string.playback_speed), label = "Speed") {
                Icon(Icons.Default.Speed, contentDescription = null, tint = Color.White)
              }
              PlaybackControlButton(onClick = { modal = FullscreenModal.SLEEP_TIMER }, contentDescription = stringResource(R.string.sleep_timer), label = "Sleep") {
                Icon(Icons.Default.Bedtime, contentDescription = null, tint = Color.White)
              }
              if (!session.isVodFullscreen && playingChannel != null) {
                PlaybackControlButton(
                  onClick = {
                    val running = activeRecording
                    if (running != null) {
                      viewModel.stopOrDeleteRecording(running)
                    } else {
                      viewModel.startRecording(
                        channel = playingChannel,
                        programTitle = activeProgram?.title ?: playingChannel.displayName,
                        startSec = System.currentTimeMillis() / 1000L,
                        stopSec = activeProgram?.stopEpochSeconds ?: (System.currentTimeMillis() / 1000L + 3600L),
                      )
                    }
                  },
                  contentDescription = stringResource(if (activeRecording != null) R.string.stop_recording else R.string.record),
                  label = if (activeRecording != null) "Stop rec" else "Record",
                ) {
                  Icon(
                    imageVector = if (activeRecording != null) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                    contentDescription = null,
                    tint = palette.danger,
                  )
                }
                PlaybackControlButton(
                  onClick = {
                    if (session.isMultiview && session.multiviewChannelIds.size >= MultiViewSpec.MAX_SCREENS) {
                      viewModel.exitMultiview()
                    } else {
                      modal = FullscreenModal.MULTIVIEW_ADD_PICKER
                    }
                  },
                  contentDescription = stringResource(R.string.multiview),
                  label = "Multi",
                  modifier = Modifier.testTag("player_multiview_button"),
                ) {
                  Icon(
                    Icons.Default.GridView,
                    contentDescription = null,
                    tint = if (session.isMultiview) palette.accentLight else Color.White,
                  )
                }
              }
              PlaybackControlButton(onClick = onEnterPip, contentDescription = stringResource(R.string.pip_mode), label = "PiP") {
                Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, tint = Color.White)
              }
              PlaybackControlButton(
                onClick = {
                  val url = if (session.isVodFullscreen) session.currentVodUrl else playingChannel?.url.orEmpty()
                  val title = if (session.isVodFullscreen) session.currentVodTitle else playingChannel?.displayName.orEmpty()
                  if (url.isNotBlank() && !viewModel.playerController.openInExternalPlayer(url, title)) {
                    viewModel.showStatus("No external players found for this format")
                  }
                },
                contentDescription = stringResource(R.string.open_in_external_player),
                label = "Open",
              ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = Color.White)
              }
              if (playingChannel != null && !session.isVodFullscreen) {
                PlaybackControlButton(
                  onClick = { viewModel.openChannelOptions(playingChannel.id) },
                  contentDescription = stringResource(R.string.channel_options),
                  label = "Options",
                ) {
                  Icon(Icons.Default.MoreVert, contentDescription = null, tint = Color.White)
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!session.isVodFullscreen) {
                PlaybackControlButton(
                  onClick = { viewModel.zapChannel(-1, visibleChannels); interactionNonce++ },
                  contentDescription = stringResource(R.string.previous_channel),
                  label = "Prev",
                ) {
                  Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = Color.White)
                }
              }
              PlaybackControlButton(
                onClick = { viewModel.playerController.seekBy(-strorrentRwSec * 1000L); interactionNonce++ },
                contentDescription = "Rewind",
                label = "Rew",
              ) {
                Icon(Icons.Default.FastRewind, contentDescription = null, tint = Color.White)
              }
              PlaybackControlButton(
                onClick = { viewModel.playerController.togglePlayPause(); interactionNonce++ },
                contentDescription = stringResource(if (playback.isPlaying) R.string.pause else R.string.play),
                modifier = Modifier.testTag("player_play_pause_button").focusRequester(playerControlsFocus),
              ) {
                Icon(
                  imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(32.dp),
                )
              }
              PlaybackControlButton(
                onClick = { viewModel.playerController.seekBy(strorrentSeekSec * 1000L); interactionNonce++ },
                contentDescription = "Fast forward",
                label = "FF",
              ) {
                Icon(Icons.Default.FastForward, contentDescription = null, tint = Color.White)
              }
              if (!session.isVodFullscreen) {
                PlaybackControlButton(
                  onClick = { viewModel.zapChannel(1, visibleChannels); interactionNonce++ },
                  contentDescription = stringResource(R.string.next_channel),
                  label = "Next",
                ) {
                  Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White)
                }
              }
            }

              if (compactControls) {
                PlaybackControlButton(
                  onClick = { secondaryControlsOpen = !secondaryControlsOpen },
                  contentDescription = stringResource(R.string.more_controls),
                  label = stringResource(R.string.more_controls),
                ) {
                  Icon(Icons.Default.MoreVert, contentDescription = null, tint = Color.White)
                }
              } else secondaryControls()
            }
            if (compactControls && secondaryControlsOpen) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(palette.panelBg, RoundedCornerShape(8.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp),
              ) { secondaryControls() }
            }
        }
      }
    }

    if (showNextUpCard) {
      StrorrentUpNextCard(
        showName = session.nextUpShowName.ifBlank { session.currentVodTitle.substringBefore(" S") },
        episodeLabel = session.nextEpisodeLabel,
        imageUrl = session.nextEpisodeThumbnail,
        onPlay = {
          viewModel.skipToNextEpisode()
          interactionNonce++
        },
        onDismiss = {
          dismissedNextKey = nextUpKey
          interactionNonce++
        },
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 16.dp, bottom = 170.dp),
      )
    }

    if (showSkipIntroButton && !drivingGuardActive) {
      StremioSkipIntroControl(
        label = stringResource(R.string.skip_intro),
        dismissLabel = stringResource(R.string.skip_intro_dismiss),
        onSkip = {
          viewModel.skipIntro()
          interactionNonce++
        },
        onDismiss = {
          introDismissedKey = introKey
          interactionNonce++
        },
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 20.dp, bottom = if (showNextUpCard) 336.dp else 170.dp),
      )
    }

    FullscreenModalHost(
      modal = modal,
      swapTargetSlot = swapTargetSlot,
      uiState = uiState,
      playback = playback,
      allChannels = allChannels,
      viewModel = viewModel,
      onDismiss = { modal = FullscreenModal.NONE },
    )
  }
}

@Composable
private fun OsDBadge(text: String) {
  val palette = LocalTvPalette.current
  Surface(
    color = palette.panelHeaderBg.copy(alpha = 0.85f),
    shape = RoundedCornerShape(4.dp),
  ) {
    Text(
      text = text,
      color = palette.accentLight,
      style = MaterialTheme.typography.labelSmall,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

private fun formatDurationMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val h = totalSec / 3600
  val m = (totalSec % 3600) / 60
  val s = totalSec % 60
  return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  else String.format(Locale.US, "%02d:%02d", m, s)
}
