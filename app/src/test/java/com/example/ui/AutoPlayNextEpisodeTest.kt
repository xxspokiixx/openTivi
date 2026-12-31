package com.example.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import com.example.data.db.EpisodeEntity
import com.example.data.db.SeriesEntity
import com.example.data.db.TvPlayerDatabase
import com.example.strorrent.StremioAddon
import com.example.strorrent.StremioEpisode
import com.example.strorrent.StremioMeta
import com.example.strorrent.StremioStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoPlayNextEpisodeTest {

  private fun seedSeries(): Triple<TvPlayerViewModel, SeriesEntity, List<EpisodeEntity>> {
    return runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val db = TvPlayerDatabase.getInstance(app)
      val series = SeriesEntity(playlistId = 1L, categoryId = 1L, name = "Test Series")
      val seriesId = db.vodDao().insertSeries(listOf(series)).single()
      val episodes = listOf(
        EpisodeEntity(seriesId = seriesId, episodeNumber = 1, title = "One", url = "http://test/1.m3u8"),
        EpisodeEntity(seriesId = seriesId, episodeNumber = 2, title = "Two", url = "http://test/2.m3u8"),
        EpisodeEntity(seriesId = seriesId, episodeNumber = 3, title = "Three", url = "http://test/3.m3u8"),
      )
      val ids = db.vodDao().insertEpisodes(episodes)
      Triple(
        TvPlayerViewModel(app),
        series.copy(id = seriesId),
        episodes.mapIndexed { i, ep -> ep.copy(id = ids[i]) },
      )
    }
  }

  private fun settle() {
    repeat(20) {
      ShadowLooper.idleMainLooper()
      Thread.sleep(25)
    }
    ShadowLooper.idleMainLooper()
  }

  @Test
  fun `shows auto advances to next episode and returns to catalog after last`() {
    val (vm, series, episodes) = seedSeries()
    val collectJob = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect {} }

    vm.playEpisode(series, episodes[0], resume = false)
    settle()
    vm.playerController.notifyPlaybackEnded()
    settle()
    assertEquals(episodes[1].id, vm.uiState.value.session.currentEpisodeId)
    assertTrue(vm.uiState.value.session.isVodFullscreen)

    vm.playerController.notifyPlaybackEnded()
    settle()
    assertEquals(episodes[2].id, vm.uiState.value.session.currentEpisodeId)

    vm.playerController.notifyPlaybackEnded()
    settle()
    assertEquals(-1L, vm.uiState.value.session.currentEpisodeId)
    assertEquals(-1L, vm.uiState.value.session.currentSeriesId)
    assertFalse(vm.uiState.value.session.isVodFullscreen)
    assertFalse(vm.uiState.value.session.isFullscreen)
    collectJob.cancel()
  }

  @Test
  fun `autoplay preference off keeps the current episode on ended`() {
    val (vm, series, episodes) = seedSeries()
    val collectJob = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect {} }
    vm.prefsRepo.setBoolean("autoPlayNextEpisode", false)

    vm.playEpisode(series, episodes[0], resume = false)
    settle()
    vm.playerController.notifyPlaybackEnded()
    settle()
    assertEquals(episodes[0].id, vm.uiState.value.session.currentEpisodeId)
    assertTrue(vm.uiState.value.session.isVodFullscreen)
    collectJob.cancel()
  }

  @Test
  fun `nextEpisodeIndex resolves next and last for xugar episode lists`() {
    val episodes = listOf("E1", "E2", "E3")
    assertEquals(1, nextEpisodeIndex(episodes, 0))
    assertEquals(2, nextEpisodeIndex(episodes, 1))
    assertNull(nextEpisodeIndex(episodes, 2))
  }

  @Test
  fun `skipIntro marks intro skipped while staying on the same episode`() {
    val (vm, series, episodes) = seedSeries()
    val collectJob = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect {} }

    vm.playEpisode(series, episodes[0], resume = false)
    settle()
    assertEquals(90_000L, vm.uiState.value.session.introEndMs)
    assertFalse(vm.uiState.value.session.introSkipped)

    vm.skipIntro()
    settle()
    assertTrue(vm.uiState.value.session.introSkipped)
    assertEquals(episodes[0].id, vm.uiState.value.session.currentEpisodeId)

    vm.exitVodPlayback()
    settle()
    assertEquals(0L, vm.uiState.value.session.introEndMs)
    assertFalse(vm.uiState.value.session.introSkipped)
    collectJob.cancel()
  }

  @Test
  fun `strorrent next stream prefers same addon and binge group`() {
    val otherAddon = StremioStream("720p", "other addon", "h0", 0, "http://test/0", emptyList(), "grp", StremioAddon.SPANISH_STREAMS)
    val sameAddonOtherGroup = StremioStream("720p", "same addon", "h1", 0, "http://test/1", emptyList(), "other", StremioAddon.TORRENTIO)
    val sameGroup = StremioStream("720p", "same group", "h2", 0, "http://test/2", emptyList(), "grp", StremioAddon.TORRENTIO)
    val streams = listOf(otherAddon, sameAddonOtherGroup, sameGroup)

    assertEquals("h2", selectNextStream(streams, StremioAddon.TORRENTIO, "grp")?.infoHash)
    assertEquals("h1", selectNextStream(streams, StremioAddon.TORRENTIO, "")?.infoHash)
    assertEquals("h0", selectNextStream(streams, StremioAddon.REAL_DEBRID, "grp")?.infoHash)
    assertNull(selectNextStream(emptyList(), StremioAddon.TORRENTIO, "grp"))
  }

  @Test
  fun `hasNextEpisode tracks last episode and skip works when autoplay is off`() {
    val (vm, series, episodes) = seedSeries()
    val collectJob = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect {} }
    vm.prefsRepo.setBoolean("autoPlayNextEpisode", false)

    vm.playEpisode(series, episodes[0], resume = false)
    settle()
    assertTrue(vm.uiState.value.session.hasNextEpisode)

    vm.skipToNextEpisode()
    settle()
    assertEquals(episodes[1].id, vm.uiState.value.session.currentEpisodeId)

    vm.playEpisode(series, episodes[2], resume = false)
    settle()
    assertFalse(vm.uiState.value.session.hasNextEpisode)
    collectJob.cancel()
  }

  @Test
  fun `strorrent playback registers series queue with episode title`() {
    val (vm, _, _) = seedSeries()
    val collectJob = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect {} }
    val meta = StremioMeta("tt123", "Test Show", "2024", "series", "")
    val episodes = listOf(
      StremioEpisode("e1", 1, 1, "One"),
      StremioEpisode("e2", 1, 2, "Two"),
    )
    val stream = StremioStream("720p", "torrent", "h1", 0, "http://test/1", emptyList(), "grp", StremioAddon.TORRENTIO)

    vm.playStrorrentStream("http://test/1", meta, episodes, 0, "", "", stream)
    settle()
    assertEquals("Test Show S1E1", vm.uiState.value.session.currentVodTitle)
    assertTrue(vm.uiState.value.session.isVodFullscreen)
    assertTrue(vm.uiState.value.session.hasNextEpisode)

    vm.playStrorrentStream("http://test/2", meta, episodes, 1, "", "", stream)
    settle()
    assertFalse(vm.uiState.value.session.hasNextEpisode)
    collectJob.cancel()
  }
}
