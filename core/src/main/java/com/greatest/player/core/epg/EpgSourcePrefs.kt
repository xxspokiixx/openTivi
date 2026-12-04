package com.greatest.player.core.epg

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class EpgSource(
    val id: String,
    val name: String,
    val url: String,
    val priority: Int,
    val assignedPlaylistId: Long?,
    val enabled: Boolean,
)

/** External XMLTV sources (Fase 3), persisted alongside the other "greatest" prefs. */
@Singleton
class EpgSourcePrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val sourceListType = object : TypeToken<List<EpgSource>>() {}.type

    private val _sources = MutableStateFlow(read())
    val sources: StateFlow<List<EpgSource>> = _sources

    fun add(name: String, url: String, playlistId: Long? = null, priority: Int = 0) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        require(cleanName.isNotEmpty()) { "EPG source name must not be blank" }
        require(cleanUrl.isNotEmpty()) { "EPG source url must not be blank" }
        require(_sources.value.none { it.url.equals(cleanUrl, ignoreCase = true) }) {
            "EPG source url already exists"
        }
        val source = EpgSource(
            id = "epg-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            url = cleanUrl,
            priority = priority,
            assignedPlaylistId = playlistId,
            enabled = true,
        )
        persist(sorted(_sources.value + source))
    }

    fun remove(id: String) {
        persist(_sources.value.filterNot { it.id == id })
    }

    fun setEnabled(id: String, enabled: Boolean) {
        persist(_sources.value.map { if (it.id == id) it.copy(enabled = enabled) else it })
    }

    fun clearForPlaylist(playlistId: Long) {
        persist(_sources.value.filterNot { it.assignedPlaylistId == playlistId })
    }

    private fun read(): List<EpgSource> {
        val json = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson<List<EpgSource>>(json, sourceListType) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<EpgSource>) {
        prefs.edit().putString(KEY, gson.toJson(list)).apply()
        _sources.value = sorted(list)
    }

    companion object {
        const val KEY = "epg_sources"

        /** Higher priority is imported last, so it wins when EPG rows are merged. */
        fun sorted(list: List<EpgSource>): List<EpgSource> =
            list.sortedByDescending { it.priority }
    }
}
