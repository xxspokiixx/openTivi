package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.asExecutor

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
  version = 3,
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
    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        for (column in listOf("url", "logo", "name", "customName", "tvgId", "tvgName", "catchupSource", "userTvgId")) {
          db.execSQL("UPDATE channels SET $column = substr($column, 1, 2048) WHERE length($column) > 2048")
        }
      }

      override fun migrate(connection: androidx.sqlite.SQLiteConnection) {
        for (column in listOf("url", "logo", "name", "customName", "tvgId", "tvgName", "catchupSource", "userTvgId")) {
          connection.prepare("UPDATE channels SET $column = substr($column, 1, 2048) WHERE length($column) > 2048").use { it.step() }
        }
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE recordings ADD COLUMN failureReason TEXT NOT NULL DEFAULT ''")
      }

      override fun migrate(connection: androidx.sqlite.SQLiteConnection) {
        connection.prepare("ALTER TABLE recordings ADD COLUMN failureReason TEXT NOT NULL DEFAULT ''").use { it.step() }
      }
    }

    @Volatile
    private var INSTANCE: TvPlayerDatabase? = null

    fun getInstance(context: Context): TvPlayerDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          TvPlayerDatabase::class.java,
          "TvPlayer.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .setDriver(androidx.sqlite.driver.bundled.BundledSQLiteDriver())
          .setQueryExecutor(kotlinx.coroutines.Dispatchers.IO.asExecutor())
          .build().also { INSTANCE = it }
      }
  }
}
