package com.example

import com.example.data.prefs.RemoteAction
import com.example.data.prefs.RemoteBindings
import com.example.data.prefs.RemoteContext
import com.example.data.prefs.RemoteKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteBindingsTest {
  @Test fun `default tables match TiviMate 27 guide and 37 player assigned bindings`() {
    assertEquals(27, RemoteBindings.defaults(RemoteContext.TV_GUIDE).size)
    assertEquals(37, RemoteBindings.defaults(RemoteContext.PLAYER).size)
  }

  @Test fun `exact default actions for player`() {
    val d = RemoteBindings.defaults(RemoteContext.PLAYER)
    assertEquals(RemoteAction.SHOW_INFO_PANEL_AND_CONTROL_PANEL, d[RemoteKey(66)])
    assertEquals(RemoteAction.SHOW_MENU, d[RemoteKey(66, longPress = true)])
    assertEquals(RemoteAction.STOP_PLAYBACK, d[RemoteKey(4, longPress = true)])
    assertEquals(RemoteAction.SHOW_CHANNEL_LIST_IN_OVERLAY_MODE, d[RemoteKey(21)])
    assertEquals(RemoteAction.SHOW_CHANNEL_LIST_IN_PREVIEW_MODE, d[RemoteKey(21, longPress = true)])
    assertEquals(RemoteAction.TURN_ON_NEXT_CHANNEL, d[RemoteKey(19)])
    assertEquals(RemoteAction.HISTORY, d[RemoteKey(19, longPress = true)])
    assertEquals(RemoteAction.SETTINGS, d[RemoteKey(185)]) // Blue
    assertEquals(RemoteAction.SHOW_CONTROL_PANEL, d[RemoteKey(183)]) // Yellow
  }

  @Test fun `exact default actions for tv guide`() {
    val d = RemoteBindings.defaults(RemoteContext.TV_GUIDE)
    assertEquals(RemoteAction.WATCH_CHANNEL, d[RemoteKey(66)])
    assertEquals(RemoteAction.SHOW_MENU, d[RemoteKey(66, longPress = true)])
    assertEquals(RemoteAction.RETURN_TO_PLAYER, d[RemoteKey(4, longPress = true)])
    assertEquals(RemoteAction.SHOW_GROUPS, d[RemoteKey(21)])
    assertEquals(RemoteAction.SCROLL_TO_NEXT_PROGRAMS, d[RemoteKey(22)])
    assertEquals(RemoteAction.SEARCH, d[RemoteKey(82, longPress = true)])
    assertEquals(RemoteAction.SETTINGS, d[RemoteKey(185)]) // Blue
    assertEquals(RemoteAction.GROUP_OPTIONS, d[RemoteKey(183)]) // Yellow
  }

  @Test fun `custom bindings override defaults and scanCode distinguishes remotes`() {
    val custom = mapOf(RemoteKey(66) to RemoteAction.SHOW_MENU)
    assertEquals(RemoteAction.SHOW_MENU, RemoteBindings.resolve(RemoteContext.PLAYER, 66, -1, false, custom))
    val byScan = mapOf(RemoteKey(66, scanCode = 7) to RemoteAction.SEARCH)
    assertEquals(RemoteAction.SEARCH, RemoteBindings.resolve(RemoteContext.PLAYER, 66, 7, false, byScan))
    assertEquals(
      RemoteAction.SHOW_INFO_PANEL_AND_CONTROL_PANEL,
      RemoteBindings.resolve(RemoteContext.PLAYER, 66, 8, false, byScan)
    )
    assertNull(RemoteBindings.resolve(RemoteContext.PLAYER, 999, -1, false, emptyMap()))
  }

  @Test fun `JSON round trip preserves custom bindings`() {
    val custom = mapOf(RemoteKey(66, longPress = true) to RemoteAction.SEARCH)
    val json = RemoteBindings.toJson(custom)
    assertEquals(custom, RemoteBindings.fromJson(json))
  }
}
