package com.greatest.player.core.playlists

import com.greatest.player.core.data.db.ChannelDao
import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.PlaylistDao
import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.data.network.M3uParser
import com.greatest.player.core.data.network.PlaylistFetcher
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central store of playlists and channels. All playlist additions go through
 * [addPlaylist] so fetch → parse → store stays consistent in one transaction.
 */
@Singleton
class PlaylistRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val channelDao: ChannelDao,
    private val fetcher: PlaylistFetcher,
) {
    fun observePlaylists(): Flow<List<PlaylistEntity>> = playlistDao.observeAll()

    fun observeChannels(playlistId: Long): Flow<List<ChannelEntity>> =
        channelDao.observeForPlaylist(playlistId)

    /** Downloads, parses and stores a playlist. Returns the new playlist id. */
    suspend fun addPlaylist(name: String, url: String): Result<Long> = runCatching {
        val text = fetcher.fetchText(url)
        val drafts = M3uParser.parse(text)
        if (drafts.isEmpty()) {
            error("Playlist at $url contains no channels")
        }
        val playlistId = playlistDao.insert(PlaylistEntity(name = name, url = url))
        channelDao.insertAll(
            drafts.map { draft ->
                ChannelEntity(
                    playlistId = playlistId,
                    name = draft.name,
                    url = draft.url,
                    logo = draft.logo,
                    groupName = draft.group,
                    tvgId = draft.tvgId,
                )
            }
        )
        playlistId
    }

    suspend fun deletePlaylist(id: Long) {
        channelDao.deleteForPlaylist(id)
        playlistDao.deleteById(id)
    }
}
