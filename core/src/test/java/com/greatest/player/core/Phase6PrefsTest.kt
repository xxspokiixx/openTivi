package com.greatest.player.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.greatest.player.core.domain.DeepLink
import com.greatest.player.core.domain.DeepLinks
import com.greatest.player.core.player.MultiViewLayout
import com.greatest.player.core.player.MultiViewPrefs
import com.greatest.player.core.player.MultiViewState
import com.greatest.player.core.player.SleepTimerPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6PrefsTest {

    @Test
    fun `layout weights match the three documented modes`() {
        assertEquals(1f to 1f, MultiViewPrefs.weights(MultiViewLayout.SIDE_BY_SIDE))
        assertEquals(1f to 1f, MultiViewPrefs.weights(MultiViewLayout.STACKED))
        assertEquals(2f to 1f, MultiViewPrefs.weights(MultiViewLayout.LARGE_SMALL))
    }

    @Test
    fun `multi view state round trips through preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
        val prefs = MultiViewPrefs(context)
        prefs.setSecond("http://ch/alf", "ALF")
        prefs.setMode(MultiViewLayout.LARGE_SMALL)
        val state = prefs.state.value
        assertTrue(state.enabled)
        assertEquals(MultiViewLayout.LARGE_SMALL, state.mode)
        assertEquals("http://ch/alf", state.secondUrl)
        assertEquals("ALF", state.secondName)
        prefs.clear()
        assertEquals(MultiViewState(), MultiViewPrefs(context).state.value)
    }

    @Test
    fun `sleep timer clamps and computes remaining time`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
        val prefs = SleepTimerPrefs(context)
        prefs.start(999)
        val state = prefs.state.value!!
        assertEquals(240, state.minutes)
        assertTrue(state.remainingMs(state.startedAtMs) == 240 * 60_000L)
        assertEquals(0L, state.remainingMs(state.deadlineMs + 1_000L))
        prefs.clear()
        assertEquals(null, prefs.state.value)
    }

    @Test
    fun `vod flag is case insensitive and absent stays false`() {
        assertTrue(
            (DeepLinks.parse("player://play?url=http%3A%2F%2Fch%2Fa&vod=TRUE")
                as DeepLink.Play).vod,
        )
        assertFalse(
            (DeepLinks.parse("player://play?url=http%3A%2F%2Fch%2Fa&vod=false")
                as DeepLink.Play).vod,
        )
        assertFalse(
            (DeepLinks.parse("player://play?url=http%3A%2F%2Fch%2Fa") as DeepLink.Play).vod,
        )
    }

    @Test
    fun `multi view prefs trim blank second url and name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
        val prefs = MultiViewPrefs(context)
        prefs.save(MultiViewState(secondUrl = "  ", secondName = "  ALF  "))
        assertEquals(null, prefs.state.value.secondUrl)
        assertEquals("ALF", prefs.state.value.secondName)
        prefs.clear()
    }

    @Test
    fun `sleep timer clamps low values`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("greatest", Context.MODE_PRIVATE).edit().clear().commit()
        val prefs = SleepTimerPrefs(context)
        prefs.start(0)
        assertEquals(1, prefs.state.value!!.minutes)
        prefs.clear()
    }

    @Test
    fun `deep link parses vod flag without breaking legacy links`() {
        val legacy = DeepLinks.parse("player://play?url=http%3A%2F%2Fch%2Falf")
        assertTrue(legacy is DeepLink.Play)
        assertFalse((legacy as DeepLink.Play).vod)
        val vod = DeepLinks.parse("player://play?url=http%3A%2F%2Fch%2Fmovie&vod=true")
        assertTrue((vod as DeepLink.Play).vod)
    }
}
