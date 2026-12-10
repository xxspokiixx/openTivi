package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.graphics.toRect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.db.TvPlayerDatabase
import com.example.data.network.AppUpdate
import com.example.data.network.AppVersion
import com.example.data.network.UpdateChecker
import com.example.ui.ActiveOverlay
import com.example.ui.MainSection
import com.example.ui.TvPlayerViewModel
import com.example.ui.components.AddEpgSourceDialog
import com.example.ui.components.AddPlaylistWizardDialog
import com.example.ui.components.ChannelOptionsSheet
import com.example.ui.components.CopyMoveChannelsDialog
import com.example.ui.components.CustomRecordingDialog
import com.example.ui.components.GroupOptionsSheet
import com.example.ui.components.ManageGroupsDialog
import com.example.ui.components.PinPromptDialog
import com.example.ui.components.ProgramDetailsDialog
import com.example.ui.components.ReminderOverlayPopup
import com.example.ui.components.TermsOfUseDialog
import com.example.ui.components.TvNavigationRail
import com.example.ui.components.UpdateDialog
import com.example.ui.screens.FullscreenPlayerOverlay
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.RecordingsAndRemindersScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsDrawerOverlay
import com.example.ui.screens.ShowsScreen
import com.example.ui.screens.TvGuideScreen
import com.example.ui.screens.filterAndSortChannels
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.TiviPlayerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val viewModel: TvPlayerViewModel by viewModels()
  private var isInPipState by mutableStateOf(false)
  private var videoBoundsRect: Rect? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      LaunchedEffect(uiState.prefs.switchToPipOnHome, uiState.playback.isPlaying, uiState.session.isFullscreen) {
        updatePictureInPictureParams(
          autoEnter = uiState.prefs.switchToPipOnHome && uiState.playback.isPlaying && uiState.session.isFullscreen,
        )
      }

      TiviPlayerTheme(
        backgroundSchemeId = uiState.prefs.colorBackgroundId,
        accentSchemeId = uiState.prefs.colorAccentId,
        fontSizeOption = uiState.prefs.fontSize,
        uiTransparencyPct = uiState.prefs.uiTransparencyPct,
      ) {
        TiviPlayerRoot(
          viewModel = viewModel,
          isInPipMode = isInPipState,
          onVideoBoundsChanged = { rect ->
            videoBoundsRect = rect
            val state = viewModel.uiState.value
            updatePictureInPictureParams(
              autoEnter = state.prefs.switchToPipOnHome && state.playback.isPlaying && state.session.isFullscreen,
            )
          },
          onEnterPip = { enterPipIfSupported() },
          onExitApp = { finish() },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent == null) return
    val watchChannelId = intent.getLongExtra("watch_channel_id", -1L)
    if (watchChannelId > 0L) {
      lifecycleScope.launch {
        val ch = TvPlayerDatabase.getInstance(this@MainActivity).channelDao().getById(watchChannelId)
        if (ch != null) {
          viewModel.dismissReminderPopup()
          viewModel.playChannel(ch, goFullscreen = true)
        }
      }
      return
    }
    if (intent.action == Intent.ACTION_VIEW) {
      val uri = intent.data ?: return
      val uriStr = uri.toString().lowercase()
      if (uriStr.endsWith(".tmb") || uriStr.endsWith(".json")) {
        viewModel.restoreBackup(uri)
      } else {
        viewModel.addM3uPlaylist("Imported Playlist", uri.toString(), "", isLocal = true, vodOnly = false)
      }
    }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      val state = viewModel.uiState.value
      if (state.prefs.switchToPipOnHome && state.playback.isPlaying) {
        enterPipIfSupported()
      }
    }
  }

  override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    isInPipState = isInPictureInPictureMode
  }

  private fun buildPipParams(autoEnter: Boolean): PictureInPictureParams? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val builder = PictureInPictureParams.Builder()
      .setAspectRatio(Rational(16, 9))
    videoBoundsRect?.takeIf { !it.isEmpty }?.let { builder.setSourceRectHint(it) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      builder.setAutoEnterEnabled(autoEnter)
      builder.setSeamlessResizeEnabled(true)
    }
    return builder.build()
  }

  private fun updatePictureInPictureParams(autoEnter: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      buildPipParams(autoEnter)?.let { params ->
        runCatching { setPictureInPictureParams(params) }
      }
    }
  }

  private fun enterPipIfSupported() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val state = viewModel.uiState.value
      val params = buildPipParams(state.prefs.switchToPipOnHome && state.playback.isPlaying) ?: return
      runCatching { enterPictureInPictureMode(params) }
    }
  }
}

