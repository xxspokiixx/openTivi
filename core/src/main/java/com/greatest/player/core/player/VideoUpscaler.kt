package com.greatest.player.core.player

import androidx.media3.common.Effect

/**
 * Extension point for video post-processing in the player.
 *
 * Implementations supply Media3 [Effect]s (GPU/GLSL shaders) that get attached to
 * ExoPlayer through `setVideoEffects`. The Anime4K (bloc97, MIT) GLSL shader chain
 * plugs in here — see docs/06-upscaler-anime4k.md. Anime4KCPP (C++) was evaluated
 * and rejected for real-time playback: no Android binding, GPL video module.
 */
interface VideoUpscaler {
    /** Effects applied to every video frame, in order. */
    fun effects(): List<Effect>
}

/** Default: no post-processing. */
class NoopUpscaler : VideoUpscaler {
    override fun effects(): List<Effect> = emptyList()
}
