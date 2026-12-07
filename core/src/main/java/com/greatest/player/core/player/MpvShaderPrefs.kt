package com.greatest.player.core.player

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Persisted mpv GLSL filter selection. All filters default off (they cost GPU per frame). */
@Singleton
class MpvShaderPrefs @Inject constructor(@ApplicationContext context: Context) {

    data class State(
        val enabled: Set<String> = emptySet(),
        val fsrcnnx: String = FSRCNNX_NONE,
    ) {
        companion object {
            const val FSRCNNX_NONE = "none"
            const val SSIM_DOWNSCALER = "ssim_downscaler"
            const val SSIM_SUPERRES = "ssim_superres"
            const val ADAPTIVE_SHARPEN = "adaptive_sharpen"
            const val CAS = "cas"
        }
    }

    private val prefs = context.getSharedPreferences("mpv_shaders", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        State(
            enabled = prefs.getStringSet(KEY_ENABLED, emptySet()).orEmpty(),
            fsrcnnx = prefs.getString(KEY_FSRCNNX, State.FSRCNNX_NONE) ?: State.FSRCNNX_NONE,
        ),
    )
    val state: StateFlow<State> = _state

    fun save(state: State) {
        prefs.edit()
            .putStringSet(KEY_ENABLED, state.enabled)
            .putString(KEY_FSRCNNX, state.fsrcnnx)
            .apply()
        _state.value = state
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_FSRCNNX = "fsrcnnx"
    }
}

/** Pure mapping from persisted selection to bundled shader asset names (JVM-testable). */
object MpvShaders {

    fun resolve(state: MpvShaderPrefs.State): List<String> {
        val assets = mutableListOf<String>()
        when (state.fsrcnnx) {
            "8-0-4-1" -> assets += "FSRCNNX_x2_8-0-4-1.glsl"
            "16-0-4-1" -> assets += "FSRCNNX_x2_16-0-4-1.glsl"
        }
        if (MpvShaderPrefs.State.SSIM_DOWNSCALER in state.enabled) assets += "SSimDownscaler.glsl"
        // FSRCNNX already upscales x2; stacking SSimSuperRes overflows the GPU path on
        // mid-range devices (observed black screen on Mali-G72). Only one upscaler.
        val fsrcnnxSelected = state.fsrcnnx != MpvShaderPrefs.State.FSRCNNX_NONE
        if (!fsrcnnxSelected && MpvShaderPrefs.State.SSIM_SUPERRES in state.enabled) {
            assets += "SSimSuperRes.glsl"
        }
        if (MpvShaderPrefs.State.ADAPTIVE_SHARPEN in state.enabled) assets += "adaptive-sharpen.glsl"
        if (MpvShaderPrefs.State.CAS in state.enabled) assets += "CAS-scaled.glsl"
        return assets
    }
}
