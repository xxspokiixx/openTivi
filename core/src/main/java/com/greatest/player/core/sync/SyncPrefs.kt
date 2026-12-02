package com.greatest.player.core.sync

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sync configuration (v0.4 sync): server base URL, shared token and this device's id.
 * Disabled until both url and token are set.
 */
@Singleton
class SyncPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("sync", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(read())
    val config: StateFlow<SyncConfig> = _config

    fun save(url: String, token: String) {
        prefs.edit()
            .putString(KEY_URL, url.trim().trimEnd('/'))
            .putString(KEY_TOKEN, token.trim())
            .apply()
        _config.value = read()
    }

    fun markSynced(atMs: Long, message: String?) {
        prefs.edit().putLong(KEY_LAST_SYNC, atMs).apply()
        _config.value = read().copy(lastMessage = message)
    }

    private fun read(): SyncConfig = SyncConfig(
        url = prefs.getString(KEY_URL, null).orEmpty().ifBlank { null },
        token = prefs.getString(KEY_TOKEN, null).orEmpty().ifBlank { null },
        deviceId = prefs.getString(KEY_DEVICE_ID, null) ?: newDeviceId(),
        lastSyncAt = prefs.getLong(KEY_LAST_SYNC, 0L),
    )

    private fun newDeviceId(): String {
        val id = "dev-${UUID.randomUUID().toString().take(8)}"
        prefs.edit().putString(KEY_DEVICE_ID, id).apply()
        return id
    }

    private companion object {
        const val KEY_URL = "url"
        const val KEY_TOKEN = "token"
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_LAST_SYNC = "last_sync_at"
    }
}

data class SyncConfig(
    val url: String?,
    val token: String?,
    val deviceId: String,
    val lastSyncAt: Long = 0L,
    val lastMessage: String? = null,
) {
    val enabled: Boolean get() = !url.isNullOrBlank() && !token.isNullOrBlank()
}
