package com.greatest.player.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Shared design language (S27): deep dark background, dark surfaces, blue accent —
 * TiviMate-inspired. Duplicated per app module on purpose: core has no Compose.
 */
private val GreatestDarkColors = darkColorScheme(
    primary = Color(0xFF4FA3E3),
    onPrimary = Color(0xFF062033),
    primaryContainer = Color(0xFF123B57),
    onPrimaryContainer = Color(0xFFCCE5FF),
    secondary = Color(0xFF7FD6C2),
    onSecondary = Color(0xFF06251E),
    secondaryContainer = Color(0xFF1E3A34),
    onSecondaryContainer = Color(0xFFC8EFE3),
    tertiary = Color(0xFFE3B34F),
    onTertiary = Color(0xFF33260A),
    tertiaryContainer = Color(0xFF4A3A14),
    onTertiaryContainer = Color(0xFFFFE0A3),
    error = Color(0xFFEF6C6C),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFE1E6EC),
    surface = Color(0xFF151A21),
    onSurface = Color(0xFFE1E6EC),
    surfaceVariant = Color(0xFF1E2530),
    onSurfaceVariant = Color(0xFFA8B3C1),
)

@Composable
fun GreatestTheme(content: @Composable () -> Unit) {
    // The player is a dark-first experience; light scheme is not offered.
    MaterialTheme(colorScheme = GreatestDarkColors, content = content)
}
