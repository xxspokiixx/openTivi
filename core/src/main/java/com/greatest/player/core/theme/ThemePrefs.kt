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
    /** Accent hex like "#FFC107", or null for the built-in blue. */
    val accent: String? = null,
    val density: ThemeDensity = ThemeDensity.REGULAR,
)

/** Preset accent palette for the Settings screen. */
object AccentPalette {
    data class Swatch(val label: String, val hex: String?)

    val ALL = listOf(
        Swatch("Blue", null),
        Swatch("Purple", "#FF673AB7"),
        Swatch("Red", "#FFF44336"),
        Swatch("Green", "#FF4CAF50"),
        Swatch("Amber", "#FFFFC107"),
    )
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
        prefs.edit()
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_ACCENT, settings.accent)
            .putString(KEY_DENSITY, settings.density.name)
            .apply()
        _settings.value = settings
    }

    private fun read(): ThemeSettings = ThemeSettings(
        mode = prefs.getString(KEY_MODE, null)?.let { name ->
            runCatching { ThemeMode.valueOf(name) }.getOrNull()
        } ?: ThemeMode.SYSTEM,
        accent = prefs.getString(KEY_ACCENT, null),
        density = prefs.getString(KEY_DENSITY, null)?.let { name ->
            runCatching { ThemeDensity.valueOf(name) }.getOrNull()
        } ?: ThemeDensity.REGULAR,
    )

    private companion object {
        const val KEY_MODE = "theme_mode"
        const val KEY_ACCENT = "theme_accent"
        const val KEY_DENSITY = "theme_density"
    }
}
