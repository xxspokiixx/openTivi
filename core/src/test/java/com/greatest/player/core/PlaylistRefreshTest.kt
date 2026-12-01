package com.greatest.player.core

import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.domain.ChannelDraft
import com.greatest.player.core.playlists.PlaylistRefresh
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistRefreshTest {

    private val existing = listOf(
        ChannelEntity(id = 10, playlistId = 1, name = "Old Name", url = "http://s/1", isFavorite = true),
        ChannelEntity(id = 11, playlistId = 1, name = "Gone", url = "http://s/gone"),
    )

    @Test
    fun `kept urls reuse ids and favorite flags`() {
        val drafts = listOf(
            ChannelDraft(name = "New Name", url = "http://s/1"),
            ChannelDraft(name = "Brand New", url = "http://s/new"),
        )
        val rows = PlaylistRefresh.mergeChannels(playlistId = 1, existing = existing, drafts = drafts)

        assertEquals(2, rows.size)
        assertEquals(10L, rows[0].id)
        assertEquals("New Name", rows[0].name)
        assertEquals(true, rows[0].isFavorite)
        assertEquals(0L, rows[1].id)
        assertEquals(false, rows[1].isFavorite)
    }

    @Test
    fun `empty drafts produce empty rows`() {
        assertEquals(emptyList<ChannelEntity>(), PlaylistRefresh.mergeChannels(1, existing, emptyList()))
    }
}
