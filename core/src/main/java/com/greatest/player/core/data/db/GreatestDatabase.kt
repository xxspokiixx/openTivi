package com.greatest.player.core.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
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

    @Query("SELECT playlistId, COUNT(*) as count FROM channels GROUP BY playlistId")
    fun observeChannelCounts(): Flow<List<PlaylistChannelCount>>

    @Insert
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteForPlaylist(playlistId: Long)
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
    entities = [PlaylistEntity::class, ChannelEntity::class, EpgEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class GreatestDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun channelDao(): ChannelDao
    abstract fun epgDao(): EpgDao
}
