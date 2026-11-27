package com.greatest.player.core.playlists

import com.greatest.player.core.data.db.PlaybackDao
import com.greatest.player.core.data.db.PlaybackPositionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Last playback position per channel: saved on stop, restored on open (S22-S23). */
@Singleton
class PlaybackRepository @Inject constructor(private val dao: PlaybackDao) {

    suspend fun byChannel(channelId: Long): PlaybackPositionEntity? = dao.byChannel(channelId)

    suspend fun save(channelId: Long, positionMs: Long, durationMs: Long) =
        dao.upsert(
            PlaybackPositionEntity(
                channelId = channelId,
                positionMs = positionMs.coerceAtLeast(0),
                durationMs = durationMs.coerceAtLeast(0),
                updatedAt = System.currentTimeMillis(),
            )
        )

    /** channelId -> playback fraction (0f..1f) for the playlist's channels. */
    fun observeProgressForPlaylist(playlistId: Long): Flow<Map<Long, Float>> =
        dao.observeForPlaylist(playlistId).map { positions ->
            positions.associate { position ->
                position.channelId to when {
                    position.durationMs > 0 ->
                        (position.positionMs.toFloat() / position.durationMs).coerceIn(0f, 1f)
                    else -> 0f
                }
            }
        }
}
