package com.greatest.player.core.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
)

@Entity(tableName = "channels", indices = [androidx.room.Index("playlistId")])
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val name: String,
    val url: String,
    val logo: String? = null,
    val groupName: String? = null,
    val tvgId: String? = null,
    val isFavorite: Boolean = false,
    val catchupSource: String? = null,
    val catchupDays: Int? = null,
)

@Entity(
    tableName = "epg",
    indices = [androidx.room.Index("playlistId"), androidx.room.Index("tvgId")],
)
data class EpgEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val tvgId: String,
    val start: Long,
    val stop: Long?,
    val title: String,
    val desc: String? = null,
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY id")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY id LIMIT 1")
    suspend fun first(): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun byId(id: Long): PlaylistEntity?

    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}

/** Channel count per playlist for the manager screen. */
data class PlaylistChannelCount(val playlistId: Long, val count: Int)

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY name COLLATE NOCASE")
    fun observeForPlaylist(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY name COLLATE NOCASE")
    suspend fun byPlaylist(playlistId: Long): List<ChannelEntity>

    @Query("SELECT playlistId, COUNT(*) as count FROM channels GROUP BY playlistId")
    fun observeChannelCounts(): Flow<List<PlaylistChannelCount>>

    @Query("UPDATE channels SET isFavorite = :favorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, favorite: Boolean)

    @Query("SELECT * FROM channels ORDER BY name COLLATE NOCASE")
    suspend fun all(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE url = :url LIMIT 1")
    suspend fun byUrl(url: String): ChannelEntity?

    @Insert
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteForPlaylist(playlistId: Long)
}

@Entity(tableName = "playback_positions")
data class PlaybackPositionEntity(
    @PrimaryKey val channelId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

@Dao
interface PlaybackDao {
    @Query("SELECT * FROM playback_positions WHERE channelId = :channelId")
    suspend fun byChannel(channelId: Long): PlaybackPositionEntity?

    @Query(
        "SELECT p.* FROM playback_positions p INNER JOIN channels c ON c.id = p.channelId " +
            "WHERE c.playlistId = :playlistId"
    )
    fun observeForPlaylist(playlistId: Long): Flow<List<PlaybackPositionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(position: PlaybackPositionEntity)

    @Query("SELECT * FROM playback_positions")
    suspend fun all(): List<PlaybackPositionEntity>
}

/** Probe result for one channel (S1 v0.2): status ok/dead/timeout/error + latency. */
@Entity(tableName = "channel_health")
data class ChannelHealthEntity(
    @PrimaryKey val channelId: Long,
    val status: String,
    val latencyMs: Int? = null,
    val checkedAt: Long,
)

@Dao
interface ChannelHealthDao {
    @Query(
        "SELECT ch.* FROM channel_health ch INNER JOIN channels c ON c.id = ch.channelId " +
            "WHERE c.playlistId = :playlistId"
    )
    fun observeForPlaylist(playlistId: Long): Flow<List<ChannelHealthEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(results: List<ChannelHealthEntity>)

    @Query(
        "DELETE FROM channel_health WHERE channelId IN " +
            "(SELECT id FROM channels WHERE playlistId = :playlistId)"
    )
    suspend fun deleteForPlaylist(playlistId: Long)
}

/** Per-channel forced playback engine (S2 v0.2); engine stored as PlaybackEngineId name. */
@Entity(tableName = "engine_overrides")
data class EngineOverrideEntity(
    @PrimaryKey val channelId: Long,
    val engine: String,
)

@Dao
interface EngineOverrideDao {
    @Query("SELECT * FROM engine_overrides WHERE channelId = :channelId")
    suspend fun byChannel(channelId: Long): EngineOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: EngineOverrideEntity)

    @Query("DELETE FROM engine_overrides WHERE channelId = :channelId")
    suspend fun deleteForChannel(channelId: Long)

    @Query(
        "DELETE FROM engine_overrides WHERE channelId IN " +
            "(SELECT id FROM channels WHERE playlistId = :playlistId)"
    )
    suspend fun deleteForPlaylist(playlistId: Long)
}

/** A scheduled or running stream recording (S1 v0.3); status constants on RecordingStatus. */
@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val name: String,
    val url: String,
    val startAt: Long,
    val durationMs: Long,
    val status: String,
    val createdAt: Long,
)

object RecordingStatus {
    const val SCHEDULED = "scheduled"
    const val RECORDING = "recording"
    const val DONE = "done"
    const val FAILED = "failed"
    const val CANCELLED = "cancelled"
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY startAt DESC")
    fun observeAll(): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE id = :id")
    suspend fun byId(id: Long): RecordingEntity?

    @Insert
    suspend fun insert(recording: RecordingEntity): Long

    @Query("UPDATE recordings SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteById(id: Long)
}

/** One playback session's counters (S2 v0.3); engine is a PlaybackEngineId name. */
@Entity(tableName = "playback_stats")
data class PlaybackStatsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val engine: String,
    val startedAt: Long,
    val watchDurationMs: Long,
    val bufferingCount: Int,
    val errorCount: Int,
)

/** Stats row joined with the channel display name (null when the channel was deleted). */
data class PlaybackStatsRow(
    @androidx.room.Embedded val stats: PlaybackStatsEntity,
    val channelName: String?,
)

@Dao
interface PlaybackStatsDao {
    @Query(
        "SELECT s.*, c.name AS channelName FROM playback_stats s " +
            "LEFT JOIN channels c ON c.id = s.channelId ORDER BY s.startedAt DESC LIMIT 100"
    )
    fun observeRecent(): Flow<List<PlaybackStatsRow>>

    @Insert
    suspend fun insert(stats: PlaybackStatsEntity)
}

@Dao
interface EpgDao {
    @Query(
        "SELECT * FROM epg WHERE playlistId = :playlistId AND start <= :now " +
            "AND (stop IS NULL OR stop > :now) ORDER BY start"
    )
    fun observeNowForPlaylist(playlistId: Long, now: Long): Flow<List<EpgEntity>>

    @Query(
        "SELECT * FROM epg WHERE playlistId = :playlistId AND start < :windowEnd " +
            "AND (stop IS NULL OR stop > :windowStart) ORDER BY start"
    )
    fun observeForWindow(
        playlistId: Long,
        windowStart: Long,
        windowEnd: Long,
    ): Flow<List<EpgEntity>>

    @Insert
    suspend fun insertAll(programmes: List<EpgEntity>)

    @Query("DELETE FROM epg WHERE playlistId = :playlistId")
    suspend fun deleteForPlaylist(playlistId: Long)
}

@Database(
    entities = [
        PlaylistEntity::class,
        ChannelEntity::class,
        EpgEntity::class,
        PlaybackPositionEntity::class,
        ChannelHealthEntity::class,
        EngineOverrideEntity::class,
        RecordingEntity::class,
        PlaybackStatsEntity::class,
        VodEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
abstract class GreatestDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun channelDao(): ChannelDao
    abstract fun epgDao(): EpgDao
    abstract fun playbackDao(): PlaybackDao
    abstract fun channelHealthDao(): ChannelHealthDao
    abstract fun engineOverrideDao(): EngineOverrideDao
    abstract fun recordingDao(): RecordingDao
    abstract fun playbackStatsDao(): PlaybackStatsDao
    abstract fun vodDao(): VodDao
}

/** Additive migration chain: keeps user data (favorites, positions) across versions. */
object Migrations {
    val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `channel_health` (" +
                    "`channelId` INTEGER NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`latencyMs` INTEGER, " +
                    "`checkedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`channelId`))"
            )
        }
    }

    val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `engine_overrides` (" +
                    "`channelId` INTEGER NOT NULL, " +
                    "`engine` TEXT NOT NULL, " +
                    "PRIMARY KEY(`channelId`))"
            )
        }
    }

    val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `recordings` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`channelId` INTEGER NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`url` TEXT NOT NULL, " +
                    "`startAt` INTEGER NOT NULL, " +
                    "`durationMs` INTEGER NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
        }
    }

    val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `playback_stats` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`channelId` INTEGER NOT NULL, " +
                    "`engine` TEXT NOT NULL, " +
                    "`startedAt` INTEGER NOT NULL, " +
                    "`watchDurationMs` INTEGER NOT NULL, " +
                    "`bufferingCount` INTEGER NOT NULL, " +
                    "`errorCount` INTEGER NOT NULL)"
            )
        }
    }

    /** v8 (S2 v0.4): catch-up capability per channel, additive and nullable. */
    val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `channels` ADD COLUMN `catchupSource` TEXT")
            db.execSQL("ALTER TABLE `channels` ADD COLUMN `catchupDays` INTEGER")
        }
    }

    /** v9 (S1 v0.4-vod): cached Xtream movie/series catalog. */
    val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `vod_items` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`playlistId` INTEGER NOT NULL, " +
                    "`remoteId` INTEGER NOT NULL, " +
                    "`kind` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`year` TEXT, " +
                    "`icon` TEXT, " +
                    "`rating` REAL, " +
                    "`categoryId` TEXT, " +
                    "`categoryName` TEXT, " +
                    "`container` TEXT, " +
                    "`plot` TEXT, " +
                    "`cast` TEXT, " +
                    "`director` TEXT, " +
                    "`genre` TEXT, " +
                    "`backdrops` TEXT, " +
                    "`imdbId` TEXT, " +
                    "`imdbPoster` TEXT, " +
                    "`imdbRating` REAL, " +
                    "`metadataAt` INTEGER)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_items_playlistId_kind` ON `vod_items` (`playlistId`, `kind`)")
        }
    }

    val ALL = arrayOf(
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
    )
}

