package com.greatest.player.core.sync

/**
 * Sync payload models (v0.4 sync). Channels are keyed by URL across devices: local
 * autoincrement ids never match between installs.
 */
data class SyncFavorite(val url: String, val updatedAt: Long)

data class SyncPosition(
    val url: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

data class SyncState(
    val favorites: List<SyncFavorite> = emptyList(),
    val positions: List<SyncPosition> = emptyList(),
)

/**
 * Pure merge rules shared by the server contract and the client: per-URL
 * last-write-wins by updatedAt (ties go to the incoming device); favorites and
 * positions merge independently; an empty incoming state erases nothing.
 */
object SyncMerge {

    fun merge(stored: SyncState, incoming: SyncState): SyncState = SyncState(
        favorites = mergeBy(
            stored.favorites,
            incoming.favorites,
            { it.url },
            { it.updatedAt },
        ),
        positions = mergeBy(
            stored.positions,
            incoming.positions,
            { it.url },
            { it.updatedAt },
        ),
    )

    private fun <T> mergeBy(
        stored: List<T>,
        incoming: List<T>,
        key: (T) -> String,
        updatedAt: (T) -> Long,
    ): List<T> {
        val byKey = linkedMapOf<String, T>()
        stored.forEach { item -> byKey[key(item)] = item }
        incoming.forEach { item ->
            val existing = byKey[key(item)]
            if (existing == null || updatedAt(item) >= updatedAt(existing)) {
                byKey[key(item)] = item
            }
        }
        return byKey.values.sortedBy(key)
    }
}
