package com.greatest.player.core.update

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateConfig(
    val updateUrl: String = "",
    val autoCheck: Boolean = false,
)

/** Update endpoint and auto-check flag; no installer is part of core. */
@Singleton
class UpdatePrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val _config = MutableStateFlow(read())
    val config: StateFlow<UpdateConfig> = _config

    fun save(config: UpdateConfig) {
        val clean = config.copy(updateUrl = config.updateUrl.trim())
        prefs.edit()
            .putString(KEY_URL, clean.updateUrl)
            .putBoolean(KEY_AUTO_CHECK, clean.autoCheck)
            .apply()
        _config.value = clean
    }

    private fun read() = UpdateConfig(
        updateUrl = prefs.getString(KEY_URL, "").orEmpty(),
        autoCheck = prefs.getBoolean(KEY_AUTO_CHECK, false),
    )

    private companion object {
        const val KEY_URL = "update_url"
        const val KEY_AUTO_CHECK = "auto_check"
    }
}
