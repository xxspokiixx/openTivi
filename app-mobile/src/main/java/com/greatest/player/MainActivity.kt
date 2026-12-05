@file:OptIn(ExperimentalMaterial3Api::class)

package com.greatest.player

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.greatest.player.core.data.db.RecordingStatus
import com.greatest.player.core.domain.ChannelFilter
import com.greatest.player.core.epg.EpgSourcePrefs
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.playlists.PlaylistRepository
import com.greatest.player.core.playlists.PlaylistWizard
import com.greatest.player.core.playlists.PlaylistViewModel
import com.greatest.player.core.playlists.WizardInput
import com.greatest.player.core.playlists.WizardType
import com.greatest.player.core.recording.RecordingPlan
import com.greatest.player.core.recording.RecordingPlanPrefs
import com.greatest.player.core.recording.RecordingRepository
import com.greatest.player.core.guide.GuideViewModel
import com.greatest.player.core.player.stats.StatsViewModel
import com.greatest.player.guide.GuideScreenContent
import com.greatest.player.guide.RecordMarginsRow
import com.greatest.player.playlists.PlaylistsActivity
import com.greatest.player.recordings.RecordingsActivity
import com.greatest.player.ui.GreatestTheme
import com.greatest.player.vod.MobileVodScreen
import com.greatest.player.vod.VodViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: com.greatest.player.core.theme.ThemePrefs

    @Inject
    lateinit var parentalPrefs: com.greatest.player.core.parental.ParentalPrefs

    @Inject
    lateinit var guidePrefs: com.greatest.player.core.guide.GuidePrefs

    @Inject
    lateinit var syncEngine: com.greatest.player.core.sync.SyncEngine

    @Inject
    lateinit var searchHistoryPrefs: com.greatest.player.core.search.SearchHistoryPrefs

    @Inject
    lateinit var appScope: kotlinx.coroutines.CoroutineScope

    @Inject
    lateinit var recordingPlanPrefs: RecordingPlanPrefs

    @Inject
    lateinit var recordingRepository: RecordingRepository

    @Inject
    lateinit var playlistRepository: PlaylistRepository

    @Inject
    lateinit var epgSourcePrefs: EpgSourcePrefs

    private val viewModel: PlaylistViewModel by viewModels()
    private val guideViewModel: GuideViewModel by viewModels()
    private val statsViewModel: StatsViewModel by viewModels()
    private val vodViewModel: VodViewModel by viewModels()

    private lateinit var tabState: MutableState<Tab>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabState = mutableStateOf(
            if (intent.getStringExtra(EXTRA_TAB) == "stats") Tab.STATS else Tab.LIVE_TV,
        )
        setContent {
            GreatestTheme(themePrefs) {
                MainScreen(
                    viewModel,
                    guideViewModel,
                    statsViewModel,
                    vodViewModel,
                    parentalPrefs,
                    searchHistoryPrefs,
                    guidePrefs,
                    recordingPlanPrefs,
                    recordingRepository,
                    playlistRepository,
                    epgSourcePrefs,
                    onFavoritesChanged = { syncEngine.requestSync(appScope) },
                    tabState = tabState,
                )
            }
        }
        handleDeepLink(intent)
        // Multi-device pull on start (S1 v0.4-sync); debounced, no-op when unconfigured.
        appScope.launch { syncEngine.syncNow(force = false) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    /** `goto_section` tab selection plus `player://play` / `player://add` deep links (S4 v0.2). */
    private fun handleDeepLink(intent: Intent?) {
        when (intent?.getStringExtra("goto_section")) {
            "GUIDE" -> tabState.value = Tab.GUIDE
            "HISTORY" -> tabState.value = Tab.LIVE_TV
        }
        when (val link = com.greatest.player.core.domain.DeepLinks.parse(intent?.dataString)) {
            is com.greatest.player.core.domain.DeepLink.Play ->
                PlayerActivity.start(
                    this, link.url,
                    name = link.name ?: "",
                    isVod = link.vod,
                    title = link.name,
                )
            is com.greatest.player.core.domain.DeepLink.Add ->
                viewModel.addPlaylist(link.url, link.name)
            null -> Unit
        }
    }
}

private enum class Tab { LIVE_TV, GUIDE, STATS, VOD }

const val EXTRA_TAB = "extra_tab"

