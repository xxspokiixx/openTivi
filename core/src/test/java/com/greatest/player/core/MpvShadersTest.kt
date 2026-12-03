package com.greatest.player.core

import com.greatest.player.core.player.MpvShaderPrefs
import com.greatest.player.core.player.MpvShaders
import org.junit.Assert.assertEquals
import org.junit.Test

class MpvShadersTest {

    @Test
    fun `all filters off yields no shaders`() {
        assertEquals(emptyList<String>(), MpvShaders.resolve(MpvShaderPrefs.State()))
        assertEquals(
            emptyList<String>(),
            MpvShaders.resolve(MpvShaderPrefs.State(fsrcnnx = MpvShaderPrefs.State.FSRCNNX_NONE)),
        )
    }

    @Test
    fun `resolves fsrcnnx variant and enabled filters in pipeline order`() {
        val state = MpvShaderPrefs.State(
            enabled = setOf(
                MpvShaderPrefs.State.CAS,
                MpvShaderPrefs.State.SSIM_DOWNSCALER,
            ),
            fsrcnnx = "8-0-4-1",
        )
        assertEquals(
            listOf("FSRCNNX_x2_8-0-4-1.glsl", "SSimDownscaler.glsl", "CAS-scaled.glsl"),
            MpvShaders.resolve(state),
        )
    }

    @Test
    fun `heavy fsrcnnx variant yields the heavier asset`() {
        assertEquals(
            listOf("FSRCNNX_x2_16-0-4-1.glsl"),
            MpvShaders.resolve(MpvShaderPrefs.State(fsrcnnx = "16-0-4-1")),
        )
    }
}
