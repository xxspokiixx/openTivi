package com.greatest.player.settings

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.greatest.player.R
import com.greatest.player.core.data.db.GreatestDatabase
import com.greatest.player.core.epg.EpgImporter
import com.greatest.player.core.epg.EpgSourcePrefs
import com.greatest.player.core.guide.GuidePrefs
import com.greatest.player.core.parental.ParentalPrefs
import com.greatest.player.core.playlists.PlaylistViewModel
import com.greatest.player.core.player.PlaybackEngineId
import com.greatest.player.core.player.PlayerFilters
import com.greatest.player.core.recording.RecordingPlanPrefs
import com.greatest.player.core.reminders.ReminderScheduler
import com.greatest.player.core.reminders.ReminderStore
import com.greatest.player.core.remotebuttons.RemoteButtonPrefs
import com.greatest.player.core.theme.AccentPalette
import com.greatest.player.core.theme.BackgroundPalette
import com.greatest.player.core.theme.ThemeDensity
import com.greatest.player.core.theme.ThemeMode
import com.greatest.player.core.theme.ThemePrefs
import com.greatest.player.core.theme.ThemeSettings
import com.greatest.player.ui.GreatestTheme
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val MAX_PIN_ATTEMPTS = 5

/** Theme settings (S3 v0.3), parental control (S4 v0.3), sync and Fase 3 sources. */
@AndroidEntryPoint
class SettingsActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: ThemePrefs

    @Inject
    lateinit var parentalPrefs: ParentalPrefs

    @Inject
    lateinit var syncPrefs: com.greatest.player.core.sync.SyncPrefs

    @Inject
    lateinit var syncEngine: com.greatest.player.core.sync.SyncEngine

    @Inject
    lateinit var appScope: kotlinx.coroutines.CoroutineScope

    @Inject
    lateinit var vodPrefs: com.greatest.player.core.vod.VodPrefs

    @Inject
    lateinit var shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs

    @Inject
    lateinit var upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs

    @Inject
    lateinit var epgSourcePrefs: EpgSourcePrefs

    @Inject
    lateinit var epgImporter: EpgImporter

    @Inject
    lateinit var guidePrefs: GuidePrefs

    @Inject
    lateinit var reminderStore: ReminderStore

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var database: GreatestDatabase

    @Inject
    lateinit var recordingPlanPrefs: RecordingPlanPrefs

    @Inject
    lateinit var remoteButtonPrefs: RemoteButtonPrefs

    private val viewModel: PlaylistViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GreatestTheme(themePrefs) {
                SettingsScreen(
                    themePrefs,
                    viewModel,
                    parentalPrefs,
                    syncPrefs,
                    syncEngine,
                    appScope,
                    vodPrefs,
                    shaderPrefs,
                    upscalerPrefs,
                    epgSourcePrefs,
                    epgImporter,
                    guidePrefs,
                    reminderStore,
                    reminderScheduler,
                    database,
                    recordingPlanPrefs,
                    remoteButtonPrefs,
                    onClose = { finish() },
                )
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, SettingsActivity::class.java))
        }
    }
}

