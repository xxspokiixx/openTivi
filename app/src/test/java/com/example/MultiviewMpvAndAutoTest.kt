package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auto.TvAutoBrowseTree
import com.example.data.db.ChannelEntity
import com.example.data.db.ChannelGroupEntity
import com.example.data.prefs.MpvDebandMode
import com.example.data.prefs.MpvPreset
import com.example.data.prefs.MpvShaderPreset
import com.example.data.prefs.PlayerEngine
import com.example.data.prefs.PreferencesRepository
import com.example.player.MpvRxShaders
import com.example.ui.TvPlayerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiviewMpvAndAutoTest {
  private fun settleMultiview() {
    repeat(20) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      Thread.sleep(25)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
  }

  private fun sampleChannel(id: Long, groupId: Long = 10L, fav: Boolean = false, blocked: Boolean = false) =
    ChannelEntity(
      id = id,
      playlistId = 1L,
      groupId = groupId,
      name = "Channel $id",
      url = "https://example.com/live/$id.m3u8",
      tvgChNo = id.toInt(),
      isFavorite = fav,
      isVisible = true,
      isBlocked = blocked,
    )

  @Test
  fun `preferences default to ExoPlayer and apply mpvRx presets cleanly`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val repo = PreferencesRepository(ctx)
    repo.resetAllToDefaults()

    assertEquals(PlayerEngine.EXOPLAYER, repo.current.playerEngine)
    assertEquals(MpvPreset.DEFAULT, repo.current.mpvPreset)
    assertEquals("auto-copy-safe", repo.current.mpvHwDec)

    repo.setString("playerEngine", PlayerEngine.MPVRX.id)
    repo.applyMpvPreset(MpvPreset.VIVID)

    assertEquals(PlayerEngine.MPVRX, repo.current.playerEngine)
    assertEquals(MpvPreset.VIVID, repo.current.mpvPreset)
    assertEquals(24, repo.current.mpvSaturation)
    assertEquals(14, repo.current.mpvContrast)
    assertTrue(repo.current.mpvSharpness > 0.3f)

    repo.resetMpvFilters()
    assertEquals(0, repo.current.mpvSaturation)
    assertEquals(0f, repo.current.mpvSharpness, 0.001f)
  }

  @Test
  fun `mpvRx shaders install GLSL files and compute CPU or GPU deband chains`() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val prefs = PreferencesRepository(ctx).current.copy(
      mpvShaderPreset = MpvShaderPreset.HIGH,
      mpvSharpness = 0.8f,
      mpvDebandMode = MpvDebandMode.GPU,
    )

    val shaderPaths = MpvRxShaders.resolveShaderPaths(ctx, prefs)
    assertTrue(shaderPaths.size >= 3)
    shaderPaths.forEach { path ->
      val f = File(path)
      assertTrue("Expected shader file to exist: $path", f.exists())
      assertTrue(f.readText().contains("//!HOOK"))
    }

    val cpuPrefs = prefs.copy(mpvDebandMode = MpvDebandMode.CPU, mpvDebandThreshold = 48, mpvDebandRange = 16)
    val vf = MpvRxShaders.computeVfChain(cpuPrefs)
    assertTrue(vf.startsWith("gradfun=strength=3.00:radius=16"))
  }

  @Test
  fun `android auto browse tree filters blocked channels and groups`() {
    val groups = listOf(
      ChannelGroupEntity(id = 10L, playlistId = 1L, name = "Sports", isVisible = true, isBlocked = false),
      ChannelGroupEntity(id = 20L, playlistId = 1L, name = "Locked", isVisible = true, isBlocked = true),
    )
    val channels = listOf(
      sampleChannel(1L, groupId = 10L, fav = true),
      sampleChannel(2L, groupId = 10L, fav = false),
      sampleChannel(3L, groupId = 20L, fav = true), // blocked group -> excluded
      sampleChannel(4L, groupId = 10L, fav = false, blocked = true), // blocked channel -> excluded
    )

    val rootChildren = TvAutoBrowseTree.buildChildrenForParent(TvAutoBrowseTree.ROOT_ID, channels, groups)
    assertEquals(3, rootChildren.size)

    val favChildren = TvAutoBrowseTree.buildChildrenForParent(TvAutoBrowseTree.CAT_FAVORITES, channels, groups)
    assertEquals(listOf("channel_1"), favChildren.map { it.mediaId })

    val allChildren = TvAutoBrowseTree.buildChildrenForParent(TvAutoBrowseTree.CAT_ALL_CHANNELS, channels, groups)
    assertEquals(listOf("channel_1", "channel_2"), allChildren.map { it.mediaId })

    val groupItems = TvAutoBrowseTree.buildChildrenForParent(TvAutoBrowseTree.CAT_GROUPS, channels, groups)
    assertEquals(listOf("group_10"), groupItems.map { it.mediaId })
  }

  @Test
  fun `multiview supports up to 4 simultaneous screens with enlarge and removal`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TvPlayerViewModel(app)
    val collectScope = CoroutineScope(Dispatchers.Main.immediate)
    val collectJob = collectScope.launch { vm.uiState.collect {} }
    val ch1 = sampleChannel(1L)
    val ch2 = sampleChannel(2L)
    val ch3 = sampleChannel(3L)
    val ch4 = sampleChannel(4L)
    val ch5 = sampleChannel(5L)

    vm.playChannel(ch1, goFullscreen = true)
    settleMultiview()
    vm.startMultiview(ch2)
    settleMultiview()
    assertTrue(vm.uiState.value.session.isMultiview)
    assertEquals(listOf(1L, 2L), vm.uiState.value.session.multiviewChannelIds)

    vm.addMultiviewScreen(ch3)
    vm.addMultiviewScreen(ch4)
    vm.addMultiviewScreen(ch5) // capped at 4
    settleMultiview()
    assertEquals(listOf(1L, 2L, 3L, 4L), vm.uiState.value.session.multiviewChannelIds)

    vm.toggleEnlargeMultiviewSlot(2)
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    assertEquals(2, vm.uiState.value.session.enlargedMultiviewSlot)

    vm.selectMultiviewSlot(1)
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    assertEquals(1, vm.uiState.value.session.activeMultiviewSlot)

    vm.changeMultiviewSlotChannel(3, ch5)
    settleMultiview()
    assertEquals(listOf(1L, 2L, 3L, 5L), vm.uiState.value.session.multiviewChannelIds)

    vm.removeMultiviewScreen(2)
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    assertEquals(listOf(1L, 2L, 5L), vm.uiState.value.session.multiviewChannelIds)
    assertNull(vm.uiState.value.session.enlargedMultiviewSlot)

    vm.exitMultiview()
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    assertFalse(vm.uiState.value.session.isMultiview)
    assertTrue(vm.uiState.value.session.multiviewChannelIds.isEmpty())
    collectJob.cancel()
    vm.playerController.releaseAll()
  }
}
