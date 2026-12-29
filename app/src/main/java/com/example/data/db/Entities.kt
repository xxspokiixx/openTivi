package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val url: String,
  val playlistType: String = "M3U", // M3U | LOCAL | XTREAM
  val xtreamServer: String = "",
  val xtreamUsername: String = "",
  val xtreamPassword: String = "",
  val isVodOnly: Boolean = false,
  val isEnabled: Boolean = true,
  val includeTvChannels: Boolean = true,
  val includeVod: Boolean = true,
  val tvgUrl: String = "",
  val tvgShiftHours: Int = 0,
  val userAgent: String = "",
  val channelCount: Int = 0,
  val movieCount: Int = 0,
  val seriesCount: Int = 0,
  val lastUpdateTime: Long = 0L,
  val lastUpdateSuccess: Boolean = true,
  val position: Int = 0,
)

@Entity(
  tableName = "channel_groups",
  indices = [Index("playlistId")],
)
data class ChannelGroupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long,
  val name: String,
  val customName: String? = null,
  val isCustom: Boolean = false,
  val isVisible: Boolean = true,
  val isBlocked: Boolean = false,
  val sorting: Int = 0, // 0=playlist, 1=name, 2=watchTime, 3=dateAdded, 4=manual
  val positionInPlaylist: Int = 0,
)

@Entity(
  tableName = "channels",
  indices = [Index("playlistId"), Index("groupId"), Index("tvgId")],
)
data class ChannelEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long,
  val groupId: Long,
  val xcId: Long = 0L,
  val name: String,
  val customName: String? = null,
  val url: String,
  val logo: String? = null,
  val tvgId: String? = null,
  val tvgName: String? = null,
  val tvgChNo: Int = 0,
  val tvgShift: Int = 0,
  val catchupType: Int = 0,
  val catchupHours: Int = 0,
  val catchupSource: String? = null,
  val positionInPlaylist: Int = 0,
  val positionInGroup: Int = 0,
  val isVisible: Boolean = true,
  val isBlocked: Boolean = false,
  val isFavorite: Boolean = false,
  val lastTurnOnTime: Long = 0L,
  val watchTimeSeconds: Long = 0L,
  val displayMode: Int = 0,
  val audioOffsetMs: Long = 0L,
  val userTvgId: String? = null,
  val useExternalPlayer: Boolean = false,
  val addedTime: Long = System.currentTimeMillis(),
) {
  val displayName: String
    get() = customName?.takeIf { it.isNotBlank() } ?: name
}

@Entity(tableName = "tvg_sources")
data class TvgSourceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long? = null,
  val name: String,
  val url: String,
  val timeOffsetHours: Int = 0,
  val priority: Int = 0,
  val lastUpdateTime: Long = 0L,
  val channelCount: Int = 0,
  val isPrimary: Boolean = true,
)

@Entity(
  tableName = "tvg_channels",
  indices = [Index("tvgSourceId"), Index("xmltvChannelId")],
)
data class TvgChannelEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val tvgSourceId: Long,
  val xmltvChannelId: String,
  val displayName: String = "",
  val iconUrl: String? = null,
)

@Entity(
  tableName = "tvg_programs",
  indices = [Index("xmltvChannelId"), Index("startEpochSeconds"), Index("stopEpochSeconds")],
)
data class TvgProgramEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val tvgSourceId: Long,
  val xmltvChannelId: String,
  val startEpochSeconds: Long,
  val stopEpochSeconds: Long,
  val title: String,
  @ColumnInfo(name = "program_desc") val description: String = "",
  val category: String = "",
)

@Entity(
  tableName = "movie_categories",
  indices = [Index("playlistId")],
)
data class MovieCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long,
  val xcId: String = "",
  val name: String,
  val isVisible: Boolean = true,
  val positionInPlaylist: Int = 0,
)

@Entity(
  tableName = "movies",
  indices = [Index("playlistId"), Index("categoryId")],
)
data class MovieEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long,
  val categoryId: Long,
  val xcId: Long = 0L,
  val name: String,
  val url: String,
  val image: String? = null,
  val plot: String = "",
  val genre: String = "",
  val director: String = "",
  val cast: String = "",
  val year: String = "",
  val durationMinutes: Int = 0,
  val rating: Double = 0.0,
  val trailerUrl: String? = null,
  val addedTime: Long = System.currentTimeMillis(),
  val isFavorite: Boolean = false,
  val lastTurnOnTime: Long = 0L,
  val lastPlayedPositionMs: Long = 0L,
  val durationMs: Long = 0L,
)

@Entity(
  tableName = "series_categories",
  indices = [Index("playlistId")],
)
data class SeriesCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long,
  val xcId: String = "",
  val name: String,
  val isVisible: Boolean = true,
  val positionInPlaylist: Int = 0,
)

@Entity(
  tableName = "series",
  indices = [Index("playlistId"), Index("categoryId")],
)
data class SeriesEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val playlistId: Long,
  val categoryId: Long,
  val xcId: Long = 0L,
  val name: String,
  val image: String? = null,
  val plot: String = "",
  val genre: String = "",
  val cast: String = "",
  val year: String = "",
  val rating: Double = 0.0,
  val isFavorite: Boolean = false,
  val lastTurnOnTime: Long = 0L,
  val lastEpisodeId: Long = 0L,
  val addedTime: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "episodes",
  indices = [Index("seriesId")],
)
data class EpisodeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val seriesId: Long,
  val seasonNumber: Int = 1,
  val episodeNumber: Int = 1,
  val title: String,
  val url: String,
  val plot: String = "",
  val durationMinutes: Int = 0,
  val lastPlayedPositionMs: Long = 0L,
  val durationMs: Long = 0L,
)

@Entity(tableName = "recordings")
data class RecordingEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val channelId: Long,
  val channelName: String,
  val programTitle: String,
  val programDesc: String = "",
  val streamUrl: String,
  val filePath: String = "",
  val startSeconds: Long,
  val stopSeconds: Long,
  val status: String = "SCHEDULED", // SCHEDULED | RECORDING | COMPLETED | FAILED | CANCELLED
  val repeatDaily: Boolean = false,
  val lastPlayedPositionMs: Long = 0L,
  val failureReason: String = "",
)

@Entity(tableName = "reminders")
data class ReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val channelId: Long,
  val channelName: String,
  val channelNumber: Int,
  val programStartSeconds: Long,
  val programStopSeconds: Long,
  val programTitle: String,
  val programDesc: String = "",
)

@Entity(tableName = "history_programs")
data class HistoryProgramEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val channelId: Long,
  val channelName: String,
  val channelLogo: String? = null,
  val programTitle: String,
  val programDesc: String = "",
  val programStartSeconds: Long = 0L,
  val programStopSeconds: Long = 0L,
  val lastTurnOnTime: Long = System.currentTimeMillis(),
)

@Entity(tableName = "search_queries")
data class SearchQueryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val query: String,
  val time: Long = System.currentTimeMillis(),
)