private const val MAX_PIN_ATTEMPTS = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    viewModel: PlaylistViewModel,
    guideViewModel: GuideViewModel,
    statsViewModel: StatsViewModel,
    vodViewModel: VodViewModel,
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs,
    searchHistoryPrefs: com.greatest.player.core.search.SearchHistoryPrefs,
    guidePrefs: com.greatest.player.core.guide.GuidePrefs,
    recordingPlanPrefs: RecordingPlanPrefs,
    recordingRepository: RecordingRepository,
    playlistRepository: PlaylistRepository,
    epgSourcePrefs: EpgSourcePrefs,
    tabState: MutableState<Tab>,
    onFavoritesChanged: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val guideState by guideViewModel.state.collectAsState()
    val statsState by statsViewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by tabState
    var showAdd by remember { mutableStateOf(false) }
    var pendingGate by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val failedAttempts by parentalPrefs.failedAttempts.collectAsState()
    val lockedUntil by parentalPrefs.lockedUntil.collectAsState()

    fun requirePin(action: String, block: () -> Unit) {
        if (!guidePrefs.requiresPin(action) || parentalPrefs.sessionUnlocked.value) {
            block()
        } else {
            pendingGate = action to block
        }
    }

    val scope = rememberCoroutineScope()

    /** Persists the plan for display, then schedules the alarm with its full margins. */
    fun scheduleRecording(
        channelId: Long,
        name: String,
        url: String,
        startAt: Long,
        durationMs: Long,
        beforeMin: Int,
        afterMin: Int,
    ) {
        val plan = RecordingPlan(channelId, name, url, startAt, durationMs, beforeMin, afterMin)
        recordingPlanPrefs.add(plan)
        scope.launch {
            val fireAt = RecordingPlanPrefs.fireAt(plan)
            recordingRepository.schedule(
                channelId = channelId,
                name = name,
                url = url,
                startAt = fireAt,
                durationMs = RecordingPlanPrefs.endAt(plan) - fireAt,
            )
        }
    }

    val hasPlaylists = state.playlists.isNotEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (hasPlaylists) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = tab == Tab.LIVE_TV,
                        onClick = { tab = Tab.LIVE_TV },
                        icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_live_tv)) },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.GUIDE,
                        onClick = { tab = Tab.GUIDE },
                        icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_guide)) },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.STATS,
                        onClick = { tab = Tab.STATS },
                        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_stats)) },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.VOD,
                        onClick = { requirePin("vod") { tab = Tab.VOD } },
                        icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                        label = { Text(stringResource(R.string.vod_tab)) },
                    )
                }
            }
        },
    ) { padding ->
        when {
            !hasPlaylists || showAdd -> SetupPane(
                repository = playlistRepository,
                epgSourcePrefs = epgSourcePrefs,
                busy = state.busy,
                cancellable = hasPlaylists,
                onCancel = { showAdd = false },
                modifier = Modifier.padding(padding),
            )

            tab == Tab.GUIDE -> Column(Modifier.padding(padding)) {
                GuideScreenContent(
                    state = guideState,
                    onRecordProgramme = { channelId, name, url, startAt, stopAt, before, after ->
                        requirePin("record") {
                            scheduleRecording(
                                channelId, name, url, startAt, stopAt - startAt, before, after,
                            )
                        }
                    },
                    tvgIdByChannelId = state.channels.mapNotNull { channel ->
                        channel.tvgId?.let { channel.id to it }
                    }.toMap(),
                    activePlaylistId = state.activePlaylistId ?: -1L,
                    guidePrefs = guidePrefs,
                    parentalPrefs = parentalPrefs,
                )
            }

            tab == Tab.STATS -> StatsPane(statsState, Modifier.padding(padding))

            tab == Tab.VOD -> MobileVodScreen(
                viewModel = vodViewModel,
                modifier = Modifier.padding(padding),
            )

            else -> LiveTvPane(
                state = state,
                viewModel = viewModel,
                parentalPrefs = parentalPrefs,
                searchHistoryPrefs = searchHistoryPrefs,
                onOpenPlaylists = { PlaylistsActivity.start(context) },
                onShowAdd = { showAdd = true },
                onScheduleRecording = ::scheduleRecording,
                modifier = Modifier.padding(padding),
                onFavoritesChanged = onFavoritesChanged,
            )
        }
    }

    pendingGate?.let { (action, block) ->
        PinDialog(
            title = stringResource(R.string.pin_required_for, action),
            failedAttempts = failedAttempts,
            lockedUntil = lockedUntil,
            onDismiss = { pendingGate = null },
            onVerify = { pin ->
                val ok = parentalPrefs.verify(pin)
                if (ok) {
                    block()
                    pendingGate = null
                }
                ok
            },
        )
    }
}

