package com.greatest.player.core

import androidx.media3.ui.PlayerView
import com.greatest.player.core.player.EnginePlayer
import com.greatest.player.core.player.ExoEnginePlayer
import com.greatest.player.core.player.MpvEnginePlayer
import com.greatest.player.core.player.NoopUpscaler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6AudioFocusTest {

    private fun audioMethod(type: Class<*>) =
        type.declaredMethods.first { it.name == "setAudioEnabled" && it.parameterCount == 1 }

    @Test
    fun `engine contract keeps a default no-op audio route`() {
        val method = audioMethod(EnginePlayer::class.java)
        assertEquals(java.lang.Boolean.TYPE, method.parameterTypes[0])
        assertTrue(method.isDefault)
    }

    @Test
    fun `both engines override audio routing`() {
        assertEquals(
            ExoEnginePlayer::class.java,
            audioMethod(ExoEnginePlayer::class.java).declaringClass,
        )
        assertEquals(
            MpvEnginePlayer::class.java,
            audioMethod(MpvEnginePlayer::class.java).declaringClass,
        )
    }

    @Test
    fun `exo mutes and unmutes by player volume`() {
        val context = RuntimeEnvironment.getApplication()
        val engine = ExoEnginePlayer(context, NoopUpscaler(), false, PlayerView(context))
        engine.setAudioEnabled(false)
        assertEquals(0f, engine.player.volume, 0f)
        engine.setAudioEnabled(true)
        assertEquals(1f, engine.player.volume, 0f)
        engine.release()
    }
}
