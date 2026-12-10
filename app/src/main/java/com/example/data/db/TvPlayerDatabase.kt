package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    PlaylistEntity::class,
    ChannelGroupEntity::class,
    ChannelEntity::class,
    TvgSourceEntity::class,
    TvgChannelEntity::class,
    TvgProgramEntity::class,
    MovieCategoryEntity::class,
    MovieEntity::class,
    SeriesCategoryEntity::class,
    SeriesEntity::class,
    EpisodeEntity::class,
    RecordingEntity::class,
    ReminderEntity::class,
    HistoryProgramEntity::class,
    SearchQueryEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class TvPlayerDatabase : RoomDatabase() {
  abstract fun playlistDao(): PlaylistDao
  abstract fun channelGroupDao(): ChannelGroupDao
  abstract fun channelDao(): ChannelDao
  abstract fun epgDao(): EpgDao
  abstract fun vodDao(): VodDao
  abstract fun userActivityDao(): UserActivityDao

  companion object {
    @Volatile
    private var INSTANCE: TvPlayerDatabase? = null

    fun getInstance(context: Context): TvPlayerDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          TvPlayerDatabase::class.java,
          "TvPlayer.db",
        ).build().also { INSTANCE = it }
      }
  }
}
