package com.greatest.player.tv

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.greatest.player.core.autostart.AutostartPrefs
import com.greatest.player.core.backup.BackupManager
import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.EpgDao
import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.data.db.RecordingStatus
import com.greatest.player.core.files.FilePrefs
import com.greatest.player.core.domain.CatchupUrl
import com.greatest.player.core.domain.ChannelFilter
import com.greatest.player.core.epg.EpgImporter
import com.greatest.player.core.epg.EpgSourcePrefs
import com.greatest.player.core.guide.GuideLayout
import com.greatest.player.core.guide.GuidePrefs
import com.greatest.player.core.guide.GuideViewModel
import com.greatest.player.core.parental.ParentalPrefs
import com.greatest.player.core.player.PlaybackEngineId
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.player.PlayerFilters
import com.greatest.player.core.playlists.PlaylistRepository
import com.greatest.player.core.playlists.PlaylistViewModel
import com.greatest.player.core.playlists.PlaylistWizard
import com.greatest.player.core.playlists.WizardInput
import com.greatest.player.core.playlists.WizardType
import com.greatest.player.core.recording.RecordingPlan
import com.greatest.player.core.recording.RecordingPlanPrefs
import com.greatest.player.core.recording.RecordingRepository
import com.greatest.player.core.remotebuttons.RemoteButtonPrefs
import com.greatest.player.core.reminders.Reminder
import com.greatest.player.core.reminders.ReminderScheduler
import com.greatest.player.core.reminders.ReminderStore
import com.greatest.player.core.search.SearchHistoryPrefs
import com.greatest.player.core.smb.SmbConfig
import com.greatest.player.core.smb.SmbPrefs
import com.greatest.player.core.theme.GreatestPalette
import com.greatest.player.core.update.UpdateChecker
import com.greatest.player.core.update.UpdateConfig
import com.greatest.player.core.update.UpdatePrefs
import com.greatest.player.tv.R
import com.greatest.player.tv.platform.TermsActivity
import com.greatest.player.tv.platform.UpdateActivity
import com.greatest.player.tv.platform.WebViewActivity
import com.greatest.player.tv.ui.GreatestTvTheme
import com.greatest.player.tv.ui.tvFocusGroup
import com.greatest.player.tv.ui.tvFocusable
import com.greatest.player.tv.vod.TvVodDetail
import com.greatest.player.tv.vod.TvVodScreen
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/** TV home: TiviMate-style left sidebar with Live TV / Guide / Favorites / Playlists. */
@AndroidEntryPoint
class TvMainActivity : ComponentActivity() {

    @javax.inject.Inject
    lateinit var themePrefs: com.greatest.player.core.theme.ThemePrefs

    @javax.inject.Inject
    lateinit var syncPrefs: com.greatest.player.core.sync.SyncPrefs

    @javax.inject.Inject
    lateinit var syncEngine: com.greatest.player.core.sync.SyncEngine

    @javax.inject.Inject
    lateinit var appScope: kotlinx.coroutines.CoroutineScope

    @javax.inject.Inject
    lateinit var vodRepository: com.greatest.player.core.playlists.VodRepository

    @javax.inject.Inject
    lateinit var metadataClient: com.greatest.player.core.vod.MetadataClient

    @javax.inject.Inject
    lateinit var vodPrefs: com.greatest.player.core.vod.VodPrefs

    @javax.inject.Inject
    lateinit var playbackRepository: com.greatest.player.core.playlists.PlaybackRepository

    @javax.inject.Inject
    lateinit var parentalPrefs: ParentalPrefs

    @javax.inject.Inject
    lateinit var epgSourcePrefs: EpgSourcePrefs

    @javax.inject.Inject
    lateinit var epgImporter: EpgImporter

    @javax.inject.Inject
    lateinit var guidePrefs: GuidePrefs

    @javax.inject.Inject
    lateinit var searchHistoryPrefs: SearchHistoryPrefs

    @javax.inject.Inject
    lateinit var reminderStore: ReminderStore

    @javax.inject.Inject
    lateinit var reminderScheduler: ReminderScheduler

    @javax.inject.Inject
    lateinit var epgDao: EpgDao

    @javax.inject.Inject
    lateinit var shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs

    @javax.inject.Inject
    lateinit var upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs

    @javax.inject.Inject
    lateinit var playerPrefs: com.greatest.player.core.player.PlayerPrefs

    @javax.inject.Inject
    lateinit var recordingPlanPrefs: RecordingPlanPrefs

    @javax.inject.Inject
    lateinit var recordingRepository: RecordingRepository

    @javax.inject.Inject
    lateinit var remoteButtonPrefs: RemoteButtonPrefs

    @javax.inject.Inject
    lateinit var playlistRepository: PlaylistRepository

    @javax.inject.Inject
    lateinit var backupManager: BackupManager

    @javax.inject.Inject
    lateinit var filePrefs: FilePrefs

    @javax.inject.Inject
    lateinit var smbPrefs: SmbPrefs

    @javax.inject.Inject
    lateinit var updatePrefs: UpdatePrefs

    @javax.inject.Inject
    lateinit var updateChecker: UpdateChecker

    @javax.inject.Inject
    lateinit var autostartPrefs: AutostartPrefs

    private val viewModel: PlaylistViewModel by viewModels()
    private val guideViewModel: GuideViewModel by viewModels()
    private val statsViewModel: com.greatest.player.core.player.stats.StatsViewModel by viewModels()

    /** Registered by TvHome so Android Back navigates inside the app before asking to exit. */
    private var backHandler: (() -> Boolean)? = null

    /** First BACK arms the exit; a second one within 2 seconds finishes the activity. */
    private var lastBackAt = 0L

    /** Section requested by the in-player TV guide/history buttons. */
    private var navTarget = androidx.compose.runtime.mutableStateOf(Section.LIVE_TV to false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GreatestTvTheme(themePrefs) {
                TvHome(
                    viewModel,
                    guideViewModel,
                    statsViewModel,
                    themePrefs,
                    parentalPrefs,
                    syncPrefs,
                    syncEngine,
                    appScope,
                    vodRepository,
                    metadataClient,
                    vodPrefs,
                    playbackRepository,
                    shaderPrefs,
                    upscalerPrefs,
                    playerPrefs,
                    recordingPlanPrefs,
                    recordingRepository,
                    remoteButtonPrefs,
                    navTarget,
                    Phase3Deps(
                        epgSources = epgSourcePrefs,
                        epgImporter = epgImporter,
                        guidePrefs = guidePrefs,
                        searchHistory = searchHistoryPrefs,
                        reminders = reminderStore,
                        reminderScheduler = reminderScheduler,
                        epgDao = epgDao,
                    ),
                    PlatformDeps(
                        playlistRepository = playlistRepository,
                        backupManager = backupManager,
                        filePrefs = filePrefs,
                        smbPrefs = smbPrefs,
                        updatePrefs = updatePrefs,
                        updateChecker = updateChecker,
                        autostartPrefs = autostartPrefs,
                    ),
                    onRegisterBack = { backHandler = it },
                )
            }
        }
        onBackPressedDispatcher.addCallback(
            this,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (backHandler?.invoke() != true) confirmExit()
                }
            },
        )
        handleDeepLink(intent)
        // Multi-device pull on start (S1 v0.4-sync); debounced, no-op when unconfigured.
        appScope.launch { syncEngine.syncNow(force = false) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    /**
     * Applies configurable remote actions at activity level. Keys whose action needs a
     * playing engine or Compose's own click handling fall through to the default dispatcher.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN || !::remoteButtonPrefs.isInitialized) {
            return super.dispatchKeyEvent(event)
        }
        // shortcut: long OK relies on key repeats; switch to a press timer if a remote omits them.
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER ->
                if (event.repeatCount > 0) "ok_long" else "ok"
            KeyEvent.KEYCODE_DPAD_UP -> "dpad_up"
            KeyEvent.KEYCODE_DPAD_DOWN -> "dpad_down"
            KeyEvent.KEYCODE_DPAD_LEFT -> "dpad_left"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "dpad_right"
            KeyEvent.KEYCODE_BACK -> "back"
            else -> return super.dispatchKeyEvent(event)
        }
        val action = remoteButtonPrefs.actions.value[key] ?: return super.dispatchKeyEvent(event)
        val handled = when (action) {
            // Navigating only when needed keeps DPad focus working inside the destination.
            "Guide" -> if (navTarget.value.first != Section.GUIDE) {
                navTarget.value = Section.GUIDE to false
                true
            } else false
            "Info" -> if (navTarget.value.first != Section.STATS) {
                navTarget.value = Section.STATS to false
                true
            } else false
            "Back" -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            // Select/Record are Compose clicks; Rewind/Forward need a player this activity lacks.
            else -> false
        }
        return if (handled) true else super.dispatchKeyEvent(event)
    }

    private fun confirmExit() {
        val now = System.currentTimeMillis()
        if (now - lastBackAt < 2_000L) {
            finish()
            return
        }
        lastBackAt = now
        Toast.makeText(this, R.string.press_back_again_to_exit, Toast.LENGTH_SHORT).show()
    }

    /** `player://play` / `player://add` deep links (S4 v0.2). */
    private fun handleDeepLink(intent: Intent?) {
        when (intent?.getStringExtra("goto_section")) {
            "GUIDE" -> navTarget.value = Section.GUIDE to false
            "HISTORY" -> navTarget.value = Section.LIVE_TV to true
        }
        when (val link = com.greatest.player.core.domain.DeepLinks.parse(intent?.dataString)) {
            is com.greatest.player.core.domain.DeepLink.Play ->
                PlayerActivity.start(
                    this, link.url, name = link.name ?: "",
                    isVod = link.vod,
                    title = link.name,
                )
            is com.greatest.player.core.domain.DeepLink.Add ->
                viewModel.addPlaylist(link.url, link.name)
            null -> Unit
        }
    }
}

