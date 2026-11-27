package com.greatest.player.core

import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.playlists.ActivePlaylistResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivePlaylistResolverTest {

    private val playlists = listOf(
        PlaylistEntity(id = 1, name = "Main", url = "http://a"),
        PlaylistEntity(id = 2, name = "Backup", url = "http://b"),
    )

    @Test
    fun `stored id wins when it still exists`() {
        assertEquals(2L, ActivePlaylistResolver.resolve(2, playlists))
    }

    @Test
    fun `deleted stored id falls back to the first playlist`() {
        assertEquals(1L, ActivePlaylistResolver.resolve(99, playlists))
        assertEquals(1L, ActivePlaylistResolver.resolve(-1, playlists))
    }

    @Test
    fun `no playlists resolves to null`() {
        assertNull(ActivePlaylistResolver.resolve(1, emptyList()))
    }
}
