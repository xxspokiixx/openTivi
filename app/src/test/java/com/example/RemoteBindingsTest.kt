package com.example

import com.example.data.prefs.RemoteAction
import com.example.data.prefs.RemoteBindings
import com.example.data.prefs.RemoteContext
import com.example.data.prefs.RemoteKey
import com.example.data.prefs.RemoteKeys
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteBindingsTest {
  @Test fun `default tables match TiviMate 26 guide and 37 player assigned bindings`() {
    assertEquals(26, RemoteBindings.defaults(RemoteContext.TV_GUIDE).size)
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
    assertEquals(RemoteAction.SETTINGS, d[RemoteKey(186)]) // Blue
    assertEquals(RemoteAction.SHOW_CONTROL_PANEL, d[RemoteKey(185)]) // Yellow
  }

  @Test fun `exact default actions for tv guide`() {
    val d = RemoteBindings.defaults(RemoteContext.TV_GUIDE)
    assertEquals(RemoteAction.WATCH_CHANNEL, d[RemoteKey(66)])
    assertEquals(RemoteAction.SHOW_MENU, d[RemoteKey(66, longPress = true)])
    assertEquals(RemoteAction.RETURN_TO_PLAYER, d[RemoteKey(4, longPress = true)])
    assertNull(d[RemoteKey(21)]) // Left navigates focus in the guide instead of opening groups
    assertEquals(RemoteAction.SCROLL_TO_NEXT_PROGRAMS, d[RemoteKey(22)])
    assertEquals(RemoteAction.SEARCH, d[RemoteKey(82, longPress = true)])
    assertEquals(RemoteAction.SETTINGS, d[RemoteKey(186)]) // Blue
    assertEquals(RemoteAction.GROUP_OPTIONS, d[RemoteKey(185)]) // Yellow
  }

  @Test fun `custom bindings override defaults and scanCode distinguishes remotes`() {
    val custom = mapOf(RemoteContext.PLAYER to mapOf(RemoteKey(66) to RemoteAction.SHOW_MENU))
    assertEquals(RemoteAction.SHOW_MENU, RemoteBindings.resolve(RemoteContext.PLAYER, 66, -1, false, custom))
    assertEquals(
      RemoteAction.WATCH_CHANNEL,
      RemoteBindings.resolve(RemoteContext.TV_GUIDE, 66, -1, false, custom)
    )
    val byScan = mapOf(RemoteContext.PLAYER to mapOf(RemoteKey(66, scanCode = 7) to RemoteAction.SEARCH))
    assertEquals(RemoteAction.SEARCH, RemoteBindings.resolve(RemoteContext.PLAYER, 66, 7, false, byScan))
    assertEquals(
      RemoteAction.SHOW_INFO_PANEL_AND_CONTROL_PANEL,
      RemoteBindings.resolve(RemoteContext.PLAYER, 66, 8, false, byScan)
    )
    assertNull(RemoteBindings.resolve(RemoteContext.PLAYER, 999, -1, false, emptyMap()))
  }

  @Test fun `JSON round trip preserves per-context custom bindings`() {
    val custom = mapOf(
      RemoteContext.PLAYER to mapOf(RemoteKey(66, longPress = true) to RemoteAction.SEARCH),
      RemoteContext.TV_GUIDE to mapOf(RemoteKey(4, longPress = true) to RemoteAction.SEARCH),
    )
    assertEquals(custom, RemoteBindings.fromJson(RemoteBindings.toJson(custom)))
  }

  @Test fun `legacy 3-part keys migrate to both contexts`() {
    val custom = RemoteBindings.fromJson("{\"100:-1:1\":\"Stop playback\"}")
    assertEquals(RemoteAction.STOP_PLAYBACK, RemoteBindings.resolve(RemoteContext.PLAYER, 100, -1, true, custom))
    assertEquals(RemoteAction.STOP_PLAYBACK, RemoteBindings.resolve(RemoteContext.TV_GUIDE, 100, -1, true, custom))
  }

  @Test fun `conflict detection rejects assigned slots but allows distinct scan codes`() {
    assertTrue(RemoteBindings.isConflicting(RemoteContext.PLAYER, RemoteKey(66)))
    assertFalse(RemoteBindings.isConflicting(RemoteContext.PLAYER, RemoteKey(999)))
    val custom = mapOf(RemoteContext.PLAYER to mapOf(RemoteKey(999, scanCode = 7) to RemoteAction.SEARCH))
    assertTrue(RemoteBindings.isConflicting(RemoteContext.PLAYER, RemoteKey(999, scanCode = 8), custom))
    assertFalse(RemoteBindings.isConflicting(RemoteContext.PLAYER, RemoteKey(999, scanCode = 7), custom))
  }

  @Test fun `all 40 remote actions are declared with unique labels`() {
    assertEquals(40, RemoteAction.entries.size)
    assertEquals(40, RemoteAction.entries.map { it.label }.distinct().size)
  }

  @Test fun `virtual keycodes match Android KeyEvent constants`() {
    assertEquals(KeyEvent.KEYCODE_MUTE, RemoteKeys.MUTE)
    assertEquals(KeyEvent.KEYCODE_INFO, RemoteKeys.INFO)
    assertEquals(KeyEvent.KEYCODE_GUIDE, RemoteKeys.GUIDE)
    assertEquals(KeyEvent.KEYCODE_PROG_RED, RemoteKeys.RED)
    assertEquals(KeyEvent.KEYCODE_PROG_GREEN, RemoteKeys.GREEN)
    assertEquals(KeyEvent.KEYCODE_PROG_YELLOW, RemoteKeys.YELLOW)
    assertEquals(KeyEvent.KEYCODE_PROG_BLUE, RemoteKeys.BLUE)
    assertEquals(RemoteAction.SETTINGS, RemoteBindings.defaults(RemoteContext.PLAYER)[RemoteKey(186)])
    assertEquals(RemoteAction.GROUP_OPTIONS, RemoteBindings.defaults(RemoteContext.TV_GUIDE)[RemoteKey(185)])
  }
}