/** Sidebar row with icon, TiviMate-style selected highlight. */
@Composable
private fun SidebarRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                MaterialTheme.shapes.small,
            )
            .tvFocusable()
            .clickable(onClick = onClick)
            .padding(horizontal = if (expanded) 12.dp else 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(24.dp),
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            },
        )
        if (expanded) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
        }
    }
}

/** Phase 3 core stores and services, injected once and shared by the TV screens. */
private data class Phase3Deps(
    val epgSources: EpgSourcePrefs,
    val epgImporter: EpgImporter,
    val guidePrefs: GuidePrefs,
    val searchHistory: SearchHistoryPrefs,
    val reminders: ReminderStore,
    val reminderScheduler: ReminderScheduler,
    val epgDao: EpgDao,
)

/** Phase 5 platform services shared by the TV settings screens. */
private data class PlatformDeps(
    val playlistRepository: PlaylistRepository,
    val backupManager: BackupManager,
    val filePrefs: FilePrefs,
    val smbPrefs: SmbPrefs,
    val updatePrefs: UpdatePrefs,
    val updateChecker: UpdateChecker,
    val autostartPrefs: AutostartPrefs,
)

private const val PIN_CHANNELS = "channels"
private const val PIN_RECORDINGS = "recordings"
private const val PIN_SETTINGS = "settings"

private enum class Section(val labelRes: Int) {
    LIVE_TV(R.string.nav_live_tv),
    GUIDE(R.string.nav_guide),
    MOVIES(R.string.nav_movies),
    TV_SHOWS(R.string.nav_tv_shows),
    FAVORITES(R.string.nav_favorites),
    RECORDINGS(R.string.nav_recordings),
    STATS(R.string.nav_stats),
    SETTINGS(R.string.nav_settings),
    PLAYLISTS(R.string.nav_playlists),
}

@Composable
private fun TvHome(
    viewModel: PlaylistViewModel,
    guideViewModel: GuideViewModel,
    statsViewModel: com.greatest.player.core.player.stats.StatsViewModel,
    themePrefs: com.greatest.player.core.theme.ThemePrefs,
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs,
    syncPrefs: com.greatest.player.core.sync.SyncPrefs,
    syncEngine: com.greatest.player.core.sync.SyncEngine,
    appScope: kotlinx.coroutines.CoroutineScope,
    vodRepository: com.greatest.player.core.playlists.VodRepository,
    metadataClient: com.greatest.player.core.vod.MetadataClient,
    vodPrefs: com.greatest.player.core.vod.VodPrefs,
    playbackRepository: com.greatest.player.core.playlists.PlaybackRepository,
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
    playerPrefs: com.greatest.player.core.player.PlayerPrefs,
    recordingPlanPrefs: RecordingPlanPrefs,
    recordingRepository: RecordingRepository,
    remotePrefs: RemoteButtonPrefs,
    navTarget: androidx.compose.runtime.MutableState<Pair<Section, Boolean>>,
    phase3: Phase3Deps,
    platform: PlatformDeps,
    onRegisterBack: ((() -> Boolean)?) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val guideState by guideViewModel.state.collectAsState()
    val statsState by statsViewModel.state.collectAsState()
    val context = LocalContext.current
    val sessionUnlocked by parentalPrefs.sessionUnlocked.collectAsState()
    val parentalState by parentalPrefs.state.collectAsState()
    var section by remember { mutableStateOf(navTarget.value.first) }
    var sidebarExpanded by remember { mutableStateOf(true) }
    var pendingSettingsPin by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(navTarget.value) {
        section = navTarget.value.first
    }
    LaunchedEffect(section) {
        navTarget.value = section to navTarget.value.second
    }

    /** Repository arms the alarm at pre-roll; the plan keeps the original programme time. */
    fun schedulePlan(plan: RecordingPlan) {
        appScope.launch {
            recordingRepository.schedule(
                channelId = plan.channelId,
                name = plan.name,
                url = plan.url,
                startAt = RecordingPlanPrefs.fireAt(plan),
                durationMs = RecordingPlanPrefs.endAt(plan) - RecordingPlanPrefs.fireAt(plan),
            )
            recordingPlanPrefs.add(plan)
        }
    }

    Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .width(if (sidebarExpanded) 240.dp else 64.dp)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(if (sidebarExpanded) 12.dp else 6.dp)
                .tvFocusGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (sidebarExpanded) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Filled.List,
                    contentDescription = stringResource(
                        if (sidebarExpanded) R.string.sidebar_collapse else R.string.sidebar_expand,
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { sidebarExpanded = !sidebarExpanded },
                )
            }
            SidebarRow(
                icon = Icons.Filled.Search,
                label = stringResource(R.string.action_search),
                selected = false,
                expanded = sidebarExpanded,
                onClick = { section = Section.LIVE_TV },
            )
            Section.entries.forEach { item ->
                val icon = when (item) {
                    Section.LIVE_TV -> Icons.Filled.PlayArrow
                    Section.GUIDE -> Icons.Filled.DateRange
                    Section.MOVIES -> Icons.Filled.Star
                    Section.TV_SHOWS -> Icons.Filled.DateRange
                    Section.FAVORITES -> Icons.Filled.Star
                    Section.RECORDINGS -> Icons.Filled.Favorite
                    Section.STATS -> Icons.Filled.Info
                    Section.SETTINGS -> Icons.Filled.Settings
                    Section.PLAYLISTS -> Icons.Filled.List
                }
                SidebarRow(icon, stringResource(item.labelRes), section == item, sidebarExpanded) {
                    if (item == Section.SETTINGS && parentalState.hasPin &&
                        parentalPrefs.requiresPin(PIN_SETTINGS) && !sessionUnlocked
                    ) {
                        pendingSettingsPin = true
                    } else {
                        section = item
                    }
                }
            }
        }

        var vodDetail by remember(section) { mutableStateOf<com.greatest.player.core.data.db.VodEntity?>(null) }
        androidx.compose.runtime.DisposableEffect(section, vodDetail) {
            onRegisterBack {
                when {
                    vodDetail != null -> { vodDetail = null; true }
                    section != Section.LIVE_TV -> { section = Section.LIVE_TV; true }
                    else -> false
                }
            }
            onDispose { onRegisterBack(null) }
        }
        Box(modifier = Modifier.weight(1f).padding(16.dp)) {
            if (vodDetail != null) {
                TvVodDetail(
                    item = vodDetail!!,
                    repository = vodRepository,
                    metadata = metadataClient,
                    prefs = vodPrefs,
                    scope = appScope,
                    onBack = { vodDetail = null },
                    onPlay = { url, title ->
                        PlayerActivity.start(context, url, name = title, isVod = true, title = title)
                    },
                )
            } else when (section) {
                Section.LIVE_TV -> TvLiveTv(state, guideState, viewModel, parentalPrefs,
                    playbackRepository, navTarget.value.second, phase3.searchHistory,
                    onOpenGuide = { section = Section.GUIDE },
                    onSchedulePlan = ::schedulePlan,
                ) { channel ->
                    PlayerActivity.start(context, channel.url, channel.id, channel.name)
                }
                Section.GUIDE -> TvGuideScreen(guideState, viewModel, phase3, parentalPrefs, ::schedulePlan)
                Section.MOVIES, Section.TV_SHOWS -> TvVodScreen(
                    kind = if (section == Section.MOVIES) "movie" else "series",
                    repository = vodRepository,
                    metadata = metadataClient,
                    prefs = vodPrefs,
                    scope = appScope,
                    onOpenDetail = { vodDetail = it },
                )
                Section.FAVORITES -> TvChannelGrid(
                    state = state,
                    channels = state.channels.filter { it.isFavorite },
                    onPlay = { channel ->
                        PlayerActivity.start(context, channel.url, channel.id, channel.name)
                    },
                )
                Section.RECORDINGS -> TvRecordings(state, viewModel, recordingPlanPrefs)
                Section.STATS -> TvStats(statsState)
                Section.SETTINGS -> TvSettings(
                    state,
                    guideState,
                    themePrefs,
                    viewModel,
                    parentalPrefs,
                    phase3,
                    syncPrefs,
                    syncEngine,
                    appScope,
                    vodPrefs,
                    shaderPrefs,
                    upscalerPrefs,
                    playerPrefs,
                    recordingPlanPrefs,
                    remotePrefs,
                    platform,
                )
                Section.PLAYLISTS -> TvPlaylists(state, viewModel, platform, phase3)
            }
            state.message?.takeIf { it.isNotBlank() }?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.shapes.small,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        if (pendingSettingsPin) {
            TvPinDialog(
                title = stringResource(R.string.pin_enter_settings),
                parentalPrefs = parentalPrefs,
                onDismiss = { pendingSettingsPin = false },
                onVerify = { pin ->
                    parentalPrefs.verify(pin).also { ok -> if (ok) section = Section.SETTINGS }
                },
            )
        }
    }
}

