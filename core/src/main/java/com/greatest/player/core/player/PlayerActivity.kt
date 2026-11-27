package com.greatest.player.core.player

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.greatest.player.core.playlists.PlaybackRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Fullscreen video playback shared by the mobile and TV apps. */
@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    @Inject
    lateinit var upscaler: VideoUpscaler

    @Inject
    lateinit var playbackRepository: PlaybackRepository

    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private var channelId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)
        channelId = intent.getLongExtra(EXTRA_CHANNEL_ID, -1L)
        if (url.isNullOrEmpty()) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        playerView = PlayerView(this).also { setContentView(it) }

        // IPTV servers commonly filter by User-Agent and redirect across protocols.
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("GreatestPlayer/0.1")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
            .also { exo ->
                val effects = upscaler.effects()
                if (effects.isNotEmpty()) {
                    exo.setVideoEffects(effects)
                }
                exo.setMediaItem(MediaItem.fromUri(url))
                exo.prepare()
                exo.playWhenReady = true
                playerView?.player = exo
                if (channelId > 0) {
                    // Resume (S23): only meaningful positions; near-end restarts.
                    lifecycleScope.launch {
                        val saved = playbackRepository.byChannel(channelId) ?: return@launch
                        val resumable = saved.positionMs >= 5_000 &&
                            (saved.durationMs <= 0 || saved.positionMs < saved.durationMs - 10_000)
                        if (resumable) exo.seekTo(saved.positionMs)
                    }
                }
            }
    }

    override fun onStop() {
        // Save before release: onDestroy may already have torn the player down.
        val current = player
        if (channelId > 0 && current != null) {
            val position = current.currentPosition
            val duration = if (current.duration == androidx.media3.common.C.TIME_UNSET) {
                0L
            } else {
                current.duration
            }
            lifecycleScope.launch { playbackRepository.save(channelId, position, duration) }
        }
        super.onStop()
    }

    override fun onDestroy() {
        playerView?.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_URL = "extra_url"
        private const val EXTRA_CHANNEL_ID = "extra_channel_id"

        fun start(context: Context, url: String, channelId: Long = -1L) {
            context.startActivity(
                Intent(context, PlayerActivity::class.java)
                    .putExtra(EXTRA_URL, url)
                    .putExtra(EXTRA_CHANNEL_ID, channelId)
            )
        }
    }
}
