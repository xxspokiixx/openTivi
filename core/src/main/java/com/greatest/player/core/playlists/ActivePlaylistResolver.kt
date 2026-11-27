package com.greatest.player.core.playlists

import com.greatest.player.core.data.db.PlaylistEntity

/** Picks the active playlist: the stored id when it still exists, else the first one. */
object ActivePlaylistResolver {
    fun resolve(storedId: Long, playlists: List<PlaylistEntity>): Long? =
        playlists.firstOrNull { it.id == storedId }?.id
            ?: playlists.firstOrNull()?.id
}
