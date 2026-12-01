package com.greatest.player.core

import com.greatest.player.core.player.EngineFallback
import com.greatest.player.core.player.PlaybackEngineId
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineFallbackTest {

    private val exo = PlaybackEngineId.EXOPLAYER
    private val vlc = PlaybackEngineId.VLC

    @Test
    fun `no override uses the default chain`() {
        assertEquals(listOf(exo, vlc), EngineFallback.chain(null))
    }

    @Test
    fun `override moves that engine first and keeps the rest`() {
        assertEquals(listOf(vlc, exo), EngineFallback.chain(vlc))
        assertEquals(listOf(exo, vlc), EngineFallback.chain(exo))
    }

    @Test
    fun `override not in the default chain still plays first`() {
        assertEquals(listOf(exo, vlc), EngineFallback.chain(exo, default = listOf(vlc)))
    }
}
