package com.example.data.repo

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.db.EpisodeEntity
import com.example.data.db.HistoryProgramEntity
import com.example.data.db.MovieCategoryEntity
import com.example.data.db.MovieEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.RecordingEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.SearchQueryEntity
import com.example.data.db.SeriesCategoryEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.TvPlayerDatabase
import com.example.data.network.XtreamApiClient
import com.example.data.network.xtreamDurationMinutes
import com.example.data.network.xtreamYear
import com.example.strorrent.StremioClient
import com.example.strorrent.StremioMeta
import com.example.data.db.TvgChannelEntity
import com.example.data.db.TvgProgramEntity
import com.example.data.db.TvgSourceEntity
import com.example.data.parser.M3uParser
import com.example.data.parser.XmltvParser
import com.example.data.prefs.PreferencesRepository
import com.example.isLowRamDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

const val MIHOGAR_PLAYLIST_NAME = "Xugar"
private const val MIHOGAR_LEGACY_PLAYLIST_NAME = "Mi Hogar"
const val MIHOGAR_LIVE_GROUP = "XuGar en vivo"
const val MIHOGAR_PLAYLIST_TYPE = "MIHOGAR"
const val MIHOGAR_PLAYLIST_URL = "mihogar://live"
const val MIHOGAR_SYNC_STALE_MS = 30 * 60 * 1000L

/** Rows per short write transaction: keeps Room's single writer free on slow eMMC TVs. */
private const val SYNC_ROW_CHUNK = 2_000
const val EPG_DELETE_CHUNK = 2_000
private const val LOW_RAM_EPG_PAST_SEC = 12 * 3600L
private const val LOW_RAM_EPG_FUTURE_SEC = 72 * 3600L

/** Stored EPG retention [minStop, maxStart]; small TVs only render now-6h..now+18h. */
internal fun epgRetentionWindow(nowSec: Long, lowRam: Boolean, pastDaysToKeep: Int): Pair<Long, Long> =
  if (lowRam) {
    (nowSec - LOW_RAM_EPG_PAST_SEC) to (nowSec + LOW_RAM_EPG_FUTURE_SEC)
  } else {
    (nowSec - pastDaysToKeep.coerceAtLeast(1) * 86_400L) to (nowSec + 7 * 86_400L)
  }

private fun capped(value: String?, max: Int = 2048): String? = value?.take(max)

const val EPG_CHUNK_SIZE = 1_000
const val GLOBAL_EPG_URL = "https://epg.kanya.io/us/guide.xml.gz"
const val GLOBAL_EPG_NAME = "Global EPG (iptv-org)"
private const val GLOBAL_EPG_SEED_VERSION = 3
private const val EPGSHARE_BASE = "https://epgshare01.online/epgshare01/epg_ripper_"
private val GLOBAL_EPG_SOURCES = listOf(
  GLOBAL_EPG_NAME to GLOBAL_EPG_URL,
  "Global EPG MX" to "${EPGSHARE_BASE}MX1.xml.gz",
  "Global EPG AR" to "${EPGSHARE_BASE}AR1.xml.gz",
  "Global EPG CL" to "${EPGSHARE_BASE}CL1.xml.gz",
  "Global EPG CO" to "${EPGSHARE_BASE}CO1.xml.gz",
  "Global EPG PE" to "${EPGSHARE_BASE}PE1.xml.gz",
  "Global EPG ES" to "${EPGSHARE_BASE}ES1.xml.gz",
  "Global EPG UY" to "${EPGSHARE_BASE}UY1.xml.gz",
  "Global EPG CR" to "${EPGSHARE_BASE}CR1.xml.gz",
  "Global EPG EC" to "${EPGSHARE_BASE}EC1.xml.gz",
  "Global EPG PA" to "${EPGSHARE_BASE}PA1.xml.gz",
)

fun isMihogarPlaylist(playlist: PlaylistEntity): Boolean =
  playlist.playlistType == MIHOGAR_PLAYLIST_TYPE ||
    playlist.name == MIHOGAR_PLAYLIST_NAME ||
    playlist.name == MIHOGAR_LEGACY_PLAYLIST_NAME ||
    playlist.url.contains("mihogar", ignoreCase = true)

data class SeriesDetails(
  val series: SeriesEntity,
  val episodes: List<EpisodeEntity>,
)

