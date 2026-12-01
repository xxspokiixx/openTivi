package com.greatest.player.core.player.stats

import com.greatest.player.core.data.db.PlaybackStatsDao
import com.greatest.player.core.data.db.PlaybackStatsEntity
import com.greatest.player.core.data.db.PlaybackStatsRow
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Persists and observes playback sessions (S2 v0.3). */
@Singleton
class PlaybackStatsRepository @Inject constructor(
    private val dao: PlaybackStatsDao,
) {
    fun observeRecent(): Flow<List<PlaybackStatsRow>> = dao.observeRecent()

    suspend fun record(stats: PlaybackStatsEntity) = dao.insert(stats)
}
