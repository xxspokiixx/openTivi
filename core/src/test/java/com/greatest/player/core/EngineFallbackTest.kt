package com.greatest.player.core

import com.greatest.player.core.player.DefaultPlayer
import com.greatest.player.core.player.EngineFallback
import com.greatest.player.core.player.PlaybackEngineId
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineFallbackTest {

    private val mpv = PlaybackEngineId.MPV
    private val exo = PlaybackEngineId.EXOPLAYER

    @Test
    fun `no override uses mpv first with exo fallback`() {
        assertEquals(listOf(mpv, exo), EngineFallback.chain(null))
    }

    @Test
    fun `override moves that engine first and keeps the other`() {
        assertEquals(listOf(exo, mpv), EngineFallback.chain(exo))
        assertEquals(listOf(mpv, exo), EngineFallback.chain(mpv))
    }

    @Test
    fun `override not in the default chain still plays first`() {
        assertEquals(listOf(exo, mpv), EngineFallback.chain(exo, default = listOf(mpv)))
    }

    @Test
    fun `exo default plays exo first with mpv fallback`() {
        assertEquals(listOf(exo, mpv), EngineFallback.chain(null, DefaultPlayer.EXOPLAYER))
    }

    @Test
    fun `external default uses the internal mpv chain`() {
        assertEquals(listOf(mpv, exo), EngineFallback.chain(null, DefaultPlayer.EXTERNAL))
    }

    @Test
    fun `channel override still wins over the global default`() {
        assertEquals(listOf(mpv, exo), EngineFallback.chain(mpv, DefaultPlayer.EXOPLAYER))
    }
}
