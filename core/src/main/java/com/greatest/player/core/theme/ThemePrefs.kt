package com.greatest.player.core.theme

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class ThemeDensity(val fontScale: Float, val label: String) {
    COMPACT(0.9f, "Compact"),
    REGULAR(1.0f, "Regular"),
    COMFORTABLE(1.1f, "Comfortable"),
}

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    /** Palette label, never a hex value. */
    val accent: String = AccentPalette.DEFAULT_LABEL,
    /** Palette label, never a hex value. */
    val background: String = BackgroundPalette.DEFAULT_LABEL,
    val uiAlpha: Float = 1f,
    val density: ThemeDensity = ThemeDensity.REGULAR,
) {
    companion object {
        const val MIN_UI_ALPHA = 0.4f
        const val MAX_UI_ALPHA = 1f

        fun clampUiAlpha(value: Float): Float = value.coerceIn(MIN_UI_ALPHA, MAX_UI_ALPHA)
    }
}

/** User theme preferences (S3 v0.3); both apps read the same SharedPreferences. */
@Singleton
class ThemePrefs @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<ThemeSettings> = _settings

    fun update(settings: ThemeSettings) {
        val stored = settings.copy(uiAlpha = ThemeSettings.clampUiAlpha(settings.uiAlpha))
        prefs.edit()
            .putString(KEY_MODE, stored.mode.name)
            .putString(KEY_ACCENT, stored.accent)
            .putString(KEY_BACKGROUND, stored.background)
            .putFloat(KEY_UI_ALPHA, stored.uiAlpha)
            .putString(KEY_DENSITY, stored.density.name)
            .apply()
        _settings.value = stored
    }

    private fun read(): ThemeSettings = ThemeSettings(
        mode = prefs.getString(KEY_MODE, null)?.let { name ->
            runCatching { ThemeMode.valueOf(name) }.getOrNull()
        } ?: ThemeMode.SYSTEM,
        accent = AccentPalette.forName(prefs.getString(KEY_ACCENT, null).orEmpty()).label,
        background = BackgroundPalette.forName(prefs.getString(KEY_BACKGROUND, null).orEmpty()).label,
        uiAlpha = ThemeSettings.clampUiAlpha(prefs.getFloat(KEY_UI_ALPHA, 1f)),
        density = prefs.getString(KEY_DENSITY, null)?.let { name ->
            runCatching { ThemeDensity.valueOf(name) }.getOrNull()
        } ?: ThemeDensity.REGULAR,
    )

    private companion object {
        const val KEY_MODE = "theme_mode"
        const val KEY_ACCENT = "theme_accent"
        const val KEY_BACKGROUND = "theme_background"
        const val KEY_UI_ALPHA = "theme_ui_alpha"
        const val KEY_DENSITY = "theme_density"
    }
}
