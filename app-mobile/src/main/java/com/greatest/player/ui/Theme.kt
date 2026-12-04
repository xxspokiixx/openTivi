package com.greatest.player.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.greatest.player.core.theme.AccentPalette
import com.greatest.player.core.theme.BackgroundPalette
import com.greatest.player.core.theme.GreatestPalette
import com.greatest.player.core.theme.ThemeMode
import com.greatest.player.core.theme.ThemePrefs

/** Mobile theme: color tokens come from the same palettes as TV so both apps match. */
@Composable
fun GreatestTheme(themePrefs: ThemePrefs, content: @Composable () -> Unit) {
    val settings by themePrefs.settings.collectAsState()
    val accent = AccentPalette.forName(settings.accent)
    val bg = BackgroundPalette.forName(settings.background)
    val teal = AccentPalette.forName("Teal")
    val amber = AccentPalette.forName("Amber")
    val dark = when (settings.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = Color(accent.primary),
            onPrimary = Color(GreatestPalette.ON_ACCENT),
            primaryContainer = Color(accent.dim),
            onPrimaryContainer = Color(GreatestPalette.SELECTED),
            secondary = Color(teal.primary),
            onSecondary = Color(GreatestPalette.ON_ACCENT),
            secondaryContainer = Color(teal.dim),
            onSecondaryContainer = Color(GreatestPalette.SELECTED),
            tertiary = Color(amber.primary),
            onTertiary = Color(GreatestPalette.ON_ACCENT),
            tertiaryContainer = Color(amber.dim),
            onTertiaryContainer = Color(GreatestPalette.SELECTED),
            error = Color(0xFFF44336.toInt()),
            background = Color(bg.primary),
            onBackground = Color(GreatestPalette.SELECTED),
            surface = Color(bg.dim).copy(alpha = settings.uiAlpha),
            onSurface = Color(GreatestPalette.SELECTED),
            surfaceVariant = Color(GreatestPalette.SURFACE_VARIANT).copy(alpha = settings.uiAlpha),
            onSurfaceVariant = Color(0xFFA9CCE8.toInt()),
        )
    } else {
        lightColorScheme(
            primary = Color(accent.primary),
            onPrimary = Color(GreatestPalette.ON_ACCENT),
            primaryContainer = Color(accent.light),
            onPrimaryContainer = Color(GreatestPalette.ON_ACCENT),
            secondary = Color(teal.primary),
            onSecondary = Color(GreatestPalette.ON_ACCENT),
            secondaryContainer = Color(teal.dim),
            onSecondaryContainer = Color(GreatestPalette.ON_ACCENT),
            tertiary = Color(amber.primary),
            onTertiary = Color(GreatestPalette.ON_ACCENT),
            tertiaryContainer = Color(amber.dim),
            onTertiaryContainer = Color(GreatestPalette.ON_ACCENT),
            error = Color(0xFFF44336.toInt()),
            background = Color(0xFFFFFFFF.toInt()),
            onBackground = Color(0xFF171B21.toInt()),
            surface = Color(0xFFF1F1F1.toInt()).copy(alpha = settings.uiAlpha),
            onSurface = Color(0xFF171B21.toInt()),
            surfaceVariant = Color(0xFFE7EBF0.toInt()).copy(alpha = settings.uiAlpha),
            onSurfaceVariant = Color(0xFF46505C.toInt()),
        )
    }
    val current = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(current.density, settings.density.fontScale),
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
