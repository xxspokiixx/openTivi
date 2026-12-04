package com.greatest.player.settings

import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.unit.dp
import com.greatest.player.R
import com.greatest.player.core.parental.ParentalPrefs
import com.greatest.player.core.playlists.PlaylistViewModel
import com.greatest.player.core.theme.AccentPalette
import com.greatest.player.core.theme.BackgroundPalette
import com.greatest.player.core.theme.ThemeDensity
import com.greatest.player.core.theme.ThemeMode
import com.greatest.player.core.theme.ThemePrefs
import com.greatest.player.core.theme.ThemeSettings
import com.greatest.player.ui.GreatestTheme
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Theme settings (S3 v0.3), parental control (S4 v0.3) and sync (S2 v0.4-sync). */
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
    onClose: () -> Unit,
) {
    val settings by themePrefs.settings.collectAsState()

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

        ParentalSection(viewModel, parentalPrefs)

        SyncSection(syncPrefs, syncEngine, appScope)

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParentalSection(viewModel: PlaylistViewModel, parentalPrefs: ParentalPrefs) {
    val state by viewModel.uiState.collectAsState()
    val parental by parentalPrefs.state.collectAsState()
    var pinDialog by remember { mutableStateOf<String?>(null) } // "set" | "confirm"
    var firstPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var removeDialog by remember { mutableStateOf(false) }

    val groups = state.channels.mapNotNull { it.groupName }.distinct().sorted()

    Text(
        text = "Parental control",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!parental.hasPin) {
            TextButton(onClick = { pinDialog = "set"; firstPin = ""; pinError = false }) {
                Text("Set PIN")
            }
        } else {
            TextButton(onClick = { pinDialog = "confirm"; firstPin = ""; pinError = false }) {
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

    if (pinDialog != null) {
        var pin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinDialog = null },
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
                        pinDialog = null
                    } else {
                        pinError = true
                    }
                }) { Text("Save") }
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
