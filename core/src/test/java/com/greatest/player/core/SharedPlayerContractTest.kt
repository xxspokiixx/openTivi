package com.greatest.player.core

import android.content.Context
import com.greatest.player.core.player.EngineFallback
import com.greatest.player.core.player.MpvShaderPrefs
import com.greatest.player.core.player.PlaybackEngineId
import com.greatest.player.core.player.PlayerActivity
import com.greatest.player.core.player.PlayerFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SharedPlayerContractTest {

    @Test
    fun `legacy start signature keeps its first four parameters`() {
        val method = PlayerActivity.Companion::class.java.declaredMethods.first {
            it.name == "start" && it.parameterCount == 6
        }
        assertEquals(Context::class.java, method.parameterTypes[0])
        assertEquals(String::class.java, method.parameterTypes[1])
        assertEquals(java.lang.Long.TYPE, method.parameterTypes[2])
        assertEquals(String::class.java, method.parameterTypes[3])
    }

    @Test
    fun `vod without override tries mpv first`() {
        assertEquals(PlaybackEngineId.MPV, EngineFallback.chain(null).first())
    }

    @Test
    fun `exo never receives mpv shader names even with 4k on`() {
        val state = MpvShaderPrefs.State(enabled = setOf(MpvShaderPrefs.State.CAS))
        val plan = PlayerFilters.resolve(state, true, PlaybackEngineId.EXOPLAYER)
        assertEquals(emptyList<String>(), plan.shaders)
        assertFalse(plan.supported)
    }
}
