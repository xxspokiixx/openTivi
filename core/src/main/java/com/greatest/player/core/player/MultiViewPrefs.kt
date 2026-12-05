package com.greatest.player.core.player

import android.content.Context
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class MultiViewLayout { SIDE_BY_SIDE, STACKED, LARGE_SMALL }

data class MultiViewState(
    val enabled: Boolean = false,
    val mode: MultiViewLayout = MultiViewLayout.SIDE_BY_SIDE,
    val secondUrl: String? = null,
    val secondName: String? = null,
)

/** Persisted dual-panel state; the second panel always uses its own Exo engine. */
@Singleton
class MultiViewPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _state = MutableStateFlow(read())
    val state: StateFlow<MultiViewState> = _state

    fun save(state: MultiViewState) {
        val clean = state.copy(
            secondUrl = state.secondUrl?.trim()?.takeIf { it.isNotEmpty() },
            secondName = state.secondName?.trim()?.takeIf { it.isNotEmpty() },
        )
        prefs.edit().putString(KEY, gson.toJson(clean)).apply()
        _state.value = clean
    }

    fun setMode(mode: MultiViewLayout) = save(_state.value.copy(enabled = true, mode = mode))

    fun setSecond(url: String, name: String) =
        save(_state.value.copy(enabled = true, secondUrl = url, secondName = name))

    fun clear() = save(MultiViewState())

    private fun read(): MultiViewState {
        val json = prefs.getString(KEY, null) ?: return MultiViewState()
        return runCatching { gson.fromJson(json, MultiViewState::class.java) }
            .getOrDefault(MultiViewState())
    }

    companion object {
        const val KEY = "multi_view"

        /** Primary gets two thirds only in LARGE_SMALL; every other mode is 1:1. */
        fun weights(mode: MultiViewLayout): Pair<Float, Float> = when (mode) {
            MultiViewLayout.SIDE_BY_SIDE, MultiViewLayout.STACKED -> 1f to 1f
            MultiViewLayout.LARGE_SMALL -> 2f to 1f
        }
    }
}
