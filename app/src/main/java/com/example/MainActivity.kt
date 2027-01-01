package com.example

import android.Manifest
import android.content.Context
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.auto.DrivingGuard
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.graphics.toRect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.db.TvPlayerDatabase
import com.example.data.network.UpdateChecker
import com.example.ui.TextInputTracker
import com.example.data.prefs.HoldGestures
import com.example.data.prefs.RemoteAction
import com.example.data.prefs.MultiViewSpec
import com.example.ui.ActiveOverlay
import com.example.ui.StartupUpdateBanner
import com.example.ui.excludingMihogar
import com.example.ui.GroupSelection
import com.example.ui.withScopedCatalog
import com.example.ui.MainSection
import com.example.ui.AnimeViewModel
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
import com.example.ui.screens.MiHogarScreen
import com.example.ui.screens.VodXugarScreen
import com.example.ui.screens.XugarVodKind
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.AnimeScreen
import com.example.ui.screens.RecordingsAndRemindersScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsDrawerOverlay
import com.example.ui.screens.ShowsScreen
import com.example.ui.screens.StrorrentScreen
import com.example.ui.screens.TvGuideScreen
import com.example.ui.zappingChannels
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.TiviPlayerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/** Actions executed directly by the ViewModel; UI-only actions stay on the legacy focus handlers. */
private val DIRECT_REMOTE_ACTIONS = setOf(
  RemoteAction.IGNORE, RemoteAction.WATCH_CHANNEL, RemoteAction.RETURN_TO_PLAYER,
  RemoteAction.SHOW_GROUPS, RemoteAction.SCROLL_CHANNELS_PAGE_UP, RemoteAction.SCROLL_CHANNELS_PAGE_DOWN,
  RemoteAction.SEARCH, RemoteAction.OPEN_IN_EXTERNAL_PLAYER, RemoteAction.CHANGE_FAVORITE_STATUS,
  RemoteAction.SHOW_TV_GUIDE_IN_OVERLAY_MODE, RemoteAction.TURN_ON_MOST_RECENT_CHANNEL,
  RemoteAction.TURN_ON_NEXT_CHANNEL, RemoteAction.TURN_ON_PREVIOUS_CHANNEL,
  RemoteAction.PLAY_PAUSE, RemoteAction.STOP_PLAYBACK, RemoteAction.GO_TO_LIVE_STREAM,
  RemoteAction.START_STOP_RECORDING, RemoteAction.RECORD, RemoteAction.SETTINGS,
  RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL, RemoteAction.SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL,
  RemoteAction.VOLUME_UP, RemoteAction.VOLUME_DOWN, RemoteAction.VOLUME_MUTE,
)

private fun isOkKey(keyCode: Int): Boolean =
  keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER ||
    keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

private fun isNavKey(keyCode: Int): Boolean =
  isOkKey(keyCode) || keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
    keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN

class MainActivity : ComponentActivity() {
  private val viewModel: TvPlayerViewModel by viewModels()
  private var isInPipState by mutableStateOf(false)
  private var videoBoundsRect: Rect? = null
  // OK long-press binding is only honored when the player OSD was hidden at key-down.
  private var okLongPressFromHiddenOsd = false
  override fun onUserInteraction() {
    super.onUserInteraction()
    viewModel.noteUserInteraction()
  }

