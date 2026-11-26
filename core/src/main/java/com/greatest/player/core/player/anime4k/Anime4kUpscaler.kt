package com.greatest.player.core.player.anime4k

import androidx.media3.common.Effect
import com.greatest.player.core.player.VideoUpscaler

/**
 * Anime4K v1 chain for the default player (bloc97, MIT — assets/anime4k/LICENSE):
 * 1. Denoise-Bilateral-Mode (fused single pass).
 * 2. Line-thinning warp (local gradient variant of Thin-Fast).
 *
 * The CNN restore/upscale passes (v4 Mode A) are the next increment — see
 * docs/06-upscaler-anime4k.md and odd/tasks/anime4k-upscaler.md.
 */
class Anime4kUpscaler : VideoUpscaler {

    override fun effects(): List<Effect> = listOf(
        anime4kPass("anime4k/denoise_bilateral.glsl"),
        anime4kPass("anime4k/line_thin_warp.glsl"),
    )
}
