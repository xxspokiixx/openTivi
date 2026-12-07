package com.greatest.player.core.player

/** Honest, engine-specific result of the current filter selection. */
data class FilterPlan(
    val shaders: List<String>,
    val upscaler: Boolean,
    val badge: String,
    val supported: Boolean,
)

/** Pure mapping from user preferences to what an engine can actually apply. */
object PlayerFilters {

    private const val FSRCNNX_LIGHT = "FSRCNNX_x2_8-0-4-1.glsl"

    fun resolve(
        state: MpvShaderPrefs.State,
        upscalerEnabled: Boolean,
        engine: PlaybackEngineId,
    ): FilterPlan = when (engine) {
        PlaybackEngineId.MPV -> {
            val shaders = MpvShaders.resolve(state).toMutableList()
            if (upscalerEnabled) {
                // The 4K toggle selects the light FSRCNNX path; never stack two upscalers.
                shaders.removeAll { it.contains("SSimSuperRes") }
                if (shaders.none { it.startsWith("FSRCNNX") }) {
                    shaders += FSRCNNX_LIGHT
                }
            }
            FilterPlan(
                shaders = shaders,
                upscaler = upscalerEnabled,
                badge = if (shaders.isEmpty()) "FX: off" else "FX: ${shaders.size}",
                supported = true,
            )
        }

        PlaybackEngineId.EXOPLAYER -> {
            val supported = MpvShaders.resolve(state).isEmpty()
            FilterPlan(
                shaders = emptyList(),
                upscaler = upscalerEnabled,
                supported = supported,
                badge = when {
                    !supported -> "FX: limited"
                    upscalerEnabled -> "FX: Anime4K"
                    else -> "FX: off"
                },
            )
        }
    }
}
