package com.greatest.player.core

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.greatest.player.core.backup.BackupCodec
import com.greatest.player.core.backup.BackupData
import com.greatest.player.core.backup.BackupManager
import com.greatest.player.core.backup.BackupPlaylist
import com.greatest.player.core.data.db.GreatestDatabase
import com.greatest.player.core.data.db.PlaylistEntity
import com.greatest.player.core.data.network.PlaylistFetcher
import com.greatest.player.core.data.network.XtreamClient
import com.greatest.player.core.playlists.PlaylistRepository
import com.greatest.player.core.playlists.PlaylistWizard
import com.greatest.player.core.playlists.WizardInput
import com.greatest.player.core.playlists.WizardType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5VerifierProbeTest {

    private fun fixture(): Triple<Context, GreatestDatabase, PlaylistRepository> {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, GreatestDatabase::class.java)
            .allowMainThreadQueries().build()
        val fetcher = PlaylistFetcher(OkHttpClient())
        val repo = PlaylistRepository(
            ctx, db, db.playlistDao(), db.channelDao(), db.epgDao(),
            db.channelHealthDao(), db.engineOverrideDao(), fetcher, XtreamClient(fetcher),
        )
        return Triple(ctx, db, repo)
    }

    @Test
    fun `local content wins over a stale url`() = runBlocking {
        val (_, db, repo) = fixture()
        val result = PlaylistWizard.submit(
            repo,
            WizardInput(
                type = WizardType.M3U,
                url = "http://127.0.0.1:9/stale.m3u",
                localContent = "#EXTM3U\n#EXTINF:-1,Local\nhttp://local/ch",
            ),
        )
        assertTrue(result.isSuccess)
        val playlist = db.playlistDao().observeAll().first().single()
        assertEquals("local://Playlist", playlist.url)
        assertEquals(1, db.channelDao().byPlaylist(playlist.id).size)
    }

    @Test
    fun `import merges and keeps data absent from the backup`() = runBlocking {
        val (ctx, db, repo) = fixture()
        db.playlistDao().insert(PlaylistEntity(name = "Keep", url = "http://127.0.0.1:9/keep.m3u8"))
        ctx.getSharedPreferences("sync", Context.MODE_PRIVATE)
            .edit().putString("url", "http://sync").commit()
        val server = MockWebServer().apply {
            start()
            enqueue(MockResponse().setBody("#EXTM3U\n#EXTINF:-1,Fresh\nhttp://ch"))
        }
        val json = BackupCodec.encode(
            BackupData(
                playlists = listOf(
                    BackupPlaylist("Fresh", server.url("/fresh.m3u8").toString(), "m3u"),
                ),
                favorites = emptyList(),
                prefs = mapOf("greatest" to mapOf("autostart_enabled" to "b:true")),
            ),
        )
        val message = BackupManager(ctx, db, repo).import(json).getOrThrow()
        assertTrue(message.contains("1 playlists"))
        assertEquals(2, db.playlistDao().observeAll().first().size)
        assertEquals(
            "http://sync",
            ctx.getSharedPreferences("sync", Context.MODE_PRIVATE).getString("url", null),
        )
        assertTrue(
            ctx.getSharedPreferences("greatest", Context.MODE_PRIVATE)
                .getBoolean("autostart_enabled", false),
        )
        server.shutdown()
    }

    @Test
    fun `local playlist with stored content is restored`() = runBlocking {
        val (ctx, db, repo) = fixture()
        val json = BackupCodec.encode(
            BackupData(
                playlists = listOf(
                    BackupPlaylist(
                        name = "Local",
                        url = "local://Local",
                        kind = "local",
                        content = "#EXTM3U\n#EXTINF:-1,Local\nhttp://local/ch",
                    ),
                ),
                favorites = emptyList(),
                prefs = emptyMap(),
            ),
        )
        val message = BackupManager(ctx, db, repo).import(json).getOrThrow()
        assertTrue(message.contains("1 playlists"))
        val restored = db.playlistDao().observeAll().first().single()
        assertEquals(1, db.channelDao().byPlaylist(restored.id).size)
    }
}
