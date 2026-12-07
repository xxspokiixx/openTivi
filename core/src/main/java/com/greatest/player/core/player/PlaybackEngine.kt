package com.greatest.player.core.player

/** Playback engines: mpv primary, Media3/ExoPlayer fallback. */
enum class PlaybackEngineId {
    MPV,
    EXOPLAYER,
}

/** One started playback engine. Implementations create and own their native resources. */
interface EnginePlayer {
    /** Callbacks are invoked on the main thread. */
    var onError: ((message: String?) -> Unit)?
    var onReady: (() -> Unit)?

    fun start(uri: String)
    fun seekTo(positionMs: Long)
    fun currentPositionMs(): Long
    fun durationMs(): Long

    /** Current video size in pixels, or null while unknown (drives the PiP aspect ratio). */
    fun videoSize(): Pair<Int, Int>? = null

    fun release()

    /** Apply the shared filter toggle: mpv adds light FSRCNNX, Exo enables Anime4K. */
    fun setUpscalerEnabled(enabled: Boolean) = Unit

    /** Re-apply the current filter selection without restarting playback. */
    fun refreshFilters() = Unit

    /** Streams available in the current playback session (empty when unsupported). */
    fun tracks(): List<PlayerTrack> = emptyList()

    /** Select a stream; ids and labels come from [tracks]. */
    fun selectTrack(track: PlayerTrack): Boolean = false

    /** Change how video is fitted into the output surface. */
    fun setAspect(mode: AspectMode) = Unit

    /** Play/pause from the shared overlay controls (no-op on engines without it). */
    fun setPlaying(playing: Boolean) = Unit

    /** Routes audio to the focused multi-view panel (no-op on engines without audio). */
    fun setAudioEnabled(enabled: Boolean) = Unit

    /** Shader compatibility problems are reported to the UI (no-op on other engines). */
    fun setShaderProblemListener(listener: (String) -> Unit) = Unit

    /** Session counters for the stats dashboard (S2 v0.3). */
    fun bufferingCount(): Int
    fun errorCount(): Int
}

/** Engine chain resolution (S2 v0.2): a per-channel override always plays first. */
object EngineFallback {
    val DEFAULT = listOf(PlaybackEngineId.MPV, PlaybackEngineId.EXOPLAYER)

    fun chain(
        override: PlaybackEngineId?,
        default: List<PlaybackEngineId> = DEFAULT,
    ): List<PlaybackEngineId> =
        if (override == null) {
            default
        } else {
            listOf(override) + default.filter { it != override }
        }

    /** Global default player; external playback falls back to mpv when unavailable. */
    fun chain(override: PlaybackEngineId?, preferred: DefaultPlayer): List<PlaybackEngineId> =
        chain(
            override,
            when (preferred) {
                DefaultPlayer.EXOPLAYER -> listOf(PlaybackEngineId.EXOPLAYER, PlaybackEngineId.MPV)
                else -> DEFAULT
            },
        )
}
