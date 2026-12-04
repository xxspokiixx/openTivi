package com.greatest.player.core.guide

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class GuideSettings(
    val updateIntervalHours: Int = 12,
    val offsetMinutes: Int = 0,
    val pastDays: Int = 7,
    val partialScan: Boolean = true,
    val pinRequiredFor: Set<String> = emptySet(),
)

/** Guide refresh/offset settings and the actions that require a PIN (Fase 3). */
@Singleton
class GuidePrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<GuideSettings> = _settings

    fun update(settings: GuideSettings) {
        val clean = clamp(settings)
        prefs.edit().putString(KEY, gson.toJson(clean)).apply()
        _settings.value = clean
    }

    fun requiresPin(action: String): Boolean = action in _settings.value.pinRequiredFor

    /** ODD API contract alias. */
    fun pinRequiredFor(action: String): Boolean = requiresPin(action)

    private fun read(): GuideSettings {
        val json = prefs.getString(KEY, null) ?: return GuideSettings()
        val stored = runCatching { gson.fromJson(json, GuideSettings::class.java) }
            .getOrNull() ?: return GuideSettings()
        return clamp(stored)
    }

    companion object {
        const val KEY = "guide_settings"

        @Suppress("UNNECESSARY_SAFE_CALL")
        fun clamp(value: GuideSettings): GuideSettings = GuideSettings(
            updateIntervalHours = value.updateIntervalHours.coerceIn(1, 168),
            offsetMinutes = value.offsetMinutes.coerceIn(-720, 720),
            pastDays = value.pastDays.coerceIn(0, 30),
            partialScan = value.partialScan,
            pinRequiredFor = value.pinRequiredFor?.toSet() ?: emptySet(),
        )
    }
}
