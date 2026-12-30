package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.TvgProgramEntity
import com.example.data.db.TvPlayerDatabase
import com.example.data.repo.EPG_CHUNK_SIZE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EpgCursorWindowTest {
  @Test
  fun `epg chunk truncates oversized provider fields`() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(
      ApplicationProvider.getApplicationContext<Context>(), TvPlayerDatabase::class.java,
    ).allowMainThreadQueries().build()
    val big = "X".repeat(10_000)
    db.epgDao().insertPrograms(
      listOf(
        TvgProgramEntity(
          tvgSourceId = 1L, xmltvChannelId = "ch1",
          startEpochSeconds = 100L, stopEpochSeconds = 200L,
          title = big, description = big, category = big,
        ),
      ),
    )
    val row = db.epgDao().getProgramsChunk(0L, 1_000L, EPG_CHUNK_SIZE, 0).single()
    assertEquals(200, row.title.length)
    assertEquals(160, row.description.length)
    assertEquals(64, row.category.length)
    // Worst-case UTF-16 row bytes must stay below Android's 2 MB CursorWindow.
    assertTrue(EPG_CHUNK_SIZE * ((200 + 160 + 64) * 2 + 48) < 2 * 1024 * 1024)
    // Keyset pagination visits every row once even when several share a start time.
    db.epgDao().insertPrograms(
      (0L..5L).map { idx ->
        TvgProgramEntity(
          tvgSourceId = 1L, xmltvChannelId = "ch1",
          startEpochSeconds = 300L, stopEpochSeconds = 400L, title = "t$idx",
        )
      },
    )
    val first = db.epgDao().getProgramsChunkAfter(0L, 1_000L, Long.MIN_VALUE, Long.MIN_VALUE, 3)
    assertEquals(3, first.size)
    val next = db.epgDao().getProgramsChunkAfter(
      0L, 1_000L, first.last().startEpochSeconds, first.last().id, 10,
    )
    assertEquals(4, next.size)
    assertEquals(7, (first + next).map { it.id }.distinct().size)
    db.close()
  }
}
