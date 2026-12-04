package com.greatest.player.tv

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.greatest.player.core.domain.CatchupUrl
import com.greatest.player.core.domain.ChannelFilter
import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.data.db.RecordingStatus
import com.greatest.player.core.guide.GuideViewModel
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.playlists.PlaylistViewModel
import com.greatest.player.tv.R
import com.greatest.player.tv.ui.GreatestTvTheme
import com.greatest.player.tv.ui.tvFocusGroup
import com.greatest.player.tv.ui.tvFocusable
import com.greatest.player.tv.vod.TvVodDetail
import com.greatest.player.tv.vod.TvVodScreen
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import java.text.DateFormat
import java.util.Date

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
    lateinit var parentalPrefs: com.greatest.player.core.parental.ParentalPrefs

    @javax.inject.Inject
    lateinit var shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs

    @javax.inject.Inject
    lateinit var upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs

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
                    navTarget,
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
                PlayerActivity.start(this, link.url, name = link.name ?: "")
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

private enum class Section(val label: String) {
    LIVE_TV("Live TV"),
    GUIDE("Guide"),
    MOVIES("Movies"),
    TV_SHOWS("TV shows"),
    FAVORITES("Favorites"),
    RECORDINGS("Recordings"),
    STATS("Stats"),
    SETTINGS("Settings"),
    PLAYLISTS("Playlists"),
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
    navTarget: androidx.compose.runtime.MutableState<Pair<Section, Boolean>>,
    onRegisterBack: ((() -> Boolean)?) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val guideState by guideViewModel.state.collectAsState()
    val statsState by statsViewModel.state.collectAsState()
    val context = LocalContext.current
    var section by remember { mutableStateOf(navTarget.value.first) }
    var sidebarExpanded by remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(navTarget.value) {
        section = navTarget.value.first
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
                        text = "openTivi",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Filled.List,
                    contentDescription = if (sidebarExpanded) "Collapse sidebar" else "Expand sidebar",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { sidebarExpanded = !sidebarExpanded },
                )
            }
            SidebarRow(
                icon = Icons.Filled.Search,
                label = "Search",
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
                SidebarRow(icon, item.label, section == item, sidebarExpanded) { section = item }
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
                    onPlay = { url, name -> PlayerActivity.start(context, url, name = name) },
                )
            } else when (section) {
                Section.LIVE_TV -> TvLiveTv(state, guideState, viewModel, parentalPrefs,
                    playbackRepository, navTarget.value.second,
                    onOpenGuide = { section = Section.GUIDE }) { channel ->
                    PlayerActivity.start(context, channel.url, channel.id, channel.name)
                }
                Section.GUIDE -> TvGuideScreen(guideState, viewModel)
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
                Section.RECORDINGS -> TvRecordings(state, viewModel)
                Section.STATS -> TvStats(statsState)
                Section.SETTINGS -> TvSettings(
                    state,
                    guideState,
                    themePrefs,
                    viewModel,
                    parentalPrefs,
                    syncPrefs,
                    syncEngine,
                    appScope,
                    vodPrefs,
                    shaderPrefs,
                    upscalerPrefs,
                )
                Section.PLAYLISTS -> TvPlaylists(state, viewModel)
            }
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
    onOpenGuide: () -> Unit,
    onPlay: (ChannelEntity) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    var quality by remember { mutableStateOf<String?>(null) }
    var recordTarget by remember { mutableStateOf<ChannelEntity?>(null) }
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
                placeholder = { Text("Search") },
                modifier = Modifier.width(420.dp),
                singleLine = true,
            )
            TextButton(
                onClick = viewModel::checkChannelHealth,
                enabled = !state.healthBusy && state.channels.isNotEmpty(),
            ) {
                Text(if (state.healthBusy) "Checking…" else "Check channels")
            }
            val summary = state.healthSummary
            if (summary.total > 0 && summary.total != summary.unchecked) {
                Text(
                    text = "${summary.ok}/${summary.total} ok · " +
                        "${summary.dead + summary.timeout + summary.error} down",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (parentalState.lockedGroups.isNotEmpty() && !sessionUnlocked) {
                TextButton(onClick = { showPinDialog = true }) {
                    Text("Locked (${parentalState.lockedGroups.size})")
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
                TvGroupRow("All playlists", group == null && !favoritesOnly) {
                    group = null; favoritesOnly = false
                }
                TvGroupRow("Favorites", favoritesOnly) {
                    favoritesOnly = true; group = null
                }
                TvGroupRow("All channels", false) {
                    group = null; favoritesOnly = false
                }
                Text(
                    text = "GROUPS",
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
                    TvQuickCard(Icons.Filled.DateRange, "TV guide") { onOpenGuide() }
                    TvQuickCard(Icons.Filled.PlayArrow, if (showHistory) "All channels" else "History") {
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
            onDismiss = { recordTarget = null },
            onConfirm = { minutes ->
                recordTarget = null
                viewModel.recordChannel(channel.id, channel.name, channel.url, minutes)
            },
        )
    }

    if (showPinDialog) {
        TvPinDialog(
            title = "Enter parental PIN",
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
                text = nowPlaying?.let { "Now: $it" } ?: channel.groupName.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (status != null) {
            Text(
                text = if (status == "ok") "OK" else "!",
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
            text = "Select a channel to see its guide",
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
                text = "LIVE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    Text(
        text = "PROGRAMME GUIDE",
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

/** PIN entry dialog; stays open showing an error when onVerify returns false. */
@Composable
private fun TvPinDialog(
    title: String,
    onDismiss: () -> Unit,
    onVerify: (pin: String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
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
                if (failed) {
                    Text(
                        text = "Wrong PIN",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (pin.isNotBlank() && onVerify(pin)) onDismiss() else failed = pin.isNotBlank()
            }) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun TvRecordDurationDialog(
    channelName: String,
    onDismiss: () -> Unit,
    onConfirm: (minutes: Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record \"$channelName\"") },
        text = { Text("How long should the recording run?") },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(15, 30, 60, 120).forEach { minutes ->
                    TextButton(onClick = { onConfirm(minutes) }) { Text("${minutes}m") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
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
    ABOUT(R.string.settings_nav_about),
}

@Composable
private fun TvSettings(
    state: PlaylistViewModel.UiState,
    guide: GuideViewModel.UiState,
    themePrefs: com.greatest.player.core.theme.ThemePrefs,
    viewModel: PlaylistViewModel,
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs,
    syncPrefs: com.greatest.player.core.sync.SyncPrefs,
    syncEngine: com.greatest.player.core.sync.SyncEngine,
    appScope: kotlinx.coroutines.CoroutineScope,
    vodPrefs: com.greatest.player.core.vod.VodPrefs,
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
) {
    val settings by themePrefs.settings.collectAsState()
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
                    val vodKey by vodPrefs.omdbKey.collectAsState()
                    var keyInput by remember(vodKey) { mutableStateOf(vodKey) }
                    Text("IMDb details (optional OMDb key)", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it },
                            label = { Text("OMDb API key") },
                            singleLine = true,
                            modifier = Modifier.width(420.dp),
                        )
                        TextButton(onClick = { vodPrefs.saveOmdbKey(keyInput) }) { Text("Save") }
                        Text(
                            text = if (vodKey.isBlank()) {
                                "IMDb posters and IDs work without a key"
                            } else {
                                "Key saved"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SettingsDestination.PLAYLISTS -> TvSettingsPane {
                    TvAddPlaylistForm(viewModel, state.busy)
                }
                SettingsDestination.EPG -> TvSettingsPane { TvSettingsEpgPanel(guide) }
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
                    VideoFiltersSection(shaderPrefs, upscalerPrefs)
                }
                SettingsDestination.REMOTE -> TvSettingsPane { TvSettingsRemotePanel() }
                SettingsDestination.PARENTAL -> TvSettingsPane {
                    TvParentalSection(viewModel, parentalPrefs)
                }
                SettingsDestination.RECORDINGS -> TvRecordings(state, viewModel)
                SettingsDestination.SYNC -> TvSettingsPane {
                    TvSyncSection(syncPrefs, syncEngine, appScope)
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
private fun TvSettingsEpgPanel(guide: GuideViewModel.UiState) {
    val rows = guide.rows.size
    Text(
        text = if (rows == 0) "No guide data" else "$rows guide rows loaded",
        style = MaterialTheme.typography.bodyLarge,
    )
    if (rows > 0) {
        Text(
            text = "Channels: ${guide.rows.distinctBy { it.channelId }.size} · " +
                "Programmes: ${guide.rows.sumOf { it.blocks.size }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TvSettingsRemotePanel() {
    Text(
        text = "Supported remote keys (fixed, not configurable):",
        style = MaterialTheme.typography.bodyLarge,
    )
    listOf(
        "DPAD up / down / left / right — move focus",
        "DPAD center / OK — select the focused item",
        "BACK — return to live TV, then exit with a second press",
    ).forEach { action ->
        Text(
            text = action,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TvSettingsAboutPanel() {
    val context = LocalContext.current
    val versionName = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    Text("openTivi for Android TV", style = MaterialTheme.typography.bodyLarge)
    Text("Version: $versionName", style = MaterialTheme.typography.bodySmall)
    Text(
        "Device: ${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        "Package: ${context.packageName}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** mpv GLSL filters and the Anime4K fallback toggle; all filters default off. */
@Composable
private fun VideoFiltersSection(
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
) {
    val filters by shaderPrefs.state.collectAsState()
    val anime4k by upscalerPrefs.enabled.collectAsState()
    Text("Video filters (mpv)", style = MaterialTheme.typography.titleSmall)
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
        text = "8-0-4-1: lighter, recommended for TV/tablet. " +
            "16-0-4-1: sharper but heavier; may drop frames on weaker GPUs.",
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

    Text("Sync (favorites + resume across devices)", style = MaterialTheme.typography.titleSmall)
    OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text("Server URL") },
        singleLine = true,
        modifier = Modifier.width(560.dp),
    )
    OutlinedTextField(
        value = token,
        onValueChange = { token = it },
        label = { Text("Token") },
        singleLine = true,
        modifier = Modifier.width(560.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { syncPrefs.save(url, token) }) { Text("Save") }
        TextButton(onClick = {
            syncPrefs.save(url, token)
            appScope.launch { syncEngine.syncNow(force = true) }
        }) { Text("Sync now") }
        Text(
            text = status.ifBlank {
                if (config.enabled) {
                    "Last sync: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(config.lastSyncAt))}"
                } else {
                    "Device: ${config.deviceId}"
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
    parentalPrefs: com.greatest.player.core.parental.ParentalPrefs,
) {
    val state by viewModel.uiState.collectAsState()
    val parental by parentalPrefs.state.collectAsState()
    var pinDialog by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var removeDialog by remember { mutableStateOf(false) }
    val groups = state.channels.mapNotNull { it.groupName }.distinct().sorted()

    Text("Parental control", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!parental.hasPin) {
            TextButton(onClick = { pinDialog = true; pin = ""; confirm = ""; pinError = false }) {
                Text("Set PIN")
            }
        } else {
            TextButton(onClick = { pinDialog = true; pin = ""; confirm = ""; pinError = false }) {
                Text("Change PIN")
            }
            TextButton(onClick = { removeDialog = true }) {
                Text("Remove PIN", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (parental.hasPin) {
        if (groups.isEmpty()) {
            Text(
                "No groups in the active playlist.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "Locked groups (hidden until unlocked with the PIN):",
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

    if (pinDialog) {
        AlertDialog(
            onDismissRequest = { pinDialog = false },
            title = { Text("Set parental PIN") },
            text = {
                Column {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text("PIN (4+ digits)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                    )
                    if (pinError) {
                        Text(
                            text = "PINs must match and have 4+ digits",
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
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pinDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (removeDialog) {
        AlertDialog(
            onDismissRequest = { removeDialog = false },
            title = { Text("Remove parental PIN?") },
            text = { Text("All groups unlock and the PIN is deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    parentalPrefs.setPin(null)
                    removeDialog = false
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { removeDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun TvStats(state: com.greatest.player.core.player.stats.StatsViewModel.UiState) {    val watchMin = state.summary.totalWatchMs / 60_000
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Playback stats",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "${state.summary.sessions} sessions · ${watchMin} min watched · " +
                "${state.summary.totalBuffering} buffering events · " +
                "${state.summary.totalErrors} errors",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.rows.isEmpty()) {
            Text("Play something to collect stats.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            text = row.channelName ?: "Unknown channel",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = DateFormat.getDateTimeInstance(
                                DateFormat.SHORT, DateFormat.SHORT,
                            ).format(Date(stats.startedAt)) +
                                " · ${stats.engine} · ${stats.watchDurationMs / 60_000} min · " +
                                "${stats.bufferingCount} buffering · ${stats.errorCount} errors",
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
private fun TvRecordings(state: PlaylistViewModel.UiState, viewModel: PlaylistViewModel) {    if (state.recordings.isEmpty()) {
        Text("No recordings yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            text = "${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(recording.startAt))} · " +
                                "${recording.durationMs / 60_000} min · ${recording.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (recording.status == RecordingStatus.SCHEDULED ||
                        recording.status == RecordingStatus.RECORDING
                    ) {
                        TextButton(onClick = { viewModel.cancelRecording(recording.id) }) {
                            Text("Cancel")
                        }
                    }
                    TextButton(onClick = { viewModel.deleteRecording(recording.id) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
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
        Text("No channels", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                Text("REC", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    state.epgNow[channel.tvgId]?.let {
                        Text(
                            text = "Now: $it",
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
private fun TvGuideScreen(state: GuideViewModel.UiState, viewModel: PlaylistViewModel) {
    val hScroll = androidx.compose.foundation.rememberScrollState()
    val context = LocalContext.current
    val playlistState by viewModel.uiState.collectAsState()
    var category by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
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
            TvGroupRow("All channels", category == null && !favoritesOnly) {
                category = null; favoritesOnly = false
            }
            TvGroupRow("Favorites", favoritesOnly) {
                favoritesOnly = true; category = null
            }
            Text(
                text = "GROUPS",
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
                        Box(
                            modifier = Modifier
                                .width(block.widthDp.dp)
                                .height(64.dp)
                                .padding(horizontal = 1.dp)
                                .background(
                                    if (block.isNow) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    MaterialTheme.shapes.small,
                                )
                                .tvFocusable()
                                .combinedClickable(
                                    onClick = {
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
                                                viewModel.recordProgramme(
                                                    channelId = row.channelId,
                                                    name = "${row.channelName} — ${block.title}",
                                                    url = row.channelUrl,
                                                    startAt = start,
                                                    stopAt = stop,
                                                )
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
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private const val TV_LABEL_DP = 140

private fun healthColor(status: String): Color = when (status) {
    com.greatest.player.core.health.ChannelHealthChecker.STATUS_OK -> Color(0xFF4CAF50)
    com.greatest.player.core.health.ChannelHealthChecker.STATUS_DEAD -> Color(0xFFF44336)
    else -> Color(0xFFFFC107)
}

@Composable
private fun TvPlaylists(state: PlaylistViewModel.UiState, viewModel: PlaylistViewModel) {
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Playlists",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = { showAdd = !showAdd }) {
                Text(if (showAdd) "Close" else "Add playlist")
            }
        }

        if (showAdd) {
            TvAddPlaylistForm(viewModel, state.busy)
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
                                text = "${state.channelCounts[playlist.id] ?: 0} channels" +
                                    if (isActive) " · Active" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { pendingDelete = playlist }) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete playlist?") },
            text = {
                Text("\"${playlist.name}\" and its channels and guide data will be removed.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlaylist(playlist.id)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

private enum class TvSetupMode { M3U, XTREAM }

@Composable
private fun TvAddPlaylistForm(viewModel: PlaylistViewModel, busy: Boolean) {
    var mode by remember { mutableStateOf(TvSetupMode.M3U) }
    var url by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { mode = TvSetupMode.M3U }) {
                Text(
                    "M3U URL",
                    color = if (mode == TvSetupMode.M3U) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            TextButton(onClick = { mode = TvSetupMode.XTREAM }) {
                Text(
                    "Xtream Codes",
                    color = if (mode == TvSetupMode.XTREAM) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }

        when (mode) {
            TvSetupMode.M3U -> {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Playlist URL (M3U)") },
                    modifier = Modifier.width(560.dp),
                    singleLine = true,
                )
            }

            TvSetupMode.XTREAM -> {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Server (e.g. mypanel.tv:8080)") },
                    modifier = Modifier.width(560.dp),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Username") },
                    modifier = Modifier.width(270.dp),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Password") },
                    modifier = Modifier.width(270.dp),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }

        TextButton(
            onClick = {
                when (mode) {
                    TvSetupMode.M3U -> viewModel.addPlaylist(url)
                    TvSetupMode.XTREAM -> viewModel.addXtreamPlaylist(host, user, pass)
                }
                url = ""
                host = ""
                user = ""
                pass = ""
            },
            enabled = !busy && when (mode) {
                TvSetupMode.M3U -> url.isNotBlank()
                TvSetupMode.XTREAM -> host.isNotBlank() && user.isNotBlank()
            },
        ) {
            Text("Load playlist")
        }
    }
}
