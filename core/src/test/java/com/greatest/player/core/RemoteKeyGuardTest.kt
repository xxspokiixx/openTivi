package com.greatest.player.core

import android.view.KeyEvent
import com.greatest.player.core.player.RemoteKeyGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemoteKeyGuardTest {

    @Test
    fun `plain dpad key is handled locally`() {
        assertFalse(RemoteKeyGuard.shouldDelegate(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)))
    }

    @Test
    fun `repeated dpad key delegates to system`() {
        val event = KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, 3)
        assertTrue(RemoteKeyGuard.shouldDelegate(event))
    }

    @Test
    fun `modified dpad key delegates to system`() {
        val down = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)
        val event = KeyEvent(
            down.downTime, down.eventTime, down.action, down.keyCode, 1, KeyEvent.META_CTRL_ON,
        )
        assertTrue(RemoteKeyGuard.shouldDelegate(event))
    }

    @Test
    fun `modifier key itself delegates to system`() {
        assertTrue(
            RemoteKeyGuard.shouldDelegate(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT)),
        )
    }
}
