package com.greatest.player.core.player

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Globally preferred player; a per-channel override still wins. */
enum class DefaultPlayer { MPV, EXOPLAYER, EXTERNAL }

@Singleton
class PlayerPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("greatest", Context.MODE_PRIVATE)

    private val _default = MutableStateFlow(read())
    val default: StateFlow<DefaultPlayer> = _default

    fun set(value: DefaultPlayer) {
        prefs.edit().putString(KEY_DEFAULT, value.name).apply()
        _default.value = value
    }

    private fun read(): DefaultPlayer =
        runCatching { prefs.getString(KEY_DEFAULT, null)?.let { DefaultPlayer.valueOf(it) } }
            .getOrNull() ?: DefaultPlayer.MPV

    private companion object {
        const val KEY_DEFAULT = "default_player"
    }
}