@Composable
private fun TiviPlayerRoot(
  viewModel: TvPlayerViewModel,
  isInPipMode: Boolean,
  onVideoBoundsChanged: (Rect) -> Unit,
  onEnterPip: () -> Unit,
  onExitApp: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val palette = LocalTvPalette.current
  val context = LocalContext.current
  val session = uiState.session
  val prefs = uiState.prefs

  var localPlaylistUri by remember { mutableStateOf<String?>(null) }
  var lastBackPressMs by remember { mutableLongStateOf(0L) }
  var numericChannelBuffer by remember { mutableStateOf("") }

  var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
  var isDownloadingUpdate by remember { mutableStateOf(false) }
  val updateChecker = remember { UpdateChecker() }
  val updateScope = rememberCoroutineScope()
  LaunchedEffect(Unit) {
    val latest = runCatching { updateChecker.latest() }.getOrNull()
    if (latest != null && AppVersion.isNewer(latest.version, BuildConfig.VERSION_NAME)) {
      availableUpdate = latest
    }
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

  LaunchedEffect(numericChannelBuffer) {
    if (numericChannelBuffer.isNotEmpty()) {
      delay(1_200L)
      val num = numericChannelBuffer.toIntOrNull()
      numericChannelBuffer = ""
      if (num != null && num > 0) {
        val target = visibleChannels.find { it.tvgChNo == num }
          ?: visibleChannels.getOrNull(num - 1)
          ?: uiState.channels.find { it.tvgChNo == num }
        if (target != null) {
          viewModel.playChannel(target, goFullscreen = session.isFullscreen)
        }
      }
    }
  }

  fun takePersistableReadWrite(uri: Uri, write: Boolean = false) {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
      if (write) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0
    runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
  }

  val localM3uPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      takePersistableReadWrite(uri, write = false)
      localPlaylistUri = uri.toString()
    }
  }

  val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      viewModel.restoreBackup(uri)
    }
  }

  val createBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
    if (uri != null) {
      viewModel.exportBackup(uri)
    }
  }

  val recordingsFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
    if (uri != null) {
      takePersistableReadWrite(uri, write = true)
      viewModel.prefsRepo.setString("recordingsFolder", uri.toString())
      viewModel.showStatus("Recordings folder updated")
    }
  }

  val exitConfirmHint = stringResource(R.string.press_again_to_exit)

  // Back press handling when at root TV Guide
  BackHandler(enabled = !session.isFullscreen && session.activeOverlay == ActiveOverlay.None) {
    when {
      session.isGroupsPanelOpen -> viewModel.setGroupsPanelOpen(false)
      session.section != MainSection.TV -> viewModel.selectSection(MainSection.TV)
      prefs.confirmExitBySecondBack -> {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 2_500L) {
          onExitApp()
        } else {
          lastBackPressMs = now
          viewModel.showStatus(exitConfirmHint)
        }
      }
      else -> onExitApp()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.videoBlack)
      .then(if (isInPipMode) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing))
      .onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val code = keyEvent.nativeKeyEvent.keyCode
        when (code) {
          KeyEvent.KEYCODE_MENU -> {
            viewModel.openSettings()
            true
          }
          KeyEvent.KEYCODE_GUIDE -> {
            viewModel.setFullscreen(false)
            viewModel.selectSection(MainSection.TV)
            true
          }
          KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP -> {
            viewModel.zapChannel(1, visibleChannels)
            true
          }
          KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
            viewModel.zapChannel(-1, visibleChannels)
            true
          }
          KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
            viewModel.playerController.togglePlayPause()
            true
          }
          KeyEvent.KEYCODE_MEDIA_PLAY -> {
            viewModel.playerController.play()
            true
          }
          KeyEvent.KEYCODE_MEDIA_PAUSE -> {
            viewModel.playerController.pause()
            true
          }
          KeyEvent.KEYCODE_MEDIA_STOP -> {
            viewModel.playerController.stop()
            true
          }
          KeyEvent.KEYCODE_MEDIA_NEXT -> {
            viewModel.zapChannel(1, visibleChannels)
            true
          }
          KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
            viewModel.zapChannel(-1, visibleChannels)
            true
          }
          KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
            viewModel.playerController.seekBy(prefs.skipStepFfSeconds * 1000L)
            true
          }
          KeyEvent.KEYCODE_MEDIA_REWIND -> {
            viewModel.playerController.seekBy(-prefs.skipStepRwSeconds * 1000L)
            true
          }
          KeyEvent.KEYCODE_INFO -> {
            if (!session.isFullscreen && session.playingChannelId > 0L) {
              viewModel.setFullscreen(true)
            }
            true
          }
          in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
            if (session.activeOverlay == ActiveOverlay.None && session.section == MainSection.TV) {
              val digit = (code - KeyEvent.KEYCODE_0).toString()
              if (numericChannelBuffer.length < 4) {
                numericChannelBuffer += digit
              }
              true
            } else {
              false
            }
          }
          else -> false
        }
      },
  ) {
    if (session.isFullscreen || isInPipMode) {
      FullscreenPlayerOverlay(
        uiState = uiState,
        viewModel = viewModel,
        visibleChannels = visibleChannels,
        allChannels = uiState.channels,
        onEnterPip = onEnterPip,
        modifier = Modifier
          .fillMaxSize()
          .onGloballyPositioned { coords ->
            onVideoBoundsChanged(coords.boundsInWindow().toAndroidRectF().toRect())
          },
      )
    } else {
      Row(modifier = Modifier.fillMaxSize()) {
        TvNavigationRail(
          currentSection = session.section,
          isSettingsOpen = session.activeOverlay is ActiveOverlay.Settings,
          isExpanded = session.isNavExpanded,
          onToggleExpand = { viewModel.toggleNavExpanded() },
          onSelectSection = { viewModel.selectSection(it) },
          onOpenSettings = { viewModel.openSettings() },
        )

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (session.section) {
            MainSection.TV -> TvGuideScreen(
              uiState = uiState,
              viewModel = viewModel,
              onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
            )
            MainSection.MOVIES -> MoviesScreen(uiState = uiState, viewModel = viewModel)
            MainSection.SHOWS -> ShowsScreen(uiState = uiState, viewModel = viewModel)
            MainSection.RECORDINGS -> RecordingsAndRemindersScreen(
              uiState = uiState,
              viewModel = viewModel,
              onPickRecordingsFolder = { recordingsFolderLauncher.launch(null) },
            )
            MainSection.MY_LIST -> MyListScreen(uiState = uiState, viewModel = viewModel)
            MainSection.SEARCH -> SearchScreen(uiState = uiState, viewModel = viewModel)
          }
        }
      }
    }

    // Active Overlays & Modals
    when (val overlay = session.activeOverlay) {
      ActiveOverlay.None -> Unit
      ActiveOverlay.Settings -> SettingsDrawerOverlay(
        uiState = uiState,
        viewModel = viewModel,
        onBackupData = { createBackupLauncher.launch("tiviplayer_backup.json") },
        onRestoreData = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
        onPickRecordingsFolder = { recordingsFolderLauncher.launch(null) },
      )
      ActiveOverlay.AddPlaylistWizard -> AddPlaylistWizardDialog(
        uiState = uiState,
        viewModel = viewModel,
        selectedLocalFileUri = localPlaylistUri,
        onPickLocalFile = { localM3uPicker.launch(arrayOf("*/*")) },
        onDismiss = { viewModel.closeOverlay() },
      )
      ActiveOverlay.AddEpgSource -> AddEpgSourceDialog(
        uiState = uiState,
        viewModel = viewModel,
        onDismiss = { viewModel.openOverlay(ActiveOverlay.Settings) },
      )
      is ActiveOverlay.ChannelOptions -> {
        uiState.channels.find { it.id == overlay.channelId }?.let { ch ->
          ChannelOptionsSheet(
            channel = ch,
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { viewModel.closeOverlay() },
          )
        }
      }
      is ActiveOverlay.GroupOptions -> {
        GroupOptionsSheet(
          groupId = overlay.groupId,
          uiState = uiState,
          viewModel = viewModel,
          onDismiss = { viewModel.closeOverlay() },
        )
      }
      ActiveOverlay.ManageGroups -> ManageGroupsDialog(
        uiState = uiState,
        viewModel = viewModel,
        onDismiss = { viewModel.closeOverlay() },
      )
      is ActiveOverlay.CopyMoveChannels -> CopyMoveChannelsDialog(
        sourceGroupId = overlay.sourceGroupId,
        uiState = uiState,
        viewModel = viewModel,
        onDismiss = { viewModel.closeOverlay() },
      )
      is ActiveOverlay.CustomRecording -> CustomRecordingDialog(
        initialChannel = overlay.channel,
        uiState = uiState,
        viewModel = viewModel,
        onDismiss = { viewModel.closeOverlay() },
      )
      is ActiveOverlay.ProgramDetails -> ProgramDetailsDialog(
        channel = overlay.channel,
        program = overlay.program,
        viewModel = viewModel,
        onDismiss = { viewModel.closeOverlay() },
      )
      is ActiveOverlay.PinPrompt -> PinPromptDialog(
        title = overlay.title,
        mode = overlay.mode,
        inputMethod = prefs.pinInputMethod,
        pendingAction = overlay.onVerifiedAction,
        errorMessage = session.pinErrorMessage,
        onSubmit = { pin, mode, act -> viewModel.submitPin(pin, mode, act) },
        onDismiss = { viewModel.closeOverlay() },
      )
    }

    // Active Program Reminder Floating Popup
    session.activeReminderPopup?.let { rem ->
      ReminderOverlayPopup(
        reminder = rem,
        timeoutSec = prefs.reminderPopupTimeoutSec,
        onWatch = {
          val ch = uiState.channels.find { it.id == rem.channelId }
          viewModel.dismissReminderPopup()
          if (ch != null) viewModel.playChannel(ch, goFullscreen = true)
        },
        onDismiss = { viewModel.dismissReminderPopup() },
      )
    }

    // Numeric Channel Zapping HUD
    AnimatedVisibility(
      visible = numericChannelBuffer.isNotEmpty(),
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(top = 24.dp, end = 24.dp),
    ) {
      Surface(
        color = palette.panelHeaderBg.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 8.dp,
      ) {
        Text(
          text = numericChannelBuffer,
          color = palette.accentLight,
          style = MaterialTheme.typography.headlineMedium,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
      }
    }

    // First-Launch Terms of Use Acceptance
    if (prefs.acceptedTermsOfUseVersion < 1) {
      TermsOfUseDialog(
        onAccept = { viewModel.acceptTerms() },
        onDecline = onExitApp,
      )
    }

    availableUpdate?.let { update ->
      UpdateDialog(
        update = update,
        isDownloading = isDownloadingUpdate,
        onDismiss = { availableUpdate = null },
        onInstall = {
          isDownloadingUpdate = true
          updateScope.launch {
            try {
              val url = update.apkUrl ?: error("No APK in release")
              val file = updateChecker.downloadApk(context, url)
              val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
              val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              runCatching { context.startActivity(intent) }
            } catch (_: Exception) {
              viewModel.showStatus(context.getString(R.string.update_failed))
              runCatching {
                context.startActivity(
                  Intent(Intent.ACTION_VIEW, Uri.parse(update.pageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
              }
            } finally {
              isDownloadingUpdate = false
              availableUpdate = null
            }
          }
        },
      )
    }

    // Status Banner / Toast
    AnimatedVisibility(
      visible = !session.statusBanner.isNullOrBlank(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 24.dp),
    ) {
      Surface(
        color = palette.panelHeaderBg,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 6.dp,
      ) {
        Text(
          text = session.statusBanner.orEmpty(),
          color = palette.textPrimary,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
      }
    }
  }
}
