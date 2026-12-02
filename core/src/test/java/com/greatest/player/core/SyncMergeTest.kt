package com.greatest.player.core

import com.greatest.player.core.sync.SyncFavorite
import com.greatest.player.core.sync.SyncMerge
import com.greatest.player.core.sync.SyncPosition
import com.greatest.player.core.sync.SyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Multi-device merge rules (S1 v0.4-sync): per-URL last-write-wins by updatedAt; an
 * empty incoming state never erases the stored one.
 */
class SyncMergeTest {

    private fun state(
        favorites: List<SyncFavorite> = emptyList(),
        positions: List<SyncPosition> = emptyList(),
    ) = SyncState(favorites, positions)

    @Test
    fun `empty incoming keeps stored state`() {
        val stored = state(
            favorites = listOf(SyncFavorite("http://a", 10)),
            positions = listOf(SyncPosition("http://a", 5_000, 10_000, 10)),
        )

        val merged = SyncMerge.merge(stored, state())

        assertEquals(listOf(SyncFavorite("http://a", 10)), merged.favorites)
        assertEquals(listOf(SyncPosition("http://a", 5_000, 10_000, 10)), merged.positions)
    }

    @Test
    fun `empty stored takes the incoming state`() {
        val incoming = state(
            favorites = listOf(SyncFavorite("http://a", 10), SyncFavorite("http://b", 20)),
            positions = listOf(SyncPosition("http://b", 1_000, 2_000, 15)),
        )

        val merged = SyncMerge.merge(state(), incoming)

        assertEquals(incoming.favorites, merged.favorites)
        assertEquals(incoming.positions, merged.positions)
    }

    @Test
    fun `newer incoming position wins per url`() {
        val stored = state(positions = listOf(SyncPosition("http://a", 1_000, 9_000, 10)))
        val incoming = state(positions = listOf(SyncPosition("http://a", 8_000, 9_000, 50)))

        val merged = SyncMerge.merge(stored, incoming)

        assertEquals(listOf(SyncPosition("http://a", 8_000, 9_000, 50)), merged.positions)
    }

    @Test
    fun `older incoming position loses per url`() {
        val stored = state(positions = listOf(SyncPosition("http://a", 8_000, 9_000, 50)))
        val incoming = state(positions = listOf(SyncPosition("http://a", 1_000, 9_000, 10)))

        val merged = SyncMerge.merge(stored, incoming)

        assertEquals(listOf(SyncPosition("http://a", 8_000, 9_000, 50)), merged.positions)
    }

    @Test
    fun `merge is per url - other urls from both sides survive`() {
        val stored = state(
            favorites = listOf(SyncFavorite("http://a", 10)),
            positions = listOf(SyncPosition("http://a", 1_000, 2_000, 10)),
        )
        val incoming = state(
            favorites = listOf(SyncFavorite("http://b", 20)),
            positions = listOf(SyncPosition("http://b", 3_000, 4_000, 20)),
        )

        val merged = SyncMerge.merge(stored, incoming)

        assertTrue(merged.favorites.map { it.url } == listOf("http://a", "http://b"))
        assertTrue(merged.positions.map { it.url } == listOf("http://a", "http://b"))
    }

    @Test
    fun `tie on updatedAt lets the incoming device win`() {
        val stored = state(positions = listOf(SyncPosition("http://a", 1_000, 9_000, 10)))
        val incoming = state(positions = listOf(SyncPosition("http://a", 2_000, 9_000, 10)))

        val merged = SyncMerge.merge(stored, incoming)

        assertEquals(2_000, merged.positions.single().positionMs)
    }

    @Test
    fun `favorites merge independently of positions`() {
        val stored = state(favorites = listOf(SyncFavorite("http://a", 5)))
        val incoming = state(positions = listOf(SyncPosition("http://a", 100, 200, 6)))

        val merged = SyncMerge.merge(stored, incoming)

        assertEquals(listOf(SyncFavorite("http://a", 5)), merged.favorites)
        assertEquals(listOf(SyncPosition("http://a", 100, 200, 6)), merged.positions)
    }
}
