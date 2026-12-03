package com.greatest.player.core.vod

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Optional OMDb key; IMDb suggestions work without it. */
@Singleton
class VodPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("vod", Context.MODE_PRIVATE)

    private val _omdbKey = MutableStateFlow(prefs.getString(KEY_OMDB, "").orEmpty())
    val omdbKey: StateFlow<String> = _omdbKey

    fun saveOmdbKey(key: String) {
        val trimmed = key.trim()
        prefs.edit().putString(KEY_OMDB, trimmed).apply()
        _omdbKey.value = trimmed
    }

    private companion object {
        const val KEY_OMDB = "omdb_key"
    }
}
