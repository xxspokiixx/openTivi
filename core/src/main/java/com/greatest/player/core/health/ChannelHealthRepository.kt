package com.greatest.player.core.health

import com.greatest.player.core.data.db.ChannelHealthDao
import com.greatest.player.core.data.db.ChannelHealthEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Data class for the health summary badge: checked channels grouped by status. */
data class HealthSummary(
    val total: Int,
    val ok: Int,
    val dead: Int,
    val timeout: Int,
    val error: Int,
) {
    val unchecked: Int get() = total - ok - dead - timeout - error
}

/** Persists and observes channel probe results (S1 v0.2). */
@Singleton
class ChannelHealthRepository @Inject constructor(
    private val channelDao: com.greatest.player.core.data.db.ChannelDao,
    private val healthDao: ChannelHealthDao,
    private val checker: ChannelHealthChecker,
) {
    fun observeHealth(playlistId: Long): Flow<Map<Long, ChannelHealthEntity>> =
        healthDao.observeForPlaylist(playlistId)
            .map { results -> results.associateBy { it.channelId } }

    /** Probes every channel of the playlist and stores the results. Never throws. */
    suspend fun checkPlaylist(playlistId: Long): Result<HealthSummary> = runCatching {
        val channels = channelDao.byPlaylist(playlistId)
        val results = checker.probe(channels)
        healthDao.upsertAll(results)
        summary(results)
    }

    suspend fun deleteForPlaylist(playlistId: Long) = healthDao.deleteForPlaylist(playlistId)

    private fun summary(results: List<ChannelHealthEntity>) = HealthSummary(
        total = results.size,
        ok = results.count { it.status == ChannelHealthChecker.STATUS_OK },
        dead = results.count { it.status == ChannelHealthChecker.STATUS_DEAD },
        timeout = results.count { it.status == ChannelHealthChecker.STATUS_TIMEOUT },
        error = results.count { it.status == ChannelHealthChecker.STATUS_ERROR },
    )
}
