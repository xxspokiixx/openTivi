package com.greatest.player.core.backup

import android.content.Context
import android.content.SharedPreferences
import com.greatest.player.core.data.db.GreatestDatabase
import com.greatest.player.core.data.network.XtreamClient
import com.greatest.player.core.playlists.PlaylistRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports configuration only. Restoration re-adds playlists through [PlaylistRepository],
 * re-applies favorites by channel URL and merges preference keys. It never replaces the
 * Room database file and never deletes data that is absent from the backup.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: GreatestDatabase,
    private val repository: PlaylistRepository,
) {

    suspend fun export(): Result<String> = runCatching {
        val playlists = database.playlistDao().observeAll().first().map { playlist ->
            val local = playlist.url.startsWith("local://")
            BackupPlaylist(
                name = playlist.name,
                url = playlist.url,
                kind = if (local) "local" else if (XtreamClient.isApiBase(playlist.url)) "xtream" else "m3u",
                content = if (local) {
                    database.channelDao().byPlaylist(playlist.id)
                        .joinToString("\n") { channel ->
                            val attrs = listOfNotNull(
                                channel.tvgId?.let { "tvg-id=\"$it\"" },
                                channel.groupName?.let { "group-title=\"$it\"" },
                            ).joinToString(" ")
                            "#EXTINF:-1${if (attrs.isEmpty()) "" else " $attrs"},${channel.name}\n${channel.url}"
                        }.let { "#EXTM3U\n$it" }
                } else {
                    null
                },
            )
        }
        val favorites = database.channelDao().all().filter { it.isFavorite }.map { it.url }
        val prefs = PREF_FILES.associate { name ->
            name to dump(context.getSharedPreferences(name, Context.MODE_PRIVATE))
        }
        BackupCodec.encode(
            BackupData(playlists = playlists, favorites = favorites, prefs = prefs)
        )
    }

    /**
     * The caller MUST confirm with the user before invoking: stored playlists are added
     * again and backed-up preference keys are overwritten.
     */
    suspend fun import(json: String): Result<String> = runCatching {
        val data = BackupCodec.decode(json) ?: error("Invalid or unsupported backup")
        var added = 0
        for (playlist in data.playlists) {
            val name = playlist.name.ifBlank { playlist.url }
            val localBody = playlist.content?.takeIf { it.isNotBlank() }
            when {
                localBody != null -> repository.addLocalPlaylist(name, localBody).onSuccess { added++ }
                playlist.url.startsWith("local://") ->
                    error("Local playlist '$name' has no stored content and cannot be restored")
                playlist.url.isBlank() -> Unit
                else -> repository.addPlaylist(name = name, url = playlist.url.trim())
                    .onSuccess { added++ }
            }
        }

        val channels = database.channelDao().all()
        var favorites = 0
        for (url in data.favorites.toSet()) {
            val matches = channels.filter { it.url == url }
            if (matches.isNotEmpty()) favorites++
            matches.forEach { database.channelDao().setFavorite(it.id, true) }
        }

        var keys = 0
        data.prefs.forEach { (file, values) ->
            val editor = context.getSharedPreferences(file, Context.MODE_PRIVATE).edit()
            values.forEach { (key, value) ->
                restore(editor, key, value)
                keys++
            }
            editor.apply()
        }
        "Restored $added playlists, $favorites favorites and $keys preferences"
    }

    private fun dump(prefs: SharedPreferences): Map<String, String> =
        prefs.all.mapNotNull { (key, value) ->
            val encoded = when (value) {
                is String -> "s:$value"
                is Int -> "i:$value"
                is Long -> "l:$value"
                is Boolean -> "b:$value"
                is Float -> "f:$value"
                else -> null // Sets and other non-scalars stay on the device.
            }
            encoded?.let { key to it }
        }.toMap()

    private fun restore(editor: SharedPreferences.Editor, key: String, value: String) {
        val payload = value.drop(2)
        when (value.firstOrNull()) {
            's' -> editor.putString(key, payload)
            'i' -> payload.toIntOrNull()?.let { editor.putInt(key, it) }
            'l' -> payload.toLongOrNull()?.let { editor.putLong(key, it) }
            'b' -> payload.toBooleanStrictOrNull()?.let { editor.putBoolean(key, it) }
            'f' -> payload.toFloatOrNull()?.let { editor.putFloat(key, it) }
        }
    }

    private companion object {
        val PREF_FILES = listOf("greatest", "upscaler", "mpv_shaders", "sync")
    }
}
