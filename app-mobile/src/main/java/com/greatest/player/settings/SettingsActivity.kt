package com.greatest.player.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.greatest.player.core.theme.AccentPalette
import com.greatest.player.core.theme.ThemeDensity
import com.greatest.player.core.theme.ThemeMode
import com.greatest.player.core.theme.ThemePrefs
import com.greatest.player.core.theme.ThemeSettings
import com.greatest.player.ui.GreatestTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Theme settings (S3 v0.3); parental controls land with S4 v0.3. */
@AndroidEntryPoint
class SettingsActivity : ComponentActivity() {

    @Inject
    lateinit var themePrefs: ThemePrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GreatestTheme(themePrefs) {
                SettingsScreen(themePrefs, onClose = { finish() })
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
fun SettingsScreen(themePrefs: ThemePrefs, onClose: () -> Unit) {
    val settings by themePrefs.settings.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClose) { Text("Close") }
        }

        Text("Theme mode", style = MaterialTheme.typography.titleSmall)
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
            text = "Accent",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentPalette.ALL.forEach { swatch ->
                AccentSwatch(
                    swatch = swatch,
                    selected = settings.accent == swatch.hex,
                    onSelect = { themePrefs.update(settings.copy(accent = swatch.hex)) },
                )
            }
        }

        Text(
            text = "Density",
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
    }
}

@Composable
private fun AccentSwatch(
    swatch: AccentPalette.Swatch,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val color = swatch.hex?.let { hex ->
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
    } ?: MaterialTheme.colorScheme.primary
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
        Text(text = swatch.label, style = MaterialTheme.typography.labelSmall)
    }
}
