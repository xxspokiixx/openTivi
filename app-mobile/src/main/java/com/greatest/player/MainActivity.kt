@file:OptIn(ExperimentalMaterial3Api::class)

package com.greatest.player

import android.Manifest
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
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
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
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.playlists.PlaylistViewModel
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

    private val viewModel: PlaylistViewModel by viewModels()
    private val guideViewModel: GuideViewModel by viewModels()
    private val statsViewModel: StatsViewModel by viewModels()
    private val vodViewModel: VodViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialTab = if (intent.getStringExtra(EXTRA_TAB) == "stats") Tab.STATS else Tab.LIVE_TV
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
                    onFavoritesChanged = { syncEngine.requestSync(appScope) },
                    initialTab = initialTab,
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

    /** `player://play` / `player://add` deep links (S4 v0.2). */
    private fun handleDeepLink(intent: Intent?) {
        when (val link = com.greatest.player.core.domain.DeepLinks.parse(intent?.dataString)) {
            is com.greatest.player.core.domain.DeepLink.Play ->
                PlayerActivity.start(this, link.url, name = link.name ?: "")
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
    onFavoritesChanged: () -> Unit = {},
    initialTab: Tab = Tab.LIVE_TV,
) {
    val state by viewModel.uiState.collectAsState()
    val guideState by guideViewModel.state.collectAsState()
    val statsState by statsViewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableStateOf(initialTab) }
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
                        label = { Text("Live TV") },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.GUIDE,
                        onClick = { tab = Tab.GUIDE },
                        icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                        label = { Text("Guide") },
                    )
                    NavigationBarItem(
                        selected = tab == Tab.STATS,
                        onClick = { tab = Tab.STATS },
                        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        label = { Text("Stats") },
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
                viewModel = viewModel,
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
            title = "PIN required for $action",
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
            text = "Playback stats",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        val watchMin = state.summary.totalWatchMs / 60_000
        Text(
            text = "${state.summary.sessions} sessions · ${watchMin} min watched · " +
                "${state.summary.totalBuffering} buffering events · " +
                "${state.summary.totalErrors} errors",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.rows.isEmpty()) {
            Text(
                text = "Play something to collect stats.",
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
                            text = row.channelName ?: "Unknown channel",
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = DateFormat.getDateTimeInstance(
                                DateFormat.SHORT, DateFormat.SHORT,
                            ).format(Date(stats.startedAt)) +
                                " · ${stats.engine} · ${stats.watchDurationMs / 60_000} min · " +
                                "${stats.bufferingCount} buffering · ${stats.errorCount} errors",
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
                text = "openTivi",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { com.greatest.player.settings.SettingsActivity.start(context) }) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings")
            }
            FilterChip(
                selected = false,
                onClick = onOpenPlaylists,
                label = {
                    Text(
                        activePlaylist?.name ?: "Playlists",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            IconButton(onClick = onShowAdd) {
                Icon(Icons.Filled.Add, contentDescription = "Add playlist")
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
                label = { Text("All") },
            )
            FilterChip(
                selected = favoritesOnly,
                onClick = { favoritesOnly = true },
                label = { Text("Favorites") },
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
                label = { Text("Check channels") },
            )
            if (state.healthBusy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                HealthSummaryText(state.healthSummary)
            }
            FilterChip(
                selected = false,
                onClick = { RecordingsActivity.start(context) },
                label = { Text("Recordings") },
            )
            if (parentalState.lockedGroups.isNotEmpty() && !sessionUnlocked) {
                FilterChip(
                    selected = false,
                    onClick = { showPinDialog = true },
                    label = { Text("Locked (${parentalState.lockedGroups.size})") },
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search channels, groups, programmes") },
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
            title = "Enter parental PIN",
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
                    label = { Text("PIN") },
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
            ) { Text("Unlock") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
        title = { Text("Record \"$channelName\"") },
        text = {
            Column {
                Text("How long should the recording run?")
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
                    }) { Text("${minutes}m") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
                            text = "Now: $it",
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
                        contentDescription = if (channel.isFavorite) "Unfavorite" else "Favorite",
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

private enum class SetupMode { M3U, XTREAM }

@Composable
private fun SetupPane(
    viewModel: PlaylistViewModel,
    busy: Boolean,
    cancellable: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(SetupMode.M3U) }
    var url by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Add playlist",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            if (cancellable) {
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == SetupMode.M3U,
                onClick = { mode = SetupMode.M3U },
                label = { Text("M3U URL") },
            )
            FilterChip(
                selected = mode == SetupMode.XTREAM,
                onClick = { mode = SetupMode.XTREAM },
                label = { Text("Xtream Codes") },
            )
        }

        when (mode) {
            SetupMode.M3U -> {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Playlist URL (M3U)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            SetupMode.XTREAM -> {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Server (e.g. mypanel.tv:8080)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = {
                    when (mode) {
                        SetupMode.M3U -> viewModel.addPlaylist(url)
                        SetupMode.XTREAM -> viewModel.addXtreamPlaylist(host, user, pass)
                    }
                    url = ""
                    host = ""
                    user = ""
                    pass = ""
                },
                enabled = !busy && when (mode) {
                    SetupMode.M3U -> url.isNotBlank()
                    SetupMode.XTREAM -> host.isNotBlank() && user.isNotBlank()
                },
            ) {
                Text("Load playlist")
            }
            if (busy) CircularProgressIndicator()
        }
    }
}

@Composable
private fun HealthSummaryText(summary: com.greatest.player.core.health.HealthSummary) {
    if (summary.total == 0 || summary.total == summary.unchecked) return
    Text(
        text = "${summary.ok}/${summary.total} ok · ${summary.dead + summary.timeout + summary.error} down",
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
