package com.greatest.player.core.files

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class FileFolders(
    val logos: String = "",
    val recordings: String = "",
    val backup: String = "",
)

/** User-selected SAF folder paths, kept as plain paths for the UIs to resolve. */
@Singleton
class FilePrefs @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE)
    private val _folders = MutableStateFlow(read())
    val folders: StateFlow<FileFolders> = _folders

    fun setLogos(path: String) = set(KEY_LOGOS, path)
    fun setRecordings(path: String) = set(KEY_RECORDINGS, path)
    fun setBackup(path: String) = set(KEY_BACKUP, path)

    private fun set(key: String, path: String) {
        val clean = path.trim()
        require(clean.isNotEmpty()) { "Folder path must not be blank" }
        prefs.edit().putString(key, clean).apply()
        _folders.value = read()
    }

    private fun read() = FileFolders(
        logos = prefs.getString(KEY_LOGOS, "").orEmpty(),
        recordings = prefs.getString(KEY_RECORDINGS, "").orEmpty(),
        backup = prefs.getString(KEY_BACKUP, "").orEmpty(),
    )

    private companion object {
        const val KEY_LOGOS = "file_logos"
        const val KEY_RECORDINGS = "file_recordings"
        const val KEY_BACKUP = "file_backup"
    }
}
