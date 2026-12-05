package com.greatest.player.core.smb

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class SmbConfig(
    val server: String = "",
    val share: String = "",
    val username: String = "",
    val password: String = "",
    val mac: String = "",
)

/**
 * Stores SMB connection settings only. No SMB client library is bundled and this class
 * never connects to a server; the UI shows the stored state and explains that limitation.
 */
@Singleton
class SmbPrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val _config = MutableStateFlow(read())
    val config: StateFlow<SmbConfig> = _config

    fun save(config: SmbConfig) {
        require(config.server.isNotBlank()) { "SMB server must not be blank" }
        require(config.share.isNotBlank()) { "SMB share must not be blank" }
        val clean = config.copy(
            server = config.server.trim(),
            share = config.share.trim(),
            username = config.username.trim(),
            password = config.password.trim(),
            mac = config.mac.trim(),
        )
        prefs.edit()
            .putString(KEY_SERVER, clean.server)
            .putString(KEY_SHARE, clean.share)
            .putString(KEY_USERNAME, clean.username)
            .putString(KEY_PASSWORD, clean.password)
            .putString(KEY_MAC, clean.mac)
            .apply()
        _config.value = clean
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_SERVER)
            .remove(KEY_SHARE)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_MAC)
            .apply()
        _config.value = read()
    }

    private fun read() = SmbConfig(
        server = prefs.getString(KEY_SERVER, "").orEmpty(),
        share = prefs.getString(KEY_SHARE, "").orEmpty(),
        username = prefs.getString(KEY_USERNAME, "").orEmpty(),
        password = prefs.getString(KEY_PASSWORD, "").orEmpty(),
        mac = prefs.getString(KEY_MAC, "").orEmpty(),
    )

    private companion object {
        const val KEY_SERVER = "smb_server"
        const val KEY_SHARE = "smb_share"
        const val KEY_USERNAME = "smb_username"
        const val KEY_PASSWORD = "smb_password"
        const val KEY_MAC = "smb_mac"
    }
}
