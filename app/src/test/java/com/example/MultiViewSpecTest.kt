package com.example

import com.example.data.prefs.MultiViewScreen
import com.example.data.prefs.MultiViewScreenSet
import com.example.data.prefs.MultiViewSpec
import com.example.ui.components.MultiviewLayoutEngine
import com.example.ui.components.TileBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiViewSpecTest {
  @Test fun `hard cap is 9 screens`() {
    assertEquals(9, MultiViewSpec.MAX_SCREENS)
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_ADD_SCREEN, 8, false))
    assertFalse(MultiViewSpec.canExecute(MultiViewSpec.CMD_ADD_SCREEN, 9, false))
  }

  @Test fun `height is exact 16 by 9`() {
    assertEquals(241, MultiViewSpec.heightFor(430))
    assertEquals(1080, MultiViewSpec.heightFor(1920))
    assertEquals(675, MultiViewSpec.heightFor(1200))
  }

  @Test fun `corner width matches C2006 formulas`() {
    // W=2000, m=40px (24dp @ density 1.667): (2000 - 7*40)/4 = 430; 9 screens: (2000-6*40)/5 = 352
    assertEquals(430, MultiViewSpec.cornerWidth(2000, 2, 40))
    assertEquals(430, MultiViewSpec.cornerWidth(2000, 8, 40))
    assertEquals(352, MultiViewSpec.cornerWidth(2000, 9, 40))
    assertEquals(438, MultiViewSpec.cornerWidth(1920, 2, 24))
  }

  @Test fun `grid width matches C2006 formulas`() {
    // 2-4 screens: 2 columns (W - 3m)/2; 5-9 screens: 3 columns (W - 4m)/3
    assertEquals(940, MultiViewSpec.gridWidth(2000, 2, 40))
    assertEquals(940, MultiViewSpec.gridWidth(2000, 4, 40))
    assertEquals(613, MultiViewSpec.gridWidth(2000, 5, 40))
    assertEquals(613, MultiViewSpec.gridWidth(2000, 9, 40))
    assertEquals(924, MultiViewSpec.gridWidth(1920, 3, 24))
    assertEquals(608, MultiViewSpec.gridWidth(1920, 6, 24))
  }

  @Test fun `enlarged width is 30 percent of container`() {
    assertEquals(600, MultiViewSpec.enlargedWidth(2000))
    assertEquals(576, MultiViewSpec.enlargedWidth(1920))
  }

  @Test fun `corner index cycles through 4 corners`() {
    assertEquals(1, MultiViewSpec.nextCorner(0))
    assertEquals(2, MultiViewSpec.nextCorner(1))
    assertEquals(3, MultiViewSpec.nextCorner(2))
    assertEquals(0, MultiViewSpec.nextCorner(3))
  }

  @Test fun `command preconditions mirror m1279`() {
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_KEEP_SOUND_MODE, 1, false))
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_LET_SOUND_FOLLOW, 1, false))
    assertFalse(MultiViewSpec.canExecute(MultiViewSpec.CMD_REMOVE_SCREEN, 1, false))
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_REMOVE_SCREEN, 2, false))
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_ENLARGE_REDUCE, 3, false))
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_MOVE_TO_CORNER, 2, false))
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_MOVE_TO_ANOTHER_CORNER, 2, false))
    assertFalse(MultiViewSpec.canExecute(MultiViewSpec.CMD_MOVE_TO_ANOTHER_CORNER, 3, false))
    assertFalse(MultiViewSpec.canExecute(MultiViewSpec.CMD_RESTORE_LAST, 1, false))
    assertTrue(MultiViewSpec.canExecute(MultiViewSpec.CMD_RESTORE_LAST, 1, true))
    assertFalse(MultiViewSpec.canExecute(MultiViewSpec.CMD_RESTORE_LAST, 2, true))
  }

  @Test fun `JSON round trip preserves all 8 required keys`() {
    val set = MultiViewScreenSet(
      screens = listOf(
        MultiViewScreen(7651L, 2, 1L, 0L, false, false),
        MultiViewScreen(7651L, 2, 1L, 0L, true, true),
      ),
      isCornerLayout = false,
    )
    val json = MultiViewSpec.toJson(set)
    assertTrue(json.contains("\"channelId\":7651"))
    assertTrue(json.contains("\"groupTypeId\":2"))
    assertTrue(json.contains("\"groupPlaylistId\":1"))
    assertTrue(json.contains("\"groupId\":0"))
    assertTrue(json.contains("\"isEnlarged\":true"))
    assertTrue(json.contains("\"isKeepingSound\":true"))
    assertTrue(json.contains("\"isCornerLayout\":false"))
    assertEquals(set, MultiViewSpec.fromJson(json))
  }

  @Test fun `JSON rejects missing required fields`() {
    assertNull(MultiViewSpec.fromJson("{\"screens\":[{\"channelId\":1}],\"isCornerLayout\":false}"))
    assertNull(MultiViewSpec.fromJson("{\"screens\":[]}"))
    assertNull(MultiViewSpec.fromJson("not json"))
  }

  @Test fun `grid 2-screen tiles are exact 16 by 9 and vertically centered`() {
    val a = MultiviewLayoutEngine.bounds(2000, 1200, 2, 0, false, 0, null, 40)
    val b = MultiviewLayoutEngine.bounds(2000, 1200, 2, 1, false, 0, null, 40)
    assertEquals(TileBounds(40, 336, 940, 528), a)
    assertEquals(TileBounds(1020, 336, 940, 528), b)
  }

  @Test fun `grid 5-screen uses 3 columns and 2 rows`() {
    val t0 = MultiviewLayoutEngine.bounds(2000, 1200, 5, 0, false, 0, null, 40)
    val t4 = MultiviewLayoutEngine.bounds(2000, 1200, 5, 4, false, 0, null, 40)
    assertEquals(TileBounds(40, 236, 613, 344), t0)
    assertEquals(TileBounds(693, 620, 613, 344), t4)
  }

  @Test fun `corner layout anchors tile to selected corner`() {
    val main = MultiviewLayoutEngine.bounds(2000, 1200, 2, 0, true, 1, null, 40)
    val pip = MultiviewLayoutEngine.bounds(2000, 1200, 2, 1, true, 1, null, 40)
    assertEquals(TileBounds(0, 0, 2000, 1200), main)
    assertEquals(TileBounds(1530, 40, 430, 241), pip)
    val enlarged = MultiviewLayoutEngine.bounds(2000, 1200, 2, 1, true, 1, 1, 40)
    assertEquals(TileBounds(1360, 40, 600, 337), enlarged)
  }

  @Test fun `corner layout with 9 screens stays within container`() {
    for (i in 0..8) {
      val b = MultiviewLayoutEngine.bounds(2000, 1200, 9, i, true, 0, null, 40)
      assertTrue(b.x >= 0 && b.y >= 0 && b.x + b.width <= 2000 && b.y + b.height <= 1200)
      if (i != 0) assertEquals(MultiViewSpec.heightFor(b.width), b.height)
    }
  }

  @Test fun `JSON parses live captured TiviMate value`() {
    val live = """{"screens":[{"channelId":7651,"groupTypeId":2,"groupPlaylistId":1,"groupId":0,"isEnlarged":false,"isKeepingSound":false},{"channelId":7651,"groupTypeId":2,"groupPlaylistId":1,"groupId":0,"isEnlarged":false,"isKeepingSound":false}],"isCornerLayout":false}"""
    val set = MultiViewSpec.fromJson(live)!!
    assertEquals(2, set.screens.size)
    assertEquals(7651L, set.screens[0].channelId)
    assertEquals(2, set.screens[0].groupTypeId)
    assertFalse(set.isCornerLayout)
  }
}
