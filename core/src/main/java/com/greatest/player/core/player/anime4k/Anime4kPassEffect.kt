package com.greatest.player.core.player.anime4k

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram

/**
 * A single Anime4K GL pass as a Media3 effect. Effects are chained in order by
 * [Anime4kUpscaler]; each pass receives the previous pass output as its input texture.
 */
@OptIn(UnstableApi::class)
class Anime4kPassEffect(
    private val fragmentAssetPath: String,
    private val widthScale: Int = 1,
    private val heightScale: Int = 1,
) : GlEffect {

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        check(!useHdr) { "Anime4K passes expect SDR input" }
        return Anime4kPassShaderProgram(context, fragmentAssetPath, widthScale, heightScale)
    }
}

/** Convenience alias so callers can treat passes as plain [Effect]s. */
internal fun anime4kPass(asset: String, widthScale: Int = 1, heightScale: Int = 1): Effect =
    Anime4kPassEffect(asset, widthScale, heightScale)