@Composable
fun SettingsScreen(
    themePrefs: ThemePrefs,
    viewModel: PlaylistViewModel,
    parentalPrefs: ParentalPrefs,
    syncPrefs: com.greatest.player.core.sync.SyncPrefs,
    syncEngine: com.greatest.player.core.sync.SyncEngine,
    appScope: kotlinx.coroutines.CoroutineScope,
    vodPrefs: com.greatest.player.core.vod.VodPrefs,
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
    epgSourcePrefs: EpgSourcePrefs,
    epgImporter: EpgImporter,
    guidePrefs: GuidePrefs,
    reminderStore: ReminderStore,
    reminderScheduler: ReminderScheduler,
    database: GreatestDatabase,
    recordingPlanPrefs: RecordingPlanPrefs,
    remoteButtonPrefs: RemoteButtonPrefs,
    onClose: () -> Unit,
) {
    val settings by themePrefs.settings.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClose) { Text("Close") }
        }

        Text(
            text = stringResource(R.string.settings_theme_mode),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.mode == mode,
                    onClick = { themePrefs.update(settings.copy(mode = mode)) },
                    label = {
                        Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                    },
                )
            }
        }

        Text(
            text = stringResource(R.string.settings_accent),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            AccentPalette.ALL.forEach { swatch ->
                PaletteSwatch(
                    label = swatch.label,
                    color = Color(swatch.primary),
                    selected = settings.accent == swatch.label,
                    onSelect = { themePrefs.update(settings.copy(accent = swatch.label)) },
                )
            }
        }

        Text(
            text = stringResource(R.string.settings_background),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            BackgroundPalette.ALL.forEach { swatch ->
                PaletteSwatch(
                    label = swatch.label,
                    color = Color(swatch.primary),
                    selected = settings.background == swatch.label,
                    onSelect = { themePrefs.update(settings.copy(background = swatch.label)) },
                )
            }
        }

        Text(
            text = stringResource(R.string.settings_transparency),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Slider(
            value = settings.uiAlpha,
            valueRange = 0.4f..1f,
            onValueChange = { themePrefs.update(settings.copy(uiAlpha = it)) },
        )
        Text(
            text = "${(settings.uiAlpha * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
        )

        Text(
            text = stringResource(R.string.settings_density),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeDensity.entries.forEach { density ->
                FilterChip(
                    selected = settings.density == density,
                    onClick = { themePrefs.update(settings.copy(density = density)) },
                    label = { Text(density.label) },
                )
            }
        }

        ParentalSection(viewModel, parentalPrefs, guidePrefs)

        SyncSection(syncPrefs, syncEngine, appScope)

        EpgSection(epgSourcePrefs, epgImporter, guidePrefs, viewModel, database, appScope)

        RemindersSection(reminderStore, reminderScheduler)

        ScheduledRecordingsSection(recordingPlanPrefs, viewModel)

        val vodKey by vodPrefs.omdbKey.collectAsState()
        var keyInput by remember(vodKey) { mutableStateOf(vodKey) }
        Text(
            text = "IMDb details (optional OMDb key)",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("OMDb API key") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { vodPrefs.saveOmdbKey(keyInput) }) { Text("Save") }
        }

        VideoFiltersSection(shaderPrefs, upscalerPrefs)

        RemoteButtonsSection(remoteButtonPrefs)
    }
}