@Composable
private fun StatsPane(state: StatsViewModel.UiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            text = stringResource(R.string.stats_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        val watchMin = state.summary.totalWatchMs / 60_000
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
                text = stringResource(R.string.stats_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
            items(state.rows, key = { it.stats.id }) { row ->
                val stats = row.stats
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            text = row.channelName ?: stringResource(R.string.stats_unknown_channel),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                R.string.stats_row_detail,
                                DateFormat.getDateTimeInstance(
                                    DateFormat.SHORT, DateFormat.SHORT,
                                ).format(Date(stats.startedAt)),
                                stats.engine,
                                stats.watchDurationMs / 60_000,
                                stats.bufferingCount,
                                stats.errorCount,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTvPane(
    state: PlaylistViewModel.UiState,
    viewModel: PlaylistViewModel,
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs,
    searchHistoryPrefs: com.greatest.player.core.search.SearchHistoryPrefs,
    onOpenPlaylists: () -> Unit,
    onShowAdd: () -> Unit,
    onScheduleRecording: (Long, String, String, Long, Long, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onFavoritesChanged: () -> Unit = {},
) {
    var favoritesOnly by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    var quality by remember { mutableStateOf<String?>(null) }
    var recordTarget by remember { mutableStateOf<com.greatest.player.core.data.db.ChannelEntity?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val parentalState by parentalPrefs.state.collectAsState()
    val sessionUnlocked by parentalPrefs.sessionUnlocked.collectAsState()
    val failedAttempts by parentalPrefs.failedAttempts.collectAsState()
    val lockedUntil by parentalPrefs.lockedUntil.collectAsState()
    val recentQueries by searchHistoryPrefs.queries.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val activePlaylist = state.playlists.firstOrNull { it.id == state.activePlaylistId }
    val visibleChannels = ChannelFilter
        .apply(state.channels, state.epgNow, ChannelFilter.Criteria(query, group, quality))
        .filter { !favoritesOnly || it.isFavorite }
        .filter { parentalPrefs.allows(it.groupName) }
    val groups = state.channels.mapNotNull { it.groupName }.distinct().sorted()
    val qualityBuckets = ChannelFilter.QUALITY_BUCKETS.filter { bucket ->
        state.channels.any { ChannelFilter.qualityOf(it.name, it.groupName) == bucket }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { com.greatest.player.settings.SettingsActivity.start(context) }) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
            FilterChip(
                selected = false,
                onClick = onOpenPlaylists,
                label = {
                    Text(
                        activePlaylist?.name ?: stringResource(R.string.playlists_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            IconButton(onClick = onShowAdd) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.setup_title))
            }
        }

        state.message?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !favoritesOnly,
                onClick = { favoritesOnly = false },
                label = { Text(stringResource(R.string.channel_filter_all)) },
            )
            FilterChip(
                selected = favoritesOnly,
                onClick = { favoritesOnly = true },
                label = { Text(stringResource(R.string.channel_filter_favorites)) },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                },
            )
            FilterChip(
                selected = false,
                onClick = viewModel::checkChannelHealth,
                enabled = !state.healthBusy && state.channels.isNotEmpty(),
                label = { Text(stringResource(R.string.channel_check)) },
            )
            if (state.healthBusy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                HealthSummaryText(state.healthSummary)
            }
            FilterChip(
                selected = false,
                onClick = { RecordingsActivity.start(context) },
                label = { Text(stringResource(R.string.recordings_title)) },
            )
            if (parentalState.lockedGroups.isNotEmpty() && !sessionUnlocked) {
                FilterChip(
                    selected = false,
                    onClick = { showPinDialog = true },
                    label = {
                        Text(stringResource(R.string.channel_locked, parentalState.lockedGroups.size))
                    },
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.channel_search_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (query.isNotBlank()) searchHistoryPrefs.add(query)
                keyboardController?.hide()
            }),
        )

        if (recentQueries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.search_recent),
                    style = MaterialTheme.typography.labelSmall,
                )
                recentQueries.forEach { recent ->
                    FilterChip(
                        selected = query == recent,
                        onClick = { query = recent },
                        label = { Text(recent, maxLines = 1) },
                    )
                }
                TextButton(onClick = { searchHistoryPrefs.clear() }) {
                    Text(stringResource(R.string.search_clear))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            groups.take(20).forEach { candidate ->
                FilterChip(
                    selected = group == candidate,
                    onClick = { group = if (group == candidate) null else candidate },
                    label = { Text(candidate, maxLines = 1) },
                )
            }
            qualityBuckets.forEach { bucket ->
                FilterChip(
                    selected = quality == bucket,
                    onClick = { quality = if (quality == bucket) null else bucket },
                    label = { Text(bucket) },
                )
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(visibleChannels, key = { it.id }) { channel ->
                ChannelCard(
                    channel = channel,
                    nowPlaying = state.epgNow[channel.tvgId],
                    progress = state.progress[channel.id] ?: 0f,
                    health = state.health[channel.id],
                    onPlay = { PlayerActivity.start(context, channel.url, channel.id, channel.name) },
                    onLongClick = { recordTarget = channel },
                    onToggleFavorite = {
                        viewModel.setFavorite(channel.id, !channel.isFavorite)
                        onFavoritesChanged()
                    },
                )
            }
        }
    }

    recordTarget?.let { channel ->
        RecordDurationDialog(
            channelName = channel.name,
            onDismiss = { recordTarget = null },
            onConfirm = { minutes, before, after ->
                recordTarget = null
                onScheduleRecording(
                    channel.id,
                    channel.name,
                    channel.url,
                    System.currentTimeMillis(),
                    minutes * 60_000L,
                    before,
                    after,
                )
            },
        )
    }

    if (showPinDialog) {
        PinDialog(
            title = stringResource(R.string.pin_enter_title),
            failedAttempts = failedAttempts,
            lockedUntil = lockedUntil,
            onDismiss = { showPinDialog = false },
            onVerify = { pin -> parentalPrefs.verify(pin) },
        )
    }
}

/** PIN entry dialog; verify() records failures and resets them on success. */
@Composable
private fun PinDialog(
    title: String,
    failedAttempts: Int,
    lockedUntil: Long,
    onDismiss: () -> Unit,
    onVerify: (pin: String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val lockedOut = lockedUntil > System.currentTimeMillis()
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
                if (lockedOut) {
                    Text(
                        text = stringResource(
                            R.string.pin_locked,
                            ((lockedUntil - System.currentTimeMillis()) / 1000).coerceAtLeast(1),
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else if (failed) {
                    Text(
                        text = stringResource(
                            R.string.pin_wrong,
                            (MAX_PIN_ATTEMPTS - failedAttempts).coerceAtLeast(0),
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !lockedOut,
                onClick = {
                    if (pin.isNotBlank() && onVerify(pin)) onDismiss() else failed = pin.isNotBlank()
                },
            ) { Text(stringResource(R.string.pin_unlock)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.guide_remind_cancel)) }
        },
    )
}

/** Duration chooser for a new recording; requests the notification permission once. */
@Composable
private fun RecordDurationDialog(
    channelName: String,
    onDismiss: () -> Unit,
    onConfirm: (minutes: Int, before: Int, after: Int) -> Unit,
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    var before by remember { mutableStateOf(0) }
    var after by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.record_duration_title, channelName)) },
        text = {
            Column {
                Text(stringResource(R.string.record_duration_question))
                RecordMarginsRow(before, after, { before = it }, { after = it })
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(15, 30, 60, 120).forEach { minutes ->
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onConfirm(minutes, before, after)
                    }) { Text(stringResource(R.string.record_minutes, minutes)) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.guide_remind_cancel)) }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelCard(
    channel: com.greatest.player.core.data.db.ChannelEntity,
    nowPlaying: String?,
    progress: Float,
    health: com.greatest.player.core.data.db.ChannelHealthEntity?,
    onPlay: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .combinedClickable(onClick = onPlay, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (channel.logo != null) {
                    AsyncImage(
                        model = channel.logo,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = channel.name.take(1).uppercase(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        health?.let {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(healthColor(it.status)),
                            )
                        }
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    nowPlaying?.let {
                        Text(
                            text = stringResource(R.string.channel_now, it),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    channel.groupName?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = stringResource(
                            if (channel.isFavorite) R.string.channel_unfavorite_cd
                            else R.string.channel_favorite_cd,
                        ),
                        tint = if (channel.isFavorite) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent,
                )
            }
        }
    }
}

@Composable
private fun SetupPane(
    repository: PlaylistRepository,
    epgSourcePrefs: EpgSourcePrefs,
    busy: Boolean,
    cancellable: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(WizardType.M3U) }
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var localContent by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("" to false) }
    var submitting by remember { mutableStateOf(false) }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { text ->
            if (text.isNullOrBlank()) {
                message = context.getString(R.string.setup_local_empty) to true
            } else {
                localContent = text
                message = context.getString(R.string.setup_local_loaded, text.length) to false
            }
        }.onFailure { error ->
            message = (error.message ?: context.getString(R.string.setup_error)) to true
        }
    }

    val input = WizardInput(
        type = type,
        url = url,
        name = name,
        username = user,
        password = pass,
        epgUrl = epgUrl.ifBlank { null },
        localContent = localContent,
    )
    val validationError = PlaylistWizard.validate(input)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            if (cancellable) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.guide_remind_cancel)) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                WizardType.M3U to R.string.setup_type_m3u,
                WizardType.XTREAM to R.string.setup_type_xtream,
                WizardType.STALKER to R.string.setup_type_stalker,
                WizardType.FLUSSONIC to R.string.setup_type_flussonic,
            ).forEach { (value, label) ->
                FilterChip(
                    selected = type == value,
                    onClick = { type = value },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = {
                Text(
                    stringResource(
                        if (type == WizardType.M3U || type == WizardType.FLUSSONIC) {
                            R.string.setup_url
                        } else {
                            R.string.setup_server
                        },
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        if (type == WizardType.XTREAM) {
            OutlinedTextField(
                value = user,
                onValueChange = { user = it },
                label = { Text(stringResource(R.string.setup_username)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                label = { Text(stringResource(R.string.setup_password)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.setup_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = epgUrl,
            onValueChange = { epgUrl = it },
            label = { Text(stringResource(R.string.setup_epg_url)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val text = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                if (text.isBlank()) {
                    message = context.getString(R.string.setup_paste_empty) to true
                } else {
                    localContent = text
                    message = context.getString(R.string.setup_local_loaded, text.length) to false
                }
            }) { Text(stringResource(R.string.setup_paste)) }
            TextButton(onClick = { fileLauncher.launch(arrayOf("*/*")) }) {
                Text(stringResource(R.string.setup_local_file))
            }
            localContent?.let {
                TextButton(onClick = { localContent = null }) {
                    Text(stringResource(R.string.setup_clear))
                }
            }
        }
        localContent?.let {
            Text(
                text = stringResource(R.string.setup_local_ready, it.length),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!PlaylistWizard.isSupportedType(type)) {
            Text(
                text = stringResource(R.string.setup_stalker_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                enabled = !busy && !submitting && validationError == null,
                onClick = {
                    submitting = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            PlaylistWizard.submit(repository, input)
                        }
                        var text = result.fold(
                            onSuccess = { it },
                            onFailure = { error ->
                                error.message ?: context.getString(R.string.setup_error)
                            },
                        )
                        var failed = result.isFailure
                        val cleanEpg = PlaylistWizard.normalize(input).epgUrl
                        if (result.isSuccess && cleanEpg != null) {
                            runCatching {
                                epgSourcePrefs.add(
                                    name = name.ifBlank {
                                        context.getString(R.string.setup_epg_default_name)
                                    },
                                    url = cleanEpg,
                                )
                            }.onFailure {
                                text += " " + context.getString(R.string.setup_epg_failed)
                                failed = true
                            }
                        }
                        message = text to failed
                        submitting = false
                    }
                },
            ) { Text(stringResource(R.string.setup_load)) }
            if (busy || submitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }

        if (message.first.isNotBlank()) {
            Text(
                text = message.first,
                style = MaterialTheme.typography.bodySmall,
                color = if (message.second) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        validationError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun HealthSummaryText(summary: com.greatest.player.core.health.HealthSummary) {
    if (summary.total == 0 || summary.total == summary.unchecked) return
    Text(
        text = stringResource(
            R.string.health_summary,
            summary.ok,
            summary.total,
            summary.dead + summary.timeout + summary.error,
        ),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun healthColor(status: String): Color = when (status) {
    com.greatest.player.core.health.ChannelHealthChecker.STATUS_OK -> Color(0xFF4CAF50)
    com.greatest.player.core.health.ChannelHealthChecker.STATUS_DEAD -> MaterialTheme.colorScheme.error
    else -> Color(0xFFFFC107)
}
