package com.greatest.player.tv.ui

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
import com.greatest.player.core.theme.ThemeMode
import com.greatest.player.core.theme.ThemePrefs

/**
 * Shared design language (S27): deep dark background, dark surfaces, blue accent —
 * TiviMate-inspired. Duplicated per app module on purpose: core has no Compose.
 * S3 v0.3 adds light/dark mode, accent override and density (font scale).
 */
/** TiviMate-inspired deep blues: navy canvas, blue columns, pale-blue selection. */
private val GreatestDarkColors = darkColorScheme(
    primary = Color(0xFF5CB4F2),
    onPrimary = Color(0xFF062033),
    primaryContainer = Color(0xFFB7DCFF),
    onPrimaryContainer = Color(0xFF0A2C47),
    secondary = Color(0xFF7FD6C2),
    onSecondary = Color(0xFF06251E),
    secondaryContainer = Color(0xFF1E3A34),
    onSecondaryContainer = Color(0xFFC8EFE3),
    tertiary = Color(0xFFE3B34F),
    onTertiary = Color(0xFF33260A),
    tertiaryContainer = Color(0xFF4A3A14),
    onTertiaryContainer = Color(0xFFFFE0A3),
    error = Color(0xFFEF6C6C),
    background = Color(0xFF0B2A44),
    onBackground = Color(0xFFEAF4FF),
    surface = Color(0xFF123A5A),
    onSurface = Color(0xFFEAF4FF),
    surfaceVariant = Color(0xFF1B517F),
    onSurfaceVariant = Color(0xFFA9CCE8),
)

private val GreatestLightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E7FF),
    onPrimaryContainer = Color(0xFF0A2E4F),
    secondary = Color(0xFF2A6B5D),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF8A6D1E),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFB3261E),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF171B21),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171B21),
    surfaceVariant = Color(0xFFE7EBF0),
    onSurfaceVariant = Color(0xFF46505C),
)

@Composable
fun GreatestTvTheme(themePrefs: ThemePrefs, content: @Composable () -> Unit) {
    val settings by themePrefs.settings.collectAsState()
    val dark = when (settings.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (dark) GreatestDarkColors else GreatestLightColors
    val accent = settings.accent?.let { hex ->
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
    }
    val colorScheme = if (accent != null) {
        scheme.copy(
            primary = accent,
            primaryContainer = accent.copy(alpha = 0.35f),
        )
    } else {
        scheme
    }
    val current = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(current.density, settings.density.fontScale),
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