/** mpv GLSL filters and the Anime4K fallback toggle; all filters default off. */
@Composable
private fun VideoFiltersSection(
    shaderPrefs: com.greatest.player.core.player.MpvShaderPrefs,
    upscalerPrefs: com.greatest.player.core.player.UpscalerPrefs,
) {
    val filters by shaderPrefs.state.collectAsState()
    val anime4k by upscalerPrefs.enabled.collectAsState()
    val mpvPreview = PlayerFilters.resolve(filters, anime4k, PlaybackEngineId.MPV)
    val exoPreview = PlayerFilters.resolve(filters, anime4k, PlaybackEngineId.EXOPLAYER)
    Text(
        text = "Video filters (mpv)",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp),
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
        text = "8-0-4-1: lighter, recommended for TV/tablet. " +
            "16-0-4-1: sharper but heavier; may drop frames on weaker GPUs.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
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
    Text(
        text = stringResource(R.string.settings_filters_preview, mpvPreview.badge, exoPreview.badge),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 8.dp),
    )
    Text(
        text = stringResource(R.string.settings_filters_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Multi-device sync configuration (S2 v0.4-sync). */
@Composable
private fun SyncSection(
    syncPrefs: com.greatest.player.core.sync.SyncPrefs,
    syncEngine: com.greatest.player.core.sync.SyncEngine,
    appScope: kotlinx.coroutines.CoroutineScope,
) {
    val config by syncPrefs.config.collectAsState()
    val status by syncEngine.status.collectAsState()
    var url by remember(config.url) { mutableStateOf(config.url ?: "") }
    var token by remember(config.token) { mutableStateOf(config.token ?: "") }

    Text(
        text = "Sync (favorites + resume across devices)",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp),
    )
    OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text("Server URL (e.g. http://192.168.1.10:8090)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = token,
        onValueChange = { token = it },
        label = { Text("Token") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = { syncPrefs.save(url, token) }) { Text("Save") }
        TextButton(
            onClick = {
                syncPrefs.save(url, token)
                appScope.launch { syncEngine.syncNow(force = true) }
            },
        ) { Text("Sync now") }
        Text(
            text = status.ifBlank {
                if (config.enabled) {
                    "Last sync: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(config.lastSyncAt))}"
                } else {
                    "Device: ${config.deviceId}"
                }
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
    }
}

/** External XMLTV sources, guide controls and exact-alarm access (Fase 3). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EpgSection(
    epgSourcePrefs: EpgSourcePrefs,
    epgImporter: EpgImporter,
    guidePrefs: GuidePrefs,
    viewModel: PlaylistViewModel,
    database: GreatestDatabase,
    appScope: kotlinx.coroutines.CoroutineScope,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sources by epgSourcePrefs.sources.collectAsState()
    val guide by guidePrefs.settings.collectAsState()
    val playlistState by viewModel.uiState.collectAsState()
    val activeId = playlistState.activePlaylistId
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("0") }
    var assign by remember { mutableStateOf(true) }
    var interval by remember(guide.updateIntervalHours) { mutableStateOf(guide.updateIntervalHours.toString()) }
    var offset by remember(guide.offsetMinutes) { mutableStateOf(guide.offsetMinutes.toString()) }
    var pastDays by remember(guide.pastDays) { mutableStateOf(guide.pastDays.toString()) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.settings_epg_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp),
    )
    if (sources.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_epg_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.settings_epg_name)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text(stringResource(R.string.settings_epg_url)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = priority,
            onValueChange = { priority = it.filter { c -> c.isDigit() || c == '-' } },
            label = { Text(stringResource(R.string.settings_epg_priority)) },
            modifier = Modifier.width(120.dp),
            singleLine = true,
        )
        FilterChip(
            selected = assign,
            onClick = { assign = !assign },
            label = { Text(stringResource(R.string.settings_epg_assign)) },
        )
    }
    TextButton(
        enabled = name.isNotBlank() && url.isNotBlank() && !importing,
        onClick = {
            if (assign && activeId == null) {
                error = context.getString(R.string.settings_epg_no_playlist)
            } else {
                try {
                    epgSourcePrefs.add(
                        name = name,
                        url = url,
                        playlistId = if (assign) activeId else null,
                        priority = priority.toIntOrNull() ?: 0,
                    )
                    name = ""
                    url = ""
                    priority = "0"
                    error = ""
                } catch (e: IllegalArgumentException) {
                    error = e.message ?: context.getString(R.string.settings_epg_error, "")
                }
            }
        },
    ) { Text(stringResource(R.string.settings_epg_add)) }

    sources.forEach { source ->
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(
                text = "${source.name} — ${source.url}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "P${source.priority} · ${source.assignedPlaylistId ?: "-"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = source.enabled,
                    onClick = { epgSourcePrefs.setEnabled(source.id, !source.enabled) },
                    label = { Text(stringResource(R.string.settings_epg_enabled)) },
                )
                TextButton(
                    enabled = !importing,
                    onClick = {
                        appScope.launch {
                            importing = true
                            val result = withContext(Dispatchers.IO) {
                                epgImporter.import(source, guide, activeId)
                            }
                            withContext(Dispatchers.Main.immediate) {
                                importing = false
                                result.onSuccess {
                                    status = context.getString(R.string.settings_epg_imported, it)
                                }.onFailure { failure ->
                                    error = context.getString(
                                        R.string.settings_epg_error,
                                        failure.message ?: failure::class.simpleName.orEmpty(),
                                    )
                                }
                            }
                        }
                    },
                ) { Text(stringResource(R.string.settings_epg_import)) }
                TextButton(onClick = { epgSourcePrefs.remove(source.id) }) {
                    Text(stringResource(R.string.settings_epg_remove))
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = interval,
            onValueChange = { interval = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.settings_epg_interval)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
        OutlinedTextField(
            value = offset,
            onValueChange = { offset = it.filter { c -> c.isDigit() || c == '-' } },
            label = { Text(stringResource(R.string.settings_epg_offset)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
        OutlinedTextField(
            value = pastDays,
            onValueChange = { pastDays = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.settings_epg_past_days)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = guide.partialScan,
            onClick = {
                guidePrefs.update(guide.copy(partialScan = !guide.partialScan))
                com.greatest.player.core.refresh.PlaylistRefreshWorker.schedule(context)
            },
            label = { Text(stringResource(R.string.settings_epg_partial_scan)) },
        )
        TextButton(onClick = {
            guidePrefs.update(
                guide.copy(
                    updateIntervalHours = interval.toIntOrNull() ?: guide.updateIntervalHours,
                    offsetMinutes = offset.toIntOrNull() ?: guide.offsetMinutes,
                    pastDays = pastDays.toIntOrNull() ?: guide.pastDays,
                ),
            )
            com.greatest.player.core.refresh.PlaylistRefreshWorker.schedule(context)
        }) { Text(stringResource(R.string.settings_epg_save_guide)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            if (activeId == null) {
                error = context.getString(R.string.settings_epg_no_playlist)
                return@TextButton
            }
            epgSourcePrefs.clearForPlaylist(activeId)
            appScope.launch { withContext(Dispatchers.IO) { database.epgDao().deleteForPlaylist(activeId) } }
            status = ""
        }) { Text(stringResource(R.string.settings_epg_clear)) }
        if (Build.VERSION.SDK_INT >= 31) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                TextButton(onClick = {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            .setData(android.net.Uri.parse("package:${context.packageName}")),
                    )
                }) { Text(stringResource(R.string.settings_epg_exact_alarm)) }
            }
        }
    }
    if (error.isNotBlank()) {
        Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    if (status.isNotBlank()) {
        Text(text = status, style = MaterialTheme.typography.bodySmall)
    }
}

/** Scheduled reminders, newest alarm first; removal also cancels the pending alarm. */
@Composable
private fun RemindersSection(
    store: ReminderStore,
    scheduler: ReminderScheduler,
) {
    val reminders by store.reminders.collectAsState()
    Text(
        text = stringResource(R.string.settings_reminders_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp),
    )
    if (reminders.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_reminders_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    reminders.forEach { reminder ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(reminder.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Text(
                    text = "${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(reminder.fireAt))} · ${reminder.minutesBefore}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = {
                scheduler.cancel(reminder.id)
                store.remove(reminder.id)
            }) { Text(stringResource(R.string.settings_reminders_remove)) }
        }
    }
}

/** Scheduled plans from SharedPreferences; the matching Room entry owns the alarm. */
@Composable
private fun ScheduledRecordingsSection(
    planPrefs: RecordingPlanPrefs,
    viewModel: PlaylistViewModel,
) {
    val plans by planPrefs.plans.collectAsState()
    val state by viewModel.uiState.collectAsState()
    Text(
        text = stringResource(R.string.settings_scheduled_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp),
    )
    if (plans.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_scheduled_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    plans.forEach { plan ->
        val fireAt = RecordingPlanPrefs.fireAt(plan)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plan.name,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.settings_scheduled_item,
                        java.text.DateFormat.getDateTimeInstance().format(java.util.Date(fireAt)),
                        (RecordingPlanPrefs.endAt(plan) - fireAt) / 60_000,
                        plan.beforeMin,
                        plan.afterMin,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = {
                state.recordings.firstOrNull {
                    it.channelId == plan.channelId && it.startAt == fireAt
                }?.let { viewModel.deleteRecording(it.id) }
                planPrefs.remove(plan)
            }) { Text(stringResource(R.string.settings_scheduled_remove)) }
        }
    }
}

/** Touch-only editor for the mapping consumed by TV/player key handling. */
@Composable
private fun RemoteButtonsSection(prefs: RemoteButtonPrefs) {
    val actions by prefs.actions.collectAsState()
    var editing by remember { mutableStateOf<String?>(null) }
    Text(
        text = stringResource(R.string.settings_remote_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp),
    )
    Text(
        text = stringResource(R.string.settings_remote_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    prefs.orderedKeys().forEach { key ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = remoteButtonKeyLabel(key),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Text(actions[key].orEmpty(), style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = { editing = key }) {
                Text(stringResource(R.string.settings_remote_change))
            }
        }
    }
    TextButton(onClick = { prefs.resetDefaults() }) {
        Text(stringResource(R.string.settings_remote_reset))
    }
    editing?.let { key ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.settings_remote_action, remoteButtonKeyLabel(key))) },
            text = {
                Column {
                    RemoteButtonPrefs.defaults().values.distinct().sorted().forEach { action ->
                        TextButton(onClick = {
                            prefs.set(key, action)
                            editing = null
                        }) { Text(action) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editing = null }) {
                    Text(stringResource(R.string.guide_remind_cancel))
                }
            },
        )
    }
}

