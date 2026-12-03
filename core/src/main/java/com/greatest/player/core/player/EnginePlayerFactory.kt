package com.greatest.player.core.player

import android.content.Context
import android.view.TextureView
import androidx.media3.ui.PlayerView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Creates engine players bound to the activity's output views. */
@Singleton
class EnginePlayerFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val upscaler: VideoUpscaler,
    private val upscalerPrefs: UpscalerPrefs,
    private val shaderPrefs: MpvShaderPrefs,
) {
    fun create(
        id: PlaybackEngineId,
        playerView: PlayerView,
        textureView: TextureView,
    ): EnginePlayer = when (id) {
        PlaybackEngineId.MPV -> MpvEnginePlayer(context, textureView, shaderPrefs)
        PlaybackEngineId.EXOPLAYER -> ExoEnginePlayer(
            context, upscaler, upscalerPrefs.enabled.value, playerView,
        )
    }
}
