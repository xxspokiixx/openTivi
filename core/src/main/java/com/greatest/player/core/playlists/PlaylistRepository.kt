package com.greatest.player.core.playlists

import com.greatest.player.core.data.db.ChannelDao
import com.greatest.player.core.data.db.ChannelEntity
import com.greatest.player.core.data.db.EpgDao
import com.greatest.player.core.data.db.EpgEntity
import com.greatest.player.core.data.db.PlaylistDao
import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.data.network.M3uParser
import com.greatest.player.core.data.network.PlaylistFetcher
import com.greatest.player.core.data.network.XtreamClient
import com.greatest.player.core.data.network.XtreamEpgParser
import com.greatest.player.core.data.network.XtreamParser
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private const val KEY_ACTIVE_PLAYLIST = "active_playlist_id"

/**
 * Central store of playlists and channels. All playlist additions go through
 * [addPlaylist]/[addXtreamPlaylist] so fetch → parse → store stays consistent.
 */
@Singleton
class PlaylistRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val database: com.greatest.player.core.data.db.GreatestDatabase,
    private val playlistDao: PlaylistDao,
    private val channelDao: ChannelDao,
    private val epgDao: EpgDao,
    private val healthDao: com.greatest.player.core.data.db.ChannelHealthDao,
    private val engineOverrideDao: com.greatest.player.core.data.db.EngineOverrideDao,
    private val fetcher: PlaylistFetcher,
    private val xtreamClient: XtreamClient,
) {
    private val prefs =
        context.getSharedPreferences("greatest", android.content.Context.MODE_PRIVATE)
    private val storedActiveId = MutableStateFlow(prefs.getLong(KEY_ACTIVE_PLAYLIST, -1L))

    /** Persists and re-publishes the active playlist selection (S16). */
    fun setActivePlaylist(id: Long) {
        prefs.edit().putLong(KEY_ACTIVE_PLAYLIST, id).apply()
        storedActiveId.value = id
    }

    fun observeActivePlaylistId(): Flow<Long?> = combine(
        storedActiveId,
        playlistDao.observeAll(),
    ) { stored, playlists -> ActivePlaylistResolver.resolve(stored, playlists) }

    fun observeChannelCounts(): Flow<Map<Long, Int>> =
        channelDao.observeChannelCounts()
            .map { counts -> counts.associate { it.playlistId to it.count } }

    suspend fun setFavorite(channelId: Long, favorite: Boolean) =
        channelDao.setFavorite(channelId, favorite)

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
        channelDao.insertAll(drafts.map { it.toEntity(playlistId) })
        playlistId
    }

    /** Stores pasted/local M3U text directly; no HTTP fetch is involved. */
    suspend fun addLocalPlaylist(name: String, content: String): Result<Long> = runCatching {
        val drafts = M3uParser.parse(content)
        if (drafts.isEmpty()) error("Local playlist contains no channels")
        val url = "local://$name"
        val playlistId = playlistDao.insert(PlaylistEntity(name = name, url = url))
        channelDao.insertAll(drafts.map { it.toEntity(playlistId) })
        playlistId
    }

    /** Fetches live streams from an Xtream Codes panel and stores them as a playlist. */
    suspend fun addXtreamPlaylist(host: String, user: String, pass: String): Result<Long> =
        runCatching {
            val categories = XtreamParser.parseCategories(
                xtreamClient.fetchLiveCategories(host, user, pass)
            )
            val drafts = XtreamParser.parseLiveStreams(
                json = xtreamClient.fetchLiveStreams(host, user, pass),
                host = host,
                user = user,
                pass = pass,
                categories = categories,
                streamUrlBuilder = { streamId -> xtreamClient.streamUrl(host, user, pass, streamId) },
            )
            if (drafts.isEmpty()) {
                error("Xtream server returned no channels (check credentials)")
            }
            // Playlist + channels stored atomically (S4): a failure mid-store must not
            // leave an empty playlist behind.
            database.withTransaction {
                val playlistId = playlistDao.insert(
                    PlaylistEntity(
                        // Stored for later EPG sync and credential refresh.
                        name = "Xtream: ${host.removePrefix("http://").removePrefix("https://")}",
                        url = xtreamClient.apiBase(host, user, pass),
                    )
                )
                channelDao.insertAll(drafts.map { it.toEntity(playlistId) })
                playlistId
            }
        }
    /** Re-fetches and replaces a playlist's channels, preserving favorites (S4 v0.2). */
    suspend fun refreshPlaylist(playlistId: Long): Result<Unit> = runCatching {
        val playlist = playlistDao.byId(playlistId)
            ?: error("Playlist $playlistId not found")
        if (playlist.url.startsWith("local://")) {
            return@runCatching // pasted/local playlists have no remote source to refresh
        }
        val drafts = if (XtreamClient.isApiBase(playlist.url)) {
            val (host, user, pass) = XtreamClient.credentialsFromApiBase(playlist.url)
                ?: error("Stored playlist URL is not a Xtream API base")
            val categories = XtreamParser.parseCategories(
                xtreamClient.fetchLiveCategories(host, user, pass)
            )
            XtreamParser.parseLiveStreams(
                json = xtreamClient.fetchLiveStreams(host, user, pass),
                host = host,
                user = user,
                pass = pass,
                categories = categories,
                streamUrlBuilder = { streamId -> xtreamClient.streamUrl(host, user, pass, streamId) },
            )
        } else {
            M3uParser.parse(fetcher.fetchText(playlist.url))
        }
        if (drafts.isEmpty()) {
            error("Refresh returned no channels")
        }
        database.withTransaction {
            val existing = channelDao.byPlaylist(playlistId)
            val rows = PlaylistRefresh.mergeChannels(playlistId, existing, drafts)
            channelDao.deleteForPlaylist(playlistId)
            channelDao.insertAll(rows)
        }
    }

    /**
     * Refreshes every playlist and its guide. A playlist that fails is recorded and
     * skipped; the others still refresh. Returns the failed playlist ids with causes.
     */
    suspend fun refreshAll(): List<Pair<Long, Throwable>> {
        val failures = mutableListOf<Pair<Long, Throwable>>()
        val playlists = playlistDao.observeAll().first()
        for (playlist in playlists) {
            refreshPlaylist(playlist.id).onFailure { failures += playlist.id to it }
            // Guide sync stays best-effort: a failed guide never blocks the channel refresh.
            runCatching { syncEpg(playlist.id) }
        }
        return failures
    }

    suspend fun deletePlaylist(id: Long) {
        healthDao.deleteForPlaylist(id)
        engineOverrideDao.deleteForPlaylist(id)
        epgDao.deleteForPlaylist(id)
        channelDao.deleteForPlaylist(id)
        playlistDao.deleteById(id)
    }

    /**
     * Fetches and replaces the XMLTV guide for a playlist (S8). Reads the Xtream
     * credentials from the stored player_api base URL, so no re-entry is needed.
     */
    suspend fun syncEpg(playlistId: Long): Result<Unit> = runCatching {
        val playlist = playlistDao.byId(playlistId)
            ?: error("Playlist $playlistId not found")
        val epgUrl = XtreamClient.epgUrlFromApiBase(playlist.url)
            ?: error("Stored playlist URL is not a Xtream API base")
        // Read the network stream on IO: parse on the caller (Main) would throw
        // NetworkOnMainThreadException, silently swallowed by the parser's runCatching.
        val programmes = withContext(Dispatchers.IO) {
            fetcher.fetchBytes(epgUrl).use { stream ->
                XtreamEpgParser.parse(stream)
            }
        }
        val entities = programmes.map { draft ->
            EpgEntity(
                playlistId = playlistId,
                tvgId = draft.tvgId,
                start = draft.start,
                stop = draft.stop,
                title = draft.title,
                desc = draft.desc,
            )
        }
        database.withTransaction {
            epgDao.deleteForPlaylist(playlistId)
            epgDao.insertAll(entities)
        }
    }

    /** Current programmes (start <= now < stop) for the playlist, keyed by channel tvgId. */
    fun observeEpgNowForPlaylist(playlistId: Long): Flow<Map<String, String>> =
        epgDao.observeNowForPlaylist(playlistId, System.currentTimeMillis())
            .map { programmes -> programmes.associate { it.tvgId to it.title } }

    /** Channels plus their guide programmes overlapping the window, grouped by tvgId. */
    fun observeGuideForPlaylist(
        playlistId: Long,
        windowStart: Long,
        windowEnd: Long,
    ): Flow<Pair<List<ChannelEntity>, Map<String, List<EpgEntity>>>> =
        kotlinx.coroutines.flow.combine(
            channelDao.observeForPlaylist(playlistId),
            epgDao.observeForWindow(playlistId, windowStart, windowEnd),
        ) { channels, programmes -> channels to programmes.groupBy { it.tvgId } }
}

/** Shared draft→row mapping; the catch-up fields ride along (S2 v0.4). */
private fun com.greatest.player.core.domain.ChannelDraft.toEntity(
    playlistId: Long,
): ChannelEntity = ChannelEntity(
    playlistId = playlistId,
    name = name,
    url = url,
    logo = logo,
    groupName = group,
    tvgId = tvgId,
    catchupSource = catchupSource,
    catchupDays = catchupDays,
)
