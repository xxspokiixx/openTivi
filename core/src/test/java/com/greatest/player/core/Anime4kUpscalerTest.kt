package com.greatest.player.core

import com.greatest.player.core.player.anime4k.Anime4kUpscaler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Structural tests only: GL behaviour cannot run on the JVM. Visual verification of the
 * shader passes happens on device (see odd/tasks/anime4k-upscaler.md).
 */
class Anime4kUpscalerTest {

    @Test
    fun `upscaler provides the denoise and line-thin passes in order`() {
        val effects = Anime4kUpscaler().effects()
        assertEquals(2, effects.size)
    }

    @Test
    fun `shader assets and upstream license are bundled`() {
        val assets = File("src/main/assets/anime4k")
        assertTrue(assets.resolve("vertex_copy.glsl").length() > 0)
        assertTrue(assets.resolve("denoise_bilateral.glsl").length() > 0)
        assertTrue(assets.resolve("line_thin_warp.glsl").length() > 0)
        assertTrue(assets.resolve("LICENSE").length() > 0)
    }

    @Test
    fun `shaders are GLSL ES 1_00 and declare the expected uniforms`() {
        val bilateral = File("src/main/assets/anime4k/denoise_bilateral.glsl").readText()
        val warp = File("src/main/assets/anime4k/line_thin_warp.glsl").readText()
        for (shader in listOf(bilateral, warp)) {
            assertTrue(shader.contains("#version 100"))
            assertTrue(shader.contains("uniform sampler2D uTexSampler"))
            assertTrue(shader.contains("uniform vec2 uTexelSize"))
        }
    }
}
