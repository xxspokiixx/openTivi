package com.greatest.player.core.remotebuttons

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Configurable DPad/button actions plus a long-press variant for each key. */
@Singleton
class RemoteButtonPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val mapType = object : TypeToken<Map<String, String>>() {}.type
    private val _actions = MutableStateFlow(read())
    val actions: StateFlow<Map<String, String>> = _actions

    /** Unknown keys and unknown actions are ignored so stale values cannot break navigation. */
    fun set(key: String, action: String) {
        if (key !in orderedKeys() || action !in VALID_ACTIONS) return
        persist(_actions.value + (key to action))
    }

    fun resetDefaults() {
        persist(defaults())
    }

    fun orderedKeys(): List<String> = BASE_KEYS.flatMap { listOf(it, "${it}_long") }

    private fun read(): Map<String, String> {
        val json = prefs.getString(KEY, null) ?: return defaults()
        val stored = runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson<Map<String, String>>(json, mapType) ?: emptyMap()
        }.getOrDefault(emptyMap())
        val allowed = orderedKeys()
        return defaults() + stored.filter { it.key in allowed && it.value in VALID_ACTIONS }
    }

    private fun persist(map: Map<String, String>) {
        val defaults = defaults()
        val clean = orderedKeys().associateWith { key -> map[key] ?: defaults.getValue(key) }
        prefs.edit().putString(KEY, gson.toJson(clean)).apply()
        _actions.value = clean
    }

    companion object {
        const val KEY = "remote_buttons"

        private val BASE_KEYS = listOf("ok", "dpad_up", "dpad_down", "dpad_left", "dpad_right", "back")

        private val VALID_ACTIONS = setOf(
            "Select", "Guide", "Info", "Rewind", "Forward", "Back", "Record",
        )

        fun defaults(): Map<String, String> = linkedMapOf(
            "ok" to "Select",
            "ok_long" to "Record",
            "dpad_up" to "Guide",
            "dpad_up_long" to "Guide",
            "dpad_down" to "Info",
            "dpad_down_long" to "Info",
            "dpad_left" to "Rewind",
            "dpad_left_long" to "Rewind",
            "dpad_right" to "Forward",
            "dpad_right_long" to "Forward",
            "back" to "Back",
            "back_long" to "Back",
        )
    }
}