@Composable
private fun remoteButtonKeyLabel(key: String): String {
    val base = when (key.removeSuffix("_long")) {
        "ok" -> stringResource(R.string.remote_key_ok)
        "dpad_up" -> stringResource(R.string.remote_key_up)
        "dpad_down" -> stringResource(R.string.remote_key_down)
        "dpad_left" -> stringResource(R.string.remote_key_left)
        "dpad_right" -> stringResource(R.string.remote_key_right)
        "back" -> stringResource(R.string.remote_key_back)
        else -> key
    }
    return if (key.endsWith("_long")) {
        "$base · ${stringResource(R.string.remote_long_press)}"
    } else {
        base
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParentalSection(
    viewModel: PlaylistViewModel,
    parentalPrefs: ParentalPrefs,
    guidePrefs: GuidePrefs,
) {
    val state by viewModel.uiState.collectAsState()
    val parental by parentalPrefs.state.collectAsState()
    val guide by guidePrefs.settings.collectAsState()
    val failedAttempts by parentalPrefs.failedAttempts.collectAsState()
    val lockedUntil by parentalPrefs.lockedUntil.collectAsState()
    val lockedOut = lockedUntil > System.currentTimeMillis()
    var pinDialog by remember { mutableStateOf<String?>(null) } // "set" | "confirm"
    var firstPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var removeDialog by remember { mutableStateOf(false) }
    var removeError by remember { mutableStateOf(false) }

    val groups = state.channels.mapNotNull { it.groupName }.distinct().sorted()

    Text(
        text = "Parental control",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!parental.hasPin) {
            TextButton(onClick = {
                pinDialog = "set"; firstPin = ""; currentPin = ""; pinError = false
            }) {
                Text("Set PIN")
            }
        } else {
            TextButton(onClick = {
                pinDialog = "confirm"; firstPin = ""; currentPin = ""; pinError = false
            }) {
                Text("Change PIN")
            }
            TextButton(onClick = { currentPin = ""; removeError = false; removeDialog = true }) {
                Text("Remove PIN", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (parental.hasPin) {
        if (groups.isEmpty()) {
            Text(
                text = "No groups in the active playlist.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "Locked groups (hidden until unlocked with the PIN):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { group ->
                    FilterChip(
                        selected = group in parental.lockedGroups,
                        onClick = { parentalPrefs.toggleLockedGroup(group) },
                        label = { Text(group, maxLines = 1) },
                    )
                }
            }
        }
    }

    if (parental.hasPin) {
        Text(
            text = "Require PIN for",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "record" to R.string.pin_action_record,
                "remind" to R.string.pin_action_remind,
                "vod" to R.string.pin_action_vod,
            ).forEach { (action, labelRes) ->
                FilterChip(
                    selected = guidePrefs.requiresPin(action),
                    onClick = {
                        val next = if (guidePrefs.requiresPin(action)) {
                            guide.pinRequiredFor - action
                        } else {
                            guide.pinRequiredFor + action
                        }
                        guidePrefs.update(guide.copy(pinRequiredFor = next))
                    },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }
    }

    if (pinDialog != null) {
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinDialog = null },
            title = { Text("Set parental PIN") },
            text = {
                Column {
                    if (parental.hasPin) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = { currentPin = it.filter { c -> c.isDigit() }.take(8) },
                            label = { Text(stringResource(R.string.settings_pin_current)) },
                            singleLine = true,
                        )
                    }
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
                    if (lockedOut) {
                        Text(
                            text = stringResource(
                                R.string.pin_locked,
                                ((lockedUntil - System.currentTimeMillis()) / 1000).coerceAtLeast(1),
                            ),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else if (pinError) {
                        Text(
                            text = if (failedAttempts > 0) {
                                stringResource(
                                    R.string.pin_wrong,
                                    (MAX_PIN_ATTEMPTS - failedAttempts).coerceAtLeast(0),
                                )
                            } else {
                                "PINs must match and have 4+ digits"
                            },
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
                        if (parental.hasPin && !parentalPrefs.verify(currentPin)) {
                            pinError = true
                            return@TextButton
                        }
                        if (pin.length >= 4 && pin == confirm) {
                            parentalPrefs.setPin(pin)
                            parentalPrefs.resetFailures()
                            pinDialog = null
                        } else {
                            pinError = true
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pinDialog = null }) { Text("Cancel") }
            },
        )
    }

    if (removeDialog) {
        AlertDialog(
            onDismissRequest = { removeDialog = false },
            title = { Text("Remove parental PIN?") },
            text = {
                Column {
                    Text("All groups unlock and the PIN is deleted.")
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text(stringResource(R.string.settings_pin_current)) },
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
                    } else if (removeError) {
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
                        if (!parentalPrefs.verify(currentPin)) {
                            removeError = true
                            return@TextButton
                        }
                        parentalPrefs.setPin(null)
                        parentalPrefs.resetFailures()
                        removeDialog = false
                    },
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { removeDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PaletteSwatch(
    label: String,
    color: Color,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 3.dp else 0.dp,
                    color = MaterialTheme.colorScheme.onBackground,
                    shape = CircleShape,
                )
                .clickable(onClick = onSelect),
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}