@Composable
private fun TvLiveTv(
    state: PlaylistViewModel.UiState,
    guideState: GuideViewModel.UiState,
    viewModel: PlaylistViewModel,
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs,
    playbackRepository: com.greatest.player.core.playlists.PlaybackRepository,
    initialHistory: Boolean,
    searchHistory: SearchHistoryPrefs,
    onOpenGuide: () -> Unit,
    onSchedulePlan: (RecordingPlan) -> Unit,
    onPlay: (ChannelEntity) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val recentQueries by searchHistory.queries.collectAsState()
    val focusManager = LocalFocusManager.current
    var group by remember { mutableStateOf<String?>(null) }
    var quality by remember { mutableStateOf<String?>(null) }
    var recordTarget by remember { mutableStateOf<ChannelEntity?>(null) }
    var recordBefore by remember { mutableStateOf(0) }
    var recordAfter by remember { mutableStateOf(0) }
    var showPinDialog by remember { mutableStateOf(false) }
    val parentalState by parentalPrefs.state.collectAsState()
    val sessionUnlocked by parentalPrefs.sessionUnlocked.collectAsState()
    val filtered = ChannelFilter
        .apply(state.channels, state.epgNow, ChannelFilter.Criteria(query, group, quality))
        .filter { parentalPrefs.allows(it.groupName) }
    val groups = state.channels.mapNotNull { it.groupName }.distinct().sorted()
    val qualityBuckets = ChannelFilter.QUALITY_BUCKETS.filter { bucket ->
        state.channels.any { ChannelFilter.qualityOf(it.name, it.groupName) == bucket }
    }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(initialHistory) }
    var history by remember { mutableStateOf<List<ChannelEntity>>(emptyList()) }
    var selectedChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    val visible = if (favoritesOnly) filtered.filter { it.isFavorite } else filtered
    val shown = if (showHistory) history else visible
    LaunchedEffect(state.channels) {
        history = playbackRepository.recent().mapNotNull { position ->
            state.channels.firstOrNull { it.id == position.channelId }
        }
    }
    LaunchedEffect(shown) {
        if (selectedChannel == null || selectedChannel !in shown) selectedChannel = shown.firstOrNull()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.action_search)) },
                modifier = Modifier.width(420.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    searchHistory.add(query)
                    focusManager.clearFocus()
                }),
            )
            TextButton(onClick = { searchHistory.add(query) }) {
                Text(stringResource(R.string.action_search))
            }
            TextButton(
                onClick = viewModel::checkChannelHealth,
                enabled = !state.healthBusy && state.channels.isNotEmpty(),
            ) {
                Text(
                    if (state.healthBusy) {
                        stringResource(R.string.health_checking)
                    } else {
                        stringResource(R.string.health_check)
                    },
                )
            }
            val summary = state.healthSummary
            if (summary.total > 0 && summary.total != summary.unchecked) {
                Text(
                    text = stringResource(
                        R.string.health_summary,
                        summary.ok,
                        summary.total,
                        summary.dead + summary.timeout + summary.error,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (parentalState.lockedGroups.isNotEmpty() && !sessionUnlocked) {
                TextButton(onClick = { showPinDialog = true }) {
                    Text(stringResource(R.string.parental_locked_count, parentalState.lockedGroups.size))
                }
            }
        }

        if (recentQueries.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.tv_recent_searches),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                recentQueries.forEach { recent ->
                    FilterChip(
                        selected = query == recent,
                        onClick = { query = recent },
                        label = { Text(recent) },
                    )
                }
                TextButton(onClick = { searchHistory.clear() }) {
                    Text(stringResource(R.string.action_clear))
                }
            }
        }

        // TiviMate-style three-column live view (S1 ui-polish): groups, channels, EPG.
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp)
                    .tvFocusGroup(),
            ) {
                TvGroupRow(stringResource(R.string.group_all_playlists), group == null && !favoritesOnly) {
                    group = null; favoritesOnly = false
                }
                TvGroupRow(stringResource(R.string.nav_favorites), favoritesOnly) {
                    favoritesOnly = true; group = null
                }
                TvGroupRow(stringResource(R.string.group_all_channels), false) {
                    group = null; favoritesOnly = false
                }
                Text(
                    text = stringResource(R.string.group_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp),
                )
                groups.forEach { candidate ->
                    TvGroupRow(candidate, group == candidate && !favoritesOnly) {
                        group = candidate; favoritesOnly = false
                    }
                }
            }

            Column(modifier = Modifier.width(360.dp).fillMaxSize().padding(horizontal = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TvQuickCard(Icons.Filled.DateRange, stringResource(R.string.quick_tv_guide)) { onOpenGuide() }
                    TvQuickCard(
                        Icons.Filled.PlayArrow,
                        if (showHistory) {
                            stringResource(R.string.group_all_channels)
                        } else {
                            stringResource(R.string.quick_history)
                        },
                    ) {
                        showHistory = !showHistory
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    qualityBuckets.forEach { bucket ->
                        TextButton(onClick = {
                            quality = if (quality == bucket) null else bucket
                        }) {
                            Text(
                                bucket,
                                color = if (quality == bucket) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(shown, key = { it.id }) { channel ->
                        TvLiveChannelRow(
                            channel = channel,
                            nowPlaying = state.epgNow[channel.tvgId],
                            status = state.health[channel.id]?.status,
                            selected = selectedChannel?.id == channel.id,
                            onSelect = { selectedChannel = channel },
                            onPlay = { onPlay(channel) },
                            onLongClick = { recordTarget = channel },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp),
            ) {
                TvEpgPanel(selectedChannel, guideState)
            }
        }
    }

    recordTarget?.let { channel ->
        TvRecordDurationDialog(
            channelName = channel.name,
            beforeMin = recordBefore,
            afterMin = recordAfter,
            onBeforeChange = { recordBefore = it },
            onAfterChange = { recordAfter = it },
            onDismiss = { recordTarget = null },
            onConfirm = { minutes ->
                recordTarget = null
                if (recordBefore == 0 && recordAfter == 0) {
                    viewModel.recordChannel(channel.id, channel.name, channel.url, minutes)
                } else {
                    onSchedulePlan(
                        RecordingPlan(
                            channelId = channel.id,
                            name = channel.name,
                            url = channel.url,
                            startAt = System.currentTimeMillis(),
                            durationMs = minutes * 60_000L,
                            beforeMin = recordBefore,
                            afterMin = recordAfter,
                        ),
                    )
                }
            },
        )
    }

    if (showPinDialog) {
        TvPinDialog(
            title = stringResource(R.string.pin_enter),
            parentalPrefs = parentalPrefs,
            onDismiss = { showPinDialog = false },
            onVerify = { pin -> parentalPrefs.verify(pin) },
        )
    }
}

/** Quick-access card for the live TV guide and history (TiviMate reference 4.jpeg). */
@Composable
private fun TvQuickCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .width(160.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
            .tvFocusable()
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/** Sidebar-style group row from the TiviMate reference. */
@Composable
private fun TvGroupRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                MaterialTheme.shapes.small,
            )
            .tvFocusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
        )
    }
}

