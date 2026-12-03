package com.greatest.player.core

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.greatest.player.core.data.db.Migrations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Proves the additive migration chain preserves user data (favorites and playback
 * positions survive v3 -> v7). Uses the real Migration objects against a database
 * created with the exact v3 schema; MigrationTestHelper's driver path check is
 * incompatible with Room 2.8 on Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Robolectric 4.16 tops out at API 36; compileSdk is 37.
class MigrationsTest {

    private val dbName = "greatest-migration-test.db"

    private fun openV3Database(context: Context): SupportSQLiteDatabase {
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Exact v3 schema (core/src/test/assets/schemas/.../3.json).
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`name` TEXT NOT NULL, `url` TEXT NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `channels` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`playlistId` INTEGER NOT NULL, `name` TEXT NOT NULL, `url` TEXT NOT NULL, " +
                            "`logo` TEXT, `groupName` TEXT, `tvgId` TEXT, `isFavorite` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_channels_playlistId` ON `channels` (`playlistId`)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `epg` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`playlistId` INTEGER NOT NULL, `tvgId` TEXT NOT NULL, `start` INTEGER NOT NULL, " +
                            "`stop` INTEGER, `title` TEXT NOT NULL, `desc` TEXT)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `playback_positions` (`channelId` INTEGER NOT NULL, " +
                            "`positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, " +
                            "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`channelId`))"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        return factory.create(config).writableDatabase
    }

    @Test
    fun migrate3To7_preservesFavoritesAndPositions() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
        openV3Database(context).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, url) VALUES (1, 'Test', 'http://p')")
            db.execSQL(
                "INSERT INTO channels (id, playlistId, name, url, isFavorite) " +
                    "VALUES (10, 1, 'Chan', 'http://c10', 1)"
            )
            db.execSQL(
                "INSERT INTO playback_positions (channelId, positionMs, durationMs, updatedAt) " +
                    "VALUES (10, 60000, 120000, 1)"
            )
        }

        openV3Database(context).use { db ->
            Migrations.MIGRATION_3_4.migrate(db)
            Migrations.MIGRATION_4_5.migrate(db)
            Migrations.MIGRATION_5_6.migrate(db)
            Migrations.MIGRATION_6_7.migrate(db)
            Migrations.MIGRATION_7_8.migrate(db)
            Migrations.MIGRATION_8_9.migrate(db)

            db.query("SELECT isFavorite FROM channels WHERE id = 10").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
            db.query("SELECT positionMs FROM playback_positions WHERE channelId = 10").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(60000, cursor.getLong(0))
            }
            // New v4+ tables exist and are empty.
            listOf("channel_health", "engine_overrides", "recordings", "playback_stats").forEach { table ->
                db.query("SELECT COUNT(*) FROM `$table`").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("table $table", 0, cursor.getInt(0))
                }
            }
            // v8 catch-up columns exist on pre-v8 rows as null (no capability yet).
            db.query("SELECT catchupSource, catchupDays FROM channels WHERE id = 10").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
                assertTrue(cursor.isNull(1))
            }
            // v9 VOD cache table exists and is empty.
            db.query("SELECT COUNT(*) FROM `vod_items`").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
        }
    }
}
