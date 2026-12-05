package com.greatest.player.core.player

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView

/** Media3/ExoPlayer engine: the primary engine (blueprint §1). */
class ExoEnginePlayer(
    context: Context,
    private val upscaler: VideoUpscaler,
    initialUpscalerEnabled: Boolean,
    private val playerView: PlayerView,
) : EnginePlayer {

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(
                // IPTV servers commonly filter by User-Agent and redirect across protocols.
                DefaultHttpDataSource.Factory()
                    .setUserAgent("GreatestPlayer/0.1")
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(15_000)
                    .setReadTimeoutMs(20_000)
            )
        )
        .build()
        // Media3 creates the effects pipeline only when this is called before prepare().
        .also {
            it.setVideoEffects(if (initialUpscalerEnabled) upscaler.effects() else emptyList())
        }

    override var onError: ((message: String?) -> Unit)? = null
    override var onReady: (() -> Unit)? = null
    private var readyFired = false
    private var bufferingCount = 0
    private var errorCount = 0
    private var upscalerEnabled = initialUpscalerEnabled
    private var trackRefs: List<Pair<Tracks.Group, Int>> = emptyList()

    init {
        playerView.player = player
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && !readyFired) {
                    readyFired = true
                    onReady?.invoke()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                errorCount++
                onError?.invoke(error.message)
            }
        })
        player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onPlaybackStateChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                playbackState: Int,
            ) {
                if (playbackState == Player.STATE_BUFFERING) bufferingCount++
            }
        })
    }

    override fun start(uri: String) {
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
    }

    /** Anime4K is opt-in: two full-resolution shader passes per frame drop frames on weaker GPUs. */
    override fun setUpscalerEnabled(enabled: Boolean) {
        upscalerEnabled = enabled
        refreshFilters()
    }

    /** Media3 allows changing effects after prepare(), so no restart is needed. */
    override fun refreshFilters() {
        player.setVideoEffects(if (upscalerEnabled) upscaler.effects() else emptyList())
    }

    override fun tracks(): List<PlayerTrack> {
        val refs = mutableListOf<Pair<Tracks.Group, Int>>()
        val tracks = mutableListOf<PlayerTrack>()
        player.currentTracks.groups.forEach { group ->
            val kind = when (group.type) {
                C.TRACK_TYPE_AUDIO -> TrackKind.AUDIO
                C.TRACK_TYPE_TEXT -> TrackKind.SUBTITLE
                C.TRACK_TYPE_VIDEO -> TrackKind.VIDEO
                else -> return@forEach
            }
            for (index in 0 until group.length) {
                refs += group to index
                val format = group.getTrackFormat(index)
                val label = listOfNotNull(
                    format.label?.takeIf { it.isNotBlank() },
                    format.language?.takeIf { it.isNotBlank() },
                ).joinToString(" / ").ifBlank { "$kind ${refs.size}" }
                tracks += PlayerTrack(
                    id = refs.size,
                    type = kind,
                    label = label,
                    selected = group.isTrackSelected(index),
                )
            }
        }
        trackRefs = refs
        return tracks
    }

    override fun selectTrack(track: PlayerTrack): Boolean {
        if (track.id <= 0) {
            if (track.type != TrackKind.SUBTITLE) return false
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
            return true
        }
        val (group, index) = trackRefs.getOrNull(track.id - 1) ?: return false
        val type = when (track.type) {
            TrackKind.AUDIO -> C.TRACK_TYPE_AUDIO
            TrackKind.SUBTITLE -> C.TRACK_TYPE_TEXT
            TrackKind.VIDEO -> C.TRACK_TYPE_VIDEO
        }
        return runCatching {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(type, false)
                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
                .build()
            true
        }.getOrDefault(false)
    }

    override fun setAspect(mode: AspectMode) {
        player.setVideoScalingMode(
            when (mode) {
                AspectMode.FIT, AspectMode.ORIGINAL -> C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                AspectMode.FILL, AspectMode.ZOOM -> C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            },
        )
    }

    override fun setPlaying(playing: Boolean) {
        player.playWhenReady = playing
    }

    override fun setAudioEnabled(enabled: Boolean) {
        player.volume = if (enabled) 1f else 0f
    }

    override fun seekTo(positionMs: Long) {
        player.seekTo(positionMs)
    }

    override fun currentPositionMs(): Long = player.currentPosition

    override fun durationMs(): Long =
        if (player.duration == androidx.media3.common.C.TIME_UNSET) 0L else player.duration

    override fun videoSize(): Pair<Int, Int>? =
        player.videoSize.takeIf { it.width > 0 && it.height > 0 }
            ?.let { it.width to it.height }

    override fun bufferingCount(): Int = bufferingCount

    override fun errorCount(): Int = errorCount

    override fun release() {
        playerView.player = null
        player.release()
    }
}
