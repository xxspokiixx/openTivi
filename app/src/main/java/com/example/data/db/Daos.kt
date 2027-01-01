package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

@Dao
interface PlaylistDao {
  @Query("SELECT * FROM playlists ORDER BY position ASC, id ASC")
  fun observeAll(): Flow<List<PlaylistEntity>>

  @Query("SELECT * FROM playlists ORDER BY position ASC, id ASC")
  suspend fun getAll(): List<PlaylistEntity>

  @Query("SELECT * FROM playlists WHERE id = :id")
  suspend fun getById(id: Long): PlaylistEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(playlist: PlaylistEntity): Long

  @Update
  suspend fun update(playlist: PlaylistEntity)

  @Query("DELETE FROM playlists WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM playlists")
  suspend fun deleteAll()
}

@Dao
interface ChannelGroupDao {
  @Query("SELECT * FROM channel_groups ORDER BY positionInPlaylist ASC, id ASC")
  fun observeAll(): Flow<List<ChannelGroupEntity>>

  @Query("SELECT * FROM channel_groups WHERE playlistId = :playlistId ORDER BY positionInPlaylist ASC, id ASC")
  suspend fun getByPlaylist(playlistId: Long): List<ChannelGroupEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(group: ChannelGroupEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(groups: List<ChannelGroupEntity>): List<Long>

  @Update
  suspend fun update(group: ChannelGroupEntity)

  @Query("UPDATE channel_groups SET isVisible = :visible WHERE id = :id")
  suspend fun setVisible(id: Long, visible: Boolean)

  @Query("UPDATE channel_groups SET isBlocked = :blocked WHERE id = :id")
  suspend fun setBlocked(id: Long, blocked: Boolean)

  @Query("UPDATE channel_groups SET customName = :customName WHERE id = :id")
  suspend fun setCustomName(id: Long, customName: String?)

  @Query("UPDATE channel_groups SET sorting = :sorting WHERE id = :id")
  suspend fun setSorting(id: Long, sorting: Int)

  @Query("DELETE FROM channel_groups WHERE playlistId = :playlistId AND isCustom = 0")
  suspend fun deleteSyncedByPlaylist(playlistId: Long)

  @Query("DELETE FROM channel_groups WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ChannelDao {
  @Query("SELECT * FROM channels ORDER BY positionInPlaylist ASC, id ASC")
  fun observeAll(): Flow<List<ChannelEntity>>

  /** Light projection: a full-table read of 8k+ rows exceeds Android's 2 MB CursorWindow. */
  @Query(
    """
    SELECT id, playlistId, groupId, xcId, name, customName,
      substr(url, 1, 512) AS url,
      substr(logo, 1, 256) AS logo,
      substr(tvgId, 1, 128) AS tvgId,
      substr(tvgName, 1, 128) AS tvgName,
      tvgChNo, tvgShift, catchupType, catchupHours,
      substr(catchupSource, 1, 256) AS catchupSource,
      positionInPlaylist, positionInGroup, isVisible, isBlocked, isFavorite,
      lastTurnOnTime, watchTimeSeconds, displayMode, audioOffsetMs,
      substr(userTvgId, 1, 128) AS userTvgId,
      useExternalPlayer, addedTime
    FROM channels ORDER BY positionInPlaylist ASC, id ASC
    """,
  )
  fun observeAllLight(): Flow<List<ChannelEntity>>

  /** Chunked read: even a light projection of 8k+ rows overflows a 2 MB CursorWindow. */
  @Query(
    """
    SELECT id, playlistId, groupId, xcId, name, customName,
      substr(url, 1, 512) AS url,
      substr(logo, 1, 256) AS logo,
      substr(tvgId, 1, 128) AS tvgId,
      substr(tvgName, 1, 128) AS tvgName,
      tvgChNo, tvgShift, catchupType, catchupHours,
      substr(catchupSource, 1, 256) AS catchupSource,
      positionInPlaylist, positionInGroup, isVisible, isBlocked, isFavorite,
      lastTurnOnTime, watchTimeSeconds, displayMode, audioOffsetMs,
      substr(userTvgId, 1, 128) AS userTvgId,
      useExternalPlayer, addedTime
    FROM channels ORDER BY positionInPlaylist ASC, id ASC LIMIT :limit OFFSET :offset
    """,
  )
  fun observeChunk(limit: Int, offset: Int): Flow<List<ChannelEntity>>

  /** Chunked read for one invalidation-tracked reader; avoids 16 parallel Room observers. */
  @Query(
    """
    SELECT id, playlistId, groupId, xcId, name, customName,
      substr(url, 1, 512) AS url,
      substr(logo, 1, 256) AS logo,
      substr(tvgId, 1, 128) AS tvgId,
      substr(tvgName, 1, 128) AS tvgName,
      tvgChNo, tvgShift, catchupType, catchupHours,
      substr(catchupSource, 1, 256) AS catchupSource,
      positionInPlaylist, positionInGroup, isVisible, isBlocked, isFavorite,
      lastTurnOnTime, watchTimeSeconds, displayMode, audioOffsetMs,
      substr(userTvgId, 1, 128) AS userTvgId,
      useExternalPlayer, addedTime
    FROM channels ORDER BY positionInPlaylist ASC, id ASC LIMIT :limit OFFSET :offset
    """,
  )
  suspend fun getChunk(limit: Int, offset: Int): List<ChannelEntity>

  suspend fun getAllLight(): List<ChannelEntity> = buildList {
    for (offset in 0 until 32_000 step 2_000) {
      val chunk = getChunk(2_000, offset)
      addAll(chunk)
      if (chunk.size < 2_000) break
    }
  }

  @Query("SELECT url FROM channels WHERE id = :id")
  suspend fun getUrlById(id: Long): String?

  @Query("SELECT * FROM channels ORDER BY positionInPlaylist ASC, id ASC")
  suspend fun getAll(): List<ChannelEntity>

  @Query("SELECT * FROM channels WHERE id = :id")
  suspend fun getById(id: Long): ChannelEntity?

  @Query("SELECT * FROM channels WHERE groupId = :groupId ORDER BY positionInGroup ASC, positionInPlaylist ASC")
  suspend fun getByGroup(groupId: Long): List<ChannelEntity>

  @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND url LIKE 'titan://%'")
  suspend fun getTitanByPlaylist(playlistId: Long): List<ChannelEntity>

  @Query("SELECT * FROM channels WHERE name LIKE '%' || :query || '%' OR customName LIKE '%' || :query || '%' ORDER BY isFavorite DESC, positionInPlaylist ASC LIMIT 120")
  suspend fun search(query: String): List<ChannelEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(channel: ChannelEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(channels: List<ChannelEntity>): List<Long>

  @Update
  suspend fun update(channel: ChannelEntity)

  @Update
  suspend fun updateAll(channels: List<ChannelEntity>)

  @Query("UPDATE channels SET isFavorite = :favorite WHERE id = :id")
  suspend fun setFavorite(id: Long, favorite: Boolean)

  @Query("UPDATE channels SET isVisible = :visible WHERE id = :id")
  suspend fun setVisible(id: Long, visible: Boolean)

  @Query("UPDATE channels SET isBlocked = :blocked WHERE id = :id")
  suspend fun setBlocked(id: Long, blocked: Boolean)

  @Query("UPDATE channels SET customName = :customName WHERE id = :id")
  suspend fun setCustomName(id: Long, customName: String?)

  @Query("UPDATE channels SET positionInGroup = :pos WHERE id = :id")
  suspend fun setPositionInGroup(id: Long, pos: Int)

  @Query("UPDATE channels SET positionInGroup = positionInPlaylist WHERE groupId = :groupId")
  suspend fun resetGroupPositions(groupId: Long)

  @Query("UPDATE channels SET lastTurnOnTime = :timeMs, watchTimeSeconds = watchTimeSeconds + :deltaSec WHERE id = :id")
  suspend fun recordWatch(id: Long, timeMs: Long, deltaSec: Long)

  @Query("UPDATE channels SET watchTimeSeconds = 0")
  suspend fun resetAllWatchTime()

  @Query("UPDATE channels SET displayMode = :mode WHERE id = :id")
  suspend fun setDisplayMode(id: Long, mode: Int)

  @Query("UPDATE channels SET audioOffsetMs = :offsetMs WHERE id = :id")
  suspend fun setAudioOffset(id: Long, offsetMs: Long)

  @Query("UPDATE channels SET useExternalPlayer = :external WHERE id = :id")
  suspend fun setUseExternalPlayer(id: Long, external: Boolean)

  @Query("UPDATE channels SET userTvgId = :tvgId WHERE id = :id")
  suspend fun setUserTvgId(id: Long, tvgId: String?)

  @Query("DELETE FROM channels WHERE playlistId = :playlistId")
  suspend fun deleteByPlaylist(playlistId: Long)

  @Query("DELETE FROM channels WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface EpgDao {
  @Query("SELECT * FROM tvg_sources ORDER BY priority ASC, id ASC")
  fun observeSources(): Flow<List<TvgSourceEntity>>

  @Query("SELECT * FROM tvg_sources ORDER BY priority ASC, id ASC")
  suspend fun getSources(): List<TvgSourceEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSource(source: TvgSourceEntity): Long

  @Update
  suspend fun updateSource(source: TvgSourceEntity)

  @Query("DELETE FROM tvg_sources WHERE id = :id")
  suspend fun deleteSource(id: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTvgChannels(channels: List<TvgChannelEntity>)

  @Query("SELECT * FROM tvg_channels ORDER BY displayName ASC")
  suspend fun getAllTvgChannels(): List<TvgChannelEntity>

  @Query("SELECT * FROM tvg_channels ORDER BY tvgSourceId ASC, displayName ASC")
  fun observeTvgChannels(): Flow<List<TvgChannelEntity>>

  @Query("DELETE FROM tvg_channels WHERE tvgSourceId = :sourceId")
  suspend fun deleteTvgChannelsBySource(sourceId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPrograms(programs: List<TvgProgramEntity>)

  @Query("DELETE FROM tvg_programs WHERE tvgSourceId = :sourceId")
  suspend fun deleteProgramsBySource(sourceId: Long)

  /** Bounded delete: each call releases Room's single writer instead of holding it for the whole purge. */
  @Query("DELETE FROM tvg_programs WHERE id IN (SELECT id FROM tvg_programs WHERE tvgSourceId = :sourceId LIMIT :limit)")
  suspend fun deleteProgramsBySourceBatch(sourceId: Long, limit: Int): Int

  @Query("DELETE FROM tvg_programs WHERE id IN (SELECT id FROM tvg_programs LIMIT :limit)")
  suspend fun deleteProgramsBatch(limit: Int): Int

  @Query("DELETE FROM tvg_programs WHERE stopEpochSeconds < :cutoffEpochSeconds")
  suspend fun pruneOldPrograms(cutoffEpochSeconds: Long)

  @Query("DELETE FROM tvg_programs WHERE id IN (SELECT id FROM tvg_programs WHERE stopEpochSeconds < :cutoffEpochSeconds LIMIT :limit)")
  suspend fun pruneOldProgramsBatch(cutoffEpochSeconds: Long, limit: Int): Int

  @Query("DELETE FROM tvg_programs WHERE id IN (SELECT id FROM tvg_programs WHERE startEpochSeconds > :cutoffEpochSeconds LIMIT :limit)")
  suspend fun pruneFutureProgramsBatch(cutoffEpochSeconds: Long, limit: Int): Int

  @Query("DELETE FROM tvg_programs")
  suspend fun clearAllPrograms()

  /** Chunked bounded projection: uncapped provider titles can overflow Android's 2 MB CursorWindow. */
  @Query("SELECT id, tvgSourceId, xmltvChannelId, startEpochSeconds, stopEpochSeconds, substr(title, 1, 200) AS title, substr(program_desc, 1, 160) AS program_desc, substr(category, 1, 64) AS category FROM tvg_programs WHERE stopEpochSeconds >= :windowStart AND startEpochSeconds <= :windowEnd ORDER BY startEpochSeconds ASC LIMIT :limit OFFSET :offset")
  suspend fun getProgramsChunk(windowStart: Long, windowEnd: Long, limit: Int, offset: Int): List<TvgProgramEntity>

  /** Keyset page for the EPG window: seeks the startEpochSeconds index (no OFFSET/TEMP B-TREE scan). */
  @Query("SELECT id, tvgSourceId, xmltvChannelId, startEpochSeconds, stopEpochSeconds, substr(title, 1, 200) AS title, substr(program_desc, 1, 160) AS program_desc, substr(category, 1, 64) AS category FROM tvg_programs WHERE stopEpochSeconds >= :windowStart AND startEpochSeconds <= :windowEnd AND startEpochSeconds >= :afterStart AND (startEpochSeconds > :afterStart OR id > :afterId) ORDER BY startEpochSeconds ASC, id ASC LIMIT :limit")
  suspend fun getProgramsChunkAfter(
    windowStart: Long,
    windowEnd: Long,
    afterStart: Long,
    afterId: Long,
    limit: Int,
  ): List<TvgProgramEntity>

  @Query("SELECT * FROM tvg_programs WHERE (title LIKE '%' || :query || '%' OR program_desc LIKE '%' || :query || '%') AND stopEpochSeconds >= :minStop ORDER BY startEpochSeconds ASC LIMIT 100")
  suspend fun searchPrograms(query: String, minStop: Long): List<TvgProgramEntity>
}

@Dao
interface VodDao {
  @Query("SELECT * FROM movie_categories ORDER BY positionInPlaylist ASC, id ASC")
  fun observeMovieCategories(): Flow<List<MovieCategoryEntity>>

  @Query("SELECT * FROM movies ORDER BY addedTime DESC, id ASC")
  fun observeMovies(): Flow<List<MovieEntity>>

  /** Light projections avoid Android's 2 MB CursorWindow limit on large VOD catalogs. */
  @Query(
    """
    SELECT id, playlistId, categoryId, xcId,
      substr(name, 1, 256) AS name,
      substr(url, 1, 512) AS url,
      substr(image, 1, 256) AS image,
      substr(plot, 1, 512) AS plot,
      substr(genre, 1, 128) AS genre,
      substr(director, 1, 128) AS director,
      substr(`cast`, 1, 256) AS `cast`,
      substr(year, 1, 32) AS year,
      durationMinutes, rating,
      substr(trailerUrl, 1, 256) AS trailerUrl,
      addedTime, isFavorite, lastTurnOnTime, lastPlayedPositionMs, durationMs
    FROM movies ORDER BY addedTime DESC, id ASC
    """,
  )
  fun observeMoviesLight(): Flow<List<MovieEntity>>

  @Query("SELECT url FROM movies WHERE id = :id")
  suspend fun getMovieUrlById(id: Long): String?

  @Query("SELECT * FROM series_categories ORDER BY positionInPlaylist ASC, id ASC")
  fun observeSeriesCategories(): Flow<List<SeriesCategoryEntity>>

  @Query("SELECT * FROM series ORDER BY addedTime DESC, id ASC")
  fun observeSeries(): Flow<List<SeriesEntity>>

  @Query(
    """
    SELECT id, playlistId, categoryId, xcId,
      substr(name, 1, 256) AS name,
      substr(image, 1, 256) AS image,
      substr(plot, 1, 512) AS plot,
      substr(genre, 1, 128) AS genre,
      substr(`cast`, 1, 256) AS `cast`,
      substr(year, 1, 32) AS year,
      rating, isFavorite, lastTurnOnTime, lastEpisodeId, addedTime
    FROM series ORDER BY addedTime DESC, id ASC
    """,
  )
  fun observeSeriesLight(): Flow<List<SeriesEntity>>

  @Query("SELECT * FROM episodes WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
  suspend fun getEpisodesForSeries(seriesId: Long): List<EpisodeEntity>

  @Query(
    """
    SELECT id, seriesId, seasonNumber, episodeNumber,
      substr(title, 1, 256) AS title,
      substr(url, 1, 512) AS url,
      substr(plot, 1, 512) AS plot,
      durationMinutes, lastPlayedPositionMs, durationMs
    FROM episodes WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC
    """,
  )
  suspend fun getEpisodesForSeriesLight(seriesId: Long): List<EpisodeEntity>

  @Query("SELECT url FROM episodes WHERE id = :id")
  suspend fun getEpisodeUrlById(id: Long): String?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMovieCategories(list: List<MovieCategoryEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMovies(list: List<MovieEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSeriesCategories(list: List<SeriesCategoryEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSeries(list: List<SeriesEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEpisodes(list: List<EpisodeEntity>): List<Long>

  @Query("UPDATE movies SET plot = :plot, genre = :genre, director = :director, `cast` = :cast, year = :year, durationMinutes = :durationMinutes, rating = :rating, trailerUrl = :trailerUrl, image = COALESCE(:image, image) WHERE id = :id")
  suspend fun updateMovieDetails(
    id: Long,
    plot: String,
    genre: String,
    director: String,
    cast: String,
    year: String,
    durationMinutes: Int,
    rating: Double,
    trailerUrl: String?,
    image: String?,
  )

  @Query("UPDATE series SET plot = :plot, genre = :genre, `cast` = :cast, year = :year, rating = :rating, image = COALESCE(:image, image) WHERE id = :id")
  suspend fun updateSeriesDetails(
    id: Long,
    plot: String,
    genre: String,
    cast: String,
    year: String,
    rating: Double,
    image: String?,
  )

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEpisode(episode: EpisodeEntity): Long

  @Update
  suspend fun updateEpisode(episode: EpisodeEntity)

  @Query("UPDATE movies SET isFavorite = :favorite WHERE id = :id")
  suspend fun setMovieFavorite(id: Long, favorite: Boolean)

  @Query("UPDATE movies SET lastPlayedPositionMs = :posMs, durationMs = :durMs, lastTurnOnTime = :nowMs WHERE id = :id")
  suspend fun updateMovieProgress(id: Long, posMs: Long, durMs: Long, nowMs: Long)

  @Query("UPDATE series SET isFavorite = :favorite WHERE id = :id")
  suspend fun setSeriesFavorite(id: Long, favorite: Boolean)

  @Query("UPDATE episodes SET lastPlayedPositionMs = :posMs, durationMs = :durMs WHERE id = :id")
  suspend fun updateEpisodeProgress(id: Long, posMs: Long, durMs: Long)

  @Query("UPDATE series SET lastEpisodeId = :episodeId, lastTurnOnTime = :nowMs WHERE id = :seriesId")
  suspend fun updateSeriesLastEpisode(seriesId: Long, episodeId: Long, nowMs: Long)

  @Query("SELECT * FROM movies WHERE name LIKE '%' || :query || '%' LIMIT 60")
  suspend fun searchMovies(query: String): List<MovieEntity>

  @Query("SELECT * FROM series WHERE name LIKE '%' || :query || '%' LIMIT 60")
  suspend fun searchSeries(query: String): List<SeriesEntity>

  @Query("DELETE FROM movies WHERE playlistId = :playlistId")
  suspend fun deleteMoviesByPlaylist(playlistId: Long)

  @Query("DELETE FROM movie_categories WHERE playlistId = :playlistId")
  suspend fun deleteMovieCategoriesByPlaylist(playlistId: Long)

  @Query("DELETE FROM series WHERE playlistId = :playlistId")
  suspend fun deleteSeriesByPlaylist(playlistId: Long)

  @Query("DELETE FROM series_categories WHERE playlistId = :playlistId")
  suspend fun deleteSeriesCategoriesByPlaylist(playlistId: Long)
}

@Dao
interface UserActivityDao {
  @Query("SELECT * FROM recordings ORDER BY startSeconds DESC")
  fun observeRecordings(): Flow<List<RecordingEntity>>

  @Query("SELECT * FROM recordings WHERE id = :id")
  suspend fun getRecording(id: Long): RecordingEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecording(rec: RecordingEntity): Long

  @Update
  suspend fun updateRecording(rec: RecordingEntity)

  @Query("UPDATE recordings SET status = :status, filePath = :path WHERE id = :id")
  suspend fun updateRecordingStatus(id: Long, status: String, path: String)

  @Query("UPDATE recordings SET lastPlayedPositionMs = :posMs WHERE id = :id")
  suspend fun updateRecordingProgress(id: Long, posMs: Long)

  @Query("DELETE FROM recordings WHERE id = :id")
  suspend fun deleteRecording(id: Long)

  @Query("SELECT * FROM reminders ORDER BY programStartSeconds ASC")
  fun observeReminders(): Flow<List<ReminderEntity>>

  @Query("SELECT * FROM reminders WHERE id = :id")
  suspend fun getReminder(id: Long): ReminderEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReminder(reminder: ReminderEntity): Long

  @Query("DELETE FROM reminders WHERE id = :id")
  suspend fun deleteReminder(id: Long)

  @Query("SELECT * FROM history_programs ORDER BY lastTurnOnTime DESC LIMIT 100")
  fun observeHistory(): Flow<List<HistoryProgramEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHistory(entry: HistoryProgramEntity): Long

  @Query("DELETE FROM history_programs WHERE id = :id")
  suspend fun deleteHistoryItem(id: Long)

  @Query("DELETE FROM history_programs")
  suspend fun clearHistory()

  @Query("SELECT * FROM search_queries ORDER BY time DESC LIMIT 20")
  fun observeSearchQueries(): Flow<List<SearchQueryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSearchQuery(query: SearchQueryEntity): Long

  @Query("DELETE FROM search_queries WHERE query = :query")
  suspend fun deleteSearchQueryByText(query: String)

  @Query("DELETE FROM search_queries")
  suspend fun clearSearchQueries()
}