class PlaylistRepository(
  private val context: Context,
  private val db: TvPlayerDatabase,
  private val prefs: PreferencesRepository,
  private val apiClient: XtreamApiClient = XtreamApiClient(),
) {
  private val snapshotCache = CatalogSnapshotCache(context)
  private val lowRamDevice: Boolean by lazy { isLowRamDevice(context) }
  private val movieDetailsAttempted = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
  private val seriesDetailsAttempted = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()
  private val movieOriginalTitles = java.util.concurrent.ConcurrentHashMap<Long, String>()

  /** Provider original title (e.g. o_name) remembered from get_vod_info, for IMDb title lookup. */
  fun originalTitleFor(movieId: Long): String? = movieOriginalTitles[movieId]

  /** Returns the provider original title, fetching get_vod_info once when it was not cached yet. */
  suspend fun resolveOriginalTitle(movie: MovieEntity): String? = withContext(Dispatchers.IO) {
    movieOriginalTitles[movie.id]?.let { return@withContext it }
    if (movie.xcId <= 0L) return@withContext null
    val playlist = db.playlistDao().getById(movie.playlistId) ?: return@withContext null
    if (playlist.playlistType != "XTREAM") return@withContext null
    val info = runCatching {
      apiClient.fetchVodInfo(
        playlist.xtreamServer,
        playlist.xtreamUsername,
        playlist.xtreamPassword,
        movie.xcId,
        prefs.current.userAgent,
      )
    }.getOrNull() ?: return@withContext null
    val original = info.originalTitle.trim()
      .takeIf { it.isNotEmpty() && !it.equals(movie.name.trim(), ignoreCase = true) }
    if (original != null) movieOriginalTitles[movie.id] = original
    original
  }

  /** True once every catalog flow has emitted real Room data (not just the cached snapshot seed). */
  val roomCatalogReady: Boolean get() = roomFlowMask == 0xFF
  @Volatile private var roomFlowMask: Int = 0

  private fun <T> seeded(
    upstream: Flow<List<T>>,
    index: Int,
    selector: (CatalogSnapshot) -> List<T>,
  ): Flow<List<T>> = flow {
    val cached = snapshotCache.await()
    if (cached != null) emit(selector(cached))
    emitAll(upstream.onEach { roomFlowMask = roomFlowMask or (1 shl index) })
  }

  // One invalidation-tracked chunked reader instead of 16 parallel Room flows: any channels
  // write re-ran 16 queries (plus empty OFFSET scans) and rebuilt as many lists.
  private val roomChannels: Flow<List<ChannelEntity>> =
    db.invalidationTracker.createFlow("channels", emitInitialState = true).map {
      buildList {
        var offset = 0
        while (true) {
          val chunk = db.channelDao().getChunk(2_000, offset)
          addAll(chunk)
          if (chunk.size < 2_000) break
          offset += 2_000
        }
      }
    }

  val playlists: Flow<List<PlaylistEntity>> = seeded(db.playlistDao().observeAll(), 0) { it.playlists }
  val groups: Flow<List<ChannelGroupEntity>> = seeded(db.channelGroupDao().observeAll(), 1) { it.groups }
  val channels: Flow<List<ChannelEntity>> = seeded(roomChannels, 2) { it.channels }
  val epgSources: Flow<List<TvgSourceEntity>> = seeded(db.epgDao().observeSources(), 3) { it.epgSources }
  val tvgChannels: Flow<List<TvgChannelEntity>> = db.epgDao().observeTvgChannels()
  val movieCategories: Flow<List<MovieCategoryEntity>> =
    seeded(db.vodDao().observeMovieCategories(), 4) { it.movieCategories }
  val movies: Flow<List<MovieEntity>> = seeded(db.vodDao().observeMoviesLight(), 5) { it.movies }
  val seriesCategories: Flow<List<SeriesCategoryEntity>> =
    seeded(db.vodDao().observeSeriesCategories(), 6) { it.seriesCategories }
  val series: Flow<List<SeriesEntity>> = seeded(db.vodDao().observeSeriesLight(), 7) { it.series }
  val recordings: Flow<List<RecordingEntity>> = db.userActivityDao().observeRecordings()
  val reminders: Flow<List<ReminderEntity>> = db.userActivityDao().observeReminders()
  val history: Flow<List<HistoryProgramEntity>> = db.userActivityDao().observeHistory()
  val searchQueries: Flow<List<SearchQueryEntity>> = db.userActivityDao().observeSearchQueries()

  /** Emits once and on tvg_programs changes, reading in bounded chunks to avoid CursorWindow overflow. */
  fun observeEpgProgramsWindow(startSec: Long, endSec: Long): Flow<List<TvgProgramEntity>> = flow {
    // The snapshot has no EPG window: paint the guide right away and fill programs from Room.
    if (snapshotCache.await() != null) emit(emptyList())
    emitAll(
      // While a bulk EPG sync writes thousands of rows, keep the previous guide data instead of
      // reloading the whole window on every invalidation; one reload happens when the sync ends.
      combine(
        db.invalidationTracker.createFlow("tvg_programs", emitInitialState = true),
        epgSyncing,
      ) { _, syncing -> syncing }
        .filter { syncing -> !syncing }
        .mapLatest {
          buildList {
            var afterStart = Long.MIN_VALUE
            var afterId = Long.MIN_VALUE
            while (true) {
              val chunk = db.epgDao().getProgramsChunkAfter(startSec, endSec, afterStart, afterId, EPG_CHUNK_SIZE)
              addAll(chunk)
              if (chunk.size < EPG_CHUNK_SIZE) break
              val last = chunk.last()
              afterStart = last.startEpochSeconds
              afterId = last.id
            }
          }
        },
    )
  }

  suspend fun addM3uPlaylist(
    name: String,
    urlOrUri: String,
    epgUrl: String,
    isLocal: Boolean,
    vodOnly: Boolean = false,
    includeVod: Boolean = true,
  ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val playlist = PlaylistEntity(
        name = name.ifBlank { "Playlist" },
        url = urlOrUri.trim(),
        playlistType = if (isLocal) "LOCAL" else "M3U",
        isVodOnly = vodOnly,
        includeTvChannels = !vodOnly,
        includeVod = includeVod || vodOnly,
        tvgUrl = epgUrl.trim(),
      )
      val id = db.playlistDao().insert(playlist)
      val inserted = playlist.copy(id = id)
      syncM3uPlaylist(inserted)
      val finalPlaylist = db.playlistDao().getById(id) ?: inserted
      finalPlaylist
    }
  }

  private val mihogarSyncLock = Mutex()
  /** True while a bulk EPG refresh writes many rows; the guide window flow waits for the end. */
  private val epgSyncing = MutableStateFlow(false)

  private suspend fun <T> runEpgSync(block: suspend () -> T): T {
    epgSyncing.value = true
    return try {
      block()
    } finally {
      // Readers are paused while epgSyncing is true, so this truncates the WAL cleanly.
      checkpointWal()
      epgSyncing.value = false
    }
  }

  /** Truncates an oversized WAL after bulk writes so killed processes do not leave it behind. */
  suspend fun checkpointWal() {
    withContext(Dispatchers.IO) {
      runCatching {
        db.useWriterConnection { transactor ->
          transactor.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { stmt ->
            while (stmt.step()) Unit
          }
        }
      }
    }
  }

  /** With a SQLiteDriver, Room 2.7's SupportSQLite `withTransaction` is unusable; use driver transactions. */
  private suspend fun <R> inTransaction(block: suspend () -> R): R =
    db.useWriterConnection { transactor -> transactor.immediateTransaction { block() } }

  private fun mihogarGroupName(columnName: String): String =
    if (columnName.isBlank() || columnName.equals("ChannelList", ignoreCase = true)) MIHOGAR_LIVE_GROUP
    else columnName

  private data class MihogarExtraChannel(val group: String, val name: String, val url: String)

  /** Bundled MiHogarTV list: categories/channels the portal does not expose. Format: group\tname\turl. */
  private fun loadMihogarExtra(): List<MihogarExtraChannel> = runCatching {
    context.assets.open("mihogar_extra.tsv").bufferedReader().useLines { lines ->
      lines.mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size < 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) null
        else MihogarExtraChannel(parts[0].trim(), parts[1].trim(), parts[2].trim())
      }.toList()
    }
  }.getOrElse { emptyList() }

  /**
   * Refreshes the provider's live channels across every portal live column. Licenses are
   * reissued on each run and removed channels are pruned. Serialized so startup, section open
   * and manual refresh never race each other.
   */
  suspend fun syncMihogarLive(playlist: PlaylistEntity, force: Boolean = true): Int =
    withContext(Dispatchers.IO) {
      mihogarSyncLock.withLock {
        runCatching {
          val current = db.playlistDao().getById(playlist.id) ?: playlist
          val now = System.currentTimeMillis()
          if (!force && current.channelCount > 0 && now - current.lastUpdateTime in 0 until MIHOGAR_SYNC_STALE_MS) {
            return@runCatching current.channelCount
          }
          com.example.titan.MihogarDirectClient.ensureInit(context)
          val live = com.example.titan.MihogarDirectClient.liveChannels()
          if (live.isEmpty()) return@runCatching 0
          val orderedGroupNames = live.map { mihogarGroupName(it.group) }.distinct()
          val extra = loadMihogarExtra()
          val extraGroupNames = extra.map { it.group }.distinct()
          val validGroupNames = orderedGroupNames + extraGroupNames
          val existingGroups = db.channelGroupDao().getByPlaylist(current.id)
          val existingByName = existingGroups.associateBy { it.name }
          val toInsert = mutableListOf<ChannelEntity>()
          val toUpdate = mutableListOf<ChannelEntity>()
          var removed = 0
          inTransaction {
            val groupIds = HashMap<String, Long>()
            orderedGroupNames.forEachIndexed { pos, name ->
              val existing = existingByName[name]
              val gid = if (existing != null) {
                if (existing.positionInPlaylist != pos) {
                  db.channelGroupDao().update(existing.copy(positionInPlaylist = pos))
                }
                existing.id
              } else {
                db.channelGroupDao().insert(
                  ChannelGroupEntity(playlistId = current.id, name = name, positionInPlaylist = pos),
                )
              }
              groupIds[name] = gid
            }
            extraGroupNames.forEachIndexed { i, name ->
              val existing = existingByName[name]
              val gid = existing?.id ?: db.channelGroupDao().insert(
                ChannelGroupEntity(
                  playlistId = current.id, name = name,
                  positionInPlaylist = orderedGroupNames.size + i,
                ),
              )
              groupIds[name] = gid
            }
            existingGroups
              .filter { it.name !in validGroupNames && !it.isCustom }
              .forEach { grp ->
                db.channelDao().getByGroup(grp.id).forEach { ch -> db.channelDao().deleteById(ch.id) }
                db.channelGroupDao().deleteById(grp.id)
              }

            val existingChannels = db.channelDao().getTitanByPlaylist(current.id)
            val groupNameById = existingGroups.associate { it.id to it.name }
            // One row per (category, channel code): a channel listed in several portal columns
            // appears in each of those categories.
            val existingByKey = HashMap<Pair<String, String>, ChannelEntity>()
            val staleExisting = mutableListOf<ChannelEntity>()
            existingChannels.forEach { ch ->
              val groupName = groupNameById[ch.groupId] ?: MIHOGAR_LIVE_GROUP
              val key = groupName to ch.url.removePrefix("titan://").substringBefore("?")
              if (existingByKey.put(key, ch) != null) staleExisting += ch
            }
            val posInGroup = HashMap<String, Int>()
            val desiredKeys = HashSet<Pair<String, String>>()
            live.forEachIndexed { idx, ch ->
              val groupName = mihogarGroupName(ch.group)
              val key = groupName to ch.code
              if (!desiredKeys.add(key)) return@forEachIndexed
              val gid = groupIds[groupName] ?: 0L
              val groupPos = posInGroup[groupName] ?: 0
              posInGroup[groupName] = groupPos + 1
              val enc = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(ch.license.toByteArray(Charsets.UTF_8))
              val url = "titan://${ch.code}?lic=$enc"
              val existing = existingByKey.remove(key)
              if (existing == null) {
                toInsert += ChannelEntity(
                  playlistId = current.id, groupId = gid, name = capped(ch.name) ?: "Channel", url = capped(url) ?: "",
                  logo = capped(ch.logo), tvgChNo = idx + 1,
                  positionInPlaylist = idx + 1, positionInGroup = groupPos,
                )
              } else if (existing.url != url || existing.logo != ch.logo || existing.name != ch.name ||
                existing.groupId != gid || existing.positionInPlaylist != idx + 1 ||
                existing.positionInGroup != groupPos || existing.tvgChNo != idx + 1
              ) {
                toUpdate += existing.copy(
                  groupId = gid, name = capped(ch.name) ?: existing.name, url = capped(url) ?: existing.url,
                  logo = capped(ch.logo), tvgChNo = idx + 1,
                  positionInPlaylist = idx + 1, positionInGroup = groupPos,
                )
              }
            }
            if (toInsert.isNotEmpty()) db.channelDao().insertAll(toInsert)
            if (toUpdate.isNotEmpty()) db.channelDao().updateAll(toUpdate)
            // Whatever was not matched by (category, code) is gone from the portal.
            (existingByKey.values + staleExisting).forEach {
              removed++
              db.channelDao().deleteById(it.id)
            }

            // Bundled MiHogarTV extras: added to their category (merged when it already exists).
            var extraSeq = 0
            val extraInserts = mutableListOf<ChannelEntity>()
            val extraUpdates = mutableListOf<ChannelEntity>()
            var extraRemoved = 0
            extra.groupBy { it.group }.forEach { (groupName, items) ->
              val gid = groupIds[groupName] ?: return@forEach
              val existingExtra = db.channelDao().getByGroup(gid)
                .filter { !it.url.startsWith("titan://") }
                .associateBy { it.url }
              val portalGroupCount = posInGroup[groupName] ?: 0
              val keepUrls = HashSet<String>()
              items.forEachIndexed { pos, e ->
                val url = e.url
                if (url.isBlank() || !keepUrls.add(url)) return@forEachIndexed
                extraSeq++
                val name = capped(e.name) ?: "Channel"
                val playlistPos = 10_000 + extraSeq
                val groupPos = portalGroupCount + pos
                val existing = existingExtra[url]
                if (existing == null) {
                  extraInserts += ChannelEntity(
                    playlistId = current.id, groupId = gid, name = name, url = url,
                    tvgChNo = 9_000 + extraSeq, positionInPlaylist = playlistPos, positionInGroup = groupPos,
                  )
                } else if (existing.name != name || existing.groupId != gid ||
                  existing.positionInPlaylist != playlistPos || existing.positionInGroup != groupPos
                ) {
                  extraUpdates += existing.copy(
                    groupId = gid, name = name, positionInPlaylist = playlistPos, positionInGroup = groupPos,
                  )
                }
              }
              existingExtra.values
                .filter { it.url !in keepUrls }
                .forEach { extraRemoved++; db.channelDao().deleteById(it.id) }
            }
            if (extraInserts.isNotEmpty()) db.channelDao().insertAll(extraInserts)
            if (extraUpdates.isNotEmpty()) db.channelDao().updateAll(extraUpdates)
            db.playlistDao().update(
              current.copy(
                name = MIHOGAR_PLAYLIST_NAME,
                url = MIHOGAR_PLAYLIST_URL,
                playlistType = MIHOGAR_PLAYLIST_TYPE,
                includeTvChannels = true,
                includeVod = false,
                userAgent = current.userAgent.ifBlank { "Mozilla/5.0" },
                channelCount = live.size + extra.size,
                lastUpdateTime = now,
                lastUpdateSuccess = true,
              ),
            )
          }
          Log.i(
            "MihogarLive",
            "synced=${live.size} groups=${orderedGroupNames.size} added=${toInsert.size} updated=${toUpdate.size} removed=$removed " +
              "extra=${extra.size} extraGroups=$extraGroupNames",
          )
          live.size + extra.size
        }.getOrElse {
          Log.e("MihogarLive", "sync failed", it)
          0
        }
      }
    }

  /**
   * Keeps the Mi Hogar playlist alive without any bundled M3U. Legacy installs that still point
   * at mihogar.m3u are migrated: their scraped channels/groups are dropped and replaced by the
   * portal's live lineup, then refreshed automatically by startup and section opens.
   */
  suspend fun ensureMiHogarPlaylist(): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val existing = db.playlistDao().getAll().firstOrNull { isMihogarPlaylist(it) }
      var needsSync = false
      val playlist = if (existing == null) {
        val id = db.playlistDao().insert(
          PlaylistEntity(
            name = MIHOGAR_PLAYLIST_NAME,
            url = MIHOGAR_PLAYLIST_URL,
            playlistType = MIHOGAR_PLAYLIST_TYPE,
            includeTvChannels = true,
            includeVod = false,
            userAgent = "Mozilla/5.0",
          ),
        )
        needsSync = true
        db.playlistDao().getById(id) ?: PlaylistEntity(
          id = id, name = MIHOGAR_PLAYLIST_NAME, url = MIHOGAR_PLAYLIST_URL,
          playlistType = MIHOGAR_PLAYLIST_TYPE, userAgent = "Mozilla/5.0",
        )
      } else {
        val legacy = existing.playlistType != MIHOGAR_PLAYLIST_TYPE ||
          existing.url.contains("mihogar.m3u", ignoreCase = true)
        if (legacy) {
          inTransaction {
            db.channelDao().deleteByPlaylist(existing.id)
            db.channelGroupDao().deleteSyncedByPlaylist(existing.id)
            db.vodDao().deleteMoviesByPlaylist(existing.id)
            db.vodDao().deleteMovieCategoriesByPlaylist(existing.id)
            db.playlistDao().update(
              existing.copy(
                name = MIHOGAR_PLAYLIST_NAME,
                url = MIHOGAR_PLAYLIST_URL,
                playlistType = MIHOGAR_PLAYLIST_TYPE,
                includeTvChannels = true,
                includeVod = false,
                userAgent = existing.userAgent.ifBlank { "Mozilla/5.0" },
                channelCount = 0,
                lastUpdateTime = 0L,
              ),
            )
          }
          runCatching { File(context.filesDir, "mihogar.m3u").delete() }
          Log.i("MihogarLive", "migrated legacy M3U playlist id=${existing.id}")
          needsSync = true
        } else if (existing.name != MIHOGAR_PLAYLIST_NAME) {
          db.playlistDao().update(existing.copy(name = MIHOGAR_PLAYLIST_NAME))
        }
        db.playlistDao().getById(existing.id) ?: existing.copy(name = MIHOGAR_PLAYLIST_NAME)
      }
      if (needsSync || playlist.channelCount == 0) syncMihogarLive(playlist, force = true)
      else syncMihogarLive(playlist, force = false)
      db.playlistDao().getById(playlist.id) ?: playlist
    }
  }

  suspend fun addXtreamPlaylist(
    name: String,
    server: String,
    username: String,
    password: String,
    includeVod: Boolean = true,
    epgUrl: String = "",
  ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val normalizedServer = XtreamApiClient.normalizeServer(server)
      val effectiveEpg = epgUrl.trim().ifBlank {
        "$normalizedServer/xmltv.php?username=$username&password=$password"
      }
      val playlist = PlaylistEntity(
        name = name.ifBlank { "Xtream Playlist" },
        url = normalizedServer,
        playlistType = "XTREAM",
        xtreamServer = normalizedServer,
        xtreamUsername = username.trim(),
        xtreamPassword = password.trim(),
        includeTvChannels = true,
        includeVod = includeVod,
        tvgUrl = effectiveEpg,
      )
      val id = db.playlistDao().insert(playlist)
      val inserted = playlist.copy(id = id)
      syncXtreamPlaylist(inserted)
      db.playlistDao().getById(id) ?: inserted
    }
  }

  suspend fun updatePlaylist(playlist: PlaylistEntity): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      when {
        isMihogarPlaylist(playlist) -> {
          syncMihogarLive(playlist, force = true)
          Unit
        }
        playlist.playlistType == "XTREAM" -> syncXtreamPlaylist(playlist)
        else -> syncM3uPlaylist(playlist)
      }
    }
  }

  /** Portal live refresh for every Mi Hogar playlist; `force=false` honors the staleness window. */
  suspend fun syncMihogarLivePlaylists(force: Boolean = true) {
    db.playlistDao().getAll().filter { isMihogarPlaylist(it) }.forEach { syncMihogarLive(it, force) }
  }

  suspend fun updateAllPlaylists(mihogarForce: Boolean = true): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val list = db.playlistDao().getAll().filter { it.isEnabled }
      list.forEach { playlist ->
        when {
          isMihogarPlaylist(playlist) -> Unit // refreshed below from the live portal
          playlist.playlistType == "XTREAM" -> syncXtreamPlaylist(playlist)
          else -> syncM3uPlaylist(playlist)
        }
      }
      // M3U sync deletes stale channels/groups, including the titan:// live set.
      syncMihogarLivePlaylists(force = mihogarForce)
      checkpointWal()
      list.size
    }
  }

  private suspend fun syncM3uPlaylist(playlist: PlaylistEntity) {
    val currentPrefs = prefs.current
    val ua = playlist.userAgent.ifBlank { currentPrefs.userAgent }
    val stream = if (playlist.playlistType == "LOCAL") {
      val uri = Uri.parse(playlist.url)
      context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("Unable to open local playlist file")
    } else {
      apiClient.openStream(playlist.url, ua)
    }

    val parsed = stream.use {
      M3uParser.parse(
        inputStream = it,
        prefixesToRemove = currentPrefs.channelPrefixesToRemove,
        suffixesToRemove = currentPrefs.channelSuffixesToRemove,
        forceVodOnly = playlist.isVodOnly,
      )
    }

    val effectiveTvgUrl = playlist.tvgUrl.ifBlank { parsed.headerTvgUrls.firstOrNull().orEmpty() }
    var chCount = 0
    var vodCount = 0
    val pendingChannels = mutableListOf<List<ChannelEntity>>()
    val pendingMovies = mutableListOf<List<MovieEntity>>()
    // Delete stale rows and insert the first chunk in one transaction so the catalog is never
    // exposed empty; remaining chunks commit separately to keep Room's writer free on slow TVs.
    inTransaction {
      db.channelDao().deleteByPlaylist(playlist.id)
      db.channelGroupDao().deleteSyncedByPlaylist(playlist.id)
      db.vodDao().deleteMoviesByPlaylist(playlist.id)
      db.vodDao().deleteMovieCategoriesByPlaylist(playlist.id)

      if (playlist.includeTvChannels && parsed.channels.isNotEmpty()) {
        val groupNames = parsed.channels.map { it.groupTitle }.distinct()
        val groupEntities = groupNames.mapIndexed { idx, gName ->
          ChannelGroupEntity(playlistId = playlist.id, name = gName, positionInPlaylist = idx)
        }
        val groupIds = db.channelGroupDao().insertAll(groupEntities)
        val groupIdMap = groupNames.zip(groupIds).toMap()

        val channels = parsed.channels.mapIndexed { idx, ch ->
          val resolvedUrl = rewriteUdpProxy(ch.url, currentPrefs.udpProxy)
          ChannelEntity(
            playlistId = playlist.id,
            groupId = groupIdMap[ch.groupTitle] ?: 0L,
            name = capped(ch.name) ?: "Channel",
            url = capped(resolvedUrl) ?: "",
            logo = capped(ch.tvgLogo),
            tvgId = capped(ch.tvgId),
            tvgName = capped(ch.tvgName),
            tvgChNo = if (ch.tvgChNo > 0) ch.tvgChNo else idx + 1,
            tvgShift = ch.tvgShift,
            catchupType = ch.catchupType,
            catchupHours = ch.catchupHours,
            catchupSource = capped(ch.catchupSource),
            positionInPlaylist = idx + 1,
            positionInGroup = idx + 1,
          )
        }
        chCount = channels.size
        val chunks = channels.chunked(SYNC_ROW_CHUNK)
        if (chunks.isNotEmpty()) {
          db.channelDao().insertAll(chunks.first())
          pendingChannels += chunks.drop(1)
        }
      }

      if (playlist.includeVod && parsed.vodItems.isNotEmpty()) {
        val cats = parsed.vodItems.map { it.groupTitle }.distinct()
        val catEntities = cats.mapIndexed { idx, c ->
          MovieCategoryEntity(playlistId = playlist.id, name = c, positionInPlaylist = idx)
        }
        val catIds = db.vodDao().insertMovieCategories(catEntities)
        val catMap = cats.zip(catIds).toMap()
        val movies = parsed.vodItems.map { m ->
          MovieEntity(
            playlistId = playlist.id,
            categoryId = catMap[m.groupTitle] ?: 0L,
            name = m.name,
            url = m.url,
            image = m.tvgLogo,
          )
        }
        vodCount = movies.size
        val chunks = movies.chunked(SYNC_ROW_CHUNK)
        if (chunks.isNotEmpty()) {
          db.vodDao().insertMovies(chunks.first())
          pendingMovies += chunks.drop(1)
        }
      }
    }
    for (chunk in pendingChannels) db.channelDao().insertAll(chunk)
    for (chunk in pendingMovies) db.vodDao().insertMovies(chunk)
    db.playlistDao().update(
      playlist.copy(
        tvgUrl = effectiveTvgUrl,
        channelCount = chCount,
        movieCount = vodCount,
        seriesCount = 0,
        lastUpdateTime = System.currentTimeMillis(),
        lastUpdateSuccess = true,
      ),
    )

    if (effectiveTvgUrl.isNotBlank()) {
      ensureAndSyncEpgSource(playlist.id, playlist.name, effectiveTvgUrl)
    }
    checkpointWal()
  }

  private suspend fun syncXtreamPlaylist(playlist: PlaylistEntity) {
    val ua = playlist.userAgent.ifBlank { prefs.current.userAgent }
    val server = playlist.xtreamServer
    val user = playlist.xtreamUsername
    val pass = playlist.xtreamPassword

    // Fetch everything before touching the database. Deleting first left Movies/Shows empty
    // for the whole duration of the network calls on every startup.
    val liveCategories = if (playlist.includeTvChannels) {
      apiClient.fetchLiveCategories(server, user, pass, ua)
    } else emptyList()
    val liveStreams = if (playlist.includeTvChannels) {
      apiClient.fetchLiveStreams(server, user, pass, ua)
    } else emptyList()
    val mCats = if (playlist.includeVod) {
      runCatching { apiClient.fetchVodCategories(server, user, pass, ua) }.getOrDefault(emptyList())
    } else emptyList()
    val vods = if (playlist.includeVod) {
      runCatching { apiClient.fetchVodStreams(server, user, pass, ua) }.getOrDefault(emptyList())
    } else emptyList()
    val sCats = if (playlist.includeVod) {
      runCatching { apiClient.fetchSeriesCategories(server, user, pass, ua) }.getOrDefault(emptyList())
    } else emptyList()
    val seriesList = if (playlist.includeVod) {
      runCatching { apiClient.fetchSeries(server, user, pass, ua) }.getOrDefault(emptyList())
    } else emptyList()

    // A failed or empty provider response must never wipe a good cached catalog.
    if (playlist.includeTvChannels && liveStreams.isEmpty()) return
    if (playlist.includeVod && (vods.isEmpty() || mCats.isEmpty() || seriesList.isEmpty() || sCats.isEmpty())) {
      return
    }

    var chCount = 0
    var movieCount = 0
    var seriesCount = 0
    val pendingChannels = mutableListOf<List<ChannelEntity>>()
    val pendingMovies = mutableListOf<List<MovieEntity>>()
    val pendingSeries = mutableListOf<List<SeriesEntity>>()
    // Delete stale rows and insert the first chunk in one transaction so the catalog is never
    // exposed empty; remaining chunks commit separately to keep Room's writer free on slow TVs.
    inTransaction {
      db.channelDao().deleteByPlaylist(playlist.id)
      db.channelGroupDao().deleteSyncedByPlaylist(playlist.id)
      db.vodDao().deleteMoviesByPlaylist(playlist.id)
      db.vodDao().deleteMovieCategoriesByPlaylist(playlist.id)
      db.vodDao().deleteSeriesByPlaylist(playlist.id)
      db.vodDao().deleteSeriesCategoriesByPlaylist(playlist.id)

      if (playlist.includeTvChannels) {
        val categories = liveCategories
        val groupEntities = categories.mapIndexed { idx, cat ->
          ChannelGroupEntity(playlistId = playlist.id, name = cat.categoryName, positionInPlaylist = idx)
        }
        val groupIds = db.channelGroupDao().insertAll(groupEntities)
        val catMap = categories.map { it.categoryId }.zip(groupIds).toMap().toMutableMap()

        val streams = liveStreams
        var fallbackGroupId: Long? = null
        val channelEntities = mutableListOf<ChannelEntity>()
        for ((idx, s) in streams.withIndex()) {
          val mappedGroup = catMap[s.categoryId.orEmpty()] ?: fallbackGroupId ?: run {
            val gid = db.channelGroupDao().insert(
              ChannelGroupEntity(playlistId = playlist.id, name = "Live TV", positionInPlaylist = groupEntities.size),
            )
            fallbackGroupId = gid
            gid
          }
          val streamUrl = "$server/live/$user/$pass/${s.streamId}.ts"
          channelEntities.add(
            ChannelEntity(
              playlistId = playlist.id,
              groupId = mappedGroup,
              xcId = s.streamId,
              name = capped(s.name) ?: "Channel",
              url = capped(streamUrl) ?: "",
              logo = capped(s.streamIcon),
              tvgId = capped(s.epgChannelId),
              tvgChNo = idx + 1,
              catchupType = if (s.tvArchive == 1) 1 else 0,
              catchupHours = s.tvArchiveDuration * 24,
              positionInPlaylist = idx + 1,
              positionInGroup = idx + 1,
            ),
          )
        }
        chCount = channelEntities.size
        val chunks = channelEntities.chunked(SYNC_ROW_CHUNK)
        if (chunks.isNotEmpty()) {
          db.channelDao().insertAll(chunks.first())
          pendingChannels += chunks.drop(1)
        }
      }

      if (playlist.includeVod) {
        val mCatEntities = mCats.mapIndexed { idx, c ->
          MovieCategoryEntity(playlistId = playlist.id, xcId = c.categoryId, name = c.categoryName, positionInPlaylist = idx)
        }
        val mCatIds = db.vodDao().insertMovieCategories(mCatEntities)
        val mCatMap = mCats.map { it.categoryId }.zip(mCatIds).toMap()
        val movieEntities = vods.map { m ->
          val ext = m.containerExtension?.takeIf { it.isNotBlank() } ?: "mp4"
          MovieEntity(
            playlistId = playlist.id,
            categoryId = mCatMap[m.categoryId.orEmpty()] ?: 0L,
            xcId = m.streamId,
            name = m.name.orEmpty().ifBlank { "Movie ${m.streamId}" },
            url = "$server/movie/$user/$pass/${m.streamId}.$ext",
            image = m.streamIcon,
            rating = m.rating?.toDoubleOrNull() ?: 0.0,
          )
        }
        movieCount = movieEntities.size
        val movieChunks = movieEntities.chunked(SYNC_ROW_CHUNK)
        if (movieChunks.isNotEmpty()) {
          db.vodDao().insertMovies(movieChunks.first())
          pendingMovies += movieChunks.drop(1)
        }

        val sCatEntities = sCats.mapIndexed { idx, c ->
          SeriesCategoryEntity(playlistId = playlist.id, xcId = c.categoryId, name = c.categoryName, positionInPlaylist = idx)
        }
        val sCatIds = db.vodDao().insertSeriesCategories(sCatEntities)
        val sCatMap = sCats.map { it.categoryId }.zip(sCatIds).toMap()
        val seriesEntities = seriesList.map { s ->
          SeriesEntity(
            playlistId = playlist.id,
            categoryId = sCatMap[s.categoryId.orEmpty()] ?: 0L,
            xcId = s.seriesId,
            name = s.name,
            image = s.cover,
            plot = s.plot.orEmpty(),
            genre = s.genre.orEmpty(),
            cast = s.cast.orEmpty(),
            year = s.releaseDate.orEmpty(),
            rating = s.rating?.toDoubleOrNull() ?: 0.0,
          )
        }
        seriesCount = seriesEntities.size
        val seriesChunks = seriesEntities.chunked(SYNC_ROW_CHUNK)
        if (seriesChunks.isNotEmpty()) {
          db.vodDao().insertSeries(seriesChunks.first())
          pendingSeries += seriesChunks.drop(1)
        }
      }
    }
    for (chunk in pendingChannels) db.channelDao().insertAll(chunk)
    for (chunk in pendingMovies) db.vodDao().insertMovies(chunk)
    for (chunk in pendingSeries) db.vodDao().insertSeries(chunk)
    db.playlistDao().update(
      playlist.copy(
        channelCount = chCount,
        movieCount = movieCount,
        seriesCount = seriesCount,
        lastUpdateTime = System.currentTimeMillis(),
        lastUpdateSuccess = true,
      ),
    )

    if (playlist.tvgUrl.isNotBlank()) {
      ensureAndSyncEpgSource(playlist.id, "${playlist.name} EPG", playlist.tvgUrl)
    }
    checkpointWal()
  }

  private suspend fun ensureAndSyncEpgSource(playlistId: Long, name: String, url: String) {
    val existing = db.epgDao().getSources().find { it.url == url }
    val source = existing ?: run {
      val entity = TvgSourceEntity(playlistId = playlistId, name = name, url = url)
      val id = db.epgDao().insertSource(entity)
      entity.copy(id = id)
    }
    syncEpgSource(source)
  }

  /** Xtream playlists get an XMLTV source derived from their credentials when none exists yet. */
  suspend fun ensureXtreamEpgSources(): Int = withContext(Dispatchers.IO) {
    var created = 0
    val known = db.epgDao().getSources().map { it.url }.toSet()
    runEpgSync {
      db.playlistDao().getAll().filter { it.playlistType == "XTREAM" && it.isEnabled }.forEach { playlist ->
        val server = playlist.xtreamServer.ifBlank { playlist.url }.trim().trimEnd('/')
        if (server.isBlank() || playlist.xtreamUsername.isBlank() || playlist.xtreamPassword.isBlank()) return@forEach
        val url = "$server/xmltv.php?username=${playlist.xtreamUsername}&password=${playlist.xtreamPassword}"
        if (url in known) return@forEach
        val entity = TvgSourceEntity(playlistId = playlist.id, name = "${playlist.name} EPG", url = url)
        val id = db.epgDao().insertSource(entity)
        syncEpgSource(entity.copy(id = id))
        created++
      }
    }
    created
  }

  /**
   * Adds the built-in global guides once per install (iptv-org US + epgshare01 Latin/Spain)
   * to cover channels the provider EPG misses. Sources already present are left untouched;
   * the seed version keeps deleted sources from coming back.
   */
  suspend fun ensureGlobalEpgSources(): Int = withContext(Dispatchers.IO) {
    val sp = context.getSharedPreferences("ar.tvplayer.tv_preferences", Context.MODE_PRIVATE)
    if (sp.getInt("globalEpgSeedVersion", 0) >= GLOBAL_EPG_SEED_VERSION) return@withContext 0
    val known = db.epgDao().getSources().map { it.url }.toMutableSet()
    var created = 0
    runEpgSync {
      for ((name, url) in GLOBAL_EPG_SOURCES) {
        if (url in known) continue
        val entity = TvgSourceEntity(name = name, url = url)
        val id = db.epgDao().insertSource(entity)
        syncEpgSource(entity.copy(id = id))
        known.add(url)
        created++
      }
    }
    sp.edit().putInt("globalEpgSeedVersion", GLOBAL_EPG_SEED_VERSION).apply()
    created
  }

  suspend fun addEpgSource(name: String, url: String, offsetHours: Int = 0): Result<TvgSourceEntity> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cleanUrl = url.trim()
        require(cleanUrl.isNotBlank()) { "EPG URL is empty" }
        val existing = db.epgDao().getSources().find { it.url == cleanUrl }
        require(existing == null) { "EPG source with the same URL already exists" }
        runEpgSync {
          val src = TvgSourceEntity(name = name.ifBlank { "XMLTV EPG" }, url = cleanUrl, timeOffsetHours = offsetHours)
          val id = db.epgDao().insertSource(src)
          val inserted = src.copy(id = id)
          syncEpgSource(inserted)
          inserted
        }
      }
    }

  suspend fun updateAllEpg(): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      runEpgSync {
        val sources = db.epgDao().getSources()
        var count = 0
        sources.forEach { src ->
          count += syncEpgSource(src)
        }
        prefs.update {
          putLong("lastTvGuideUpdateTime", System.currentTimeMillis())
          putInt("lastTvGuideUpdateChannelCount", count)
        }
        count
      }
    }
  }

  suspend fun syncEpgSource(source: TvgSourceEntity): Int = withContext(Dispatchers.IO) {
    val currentPrefs = prefs.current
    val nowSec = System.currentTimeMillis() / 1000L
    val (minStop, maxStart) = epgRetentionWindow(nowSec, lowRamDevice, currentPrefs.epgPastDaysToKeep)
    val shiftSec = source.timeOffsetHours * 3600L
    val stream = apiClient.openStream(source.url, currentPrefs.userAgent)
    var channelCount = 0
    var cleared = false
    suspend fun clearOld() {
      if (cleared) return
      cleared = true
      // Huge EPG feeds produced hundreds of thousands of rows; deleting them in one statement
      // held Room's single writer >30 s and crashed the app on slow TVs.
      while (db.epgDao().deleteProgramsBySourceBatch(source.id, EPG_DELETE_CHUNK) > 0) {
        // each batch commits and releases the writer
      }
      db.epgDao().deleteTvgChannelsBySource(source.id)
    }
    stream.use {
      // Parse straight into Room in small batches: never materialize a full XMLTV feed in memory.
      XmltvParser.parseStreaming(
        rawInputStream = it,
        minStopEpochSeconds = minStop,
        maxStartEpochSeconds = maxStart,
        storeDescriptions = currentPrefs.shouldStoreProgramDescriptions,
        onChannels = { batch ->
          clearOld()
          channelCount += batch.size
          db.epgDao().insertTvgChannels(
            batch.map { c ->
              TvgChannelEntity(
                tvgSourceId = source.id,
                xmltvChannelId = c.xmltvId,
                displayName = c.displayName,
                iconUrl = c.iconUrl,
              )
            },
          )
        },
        onPrograms = { batch ->
          clearOld()
          db.epgDao().insertPrograms(
            batch.map { p ->
              TvgProgramEntity(
                tvgSourceId = source.id,
                xmltvChannelId = p.xmltvChannelId,
                startEpochSeconds = p.startEpochSeconds + shiftSec,
                stopEpochSeconds = p.stopEpochSeconds + shiftSec,
                title = p.title,
                description = p.description,
                category = p.category,
              )
            },
          )
        },
      )
    }
    db.epgDao().updateSource(
      source.copy(
        lastUpdateTime = System.currentTimeMillis(),
        channelCount = channelCount,
      ),
    )
    channelCount
  }

  /** Drops EPG rows outside the stored retention window in short batched deletes. */
  suspend fun pruneEpgOutsideRetention() = withContext(Dispatchers.IO) {
    val nowSec = System.currentTimeMillis() / 1000L
    val (minStop, maxStart) = epgRetentionWindow(nowSec, lowRamDevice, prefs.current.epgPastDaysToKeep)
    while (db.epgDao().pruneOldProgramsBatch(minStop, EPG_DELETE_CHUNK) > 0) {
      // each batch commits and releases the writer
    }
    while (db.epgDao().pruneFutureProgramsBatch(maxStart, EPG_DELETE_CHUNK) > 0) {
      // each batch commits and releases the writer
    }
    checkpointWal()
  }

  private suspend fun cinemetaImdb(titles: List<String>, year: String, type: String): String? {
    val candidates = titles.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (candidates.isEmpty()) return null
    StremioClient.init(context)
    return runCatching { StremioClient.resolveImdbId(candidates, year, type) }.getOrNull()
  }

  private suspend fun cinemetaSynopsisById(imdbId: String, title: String, year: String, type: String): String {
    val meta = StremioMeta(imdbId = imdbId, name = title, year = year, type = type, poster = "")
    return runCatching { StremioClient.details(meta).plot }.getOrDefault("")
  }

  /** Fallback synopsis for providers that leave Xtream plot/description empty (new releases). */
  private suspend fun cinemetaSynopsis(titles: List<String>, year: String, type: String): String {
    val imdb = cinemetaImdb(titles, year, type) ?: return ""
    return cinemetaSynopsisById(imdb, titles.firstOrNull().orEmpty(), year, type)
  }

  /** Fetches Xtream get_vod_info on demand and caches synopsis/metadata in the movies row. */
  suspend fun loadMovieDetails(movie: MovieEntity): MovieEntity = withContext(Dispatchers.IO) {
    val needsInfo = movie.plot.isBlank() || movie.genre.isBlank() || movie.year.isBlank() || movie.durationMinutes <= 0
    if (!needsInfo || movie.xcId <= 0L || !movieDetailsAttempted.add(movie.id)) return@withContext movie
    val playlist = db.playlistDao().getById(movie.playlistId) ?: return@withContext movie
    if (playlist.playlistType != "XTREAM") return@withContext movie
    val info = runCatching {
      apiClient.fetchVodInfo(
        playlist.xtreamServer,
        playlist.xtreamUsername,
        playlist.xtreamPassword,
        movie.xcId,
        prefs.current.userAgent,
      )
    }.getOrNull() ?: return@withContext movie
    val providerPlot = info.plot.ifBlank { movie.plot }
    info.originalTitle.trim().takeIf { it.isNotEmpty() && !it.equals(movie.name.trim(), ignoreCase = true) }
      ?.let { movieOriginalTitles[movie.id] = it }
    val plot = providerPlot.ifBlank {
      cinemetaSynopsis(
        listOf(movie.name, info.title, info.originalTitle),
        info.year.ifBlank { movie.year },
        "movie",
      )
    }
    val enriched = movie.copy(
      plot = plot.take(4000),
      genre = info.genre.ifBlank { movie.genre },
      director = info.director.ifBlank { movie.director },
      cast = info.cast.ifBlank { movie.cast },
      year = info.year.ifBlank { movie.year },
      durationMinutes = if (info.durationMinutes > 0) info.durationMinutes else movie.durationMinutes,
      rating = if (info.rating > 0.0) info.rating else movie.rating,
      trailerUrl = info.trailerUrl.ifBlank { movie.trailerUrl.orEmpty() }.takeIf { it.isNotBlank() },
      image = info.image.ifBlank { movie.image.orEmpty() }.takeIf { it.isNotBlank() } ?: movie.image,
    )
    if (enriched != movie) {
      db.vodDao().updateMovieDetails(
        id = movie.id,
        plot = enriched.plot,
        genre = enriched.genre,
        director = enriched.director,
        cast = enriched.cast,
        year = enriched.year,
        durationMinutes = enriched.durationMinutes,
        rating = enriched.rating,
        trailerUrl = enriched.trailerUrl,
        image = if (enriched.image != movie.image) enriched.image else null,
      )
    }
    enriched
  }

  /** Fetches Xtream get_series_info on demand; fills series metadata and episode synopsis/duration. */
  suspend fun loadSeriesDetails(series: SeriesEntity): SeriesDetails = withContext(Dispatchers.IO) {
    val cached = db.vodDao().getEpisodesForSeriesLight(series.id)
    val needsInfo = series.plot.isBlank() || series.genre.isBlank() || series.cast.isBlank() ||
      cached.isEmpty() || cached.any { it.plot.isBlank() || it.durationMinutes <= 0 }
    if (!needsInfo || series.xcId <= 0L || !seriesDetailsAttempted.add(series.id)) {
      return@withContext SeriesDetails(series, cached)
    }
    val playlist = db.playlistDao().getById(series.playlistId) ?: return@withContext SeriesDetails(series, cached)
    if (playlist.playlistType != "XTREAM") return@withContext SeriesDetails(series, cached)
    val info = runCatching {
      apiClient.fetchSeriesInfo(
        playlist.xtreamServer,
        playlist.xtreamUsername,
        playlist.xtreamPassword,
        series.xcId,
        prefs.current.userAgent,
      )
    }.getOrNull() ?: return@withContext SeriesDetails(series, cached)

    val details = info.info
    val basePlot = details?.plot?.takeIf { it.isNotBlank() }
      ?: details?.description?.takeIf { it.isNotBlank() }
      ?: details?.overview?.takeIf { it.isNotBlank() }
      ?: series.plot
    val seriesYear = xtreamYear(details?.releaseDate?.ifBlank { details.releaseDateSnake.orEmpty() }).ifBlank { series.year }
    var enriched = series.copy(
      plot = basePlot.take(4000),
      genre = details?.genre?.ifBlank { series.genre } ?: series.genre,
      cast = details?.cast?.ifBlank { series.cast } ?: series.cast,
      year = seriesYear,
      rating = details?.rating?.toDoubleOrNull()?.takeIf { it > 0.0 } ?: series.rating,
      image = details?.cover?.ifBlank { series.image.orEmpty() }.orEmpty().takeIf { it.isNotBlank() } ?: series.image,
    )
    var seriesImdb: String? = null
    if (enriched.plot.isBlank()) {
      seriesImdb = cinemetaImdb(listOf(enriched.name), enriched.year.take(4), "series")
      if (seriesImdb != null) {
        enriched = enriched.copy(plot = cinemetaSynopsisById(seriesImdb, enriched.name, enriched.year, "series").take(4000))
      }
    }

    val byKey = cached.associateBy { it.seasonNumber to it.episodeNumber }.toMutableMap()
    info.episodes?.forEach { (seasonKey, epList) ->
      val seasonNum = seasonKey.toIntOrNull() ?: epList.firstOrNull()?.season?.toIntOrNull() ?: 1
      epList.forEach { ep ->
        val ext = ep.containerExtension?.takeIf { it.isNotBlank() } ?: "mp4"
        val epPlot = ep.info?.plot?.takeIf { it.isNotBlank() }
          ?: ep.info?.overview?.takeIf { it.isNotBlank() }
          ?: ep.info?.description?.takeIf { it.isNotBlank() }
          ?: ""
        val duration = xtreamDurationMinutes(ep.info?.durationSecs, ep.info?.duration)
        val title = ep.title.ifBlank { "Episode ${ep.episodeNum}" }
        val url = "${playlist.xtreamServer}/series/${playlist.xtreamUsername}/${playlist.xtreamPassword}/${ep.id}.$ext"
        val key = seasonNum to ep.episodeNum
        val existing = byKey[key]
        if (existing == null) {
          val entity = EpisodeEntity(
            seriesId = series.id,
            seasonNumber = seasonNum,
            episodeNumber = ep.episodeNum,
            title = title,
            url = url,
            plot = epPlot.take(4000),
            durationMinutes = duration,
          )
          val id = db.vodDao().insertEpisode(entity)
          byKey[key] = entity.copy(id = id)
        } else {
          val merged = existing.copy(
            title = title.ifBlank { existing.title },
            url = url,
            plot = epPlot.ifBlank { existing.plot }.take(4000),
            durationMinutes = if (duration > 0) duration else existing.durationMinutes,
          )
          if (merged != existing) {
            db.vodDao().updateEpisode(merged)
            byKey[key] = merged
          }
        }
      }
    }
    if (byKey.values.any { it.plot.isBlank() }) {
      val imdb = seriesImdb ?: cinemetaImdb(listOf(enriched.name), enriched.year.take(4), "series")
      if (imdb != null) {
        val cmEpisodes = runCatching { StremioClient.episodes(imdb) }.getOrDefault(emptyList())
        val bySeasonEpisode = cmEpisodes.associateBy { it.season to it.number }
        for (key in byKey.keys.toList()) {
          val current = byKey[key] ?: continue
          if (current.plot.isNotBlank()) continue
          val synopsis = bySeasonEpisode[key]?.description.orEmpty()
          if (synopsis.isNotBlank()) {
            val updated = current.copy(plot = synopsis.take(4000))
            db.vodDao().updateEpisode(updated)
            byKey[key] = updated
          }
        }
      }
    }
    if (enriched != series) {
      db.vodDao().updateSeriesDetails(
        id = series.id,
        plot = enriched.plot,
        genre = enriched.genre,
        cast = enriched.cast,
        year = enriched.year,
        rating = enriched.rating,
        image = if (enriched.image != series.image) enriched.image else null,
      )
    }
    SeriesDetails(
      series = enriched,
      episodes = byKey.values.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber })),
    )
  }

  suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
    db.channelDao().deleteByPlaylist(playlistId)
    db.channelGroupDao().deleteSyncedByPlaylist(playlistId)
    db.vodDao().deleteMoviesByPlaylist(playlistId)
    db.vodDao().deleteMovieCategoriesByPlaylist(playlistId)
    db.vodDao().deleteSeriesByPlaylist(playlistId)
    db.vodDao().deleteSeriesCategoriesByPlaylist(playlistId)
    db.playlistDao().deleteById(playlistId)
  }

  suspend fun createCustomGroup(name: String): Long = withContext(Dispatchers.IO) {
    val firstPlaylistId = db.playlistDao().getAll().firstOrNull()?.id ?: 0L
    db.channelGroupDao().insert(
      ChannelGroupEntity(
        playlistId = firstPlaylistId,
        name = name.trim(),
        isCustom = true,
        positionInPlaylist = 999,
      ),
    )
  }

  suspend fun copyOrMoveChannels(
    channelIds: Set<Long>,
    targetGroupId: Long,
    move: Boolean,
  ) = withContext(Dispatchers.IO) {
    val all = db.channelDao().getAll().filter { it.id in channelIds }
    all.forEachIndexed { idx, ch ->
      if (move) {
        db.channelDao().update(ch.copy(groupId = targetGroupId, positionInGroup = 1000 + idx))
      } else {
        db.channelDao().insert(ch.copy(id = 0, groupId = targetGroupId, positionInGroup = 1000 + idx))
      }
    }
  }

  suspend fun swapChannelOrder(first: ChannelEntity, second: ChannelEntity) = withContext(Dispatchers.IO) {
    db.channelDao().setPositionInGroup(first.id, second.positionInGroup)
    db.channelDao().setPositionInGroup(second.id, first.positionInGroup)
  }

  suspend fun searchAll(query: String): SearchResults = withContext(Dispatchers.IO) {
    val clean = query.trim()
    if (clean.isEmpty()) return@withContext SearchResults()
    // Search history is best-effort: a busy writer must never make search fail.
    runCatching { db.userActivityDao().insertSearchQuery(SearchQueryEntity(query = clean, time = System.currentTimeMillis())) }
    val minStop = if (prefs.current.showPastProgramsWithoutCatchupOnSearch) 0L else System.currentTimeMillis() / 1000L
    SearchResults(
      channels = db.channelDao().search(clean),
      programs = db.epgDao().searchPrograms(clean, minStop),
      movies = db.vodDao().searchMovies(clean),
      series = db.vodDao().searchSeries(clean),
    )
  }

  suspend fun exportBackupJson(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val root = buildBackupJson()
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(root.toString(2).toByteArray(Charsets.UTF_8))
      } ?: error("Cannot open destination")
    }
  }

  suspend fun restoreBackupJson(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        ?: error("Cannot read backup file")
      applyBackupJson(JSONObject(text))
    }
  }

  fun buildBackupJson(): JSONObject {
    val root = JSONObject()
    val prefsObj = JSONObject()
    prefs.exportPrefsMap().forEach { (k, v) -> prefsObj.put(k, v) }
    root.put("preferences", prefsObj)

    val plArr = JSONArray()
    val plList = kotlinx.coroutines.runBlocking { db.playlistDao().getAll() }
    plList.forEach { pl ->
      plArr.put(
        JSONObject().apply {
          put("name", pl.name)
          put("url", pl.url)
          put("type", pl.playlistType)
          put("xtreamServer", pl.xtreamServer)
          put("xtreamUsername", pl.xtreamUsername)
          put("xtreamPassword", pl.xtreamPassword)
          put("tvgUrl", pl.tvgUrl)
          put("isVodOnly", pl.isVodOnly)
        },
      )
    }
    root.put("playlists", plArr)

    val epgArr = JSONArray()
    val sources = kotlinx.coroutines.runBlocking { db.epgDao().getSources() }
    sources.forEach { src ->
      epgArr.put(
        JSONObject().apply {
          put("name", src.name)
          put("url", src.url)
          put("timeOffsetHours", src.timeOffsetHours)
        },
      )
    }
    root.put("epgSources", epgArr)
    return root
  }

  suspend fun applyBackupJson(root: JSONObject) = withContext(Dispatchers.IO) {
    root.optJSONObject("preferences")?.let { pObj ->
      val map = mutableMapOf<String, Any?>()
      pObj.keys().forEach { key -> map[key] = pObj.get(key) }
      prefs.importPrefsMap(map)
    }
    root.optJSONArray("playlists")?.let { arr ->
      db.playlistDao().deleteAll()
      for (i in 0 until arr.length()) {
        val item = arr.getJSONObject(i)
        val type = item.optString("type", "M3U")
        if (type == "XTREAM") {
          addXtreamPlaylist(
            name = item.optString("name"),
            server = item.optString("xtreamServer"),
            username = item.optString("xtreamUsername"),
            password = item.optString("xtreamPassword"),
            epgUrl = item.optString("tvgUrl"),
          )
        } else if (type == "M3U") {
          addM3uPlaylist(
            name = item.optString("name"),
            urlOrUri = item.optString("url"),
            epgUrl = item.optString("tvgUrl"),
            isLocal = false,
            vodOnly = item.optBoolean("isVodOnly", false),
          )
        }
      }
    }
    root.optJSONArray("epgSources")?.let { arr ->
      for (i in 0 until arr.length()) {
        val item = arr.getJSONObject(i)
        addEpgSource(
          name = item.optString("name"),
          url = item.optString("url"),
          offsetHours = item.optInt("timeOffsetHours", 0),
        )
      }
    }
    Unit
  }

  fun rewriteUdpProxy(url: String, udpProxy: String): String {
    val cleanProxy = udpProxy.trim()
    if (cleanProxy.isBlank()) return url
    return if (url.startsWith("udp://@", true) || url.startsWith("rtp://@", true)) {
      val scheme = url.substringBefore("://@").lowercase()
      val addr = url.substringAfter("://@")
      "http://$cleanProxy/$scheme/$addr"
    } else {
      url
    }
  }

  suspend fun getAutoBackupFolder(): File = withContext(Dispatchers.IO) {
    File(context.filesDir, "backups").apply { mkdirs() }
  }
}

data class SearchResults(
  val channels: List<ChannelEntity> = emptyList(),
  val programs: List<TvgProgramEntity> = emptyList(),
  val movies: List<MovieEntity> = emptyList(),
  val series: List<SeriesEntity> = emptyList(),
)
