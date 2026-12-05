package com.greatest.player.core.backup

import com.google.gson.Gson
import com.google.gson.JsonParser

/** [content] carries a pasted/local M3U so a restore can recreate it without HTTP. */
data class BackupPlaylist(
    val name: String,
    val url: String,
    val kind: String,
    val content: String? = null,
)

/** Config-only snapshot: no channel rows, EPG rows or database file is copied. */
data class BackupData(
    val version: Int = 1,
    val playlists: List<BackupPlaylist>,
    val favorites: List<String>,
    val prefs: Map<String, Map<String, String>>,
)

object BackupCodec {

    const val VERSION = 1
    private val gson = Gson()

    fun encode(data: BackupData): String = gson.toJson(data)

    /** Rejects malformed JSON, unsupported versions and missing or null top-level lists. */
    fun decode(json: String): BackupData? = runCatching {
        val root = JsonParser.parseString(json).asJsonObject
        if (root.get("version")?.takeIf { it.isJsonPrimitive }?.asInt != VERSION) {
            return@runCatching null
        }
        if (root.get("playlists")?.isJsonArray != true) return@runCatching null
        if (root.get("favorites")?.isJsonArray != true) return@runCatching null
        if (root.get("prefs")?.isJsonObject != true) return@runCatching null
        gson.fromJson(root, BackupData::class.java)
    }.getOrNull()
}
