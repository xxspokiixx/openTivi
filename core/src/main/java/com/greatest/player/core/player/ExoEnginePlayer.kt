package com.greatest.player.core.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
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
        player.setVideoEffects(if (enabled) upscaler.effects() else emptyList())
    }

    override fun setPlaying(playing: Boolean) {
        player.playWhenReady = playing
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
