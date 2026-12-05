package com.greatest.player.core.playlists

/** Playlist flavors offered by the setup wizard (Fase 5 S7). */
enum class WizardType { M3U, XTREAM, STALKER, FLUSSONIC }

data class WizardInput(
    val type: WizardType,
    val url: String = "",
    val name: String = "",
    val username: String = "",
    val password: String = "",
    val epgUrl: String? = null,
    val localContent: String? = null,
)

/** Pure normalization and validation shared by both UIs before any network work. */
object PlaylistWizard {

    fun normalize(input: WizardInput): WizardInput = input.copy(
        url = input.url.trim(),
        name = input.name.trim(),
        username = input.username.trim(),
        password = input.password.trim(),
        epgUrl = input.epgUrl?.trim()?.takeIf { it.isNotEmpty() },
        localContent = input.localContent?.trim()?.takeIf { it.isNotEmpty() },
    )

    /** True only for types that can load channels today; Stalker needs a portal protocol. */
    fun isSupportedType(type: WizardType): Boolean = type != WizardType.STALKER

    /** Null when the input can be submitted, otherwise a user-facing error message. */
    fun validate(input: WizardInput): String? {
        val clean = normalize(input)
        return when (clean.type) {
            WizardType.M3U, WizardType.FLUSSONIC ->
                if (clean.url.isEmpty() && clean.localContent.isNullOrEmpty()) {
                    "Playlist URL must not be blank"
                } else {
                    null
                }
            WizardType.XTREAM -> when {
                clean.url.isEmpty() -> "Xtream server URL must not be blank"
                clean.username.isEmpty() -> "Xtream username must not be blank"
                else -> null
            }
            WizardType.STALKER ->
                if (clean.url.isEmpty()) "Portal URL must not be blank" else null
        }
    }

    /** Adds the playlist through [PlaylistRepository] and returns the message for the UI. */
    suspend fun submit(repository: PlaylistRepository, input: WizardInput): Result<String> {
        validate(input)?.let { return Result.failure(IllegalArgumentException(it)) }
        val clean = normalize(input)
        val name = clean.name.ifBlank { fallbackName(clean) }
        val epgNote = if (clean.epgUrl != null) {
            " Add the EPG URL as an EPG source; it was not imported here."
        } else {
            ""
        }
        return when (clean.type) {
            WizardType.M3U, WizardType.FLUSSONIC -> {
                val result = if (!clean.localContent.isNullOrEmpty()) {
                    repository.addLocalPlaylist(name, clean.localContent)
                } else {
                    repository.addPlaylist(name = name, url = clean.url)
                }
                result.map { id -> "${clean.type.name} playlist added (id $id).$epgNote" }
            }
            WizardType.XTREAM ->
                repository.addXtreamPlaylist(clean.url, clean.username, clean.password)
                    .map { id -> "Xtream playlist added (id $id).$epgNote" }
            WizardType.STALKER -> {
                val result = if (!clean.localContent.isNullOrEmpty()) {
                    repository.addLocalPlaylist(name, clean.localContent)
                } else {
                    repository.addPlaylist(name = name, url = clean.url)
                }
                result.map { id ->
                    "Stalker portal protocol is not implemented; the endpoint was loaded " +
                        "as a plain M3U playlist (id $id).$epgNote"
                }
            }
        }
    }

    private fun fallbackName(input: WizardInput): String {
        // Pasted/local content has no meaningful URL to derive a name from.
        val source = if (input.localContent.isNullOrEmpty()) input.url else ""
        return source.substringBefore('?').substringAfterLast('/').ifEmpty {
            if (input.type == WizardType.XTREAM) "Xtream" else "Playlist"
        }
    }
}
