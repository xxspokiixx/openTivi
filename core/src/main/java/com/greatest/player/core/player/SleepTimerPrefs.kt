package com.greatest.player.core.player

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class SleepTimerState(val minutes: Int, val startedAtMs: Long) {
    val deadlineMs: Long get() = startedAtMs + minutes * 60_000L
    fun remainingMs(nowMs: Long): Long = (deadlineMs - nowMs).coerceAtLeast(0L)
}

/** Remembers the selected sleep timer so it survives a process restart. */
@Singleton
class SleepTimerPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("greatest", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<SleepTimerState?> = _state

    fun start(minutes: Int) {
        val clean = minutes.coerceIn(1, 240)
        prefs.edit().putInt(KEY_MINUTES, clean).putLong(KEY_STARTED, System.currentTimeMillis()).apply()
        _state.value = SleepTimerState(clean, System.currentTimeMillis())
    }

    fun clear() {
        prefs.edit().remove(KEY_MINUTES).remove(KEY_STARTED).apply()
        _state.value = null
    }

    private fun read(): SleepTimerState? {
        val minutes = prefs.getInt(KEY_MINUTES, 0)
        val started = prefs.getLong(KEY_STARTED, 0L)
        if (minutes <= 0 || started <= 0L) return null
        val state = SleepTimerState(minutes, started)
        return if (state.remainingMs(System.currentTimeMillis()) > 0L) state else null
    }

    private companion object {
        const val KEY_MINUTES = "sleep_minutes"
        const val KEY_STARTED = "sleep_started_at"
    }
}