  // Multiview tiles host native surfaces that keep Android focus; handle hidden-OSD DPAD at Activity level.
  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    // Focused text fields own their keys (Backspace, digits, navigation); remote bindings must not fire while typing.
    if (TextInputTracker.isActive) return super.dispatchKeyEvent(event)
    if (event.action == KeyEvent.ACTION_UP &&
      viewModel.captureRemoteKey(event.keyCode, event.scanCode)
    ) return true
    if (event.action == KeyEvent.ACTION_DOWN) {
      if (viewModel.captureRemoteKey(event.keyCode, event.scanCode)) return true
      val ui = viewModel.uiState.value
      val s = ui.session
      val osdVisible = s.isFullscreen && s.isPlayerOsdVisible
      // VOD playback has no channel list: D-pad only reveals the player OSD so focus navigates its buttons.
      if (s.activeOverlay == ActiveOverlay.None && s.isFullscreen && s.isVodFullscreen &&
        !s.isPlayerOsdVisible && isNavKey(event.keyCode) && !isOkKey(event.keyCode)
      ) {
        viewModel.setPlayerOsdVisible(true)
        return true
      }
      if (isOkKey(event.keyCode)) okLongPressFromHiddenOsd = s.isFullscreen && !s.isPlayerOsdVisible
      // Let Compose dialogs/pickers handle their own keys while open.
      if (s.activeOverlay == ActiveOverlay.None && s.isFullscreen && s.isMultiview &&
        s.multiviewChannelIds.size >= 2
      ) {
        val count = s.multiviewChannelIds.size
        when (event.keyCode) {
          KeyEvent.KEYCODE_BACK -> {
            if (osdVisible) {
              viewModel.setPlayerOsdVisible(false)
            } else {
              viewModel.exitMultiview()
              viewModel.setFullscreen(false)
            }
            return true
          }
          in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_0 -> {
            val command = if (event.keyCode == KeyEvent.KEYCODE_0) 10 else event.keyCode - KeyEvent.KEYCODE_0
            viewModel.handleMultiviewCommand(command)
            return true
          }
        }
        // With the OSD hidden the D-pad moves between tiles; with it visible Compose focus navigates.
        if (!osdVisible) {
          when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
              viewModel.setPlayerOsdVisible(true)
              return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
              viewModel.selectMultiviewSlot((s.activeMultiviewSlot - 1 + count) % count)
              return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
              event.startTracking()
              viewModel.selectMultiviewSlot((s.activeMultiviewSlot + 1) % count)
              return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
              if (s.activeMultiviewSlot >= 2) viewModel.selectMultiviewSlot(s.activeMultiviewSlot - 2)
              return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
              if (s.activeMultiviewSlot + 2 < count) viewModel.selectMultiviewSlot(s.activeMultiviewSlot + 2)
              return true
            }
          }
        }
      }
      // Player without controls: OK only restores the OSD (long-press keeps its configurable binding).
      if (s.activeOverlay == ActiveOverlay.None && s.isFullscreen && !s.isMultiview &&
        !s.isPlayerOsdVisible && isOkKey(event.keyCode)
      ) {
        if (viewModel.resolveRemoteAction(viewModel.remoteContext(), event.keyCode, event.scanCode, true) != null) {
          event.startTracking()
        }
        viewModel.setPlayerOsdVisible(true)
        return true
      }
      if (s.activeOverlay == ActiveOverlay.None) {
        val ctx = viewModel.remoteContext()
        if (viewModel.resolveRemoteAction(ctx, event.keyCode, event.scanCode, true) != null) {
          event.startTracking()
        }
        // OK only activates the focused UI control; with the OSD visible the D-pad navigates focus.
        val reserveForFocus = isOkKey(event.keyCode) || (osdVisible && isNavKey(event.keyCode))
        if (!reserveForFocus) {
          val bound = viewModel.resolveRemoteAction(ctx, event.keyCode, event.scanCode, false)
          if (bound != null && bound in DIRECT_REMOTE_ACTIONS) {
            return viewModel.executeRemoteAction(
              bound, viewModel.zappingChannelsCached(),
              if (event.repeatCount > 0) event.eventTime - event.downTime else 0L,
            )
          }
        }
      }
      // TiviMate progressive hold-scroll: ×2 at 3s, ×4 at 5s, ×8 at 7s.
      if (event.repeatCount > 0 && !s.isFullscreen && s.section == MainSection.TV &&
        s.activeOverlay == ActiveOverlay.None &&
        (event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN)
      ) {
        val dir = if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1
        val step = HoldGestures.scrollStep(event.eventTime - event.downTime)
        viewModel.emitHoldScroll(dir, step)
        return true
      }
    }
    return super.dispatchKeyEvent(event)
  }

  /** TiviMate-style long-press bindings (Hold OK / Hold Back / Hold Menu / Hold *). */
  override fun onKeyLongPress(keyCode: Int, event: KeyEvent): Boolean {
    if (TextInputTracker.isActive) return super.onKeyLongPress(keyCode, event)
    val s = viewModel.uiState.value.session
    if (s.activeOverlay != ActiveOverlay.None) {
      return super.onKeyLongPress(keyCode, event)
    }
    if (isOkKey(keyCode)) {
      // OK selects focused controls; its configurable long-press only applies in the player without controls.
      if (!(s.isFullscreen && okLongPressFromHiddenOsd)) return true
    } else if (s.isFullscreen && s.isMultiview && !s.isPlayerOsdVisible && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
      // TiviMate Multiview OSD: Add screen (Hold Right) while the multiscreen menu is hidden.
      viewModel.requestMultiviewMenuAction(0)
      return true
    }
    val action = viewModel.resolveRemoteAction(viewModel.remoteContext(), keyCode, event.scanCode, true)
      ?: return super.onKeyLongPress(keyCode, event)
    return viewModel.executeRemoteAction(action, viewModel.zappingChannelsCached())
  }



  private val requestLocationPermissions = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { DrivingGuard.start(this) }

  override fun attachBaseContext(newBase: Context) {
    val lang = newBase.getSharedPreferences("ar.tvplayer.tv_preferences", Context.MODE_PRIVATE)
      .getString("language", "system") ?: "system"
    val ctx = if (lang != "system") {
      val locale = java.util.Locale.forLanguageTag(lang)
      java.util.Locale.setDefault(locale)
      val config = android.content.res.Configuration(newBase.resources.configuration)
      config.setLocale(locale)
      newBase.createConfigurationContext(config)
    } else newBase
    super.attachBaseContext(ctx)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    runCatching {
      getExternalFilesDir(null)?.let { dir ->
        val marker = File(dir, "playback-active.txt")
        if (marker.exists()) {
          File(dir, "crash-last.txt").writeText(
            "SESSION_ENDED_UNCLEAN\n${marker.readText()}\n",
          )
          marker.delete()
        }
      }
    }
    runCatching { UpdateChecker.deleteStaleApks(this) }
    runCatching { com.example.strorrent.TorrentStreamBridge.clearOldDownloads(this) }
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      val writer = StringWriter()
      throwable.printStackTrace(PrintWriter(writer))
      val report = writer.toString()
      runCatching {
        File(filesDir, "crash-last.txt").writeText(report)
        getExternalFilesDir(null)?.let { File(it, "crash-last.txt").writeText(report) }
      }
      previousHandler?.uncaughtException(thread, throwable)
    }
    enableEdgeToEdge()
    handleIncomingIntent(intent)
    val hasLocationPermission =
      ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (hasLocationPermission) {
      DrivingGuard.start(this)
    } else {
      requestLocationPermissions.launch(
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
      )
    }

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
        focusColorId = uiState.prefs.focusColorId,
        textColorId = uiState.prefs.textColorId,
        fontScalePct = uiState.prefs.fontScalePct,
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

  override fun onDestroy() {
    runCatching { com.example.player.AutoFrameRateController.restore(window) }
    super.onDestroy()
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
  val startupUpdateBanner by viewModel.startupUpdateBanner.collectAsStateWithLifecycle()
  val palette = LocalTvPalette.current
  val formFactor = com.example.ui.theme.rememberFormFactor()
  val context = LocalContext.current
  val session = uiState.session
  val prefs = uiState.prefs

  var localPlaylistUri by remember { mutableStateOf<String?>(null) }
  var lastBackPressMs by remember { mutableLongStateOf(0L) }
  var numericChannelBuffer by remember { mutableStateOf("") }

  // Fullscreen playback draws edge to edge; a swipe from the edge brings the bars back transiently.
  LaunchedEffect(session.isFullscreen) {
    val window = (context as? Activity)?.window ?: return@LaunchedEffect
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (session.isFullscreen) {
      WindowCompat.setDecorFitsSystemWindows(window, false)
      controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      WindowCompat.setDecorFitsSystemWindows(window, true)
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  // TiviMate "Stop playback when inactive": warn 1 min before stopping, then stop playback.
  LaunchedEffect(prefs.remoteInactivitySec, session.isFullscreen) {
    val timeoutMs = prefs.remoteInactivitySec * 1000L
    if (timeoutMs <= 0L || !session.isFullscreen) return@LaunchedEffect
    var warned = false
    while (session.isFullscreen) {
      delay(1000L)
      val idleMs = android.os.SystemClock.elapsedRealtime() - viewModel.lastRemoteInteractionMs
      if (idleMs >= timeoutMs + 60_000L) {
        viewModel.playerController.stop()
        viewModel.setFullscreen(false)
        viewModel.showStatus("Playback stopped after inactivity")
        break
      } else if (idleMs >= timeoutMs && !warned) {
        warned = true
        viewModel.showStatus("Still watching?")
      }
    }
  }

  // TiviMate AFR: match display refresh rate to the decoded video frame rate during fullscreen playback.
  LaunchedEffect(
    session.isFullscreen,
    uiState.playback.isPlaying,
    uiState.playback.videoFrameRate,
    prefs.isAutoFrameRateEnabled,
    prefs.switchScreenRefreshRate,
  ) {
    val activity = context as? android.app.Activity
    if (session.isFullscreen && prefs.isAutoFrameRateEnabled && uiState.playback.videoFrameRate > 0f &&
      activity != null
    ) {
      runCatching {
        com.example.player.AutoFrameRateController.apply(
          activity.window,
          activity.windowManager.defaultDisplay,
          uiState.playback.videoFrameRate,
          prefs.switchScreenRefreshRate,
          enabled = true,
        )
      }
    } else if (activity != null) {
      runCatching { com.example.player.AutoFrameRateController.restore(activity.window) }
    }
  }

  LaunchedEffect(Unit) {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
    viewModel.remoteUiEvents.collect { action ->
      when (action) {
        RemoteAction.VOLUME_UP -> audio?.adjustVolume(android.media.AudioManager.ADJUST_RAISE, 0)
        RemoteAction.VOLUME_DOWN -> audio?.adjustVolume(android.media.AudioManager.ADJUST_LOWER, 0)
        RemoteAction.VOLUME_MUTE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          audio?.adjustVolume(android.media.AudioManager.ADJUST_TOGGLE_MUTE, 0)
        }
        RemoteAction.GO_BACK -> (context as? androidx.activity.ComponentActivity)
          ?.onBackPressedDispatcher?.onBackPressed()
        else -> Unit
      }
    }
  }

  LaunchedEffect(Unit) { viewModel.checkForUpdates() }
  LaunchedEffect(session.pendingInstallPath) {
    val path = session.pendingInstallPath
    if (path.isNullOrBlank()) return@LaunchedEffect
    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
      !context.packageManager.canRequestPackageInstalls()
    if (needsPermission) {
      viewModel.showStatus(context.getString(R.string.update_permission_needed))
      runCatching {
        context.startActivity(
          Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
          ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
      }
    } else {
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path))
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching { context.startActivity(intent) }
    }
    viewModel.clearPendingInstall()
  }

  val visibleChannels = remember(
    uiState.channels,
    uiState.groups,
    uiState.history,
    session.groupSelection,
    session.section,
    prefs.globalChannelSorting,
    prefs.showFavoriteChannelsFirst,
    prefs.showChannelsFromHiddenGroups,
  ) {
    viewModel.zappingChannelsCached()
  }

  LaunchedEffect(numericChannelBuffer) {
    if (numericChannelBuffer.isNotEmpty()) {
      delay(1_200L)
      val num = numericChannelBuffer.toIntOrNull()
      numericChannelBuffer = ""
      if (num != null && num > 0) {
        val target = visibleChannels.find { it.tvgChNo == num }
          ?: visibleChannels.getOrNull(num - 1)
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

  val overscanDp = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp *
    prefs.screenMarginsPerMille.coerceIn(0, 50)) / 1000f
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.videoBlack)
      .padding(all = if (isInPipMode) 0.dp else overscanDp.dp)
      .then(if (isInPipMode) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing))
      .onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        if (TextInputTracker.isActive) return@onPreviewKeyEvent false
        val code = keyEvent.nativeKeyEvent.keyCode
        val native = keyEvent.nativeKeyEvent
        val osdVisible = session.isFullscreen && session.isPlayerOsdVisible
        val bound = if (session.activeOverlay == ActiveOverlay.None &&
          !isOkKey(code) && !(osdVisible && isNavKey(code))
        ) {
          viewModel.resolveRemoteAction(viewModel.remoteContext(), code, native.scanCode, false)
        } else null
        if (bound != null && bound in DIRECT_REMOTE_ACTIONS &&
          viewModel.executeRemoteAction(bound, visibleChannels, native.eventTime - native.downTime)
        ) return@onPreviewKeyEvent true
        when (code) {
          KeyEvent.KEYCODE_MENU -> {
            // In fullscreen the player overlay owns MENU and toggles its OSD.
            if (session.isFullscreen) false else {
              viewModel.openSettings()
              true
            }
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
        onSystemBarsVisibility = { visible ->
          val window = (context as? Activity)?.window
          if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (visible) controller.show(WindowInsetsCompat.Type.systemBars())
            else controller.hide(WindowInsetsCompat.Type.systemBars())
          }
        },
        modifier = Modifier
          .fillMaxSize()
          .onGloballyPositioned { coords ->
            onVideoBoundsChanged(coords.boundsInWindow().toAndroidRectF().toRect())
          },
      )
    } else {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .then(
            if (session.activeOverlay != ActiveOverlay.None) {
              Modifier.focusProperties { canFocus = false }
            } else Modifier,
          ),
      ) {
        TvNavigationRail(
          currentSection = session.section,
          isSettingsOpen = session.activeOverlay is ActiveOverlay.Settings,
          isExpanded = session.isNavExpanded ?: (formFactor != com.example.ui.theme.FormFactor.PHONE),
          onToggleExpand = { viewModel.toggleNavExpanded(formFactor != com.example.ui.theme.FormFactor.PHONE) },
          onSelectSection = { viewModel.selectSection(it) },
          onOpenSettings = { viewModel.openSettings() },
        )

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          val scopedCatalog = remember(
            uiState.playlists, uiState.channels, uiState.groups, uiState.epgSources,
            uiState.programsByChannelXmlId, uiState.movieCategories, uiState.movies,
            uiState.seriesCategories, uiState.series, uiState.history, uiState.recordings,
            uiState.reminders,
          ) { uiState.excludingMihogar() }
          // Keep cached filtered lists but always bind the fresh session/prefs/playback state.
          val scoped = uiState.withScopedCatalog(scopedCatalog)
          when (session.section) {
            MainSection.TV -> {
              // TV shows only the TV provider's channels; XuGar TV has its own section.
              val tvState = scoped
              // Open on a real category instead of an unwieldy all-channels list. The applied flag
              // lives in the ViewModel so returning from fullscreen keeps the user's category.
              LaunchedEffect(tvState.groups, uiState.session.groupSelection) {
                val sel = uiState.session.groupSelection
                // A playlist sync recreates groups with new ids; re-pick the default by name.
                val staleGroup = sel is GroupSelection.CustomOrPlaylistGroup &&
                  tvState.groups.isNotEmpty() && tvState.groups.none { it.id == sel.groupId }
                val firstEntry = !viewModel.tvDefaultApplied
                if (!firstEntry && !staleGroup) return@LaunchedEffect
                if (!staleGroup && sel != GroupSelection.AllChannels) {
                  viewModel.tvDefaultApplied = true
                  return@LaunchedEffect
                }
                if (tvState.groups.isEmpty()) return@LaunchedEffect
                // Prefer the group of the channel that is already playing (auto-start / return to guide).
                val playingGroup = uiState.channels.find { it.id == uiState.session.playingChannelId }
                  ?.groupId?.takeIf { gid -> tvState.groups.any { it.id == gid } }
                val group = tvState.groups.firstOrNull { it.id == playingGroup }
                  ?: tvState.groups.firstOrNull { it.name.equals("CANALES 24/7", true) }
                  ?: tvState.groups.firstOrNull()
                if (group != null) {
                  viewModel.tvDefaultApplied = true
                  viewModel.selectGroup(GroupSelection.CustomOrPlaylistGroup(group.id))
                }
              }
              TvGuideScreen(
                uiState = tvState,
                viewModel = viewModel,
                onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
              )
            }
            MainSection.MIHOGAR -> MiHogarScreen(uiState = uiState, viewModel = viewModel)
            MainSection.VODXUGAR -> VodXugarScreen(
              kind = XugarVodKind.MOVIES,
              onPlay = { url, title, seriesId, episodes, index, showName, showImage,
                subtitleTitle, subtitleAltTitle, subtitleYear, subtitleSeason ->
                viewModel.playVodUrl(
                  url, title, seriesId, episodes, index, showName, showImage,
                  subtitleTitle, subtitleAltTitle, subtitleYear, subtitleSeason,
                )
              },
            )
            MainSection.SERIESXUGAR -> VodXugarScreen(
              kind = XugarVodKind.SERIES,
              onPlay = { url, title, seriesId, episodes, index, showName, showImage,
                subtitleTitle, subtitleAltTitle, subtitleYear, subtitleSeason ->
                viewModel.playVodUrl(
                  url, title, seriesId, episodes, index, showName, showImage,
                  subtitleTitle, subtitleAltTitle, subtitleYear, subtitleSeason,
                )
              },
            )
            MainSection.STRORRENT -> StrorrentScreen(viewModel = viewModel)
            MainSection.MOVIES -> MoviesScreen(uiState = scoped, viewModel = viewModel)
            MainSection.SHOWS -> ShowsScreen(uiState = scoped, viewModel = viewModel)
            MainSection.ANIME -> {
              val animeViewModel: AnimeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
              AnimeScreen(
                viewModel = animeViewModel,
                onPlay = { request -> viewModel.playAnime(request) },
                isVodPlaying = session.isVodFullscreen,
                modifier = Modifier.fillMaxSize(),
              )
            }
            MainSection.RECORDINGS -> RecordingsAndRemindersScreen(
              uiState = scoped,
              viewModel = viewModel,
              onPickRecordingsFolder = { recordingsFolderLauncher.launch(null) },
            )
            MainSection.MY_LIST -> MyListScreen(uiState = scoped, viewModel = viewModel)
            MainSection.SEARCH -> SearchScreen(uiState = scoped, viewModel = viewModel)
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
        onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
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
        // The startup PIN gate must not be dismissible.
        onDismiss = {
          if (overlay.onVerifiedAction != com.example.ui.PendingPinAction.UNLOCK_START) viewModel.closeOverlay()
        },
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



    session.availableUpdate?.let { update ->
      UpdateDialog(
        update = update,
        progress = session.updateProgress,
        onDismiss = { viewModel.dismissUpdate() },
        onInstall = { viewModel.downloadUpdate() },
      )
    }

    // Startup catalog refresh banner (bottom-right)
    AnimatedVisibility(
      visible = startupUpdateBanner != null,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 20.dp),
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      Surface(
        color = palette.panelHeaderBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 6.dp,
      ) {
        Text(
          text = when (startupUpdateBanner) {
            StartupUpdateBanner.COMPLETE -> stringResource(R.string.catalog_update_complete)
            StartupUpdateBanner.EPG_UPDATING -> stringResource(R.string.epg_update_in_progress)
            else -> stringResource(R.string.catalog_update_in_progress)
          },
          color = palette.textPrimary,
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
        )
      }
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
          modifier = Modifier
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
        )
      }
    }
  }
}