/** Channel row with logo and "what's on" text, mirroring the TV reference. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvLiveChannelRow(
    channel: ChannelEntity,
    nowPlaying: String?,
    status: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.shapes.small,
            )
            .tvFocusable()
            .combinedClickable(
                onClick = { onSelect(); onPlay() },
                onLongClick = onLongClick,
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = channel.logo,
            contentDescription = null,
            modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small),
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = nowPlaying?.let { stringResource(R.string.channel_now, it) }
                    ?: channel.groupName.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (status != null) {
            Text(
                text = if (status == "ok") stringResource(R.string.channel_health_ok) else "!",
                style = MaterialTheme.typography.labelSmall,
                color = if (status == "ok") {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}

/** Right-hand EPG panel: preview header plus the selected channel's programme blocks. */
@Composable
private fun TvEpgPanel(channel: ChannelEntity?, guide: GuideViewModel.UiState) {
    if (channel == null) {
        Text(
            text = stringResource(R.string.epg_select_channel),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val blocks = guide.rows.firstOrNull { it.channelId == channel.id }?.blocks.orEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = channel.logo,
            contentDescription = null,
            modifier = Modifier.size(130.dp).padding(12.dp).clip(MaterialTheme.shapes.small),
            contentScale = ContentScale.Fit,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
            Text(
                text = stringResource(R.string.epg_live),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    Text(
        text = stringResource(R.string.epg_programme_guide),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(blocks, key = { "${it.startLabel}-${it.title}" }) { block ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (block.isNow) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        MaterialTheme.shapes.small,
                    )
                    .padding(8.dp),
            ) {
                Text(
                    text = block.startLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(64.dp),
                )
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** PIN entry dialog; verify() records failures and resets them on success. */
@Composable
private fun TvPinDialog(
    title: String,
    parentalPrefs: ParentalPrefs,
    onDismiss: () -> Unit,
    onVerify: (pin: String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    val failedAttempts by parentalPrefs.failedAttempts.collectAsState()
    val lockedUntil by parentalPrefs.lockedUntil.collectAsState()
    val locked = parentalPrefs.isLockedOut()
    LaunchedEffect(lockedUntil) {
        val remaining = lockedUntil - System.currentTimeMillis()
        if (remaining > 0) {
            delay(remaining)
            wrongPin = false // recompute isLockedOut() when the timeout expires
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                    label = { Text(stringResource(R.string.pin_label)) },
                    singleLine = true,
                )
                if (locked) {
                    Text(
                        text = stringResource(
                            R.string.pin_locked,
                            ((lockedUntil - System.currentTimeMillis()) / 1_000).coerceAtLeast(0) + 1,
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else if (failedAttempts > 0) {
                    Text(
                        text = stringResource(R.string.pin_attempts_left, (5 - failedAttempts).coerceAtLeast(0)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (wrongPin && !locked) {
                    Text(
                        text = stringResource(R.string.pin_wrong),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (pin.isNotBlank() && onVerify(pin)) onDismiss() else wrongPin = pin.isNotBlank()
                },
                enabled = !locked && pin.isNotBlank(),
            ) {
                Text(stringResource(R.string.pin_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun TvRecordDurationDialog(
    channelName: String,
    beforeMin: Int,
    afterMin: Int,
    onBeforeChange: (Int) -> Unit,
    onAfterChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (minutes: Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.record_title, channelName)) },
        text = {
            Column {
                Text(stringResource(R.string.record_duration_prompt))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(15, 30, 60, 120).forEach { minutes ->
                        TextButton(onClick = { onConfirm(minutes) }) {
                            Text(stringResource(R.string.duration_minutes_short, minutes))
                        }
                    }
                }
                TvRecordMarginsRow(beforeMin, afterMin, onBeforeChange, onAfterChange)
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Pre/post-roll choices shared by channel and guide scheduling. */
@Composable
private fun TvRecordMarginsRow(
    beforeMin: Int,
    afterMin: Int,
    onBeforeChange: (Int) -> Unit,
    onAfterChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            Triple(stringResource(R.string.record_before), beforeMin, onBeforeChange),
            Triple(stringResource(R.string.record_after), afterMin, onAfterChange),
        ).forEach { (label, selected, change) ->
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0, 5, 10).forEach { minutes ->
                        TextButton(
                            onClick = { change(minutes) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 6.dp, vertical = 0.dp,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.duration_minutes_short, minutes),
                                color = if (selected == minutes) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class SettingsDestination(val labelRes: Int) {
    GENERAL(R.string.settings_nav_general),
    PLAYLISTS(R.string.settings_nav_playlists),
    EPG(R.string.settings_nav_epg),
    APPEARANCE(R.string.settings_nav_appearance),
    PLAYBACK(R.string.settings_nav_playback),
    REMOTE(R.string.settings_nav_remote),
    PARENTAL(R.string.settings_nav_parental),
    RECORDINGS(R.string.settings_nav_recordings),
    SYNC(R.string.settings_nav_sync),
    FILES(R.string.settings_nav_files),
    SMB(R.string.settings_nav_smb),
    UPDATES(R.string.settings_nav_updates),
    ABOUT(R.string.settings_nav_about),
}

@Composable
private fun TvSettings(
    state: PlaylistViewModel.UiState,
    guide: GuideViewModel.UiState,
    themePrefs: com.greatest.player.core.theme.ThemePrefs,
    viewModel: PlaylistViewModel,
    parentalPrefs: ParentalPrefs,
    phase3: Phase3Deps,
    syncPrefs: com.greatest.player.core.sync.SyncPrefs,
    syncEngine: com.greatest.player.core.sync.SyncEngine,
    appScope: kotlinx.coroutines.CoroutineScope,
    vodPrefs: com.greatest.player.core.vod.VodPrefs,
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
    playerPrefs: com.greatest.player.core.player.PlayerPrefs,
    recordingPlanPrefs: RecordingPlanPrefs,
    remotePrefs: RemoteButtonPrefs,
    platform: PlatformDeps,
) {
    val settings by themePrefs.settings.collectAsState()
    val autostartEnabled by platform.autostartPrefs.enabled.collectAsState()
    var destination by remember { mutableStateOf(SettingsDestination.GENERAL) }
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(220.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(end = 12.dp)
                .tvFocusGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            SettingsDestination.entries.forEach { item ->
                TextButton(
                    onClick = { destination = item },
                    modifier = Modifier.fillMaxWidth().tvFocusable(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                ) {
                    Text(
                        stringResource(item.labelRes),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                        color = if (destination == item) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxSize().padding(start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(destination.labelRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            when (destination) {
                SettingsDestination.GENERAL -> TvSettingsPane {
                    Text(
                        stringResource(R.string.settings_theme_mode),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.greatest.player.core.theme.ThemeMode.entries.forEach { mode ->
                            TextButton(onClick = { themePrefs.update(settings.copy(mode = mode)) }) {
                                Text(
                                    mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                    color = if (settings.mode == mode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.settings_density),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.greatest.player.core.theme.ThemeDensity.entries.forEach { density ->
                            TextButton(onClick = { themePrefs.update(settings.copy(density = density)) }) {
                                Text(
                                    density.label,
                                    color = if (settings.density == density) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    FilterChip(
                        selected = autostartEnabled,
                        onClick = { platform.autostartPrefs.set(!autostartEnabled) },
                        label = { Text(stringResource(R.string.settings_autostart)) },
                    )
                    val vodKey by vodPrefs.omdbKey.collectAsState()
                    var keyInput by remember(vodKey) { mutableStateOf(vodKey) }
                    Text(
                        stringResource(R.string.settings_imdb_note),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it },
                            label = { Text(stringResource(R.string.settings_omdb_key)) },
                            singleLine = true,
                            modifier = Modifier.width(420.dp),
                        )
                        TextButton(onClick = { vodPrefs.saveOmdbKey(keyInput) }) {
                            Text(stringResource(R.string.action_save))
                        }
                        Text(
                            text = if (vodKey.isBlank()) {
                                stringResource(R.string.settings_imdb_no_key)
                            } else {
                                stringResource(R.string.settings_key_saved)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SettingsDestination.PLAYLISTS -> TvSettingsPane {
                    TvAddPlaylistForm(platform.playlistRepository, phase3.epgSources, state.busy)
                }
                SettingsDestination.EPG -> TvSettingsPane {
                    TvSettingsEpgPanel(state, guide, phase3)
                }
                SettingsDestination.APPEARANCE -> TvSettingsPane {
                    Text(stringResource(R.string.settings_accent), style = MaterialTheme.typography.titleSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        com.greatest.player.core.theme.AccentPalette.ALL.forEach { swatch ->
                            TextButton(onClick = { themePrefs.update(settings.copy(accent = swatch.label)) }) {
                                Text(
                                    swatch.label,
                                    color = if (settings.accent == swatch.label) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.settings_background),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        com.greatest.player.core.theme.BackgroundPalette.ALL.forEach { swatch ->
                            TextButton(onClick = { themePrefs.update(settings.copy(background = swatch.label)) }) {
                                Text(
                                    swatch.label,
                                    color = if (settings.background == swatch.label) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.settings_transparency),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Slider(
                        value = settings.uiAlpha,
                        valueRange = 0.4f..1f,
                        onValueChange = { themePrefs.update(settings.copy(uiAlpha = it)) },
                    )
                    Text(
                        text = "${(settings.uiAlpha * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                SettingsDestination.PLAYBACK -> TvSettingsPane {
                    VideoFiltersSection(shaderPrefs, upscalerPrefs, playerPrefs)
                }
                SettingsDestination.REMOTE -> TvSettingsPane { TvSettingsRemotePanel(remotePrefs) }
                SettingsDestination.PARENTAL -> TvSettingsPane {
                    TvParentalSection(viewModel, parentalPrefs, phase3.guidePrefs)
                }
                SettingsDestination.RECORDINGS -> TvRecordings(state, viewModel, recordingPlanPrefs)
                SettingsDestination.SYNC -> TvSettingsPane {
                    TvSyncSection(syncPrefs, syncEngine, appScope)
                }
                SettingsDestination.FILES -> TvSettingsPane {
                    TvFilesSection(platform.backupManager, platform.filePrefs, appScope)
                }
                SettingsDestination.SMB -> TvSettingsPane {
                    TvSmbSection(platform.smbPrefs)
                }
                SettingsDestination.UPDATES -> TvSettingsPane {
                    TvUpdateSection(platform.updatePrefs, platform.updateChecker, appScope)
                }
                SettingsDestination.ABOUT -> TvSettingsPane { TvSettingsAboutPanel() }
            }
        }
    }
}

@Composable
private fun TvSettingsPane(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun TvSettingsEpgPanel(
    state: PlaylistViewModel.UiState,
    guide: GuideViewModel.UiState,
    phase3: Phase3Deps,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sources by phase3.epgSources.sources.collectAsState()
    val guideSettings by phase3.guidePrefs.settings.collectAsState()
    val reminders by phase3.reminders.reminders.collectAsState()
    val playlistId = state.activePlaylistId
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("0") }
    var assignToActive by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    var interval by remember(guideSettings.updateIntervalHours) {
        mutableStateOf(guideSettings.updateIntervalHours.toString())
    }
    var offset by remember(guideSettings.offsetMinutes) {
        mutableStateOf(guideSettings.offsetMinutes.toString())
    }
    var pastDays by remember(guideSettings.pastDays) {
        mutableStateOf(guideSettings.pastDays.toString())
    }

    Text(
        text = if (guide.rows.isEmpty()) {
            stringResource(R.string.epg_no_guide)
        } else {
            stringResource(R.string.epg_guide_rows, guide.rows.size)
        },
        style = MaterialTheme.typography.bodyLarge,
    )
    if (guide.rows.isNotEmpty()) {
        Text(
            text = stringResource(
                R.string.epg_guide_summary,
                guide.rows.distinctBy { it.channelId }.size,
                guide.rows.sumOf { it.blocks.size },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Text(stringResource(R.string.epg_sources_title), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.epg_source_name)) },
            modifier = Modifier.width(220.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text(stringResource(R.string.epg_source_url)) },
            modifier = Modifier.width(420.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = priority,
            onValueChange = { priority = it.filter { c -> c.isDigit() || c == '-' } },
            label = { Text(stringResource(R.string.epg_source_priority)) },
            modifier = Modifier.width(120.dp),
            singleLine = true,
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = assignToActive,
            onClick = { assignToActive = !assignToActive },
            label = { Text(stringResource(R.string.epg_assign_active)) },
        )
        TextButton(onClick = {
            try {
                phase3.epgSources.add(
                    name,
                    url,
                    if (assignToActive) playlistId else null,
                    priority.toIntOrNull() ?: 0,
                )
                name = ""
                url = ""
                priority = "0"
                message = context.getString(R.string.epg_source_added)
            } catch (error: IllegalArgumentException) {
                message = context.getString(R.string.epg_source_error, error.message.orEmpty())
            }
        }) {
            Text(stringResource(R.string.epg_source_add))
        }
    }
    sources.forEach { source ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.epg_source_summary,
                    source.name,
                    source.priority,
                    source.url,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = {
                phase3.epgSources.setEnabled(source.id, !source.enabled)
            }) {
                Text(
                    stringResource(
                        if (source.enabled) R.string.epg_source_disable else R.string.epg_source_enable,
                    ),
                )
            }
            TextButton(onClick = {
                scope.launch {
                    val result = phase3.epgImporter.import(source, guideSettings, playlistId)
                    message = result.fold(
                        onSuccess = { count -> context.getString(R.string.epg_import_success, count) },
                        onFailure = { error ->
                            val detail = error.message?.takeIf { it.isNotBlank() }
                                ?: error::class.simpleName.orEmpty()
                            context.getString(R.string.epg_import_failed, detail)
                        },
                    )
                }
            }) {
                Text(stringResource(R.string.epg_import_now))
            }
            TextButton(onClick = { phase3.epgSources.remove(source.id) }) {
                Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
            }
        }
    }

    Text(stringResource(R.string.epg_guide_settings), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = interval,
            onValueChange = { interval = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.epg_update_interval)) },
            modifier = Modifier.width(180.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = offset,
            onValueChange = { offset = it.filter { c -> c.isDigit() || c == '-' } },
            label = { Text(stringResource(R.string.epg_offset)) },
            modifier = Modifier.width(180.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = pastDays,
            onValueChange = { pastDays = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.epg_past_days)) },
            modifier = Modifier.width(180.dp),
            singleLine = true,
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = guideSettings.partialScan,
            onClick = {
                phase3.guidePrefs.update(
                    guideSettings.copy(partialScan = !guideSettings.partialScan),
                )
                com.greatest.player.core.refresh.PlaylistRefreshWorker.schedule(context)
            },
            label = { Text(stringResource(R.string.epg_partial_scan)) },
        )
        TextButton(onClick = {
            phase3.guidePrefs.update(
                guideSettings.copy(
                    updateIntervalHours = interval.toIntOrNull() ?: 12,
                    offsetMinutes = offset.toIntOrNull() ?: 0,
                    pastDays = pastDays.toIntOrNull() ?: 7,
                ),
            )
            com.greatest.player.core.refresh.PlaylistRefreshWorker.schedule(context)
        }) {
            Text(stringResource(R.string.epg_save_guide))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            if (playlistId == null) {
                message = context.getString(R.string.epg_no_active_playlist)
            } else {
                scope.launch {
                    phase3.epgDao.deleteForPlaylist(playlistId)
                    phase3.epgSources.clearForPlaylist(playlistId)
                    message = context.getString(R.string.epg_cleared)
                }
            }
        }) {
            Text(stringResource(R.string.epg_clear))
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= 31 &&
            alarmManager != null && !alarmManager.canScheduleExactAlarms()
        ) {
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }) {
                Text(stringResource(R.string.epg_exact_alarms))
            }
        }
    }
    if (message.isNotBlank()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Text(stringResource(R.string.reminders_title), style = MaterialTheme.typography.titleSmall)
    if (reminders.isEmpty()) {
        Text(
            text = stringResource(R.string.reminders_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    reminders.forEach { reminder ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.reminder_summary,
                    reminder.title,
                    reminder.channelName,
                    reminder.minutesBefore,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                phase3.reminders.remove(reminder.id)
                phase3.reminderScheduler.cancel(reminder.id)
            }) {
                Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private val REMOTE_ACTIONS = listOf(
    "Select", "Guide", "Info", "Rewind", "Forward", "Back", "Record",
)

@Composable
private fun remoteKeyLabel(key: String): String {
    val base = stringResource(
        when (key.removeSuffix("_long")) {
            "ok" -> R.string.remote_key_ok
            "dpad_up" -> R.string.remote_key_up
            "dpad_down" -> R.string.remote_key_down
            "dpad_left" -> R.string.remote_key_left
            "dpad_right" -> R.string.remote_key_right
            "back" -> R.string.remote_key_back
            else -> R.string.remote_key_ok
        },
    )
    return if (key.endsWith("_long")) stringResource(R.string.remote_key_long, base) else base
}

@Composable
private fun remoteActionLabel(action: String): String = stringResource(
    when (action) {
        "Select" -> R.string.remote_action_select
        "Guide" -> R.string.remote_action_guide
        "Info" -> R.string.remote_action_info
        "Rewind" -> R.string.remote_action_rewind
        "Forward" -> R.string.remote_action_forward
        "Back" -> R.string.remote_action_back
        "Record" -> R.string.remote_action_record
        else -> R.string.remote_action_select
    },
)

@Composable
private fun TvSettingsRemotePanel(prefs: RemoteButtonPrefs) {
    val actions by prefs.actions.collectAsState()
    val keys = remember { prefs.orderedKeys() }
    var editingKey by remember { mutableStateOf<String?>(null) }

    Text(stringResource(R.string.remote_button_title), style = MaterialTheme.typography.titleSmall)
    keys.forEach { key ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusable()
                .clickable { editingKey = key }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = remoteKeyLabel(key),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = remoteActionLabel(actions[key].orEmpty()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    TextButton(onClick = { prefs.resetDefaults() }) {
        Text(stringResource(R.string.remote_restore_defaults))
    }

    editingKey?.let { key ->
        AlertDialog(
            onDismissRequest = { editingKey = null },
            title = { Text(remoteKeyLabel(key)) },
            text = {
                Column {
                    REMOTE_ACTIONS.forEach { action ->
                        TextButton(onClick = {
                            prefs.set(key, action)
                            editingKey = null
                        }) { Text(remoteActionLabel(action)) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingKey = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TvFilesSection(
    backupManager: BackupManager,
    filePrefs: FilePrefs,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val context = LocalContext.current
    val folders by filePrefs.folders.collectAsState()
    var message by remember { mutableStateOf("") }
    var pendingJson by remember { mutableStateOf<String?>(null) }
    var folderTarget by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                message = runCatching {
                    val json = backupManager.export().getOrThrow()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray())
                    } ?: error(context.getString(R.string.backup_no_output))
                    context.getString(R.string.backup_exported)
                }.getOrElse { error ->
                    context.getString(R.string.backup_failed, error.message.orEmpty())
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.fold(
                onSuccess = { text ->
                    if (text != null) pendingJson = text else {
                        message = context.getString(R.string.backup_bad_file, "")
                    }
                },
                onFailure = { error ->
                    message = context.getString(R.string.backup_bad_file, error.message.orEmpty())
                },
            )
        }
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val path = uri.toString()
            when (folderTarget) {
                "logos" -> filePrefs.setLogos(path)
                "recordings" -> filePrefs.setRecordings(path)
                "backup" -> filePrefs.setBackup(path)
            }
            message = context.getString(R.string.files_saved, path)
        }
    }

    Text(
        text = stringResource(R.string.backup_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { exportLauncher.launch("greatest-backup.json") }) {
            Text(stringResource(R.string.backup_export))
        }
        TextButton(onClick = {
            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }) {
            Text(stringResource(R.string.backup_import))
        }
    }
    Text(stringResource(R.string.files_folders), style = MaterialTheme.typography.titleSmall)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.files_logos, folders.logos),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { folderTarget = "logos"; folderLauncher.launch(null) }) {
            Text(stringResource(R.string.files_pick))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.files_recordings, folders.recordings),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { folderTarget = "recordings"; folderLauncher.launch(null) }) {
            Text(stringResource(R.string.files_pick))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.files_backup, folders.backup),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { folderTarget = "backup"; folderLauncher.launch(null) }) {
            Text(stringResource(R.string.files_pick))
        }
    }
    if (message.isNotBlank()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    pendingJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingJson = null },
            title = { Text(stringResource(R.string.backup_confirm_title)) },
            text = { Text(stringResource(R.string.backup_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        message = backupManager.import(json).fold(
                            onSuccess = { text -> text },
                            onFailure = { error ->
                                context.getString(R.string.backup_failed, error.message.orEmpty())
                            },
                        )
                    }
                    pendingJson = null
                }) {
                    Text(stringResource(R.string.backup_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingJson = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TvSmbSection(prefs: SmbPrefs) {
    val context = LocalContext.current
    val config by prefs.config.collectAsState()
    var server by remember(config) { mutableStateOf(config.server) }
    var share by remember(config) { mutableStateOf(config.share) }
    var user by remember(config) { mutableStateOf(config.username) }
    var pass by remember(config) { mutableStateOf(config.password) }
    var mac by remember(config) { mutableStateOf(config.mac) }
    var message by remember { mutableStateOf("") }

    Text(
        text = stringResource(R.string.smb_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = server,
        onValueChange = { server = it },
        label = { Text(stringResource(R.string.smb_server)) },
        modifier = Modifier.width(560.dp),
        singleLine = true,
    )
    OutlinedTextField(
        value = share,
        onValueChange = { share = it },
        label = { Text(stringResource(R.string.smb_share)) },
        modifier = Modifier.width(560.dp),
        singleLine = true,
    )
    OutlinedTextField(
        value = user,
        onValueChange = { user = it },
        label = { Text(stringResource(R.string.smb_username)) },
        modifier = Modifier.width(420.dp),
        singleLine = true,
    )
    OutlinedTextField(
        value = pass,
        onValueChange = { pass = it },
        label = { Text(stringResource(R.string.smb_password)) },
        modifier = Modifier.width(420.dp),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
    )
    OutlinedTextField(
        value = mac,
        onValueChange = { mac = it },
        label = { Text(stringResource(R.string.smb_mac)) },
        modifier = Modifier.width(420.dp),
        singleLine = true,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            runCatching {
                prefs.save(SmbConfig(server, share, user, pass, mac))
            }.fold(
                onSuccess = { message = context.getString(R.string.smb_saved) },
                onFailure = { message = context.getString(R.string.smb_error, it.message.orEmpty()) },
            )
        }) {
            Text(stringResource(R.string.smb_save))
        }
        TextButton(onClick = { prefs.clear() }) {
            Text(stringResource(R.string.smb_clear))
        }
    }
    if (message.isNotBlank()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TvUpdateSection(
    prefs: UpdatePrefs,
    checker: UpdateChecker,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val context = LocalContext.current
    val config by prefs.config.collectAsState()
    val current = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    var url by remember(config.updateUrl) { mutableStateOf(config.updateUrl) }
    var message by remember { mutableStateOf("") }
    var remote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(config.autoCheck, config.updateUrl) {
        if (config.autoCheck && config.updateUrl.isNotBlank()) {
            val result = checker.check(config.updateUrl)
            remote = result.getOrNull()
            message = result.fold(
                onSuccess = { version ->
                    if (version == null) {
                        context.getString(R.string.update_latest)
                    } else {
                        context.getString(R.string.update_remote, version)
                    }
                },
                onFailure = { error ->
                    context.getString(R.string.update_failed, error.message.orEmpty())
                },
            )
        }
    }

    Text(
        text = stringResource(R.string.update_current, current),
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text(stringResource(R.string.update_url)) },
        modifier = Modifier.width(560.dp),
        singleLine = true,
    )
    FilterChip(
        selected = config.autoCheck,
        onClick = { prefs.save(config.copy(autoCheck = !config.autoCheck)) },
        label = { Text(stringResource(R.string.update_auto_check)) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            prefs.save(UpdateConfig(url, config.autoCheck))
            message = context.getString(R.string.update_saved)
        }) {
            Text(stringResource(R.string.update_save))
        }
        TextButton(onClick = {
            scope.launch {
                val result = checker.check(url)
                remote = result.getOrNull()
                message = result.fold(
                    onSuccess = { version ->
                        if (version == null) {
                            context.getString(R.string.update_latest)
                        } else {
                            context.getString(R.string.update_remote, version)
                        }
                    },
                    onFailure = { error ->
                        context.getString(R.string.update_failed, error.message.orEmpty())
                    },
                )
            }
        }, enabled = url.isNotBlank()) {
            Text(stringResource(R.string.update_check_now))
        }
    }
    if (message.isNotBlank()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val available = remote
    if (available != null && UpdateChecker.isNewer(available, current)) {
        TextButton(onClick = { UpdateActivity.start(context, available) }) {
            Text(stringResource(R.string.update_open))
        }
    }
}

@Composable
private fun TvSettingsAboutPanel() {
    val context = LocalContext.current
    var webUrl by remember { mutableStateOf("https://") }
    val versionName = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    Text(stringResource(R.string.about_app_name), style = MaterialTheme.typography.bodyLarge)
    Text(stringResource(R.string.about_version, versionName), style = MaterialTheme.typography.bodySmall)
    Text(
        stringResource(R.string.about_device, Build.MANUFACTURER, Build.MODEL).trim(),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        stringResource(R.string.about_android, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        stringResource(R.string.about_package, context.packageName),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { context.startActivity(Intent(context, TermsActivity::class.java)) }) {
            Text(stringResource(R.string.about_terms))
        }
    }
    OutlinedTextField(
        value = webUrl,
        onValueChange = { webUrl = it },
        label = { Text(stringResource(R.string.webview_url)) },
        modifier = Modifier.width(560.dp),
        singleLine = true,
    )
    TextButton(
        onClick = { WebViewActivity.start(context, webUrl) },
        enabled = webUrl.startsWith("http://") || webUrl.startsWith("https://"),
    ) {
        Text(stringResource(R.string.webview_open))
    }
}

@Composable
private fun DefaultPlayerDropdown(playerPrefs: com.greatest.player.core.player.PlayerPrefs) {
    val selected by playerPrefs.default.collectAsState()
    val options = listOf(
        com.greatest.player.core.player.DefaultPlayer.MPV to stringResource(R.string.player_default_mpv),
        com.greatest.player.core.player.DefaultPlayer.EXOPLAYER to stringResource(R.string.player_default_exo),
        com.greatest.player.core.player.DefaultPlayer.EXTERNAL to stringResource(R.string.player_default_external),
    )
    var expanded by remember { mutableStateOf(false) }
    Text(
        text = stringResource(R.string.settings_default_player),
        style = MaterialTheme.typography.titleSmall,
    )
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = options.first { it.first == selected }.second,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.settings_default_player)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        playerPrefs.set(value)
                        expanded = false
                    },
                )
            }
        }
    }
    Text(
        text = stringResource(R.string.settings_default_player_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Default player selection plus mpv GLSL filters and the Anime4K fallback toggle. */
@Composable
private fun VideoFiltersSection(
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
    playerPrefs: com.greatest.player.core.player.PlayerPrefs,
) {
    DefaultPlayerDropdown(playerPrefs)
    val filters by shaderPrefs.state.collectAsState()
    val anime4k by upscalerPrefs.enabled.collectAsState()
    val mpvPlan = PlayerFilters.resolve(filters, anime4k, PlaybackEngineId.MPV)
    val exoPlan = PlayerFilters.resolve(filters, anime4k, PlaybackEngineId.EXOPLAYER)
    Text(stringResource(R.string.filters_title), style = MaterialTheme.typography.titleSmall)
    Text(
        text = stringResource(R.string.filters_preview_mpv, mpvPlan.badge),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = stringResource(R.string.filters_preview_exo, exoPlan.badge),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = stringResource(R.string.filters_engine_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text("FSRCNNX", style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("none", "8-0-4-1", "16-0-4-1").forEach { variant ->
            val selected = filters.fsrcnnx == variant
            FilterChip(
                selected = selected,
                onClick = { shaderPrefs.save(filters.copy(fsrcnnx = variant)) },
                label = { Text(variant) },
                leadingIcon = if (selected) {
                    { Icon(Icons.Filled.Check, null) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
    Text(
        text = stringResource(R.string.filters_fsrcnnx_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(R.string.filters_upscaler_conflict_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            com.greatest.player.core.player.MpvShaderPrefs.State.SSIM_DOWNSCALER to "SSim downscaler",
            com.greatest.player.core.player.MpvShaderPrefs.State.SSIM_SUPERRES to "SSim superres",
            com.greatest.player.core.player.MpvShaderPrefs.State.ADAPTIVE_SHARPEN to "Adaptive sharpen",
            com.greatest.player.core.player.MpvShaderPrefs.State.CAS to "FidelityFX CAS",
        ).forEach { (key, label) ->
            val selected = key in filters.enabled
            FilterChip(
                selected = selected,
                onClick = {
                    val next = if (selected) filters.enabled - key else filters.enabled + key
                    shaderPrefs.save(filters.copy(enabled = next))
                },
                label = { Text(label) },
                leadingIcon = if (selected) {
                    { Icon(Icons.Filled.Check, null) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
    FilterChip(
        selected = anime4k,
        onClick = { upscalerPrefs.setEnabled(!anime4k) },
        label = { Text("Anime4K (Exo fallback)") },
        leadingIcon = if (anime4k) {
            { Icon(Icons.Filled.Check, null) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

/** Multi-device sync configuration (S2 v0.4-sync). */
@Composable
private fun TvSyncSection(
    syncPrefs: com.greatest.player.core.sync.SyncPrefs,
    syncEngine: com.greatest.player.core.sync.SyncEngine,
    appScope: kotlinx.coroutines.CoroutineScope,
) {
    val config by syncPrefs.config.collectAsState()
    val status by syncEngine.status.collectAsState()
    var url by remember(config.url) { mutableStateOf(config.url ?: "") }
    var token by remember(config.token) { mutableStateOf(config.token ?: "") }

    Text(stringResource(R.string.sync_title), style = MaterialTheme.typography.titleSmall)
    OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text(stringResource(R.string.sync_server_url)) },
        singleLine = true,
        modifier = Modifier.width(560.dp),
    )
    OutlinedTextField(
        value = token,
        onValueChange = { token = it },
        label = { Text(stringResource(R.string.sync_token)) },
        singleLine = true,
        modifier = Modifier.width(560.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { syncPrefs.save(url, token) }) {
            Text(stringResource(R.string.action_save))
        }
        TextButton(onClick = {
            syncPrefs.save(url, token)
            appScope.launch { syncEngine.syncNow(force = true) }
        }) { Text(stringResource(R.string.sync_now)) }
        Text(
            text = status.ifBlank {
                if (config.enabled) {
                    stringResource(
                        R.string.sync_last,
                        java.text.DateFormat.getDateTimeInstance().format(java.util.Date(config.lastSyncAt)),
                    )
                } else {
                    stringResource(R.string.sync_device, config.deviceId)
                }
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

@Composable
private fun TvParentalSection(
    viewModel: PlaylistViewModel,
    parentalPrefs: ParentalPrefs,
    guidePrefs: GuidePrefs,
) {
    val state by viewModel.uiState.collectAsState()
    val parental by parentalPrefs.state.collectAsState()
    val guideSettings by guidePrefs.settings.collectAsState()
    var pinDialog by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var removeDialog by remember { mutableStateOf(false) }
    val groups = state.channels.mapNotNull { it.groupName }.distinct().sorted()

    Text(stringResource(R.string.parental_title), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!parental.hasPin) {
            TextButton(onClick = { pinDialog = true; pin = ""; confirm = ""; pinError = false }) {
                Text(stringResource(R.string.parental_pin_set))
            }
        } else {
            TextButton(onClick = { pinDialog = true; pin = ""; confirm = ""; pinError = false }) {
                Text(stringResource(R.string.parental_pin_change))
            }
            TextButton(onClick = { removeDialog = true }) {
                Text(
                    stringResource(R.string.parental_pin_remove),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    if (parental.hasPin) {
        if (groups.isEmpty()) {
            Text(
                stringResource(R.string.parental_no_groups),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                stringResource(R.string.parental_locked_groups),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groups.forEach { group ->
                    TextButton(onClick = { parentalPrefs.toggleLockedGroup(group) }) {
                        Text(
                            group,
                            color = if (group in parental.lockedGroups) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    Text(stringResource(R.string.parental_pin_scope), style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            PIN_CHANNELS to R.string.parental_pin_channels,
            PIN_RECORDINGS to R.string.parental_pin_recordings,
            PIN_SETTINGS to R.string.parental_pin_settings,
        ).forEach { (action, label) ->
            val selected = action in guideSettings.pinRequiredFor
            FilterChip(
                selected = selected,
                onClick = {
                    val next = if (selected) {
                        guideSettings.pinRequiredFor - action
                    } else {
                        guideSettings.pinRequiredFor + action
                    }
                    guidePrefs.update(guideSettings.copy(pinRequiredFor = next))
                },
                label = { Text(stringResource(label)) },
            )
        }
    }

    if (pinDialog) {
        AlertDialog(
            onDismissRequest = { pinDialog = false },
            title = { Text(stringResource(R.string.parental_pin_set_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text(stringResource(R.string.parental_pin_hint)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text(stringResource(R.string.parental_pin_confirm)) },
                        singleLine = true,
                    )
                    if (pinError) {
                        Text(
                            text = stringResource(R.string.parental_pin_error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pin.length >= 4 && pin == confirm) {
                        parentalPrefs.setPin(pin)
                        pinDialog = false
                    } else {
                        pinError = true
                    }
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { pinDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (removeDialog) {
        AlertDialog(
            onDismissRequest = { removeDialog = false },
            title = { Text(stringResource(R.string.parental_pin_remove_title)) },
            text = { Text(stringResource(R.string.parental_pin_remove_text)) },
            confirmButton = {
                TextButton(onClick = {
                    parentalPrefs.setPin(null)
                    removeDialog = false
                }) { Text(stringResource(R.string.action_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { removeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TvStats(state: com.greatest.player.core.player.stats.StatsViewModel.UiState) {    val watchMin = state.summary.totalWatchMs / 60_000
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.stats_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(
                R.string.stats_summary,
                state.summary.sessions,
                watchMin,
                state.summary.totalBuffering,
                state.summary.totalErrors,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.rows.isEmpty()) {
            Text(
                stringResource(R.string.stats_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.rows, key = { it.stats.id }) { row ->
                val stats = row.stats
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                        .padding(12.dp),
                ) {
                    Column {
                        Text(
                            text = row.channelName ?: stringResource(R.string.stats_unknown_channel),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = DateFormat.getDateTimeInstance(
                                DateFormat.SHORT, DateFormat.SHORT,
                            ).format(Date(stats.startedAt)) +
                                stringResource(
                                    R.string.stats_row_detail,
                                    stats.engine,
                                    stats.watchDurationMs / 60_000,
                                    stats.bufferingCount,
                                    stats.errorCount,
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvRecordings(
    state: PlaylistViewModel.UiState,
    viewModel: PlaylistViewModel,
    planPrefs: RecordingPlanPrefs,
) {
    val plans by planPrefs.plans.collectAsState()
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.record_plans_title), style = MaterialTheme.typography.titleSmall)
        if (plans.isEmpty()) {
            Text(
                text = stringResource(R.string.record_plans_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        plans.forEach { plan ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(plan.name, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = stringResource(
                            R.string.record_plan_summary,
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                .format(Date(plan.startAt)),
                            plan.durationMs / 60_000,
                            plan.beforeMin,
                            plan.afterMin,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = {
                    // The repository armed the alarm at pre-roll; cancel that DB record too.
                    state.recordings.firstOrNull {
                        it.channelId == plan.channelId && it.startAt == RecordingPlanPrefs.fireAt(plan)
                    }?.let { viewModel.cancelRecording(it.id) }
                    planPrefs.remove(plan)
                }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (state.recordings.isEmpty()) {
            Text(
                stringResource(R.string.recordings_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.recordings, key = { it.id }) { recording ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                            .padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = recording.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.recordings_summary,
                                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                            .format(Date(recording.startAt)),
                                        recording.durationMs / 60_000,
                                        recording.status,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (recording.status == RecordingStatus.SCHEDULED ||
                                recording.status == RecordingStatus.RECORDING
                            ) {
                                TextButton(onClick = { viewModel.cancelRecording(recording.id) }) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                            }
                            TextButton(onClick = { viewModel.deleteRecording(recording.id) }) {
                                Text(
                                    stringResource(R.string.action_remove),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvChannelGrid(
    state: PlaylistViewModel.UiState,
    channels: List<ChannelEntity> = state.channels,
    onPlay: (ChannelEntity) -> Unit,
    onRecord: ((ChannelEntity) -> Unit)? = null,
) {
    if (channels.isEmpty()) {
        Text(stringResource(R.string.channels_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(channels, key = { it.id }) { channel ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.shapes.medium,
                    )
                    .tvFocusable()
                    .clickable { onPlay(channel) }
                    .padding(12.dp),
            ) {
                Column {
                    if (channel.logo != null) {
                        AsyncImage(
                            model = channel.logo,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(width = 120.dp, height = 64.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(width = 120.dp, height = 64.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = channel.name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        state.health[channel.id]?.let { health ->
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(healthColor(health.status)),
                            )
                        }
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (onRecord != null) {
                            TextButton(
                                onClick = { onRecord!!(channel) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.channel_record_short),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    state.epgNow[channel.tvgId]?.let {
                        Text(
                            text = stringResource(R.string.channel_now, it),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvGuideScreen(
    state: GuideViewModel.UiState,
    viewModel: PlaylistViewModel,
    phase3: Phase3Deps,
    parentalPrefs: ParentalPrefs,
    onSchedulePlan: (RecordingPlan) -> Unit,
) {
    val hScroll = androidx.compose.foundation.rememberScrollState()
    val context = LocalContext.current
    val playlistState by viewModel.uiState.collectAsState()
    val sessionUnlocked by parentalPrefs.sessionUnlocked.collectAsState()
    val parentalState by parentalPrefs.state.collectAsState()
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    var category by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Pair<GuideLayout.Row, GuideLayout.Block>?>(null) }
    var minutesBefore by remember { mutableStateOf(10) }
    var message by remember { mutableStateOf("") }
    var pendingReminder by remember { mutableStateOf<Pair<GuideLayout.Row, GuideLayout.Block>?>(null) }
    var pendingRecord by remember { mutableStateOf<Pair<GuideLayout.Row, GuideLayout.Block>?>(null) }
    var recordBefore by remember { mutableStateOf(0) }
    var recordAfter by remember { mutableStateOf(0) }
    var showPin by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()

    fun addReminder(selection: Pair<GuideLayout.Row, GuideLayout.Block>) {
        val (row, block) = selection
        val start = block.startMs
        val playlistId = playlistState.activePlaylistId
        val tvgId = playlistState.channels.firstOrNull { it.id == row.channelId }?.tvgId
        if (start == null || playlistId == null || tvgId == null) {
            message = context.getString(R.string.reminder_unavailable)
            return
        }
        val reminder = Reminder(
            id = UUID.randomUUID().toString(),
            playlistId = playlistId,
            tvgId = tvgId,
            title = block.title,
            startAt = start,
            minutesBefore = minutesBefore,
            channelName = row.channelName,
        )
        phase3.reminders.add(reminder)
        phase3.reminderScheduler.schedule(reminder.id, reminder.fireAt)
        message = context.getString(R.string.reminder_added)
        if (Build.VERSION.SDK_INT >= 33) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun requestReminder(selection: Pair<GuideLayout.Row, GuideLayout.Block>) {
        if (parentalState.hasPin && parentalPrefs.requiresPin(PIN_RECORDINGS) && !sessionUnlocked) {
            pendingReminder = selection
            showPin = true
        } else {
            addReminder(selection)
        }
    }

    val groups = state.rows.mapNotNull { it.groupName }.distinct().sorted()
    val rows = state.rows.filter { row ->
        when {
            favoritesOnly -> playlistState.channels.firstOrNull { it.id == row.channelId }?.isFavorite == true
            category != null -> row.groupName == category
            else -> true
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
                .tvFocusGroup(),
        ) {
            TvGroupRow(stringResource(R.string.group_all_channels), category == null && !favoritesOnly) {
                category = null; favoritesOnly = false
            }
            TvGroupRow(stringResource(R.string.nav_favorites), favoritesOnly) {
                favoritesOnly = true; category = null
            }
            Text(
                text = stringResource(R.string.group_header),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp),
            )
            groups.forEach { group ->
                TvGroupRow(group, category == group && !favoritesOnly) {
                    category = group; favoritesOnly = false
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxSize()) {
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
                val ticks = state.ticks
                if (ticks.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(TV_LABEL_DP.dp + ticks[0].offsetDp.dp))
                    ticks.forEachIndexed { index, tick ->
                        val nextOffset = ticks.getOrNull(index + 1)?.offsetDp
                            ?: (tick.offsetDp + 90)
                        Box(modifier = Modifier.width((nextOffset - tick.offsetDp).dp)) {
                            Text(text = tick.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        items(rows, key = { it.channelId }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.channelName,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .width(TV_LABEL_DP.dp)
                        .padding(end = 8.dp),
                    maxLines = 2,
                )
                Row(modifier = Modifier.weight(1f).horizontalScroll(hScroll)) {
                    row.blocks.forEach { block ->
                        val blockStart = block.startMs
                        val blockStop = block.stopMs
                        val isActive = blockStart != null && blockStop != null &&
                            now in blockStart until blockStop
                        Box(
                            modifier = Modifier
                                .width(block.widthDp.dp)
                                .height(64.dp)
                                .padding(horizontal = 1.dp)
                                .background(
                                    when {
                                        isActive -> Color(GreatestPalette.PROGRAM_ACTIVE)
                                        block.isNow -> MaterialTheme.colorScheme.tertiaryContainer
                                        else -> MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    MaterialTheme.shapes.small,
                                )
                                .border(
                                    if (isActive) 2.dp else 0.dp,
                                    Color(GreatestPalette.EPG_DATE_ACTIVE),
                                    MaterialTheme.shapes.small,
                                )
                                .tvFocusable()
                                .onFocusChanged { focus ->
                                    if (focus.isFocused) selected = row to block
                                }
                                .combinedClickable(
                                    onClick = {
                                        selected = row to block
                                        PlayerActivity.start(context, row.channelUrl, row.channelId, row.channelName)
                                    },
                                    onLongClick = {
                                        val start = block.startMs
                                        val stop = block.stopMs
                                        if (start != null && stop != null) {
                                            val now = System.currentTimeMillis()
                                            if (stop < now) {
                                                // Catch-up (S2 v0.4): replay from start.
                                                val url = CatchupUrl.resolve(
                                                    channelUrl = row.channelUrl,
                                                    catchupSource = row.catchupSource,
                                                    catchupDays = row.catchupDays,
                                                    startMs = start,
                                                    nowMs = now,
                                                    durationMs = stop - start,
                                                )
                                                if (url != null) {
                                                    PlayerActivity.start(context, url, row.channelId, row.channelName)
                                                }
                                            } else {
                                                pendingRecord = row to block
                                            }
                                        }
                                    },
                                )
                                .padding(8.dp),
                        ) {
                            Column {
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                )
                                if (block.startLabel.isNotBlank()) {
                                    Text(
                                        text = block.startLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(
                                    onClick = { requestReminder(row to block) },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = 2.dp, vertical = 0.dp,
                                    ),
                                ) {
                                    Text(
                                        stringResource(R.string.reminder_add),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        Column(
            modifier = Modifier
                .width(280.dp)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.guide_preview_title),
                style = MaterialTheme.typography.titleSmall,
            )
            val selection = selected
            if (selection == null) {
                Text(
                    text = stringResource(R.string.guide_preview_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val (row, block) = selection
                val selectionStart = block.startMs
                val selectionStop = block.stopMs
                Text(block.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = row.channelName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.epg_time_range,
                        block.startLabel,
                        selectionStop?.let {
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it))
                        }.orEmpty(),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (selectionStart != null && selectionStop != null &&
                    now in selectionStart until selectionStop
                ) {
                    Text(
                        text = stringResource(R.string.guide_now),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(GreatestPalette.EPG_DATE_ACTIVE),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(5, 10, 15, 30).forEach { minutes ->
                        TextButton(
                            onClick = { minutesBefore = minutes },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 6.dp, vertical = 0.dp,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.duration_minutes_short, minutes),
                                color = if (minutesBefore == minutes) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
                TextButton(onClick = { requestReminder(selection) }) {
                    Text(stringResource(R.string.reminder_add))
                }
            }
            if (message.isNotBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    pendingRecord?.let { (row, block) ->
        val start = block.startMs
        val stop = block.stopMs
        if (start != null && stop != null) {
            val programmeName = stringResource(
                R.string.epg_programme_name,
                row.channelName,
                block.title,
            )
            AlertDialog(
                onDismissRequest = { pendingRecord = null },
                title = { Text(stringResource(R.string.record_schedule_title)) },
                text = {
                    Column {
                        Text(programmeName, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = stringResource(
                                R.string.record_duration_label,
                                ((stop - start) / 60_000L).toInt(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TvRecordMarginsRow(recordBefore, recordAfter, { recordBefore = it }, { recordAfter = it })
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingRecord = null
                        if (recordBefore == 0 && recordAfter == 0) {
                            viewModel.recordProgramme(
                                channelId = row.channelId,
                                name = programmeName,
                                url = row.channelUrl,
                                startAt = start,
                                stopAt = stop,
                            )
                        } else {
                            onSchedulePlan(
                                RecordingPlan(
                                    channelId = row.channelId,
                                    name = programmeName,
                                    url = row.channelUrl,
                                    startAt = start,
                                    durationMs = stop - start,
                                    beforeMin = recordBefore,
                                    afterMin = recordAfter,
                                ),
                            )
                            message = context.getString(R.string.record_plan_added)
                        }
                    }) { Text(stringResource(R.string.record_schedule_add)) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRecord = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
    }
    if (showPin) {
        TvPinDialog(
            title = stringResource(R.string.pin_enter_recordings),
            parentalPrefs = parentalPrefs,
            onDismiss = {
                showPin = false
                pendingReminder = null
            },
            onVerify = { pin ->
                parentalPrefs.verify(pin).also { ok ->
                    if (ok) {
                        pendingReminder?.let { addReminder(it) }
                        pendingReminder = null
                    }
                }
            },
        )
    }
}

private const val TV_LABEL_DP = 140

private fun healthColor(status: String): Color = when (status) {
    com.greatest.player.core.health.ChannelHealthChecker.STATUS_OK -> Color(0xFF4CAF50)
    com.greatest.player.core.health.ChannelHealthChecker.STATUS_DEAD -> Color(0xFFF44336)
    else -> Color(0xFFFFC107)
}

@Composable
private fun TvPlaylists(
    state: PlaylistViewModel.UiState,
    viewModel: PlaylistViewModel,
    platform: PlatformDeps,
    phase3: Phase3Deps,
) {
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_playlists),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = { showAdd = !showAdd }) {
                Text(
                    if (showAdd) {
                        stringResource(R.string.action_close)
                    } else {
                        stringResource(R.string.wizard_submit)
                    },
                )
            }
        }

        if (showAdd) {
            TvAddPlaylistForm(platform.playlistRepository, phase3.epgSources, state.busy)
            Spacer(modifier = Modifier.height(12.dp))
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(state.playlists, key = { it.id }) { playlist ->
                val isActive = playlist.id == state.activePlaylistId
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(
                            if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            MaterialTheme.shapes.medium,
                        )
                        .tvFocusable()
                        .clickable {
                            viewModel.setActivePlaylist(playlist.id)
                        }
                        .padding(12.dp),
                ) {
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(
                                    R.string.playlist_channel_count,
                                    state.channelCounts[playlist.id] ?: 0,
                                ) + if (isActive) stringResource(R.string.playlist_active_suffix) else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { pendingDelete = playlist }) {
                            Text(
                                stringResource(R.string.action_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.playlist_delete_title)) },
            text = {
                Text(stringResource(R.string.playlist_delete_text, playlist.name))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlaylist(playlist.id)
                    pendingDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private enum class TvSetupMode(val labelRes: Int, val wizardType: WizardType) {
    M3U(R.string.wizard_m3u, WizardType.M3U),
    XTREAM(R.string.wizard_xtream, WizardType.XTREAM),
    STALKER(R.string.wizard_stalker, WizardType.STALKER),
    FLUSSONIC(R.string.wizard_flussonic, WizardType.FLUSSONIC),
}

@Composable
private fun TvAddPlaylistForm(
    repository: PlaylistRepository,
    epgSources: EpgSourcePrefs,
    busy: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var mode by remember { mutableStateOf(TvSetupMode.M3U) }
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var localContent by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val localFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.fold(
                onSuccess = { text ->
                    localContent = text.orEmpty()
                    message = context.getString(R.string.wizard_local_ready)
                },
                onFailure = { error ->
                    message = context.getString(R.string.wizard_file_error, error.message.orEmpty())
                },
            )
        }
    }
    val canSubmit = !busy && when (mode) {
        TvSetupMode.XTREAM -> url.isNotBlank() && user.isNotBlank()
        else -> url.isNotBlank() || localContent.isNotBlank()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvSetupMode.entries.forEach { option ->
                FilterChip(
                    selected = mode == option,
                    onClick = { mode = option },
                    label = { Text(stringResource(option.labelRes)) },
                )
            }
        }
        if (!PlaylistWizard.isSupportedType(mode.wizardType)) {
            Text(
                text = stringResource(R.string.wizard_stalker_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = {
                Text(
                    stringResource(
                        if (mode == TvSetupMode.XTREAM) R.string.wizard_server else R.string.wizard_url,
                    ),
                )
            },
            modifier = Modifier.width(560.dp),
            singleLine = true,
        )
        if (mode == TvSetupMode.XTREAM || mode == TvSetupMode.STALKER) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text(stringResource(R.string.wizard_username)) },
                    modifier = Modifier.width(270.dp),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(stringResource(R.string.wizard_password)) },
                    modifier = Modifier.width(270.dp),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                localContent = clipboard.getText()?.text.orEmpty()
                message = context.getString(R.string.wizard_pasted)
            }) {
                Text(stringResource(R.string.wizard_paste))
            }
            TextButton(onClick = { localFileLauncher.launch(arrayOf("*/*")) }) {
                Text(stringResource(R.string.wizard_local_file))
            }
        }
        if (localContent.isNotBlank()) {
            Text(
                text = stringResource(R.string.wizard_local_ready),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.wizard_name)) },
            modifier = Modifier.width(420.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = epgUrl,
            onValueChange = { epgUrl = it },
            label = { Text(stringResource(R.string.wizard_epg_url)) },
            modifier = Modifier.width(560.dp),
            singleLine = true,
        )
        TextButton(
            onClick = {
                val input = WizardInput(
                    type = mode.wizardType,
                    url = url,
                    name = name,
                    username = user,
                    password = pass,
                    epgUrl = epgUrl.ifBlank { null },
                    localContent = localContent.ifBlank { null },
                )
                val invalid = PlaylistWizard.validate(input)
                if (invalid != null) {
                    message = invalid
                } else {
                    message = ""
                    scope.launch {
                        val result = PlaylistWizard.submit(repository, input)
                        result.onSuccess { text ->
                            val sourceUrl = input.epgUrl?.trim()?.takeIf { it.isNotEmpty() }
                            if (sourceUrl != null) {
                                runCatching {
                                    epgSources.add(
                                        input.name.ifBlank {
                                            context.getString(R.string.wizard_epg_default_name)
                                        },
                                        sourceUrl,
                                    )
                                }.onFailure { error ->
                                    message = context.getString(
                                        R.string.wizard_epg_error,
                                        error.message.orEmpty(),
                                    )
                                }
                            }
                            if (message.isBlank()) message = text
                        }.onFailure { error ->
                            message = context.getString(R.string.wizard_failed, error.message.orEmpty())
                        }
                        url = ""
                        user = ""
                        pass = ""
                        name = ""
                        epgUrl = ""
                        localContent = ""
                    }
                }
            },
            enabled = canSubmit,
        ) {
            Text(stringResource(R.string.wizard_submit))
        }
        if (message.isNotBlank()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
