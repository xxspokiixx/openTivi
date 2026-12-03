package com.greatest.player.core.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.TextureView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer

/** libVLC engine: the secondary engine for streams ExoPlayer cannot decode (§1). */
class VlcEnginePlayer(
    context: Context,
    private val textureView: TextureView,
) : EnginePlayer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val libVlc = LibVLC(context, arrayListOf("--network-caching=1500"))
    private val mediaPlayer = MediaPlayer(libVlc)

    override var onError: ((message: String?) -> Unit)? = null
    override var onReady: (() -> Unit)? = null
    private var readyFired = false
    private var bufferingCount = 0
    private var errorCount = 0

    init {
        mediaPlayer.setEventListener { event ->
            mainHandler.post {
                when (event.type) {
                    MediaPlayer.Event.Playing -> if (!readyFired) {
                        readyFired = true
                        onReady?.invoke()
                    }
                    MediaPlayer.Event.Buffering -> bufferingCount++
                    MediaPlayer.Event.EncounteredError -> {
                        errorCount++
                        onError?.invoke(null)
                    }
                }
            }
        }
    }

    override fun start(uri: String) {
        val media = Media(libVlc, Uri.parse(uri))
        mediaPlayer.media = media
        media.release()
        // Render into the shared TextureView (PlayerView stays idle while VLC is active).
        mediaPlayer.vlcVout.setVideoView(textureView)
        mediaPlayer.vlcVout.attachViews()
        mediaPlayer.play()
    }

    override fun setPlaying(playing: Boolean) {
        if (playing) mediaPlayer.play() else mediaPlayer.pause()
    }

    override fun seekTo(positionMs: Long) {
        if (mediaPlayer.isSeekable) {
            mediaPlayer.time = positionMs
        }
    }

    override fun currentPositionMs(): Long = mediaPlayer.time.coerceAtLeast(0)

    override fun durationMs(): Long = mediaPlayer.length.coerceAtLeast(0)

    override fun bufferingCount(): Int = bufferingCount

    override fun errorCount(): Int = errorCount

    override fun release() {
        mediaPlayer.stop()
        mediaPlayer.vlcVout.detachViews()
        mediaPlayer.release()
        libVlc.release()
    }
}
