package com.example.data.db

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

private const val DB_NAME = "TvPlayer.db"
private const val WAL_SIZE_LIMIT_BYTES = 32L * 1024 * 1024
private const val WAL_CHECKPOINT_THRESHOLD_BYTES = 8L * 1024 * 1024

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
    private val walChecked = AtomicBoolean(false)

    fun getInstance(context: Context): TvPlayerDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          TvPlayerDatabase::class.java,
          DB_NAME,
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .setDriver(androidx.sqlite.driver.bundled.BundledSQLiteDriver())
          // Room's internal scope (invalidation refresh) throws uncaught on writer timeouts and
          // kills the process; log instead. Individual queries still surface errors to callers.
          .setQueryCoroutineContext(
            Dispatchers.IO + CoroutineExceptionHandler { _, error ->
              Log.w("TvPlayerDatabase", "Room background task failed: ${error.message}")
            },
          )
          .addCallback(object : RoomDatabase.Callback() {
            override fun onOpen(connection: androidx.sqlite.SQLiteConnection) {
              runCatching {
                connection.prepare("PRAGMA journal_size_limit = $WAL_SIZE_LIMIT_BYTES").use { it.step() }
              }
              if (!walChecked.compareAndSet(false, true)) return
              val wal = File(context.getDatabasePath(DB_NAME).absolutePath + "-wal")
              val before = wal.takeIf { it.exists() }?.length() ?: 0L
              if (before <= WAL_CHECKPOINT_THRESHOLD_BYTES) return
              val started = System.currentTimeMillis()
              runCatching {
                connection.prepare("PRAGMA wal_checkpoint(TRUNCATE)").use { stmt ->
                  while (stmt.step()) Unit
                }
                Log.i(
                  "TvPlayerDatabase",
                  "WAL checkpoint ${before / 1_048_576} MB -> ${wal.length() / 1_048_576} MB in ${System.currentTimeMillis() - started} ms",
                )
              }.onFailure { Log.w("TvPlayerDatabase", "WAL checkpoint failed: ${it.message}") }
            }
          })
          .build().also { INSTANCE = it }
      }
  }
}