/** Cached VOD item from an Xtream panel (S1 v0.4-vod). */
@Entity(
    tableName = "vod_items",
    indices = [androidx.room.Index("playlistId"), androidx.room.Index(value = ["playlistId", "kind"])],
)
data class VodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val remoteId: Long,
    val kind: String,
    val title: String,
    val year: String? = null,
    val icon: String? = null,
    val rating: Float? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val container: String? = null,
    val plot: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val genre: String? = null,
    val backdrops: String? = null,
    val imdbId: String? = null,
    val imdbPoster: String? = null,
    val imdbRating: Float? = null,
    val metadataAt: Long? = null,
)

@Dao
interface VodDao {
    @Query("SELECT * FROM vod_items WHERE playlistId = :playlistId AND kind = :kind ORDER BY title COLLATE NOCASE")
    fun observeForPlaylist(playlistId: Long, kind: String): Flow<List<VodEntity>>

    @Query("SELECT DISTINCT categoryName FROM vod_items WHERE playlistId = :playlistId AND kind = :kind AND categoryName IS NOT NULL ORDER BY categoryName")
    fun observeCategories(playlistId: Long, kind: String): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM vod_items WHERE playlistId = :playlistId AND kind = :kind")
    suspend fun count(playlistId: Long, kind: String): Int

    @Query("SELECT * FROM vod_items WHERE playlistId = :playlistId AND kind = :kind AND remoteId = :remoteId LIMIT 1")
    suspend fun byRemoteId(playlistId: Long, kind: String, remoteId: Long): VodEntity?

    @Query("SELECT * FROM vod_items WHERE id = :id")
    suspend fun byId(id: Long): VodEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VodEntity>)

    @Query(
        "UPDATE vod_items SET imdbId = :imdbId, imdbPoster = :imdbPoster, " +
            "imdbRating = :imdbRating, plot = COALESCE(plot, :plot), " +
            "metadataAt = :at WHERE id = :id"
    )
    suspend fun updateMetadata(
        id: Long,
        imdbId: String?,
        imdbPoster: String?,
        imdbRating: Float?,
        plot: String?,
        at: Long,
    )

    @Query("DELETE FROM vod_items WHERE playlistId = :playlistId AND kind = :kind")
    suspend fun deleteForPlaylist(playlistId: Long, kind: String)
}
