package com.greatest.player.core.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.ui.PlayerView
import com.greatest.player.core.playlists.PlaybackRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fullscreen video playback shared by the mobile and TV apps. Drives the engine
 * fallback chain (S2 v0.2): ExoPlayer first, libVLC second, per-channel override first.
 */
@AndroidEntryPoint
class PlayerActivity : androidx.fragment.app.FragmentActivity() {

    @Inject
    lateinit var engineFactory: EnginePlayerFactory

    @Inject
    lateinit var playbackRepository: PlaybackRepository

    @Inject
    lateinit var statsRepository: com.greatest.player.core.player.stats.PlaybackStatsRepository

    @Inject
    lateinit var appScope: kotlinx.coroutines.CoroutineScope

    @Inject
    lateinit var syncEngine: com.greatest.player.core.sync.SyncEngine

    @Inject
    lateinit var playlistRepository: com.greatest.player.core.playlists.PlaylistRepository

    @Inject
    lateinit var navInjector: java.util.Optional<PlayerNavigation>

    private var controls: LinearLayout? = null
    private var progressBar: android.widget.ProgressBar? = null
    private var progressText: TextView? = null
    private var controlsJob: kotlinx.coroutines.Job? = null

    @Inject
    lateinit var castInjector: java.util.Optional<CastController>

    private var engine: EnginePlayer? = null
    private var pendingEngines: List<PlaybackEngineId> = emptyList()
    private var currentEngineId: PlaybackEngineId? = null
    private var url: String? = null
    private var channelId: Long = -1L
    private var channelName: String = ""
    private var castController: CastController? = null
    private var resumeMs = 0L
    private var started = false
    private var sessionStartedAt = 0L

    private lateinit var root: FrameLayout
    private lateinit var playerView: PlayerView
    private lateinit var textureView: TextureView
    private var vlcSurface: android.view.Surface? = null
    private var vlcPendingStart = false
    private var errorOverlay: LinearLayout? = null

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        url = intent.getStringExtra(EXTRA_URL)
        channelId = intent.getLongExtra(EXTRA_CHANNEL_ID, -1L)
        channelName = intent.getStringExtra(EXTRA_NAME) ?: ""
        if (url.isNullOrEmpty()) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this).also { setContentView(it) }
        playerView = PlayerView(this)
        textureView = TextureView(this)
        root.addView(
            playerView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        root.addView(
            textureView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        // VLC renders straight into the TextureView surface; ExoPlayer uses PlayerView.
        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(
                surfaceTexture: android.graphics.SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                vlcSurface = android.view.Surface(surfaceTexture)
                if (vlcPendingStart) {
                    vlcPendingStart = false
                    startCurrentEngine()
                }
            }

            override fun onSurfaceTextureSizeChanged(
                surfaceTexture: android.graphics.SurfaceTexture,
                width: Int,
                height: Int,
            ) = Unit

            override fun onSurfaceTextureDestroyed(
                surfaceTexture: android.graphics.SurfaceTexture,
            ): Boolean {
                vlcSurface = null
                return true
            }

            override fun onSurfaceTextureUpdated(
                surfaceTexture: android.graphics.SurfaceTexture,
            ) = Unit
        }

        // Anime4K comparison toggle: lives in PlayerView's controller so it follows controls.
        val controller = playerView.findViewById<ViewGroup>(androidx.media3.ui.R.id.exo_controller)
        controller?.addView(
            Button(this).apply {
                text = "4K OFF"
                textSize = 12f
                setBackgroundColor(Color.argb(180, 8, 32, 54))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    val enabled = text == "4K OFF"
                    text = if (enabled) "4K ON" else "4K OFF"
                    engine?.setUpscalerEnabled(enabled)
                }
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ).apply { topMargin = (120 * resources.displayMetrics.density).toInt() },
        )

        lifecycleScope.launch {
            val override = if (channelId > 0) {
                playbackRepository.engineOverride(channelId)
            } else {
                null
            }
            pendingEngines = EngineFallback.chain(override)
            loadResumePosition()
            startNextEngine()
        }

        // Cast UI (v0.4 chromecast): only when the app binds a usable CastController.
        castInjector.takeIf { it.isPresent }
            ?.get()?.takeIf { it.isAvailable() }
            ?.let { cast ->
                castController = cast
                cast.addListener(castListener)
                addCastRouteButton()
            }

        if (navInjector.isPresent) {
            // TiviMate-style bottom control strip on the phone (S2 ui-polish).
            addPlayerControls()
        } else if (channelId > 0) {
            // TV player: 4.jpeg-style programme strip while a live channel plays.
            addLivePlaybackOverlay()
        }
    }

    private suspend fun loadResumePosition() {
        if (channelId <= 0) return
        // Resume (S23): only meaningful positions; near-end restarts.
        val saved = playbackRepository.byChannel(channelId) ?: return
        val resumable = saved.positionMs >= 5_000 &&
            (saved.durationMs <= 0 || saved.positionMs < saved.durationMs - 10_000)
        if (resumable) resumeMs = saved.positionMs
    }

    /** Advances to the next engine of the chain; shows the error overlay when exhausted. */
    private fun startNextEngine() {
        val next = pendingEngines.firstOrNull()
        pendingEngines = pendingEngines.drop(1)
        if (next == null) {
            showChainExhausted()
            return
        }
        currentEngineId = next
        hideErrorOverlay()
        textureView.visibility = if (next == PlaybackEngineId.VLC) View.VISIBLE else View.GONE
        playerView.visibility = if (next == PlaybackEngineId.EXOPLAYER) View.VISIBLE else View.GONE
        releaseEngine()
        if (next == PlaybackEngineId.VLC && vlcSurface == null) {
            // Surface not ready yet; the SurfaceTextureListener triggers the start.
            vlcPendingStart = true
            return
        }
        startCurrentEngine()
    }

    private fun startCurrentEngine() {
        val id = currentEngineId ?: return
        val uri = url ?: return
        val created = engineFactory.create(id, playerView, textureView)
        created.onError = { message ->
            runOnUiThread { onEngineFailed(message) }
        }
        created.onReady = {
            runOnUiThread {
                if (resumeMs > 0) created.seekTo(resumeMs)
            }
        }
        engine = created
        // A bad URI or a dead panel can throw synchronously; treat it as engine failure.
        runCatching { created.start(uri) }
            .onFailure { started = false; onEngineFailed(it.message) }
            .onSuccess {
                started = true
                if (sessionStartedAt == 0L) sessionStartedAt = System.currentTimeMillis()
            }
    }

    private fun onEngineFailed(message: String?) {
        if (isFinishing || isDestroyed) return
        // Fall through the chain once started; a failure before any engine ran also falls back.
        if (pendingEngines.isNotEmpty()) {
            startNextEngine()
        } else {
            showChainExhausted()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun showChainExhausted() {
        hideErrorOverlay()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(180, 0, 0, 0))
        }
        val title = TextView(this).apply {
            text = "Playback failed on all engines"
            gravity = Gravity.CENTER
            setPadding(32, 16, 32, 16)
        }
        container.addView(title)
        // Offer each engine: tapping persists the per-channel override (S2 v0.2) and retries.
        PlaybackEngineId.entries.forEach { id ->
            val button = Button(this).apply {
                text = "Retry with ${if (id == PlaybackEngineId.EXOPLAYER) "ExoPlayer" else "VLC"}"
                setOnClickListener { retryWithOverride(id) }
            }
            container.addView(button)
        }
        root.addView(
            container,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        errorOverlay = container
    }

    private fun retryWithOverride(id: PlaybackEngineId) {
        hideErrorOverlay()
        lifecycleScope.launch {
            if (channelId > 0) playbackRepository.setEngineOverride(channelId, id)
            pendingEngines = EngineFallback.chain(id)
            startNextEngine()
        }
    }

    private fun hideErrorOverlay() {
        errorOverlay?.let { root.removeView(it) }
        errorOverlay = null
    }

    private fun releaseEngine() {
        engine?.let {
            runCatching { it.release() }
        }
        engine = null
    }

    override fun onStop() {
        // Save before release: onDestroy may already have torn the engine down. The app
        // scope survives onDestroy, unlike lifecycleScope (whose launch here is cancelled
        // before it runs — a real lost-write race observed on device).
        val current = engine
        if (channelId > 0 && current != null && started) {
            val watchMs = if (sessionStartedAt > 0) {
                (System.currentTimeMillis() - sessionStartedAt).coerceAtLeast(0)
            } else {
                0L
            }
            val position = current.currentPositionMs()
            val duration = current.durationMs()
            val buffering = current.bufferingCount()
            val errors = current.errorCount()
            val engineName = currentEngineId?.name ?: "EXOPLAYER"
            val startedAt = sessionStartedAt
            appScope.launch {
                playbackRepository.save(channelId, position, duration)
                // Stats dashboard (S2 v0.3): one row per playback session.
                statsRepository.record(
                    com.greatest.player.core.data.db.PlaybackStatsEntity(
                        channelId = channelId,
                        engine = engineName,
                        startedAt = startedAt,
                        watchDurationMs = watchMs,
                        bufferingCount = buffering,
                        errorCount = errors,
                    )
                )
                // Multi-device sync (S1 v0.4-sync): debounced after the save.
                syncEngine.syncNow(force = false)
            }
        }
        super.onStop()
    }

    override fun onDestroy() {
        controlsJob?.cancel()
        controlsJob = null
        castController?.removeListener(castListener)
        castController = null
        releaseEngine()
        super.onDestroy()
    }

    /** Session handoff (S2 v0.4-chromecast): local stops, receiver plays; reverse on end. */
    private val castListener = object : CastController.Listener {
        override fun onCastStarted() {
            runOnUiThread {
                val uri = url ?: return@runOnUiThread
                releaseEngine()
                started = false
                playerView.visibility = View.GONE
                textureView.visibility = View.GONE
                controls?.visibility = View.GONE
                showCastingOverlay()
                castController?.load(uri, channelName)
            }
        }

        override fun onCastEnded(resumePositionMs: Long) {
            runOnUiThread {
                hideCastingOverlay()
                controls?.visibility = View.VISIBLE
                if (isFinishing || isDestroyed) return@runOnUiThread
                resumeMs = resumePositionMs
                pendingEngines = EngineFallback.chain(currentEngineId)
                startNextEngine()
            }
        }
    }

    private fun addCastRouteButton() {
        val button = castController?.createRouteButton(this) ?: return
        val margin = (16 * resources.displayMetrics.density).toInt()
        val size = (48 * resources.displayMetrics.density).toInt()
        root.addView(
            button,
            FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END).apply {
                setMargins(margin, margin, margin, margin)
            },
        )
    }

    /** 4.jpeg-style programme strip shown while a live channel plays on TV. */
    @SuppressLint("SetTextI18n")
    private fun addLivePlaybackOverlay() {
        val pad = (16 * resources.displayMetrics.density).toInt()
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(170, 8, 32, 54))
            setPadding(pad, pad, pad, pad)
        }
        top.addView(TextView(this).apply {
            text = channelName
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        val clock = TextView(this).apply { setTextColor(Color.WHITE); textSize = 18f }
        top.addView(clock)
        val bar = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply { max = 1000 }
        top.addView(bar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = 8 })
        root.addView(top, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP,
        ))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(190, 8, 32, 54))
            setPadding(pad, pad, pad, pad)
        }
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun sectionButton(label: String, section: String) = Button(this).apply {
            text = label
            setBackgroundColor(Color.parseColor("#1B517F"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    putExtra("goto_section", section)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                } ?: return@setOnClickListener
                startActivity(intent)
                finish()
            }
        }
        buttons.addView(
            sectionButton("TV guide", "GUIDE"),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        buttons.addView(
            sectionButton("History", "HISTORY"),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        bottom.addView(buttons)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottom.addView(HorizontalScrollView(this).apply { addView(row) }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = 8 })
        root.addView(bottom, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM,
        ).apply { bottomMargin = (56 * resources.displayMetrics.density).toInt() })

        lifecycleScope.launch {
            while (true) {
                clock.text = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                    .format(java.util.Date())
                engine?.let { current ->
                    val pos = current.currentPositionMs().coerceAtLeast(0)
                    val dur = current.durationMs()
                    bar.progress = if (dur > 0) ((pos * 1000) / dur).toInt().coerceIn(0, 1000) else 0
                }
                kotlinx.coroutines.delay(1000)
            }
        }
        lifecycleScope.launch {
            val id = playlistRepository.observeActivePlaylistId().first() ?: return@launch
            val channels = playlistRepository.observeChannels(id).first()
            playbackRepository.recent()
                .mapNotNull { position -> channels.firstOrNull { it.id == position.channelId } }
                .forEach { channel ->
                    row.addView(Button(this@PlayerActivity).apply {
                        text = channel.name
                        setBackgroundColor(Color.parseColor("#123A5A"))
                        setTextColor(Color.WHITE)
                        isAllCaps = false
                        setOnClickListener {
                            PlayerActivity.start(
                                this@PlayerActivity, channel.url, channel.id, channel.name,
                            )
                            finish()
                        }
                    })
                }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun addPlayerControls() {
        val nav = navInjector.get()
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(215, 8, 32, 54))
            setPadding(24, 16, 24, 20)
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        header.addView(TextView(this).apply {
            text = channelName.ifBlank { "Live TV" }
            textSize = 20f
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(this).apply {
            text = "LIVE"
            setTextColor(Color.parseColor("#5CB4F2"))
            textSize = 14f
        })
        strip.addView(header)

        val bar = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply { max = 1000 }
        progressBar = bar
        strip.addView(
            bar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = 10 },
        )

        val time = TextView(this).apply {
            text = "0s / 0s"
            setTextColor(Color.parseColor("#A9CCE8"))
            textSize = 12f
        }
        progressText = time
        strip.addView(time)

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 0)
        }
        listOf("TV guide" to nav::openGuide, "History" to nav::openHistory).forEach { (label, action) ->
            buttons.addView(Button(this).apply {
                text = label
                setBackgroundColor(Color.parseColor("#1B517F"))
                setTextColor(Color.WHITE)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        strip.addView(buttons)
        controls = strip
        root.addView(
            strip,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply {
                // Keep the control strip above the system navigation bar.
                bottomMargin = (56 * resources.displayMetrics.density).toInt()
            },
        )

        controlsJob = lifecycleScope.launch {
            while (true) {
                val current = engine
                if (current != null) {
                    val pos = current.currentPositionMs().coerceAtLeast(0)
                    val dur = current.durationMs()
                    bar.progress = if (dur > 0) ((pos * 1000) / dur).toInt().coerceIn(0, 1000) else 0
                    time.text = "${pos / 1000}s / ${if (dur > 0) dur / 1000 else 0}s"
                }
                kotlinx.coroutines.delay(1000)
            }
        }
    }

    private fun showCastingOverlay() {
        hideErrorOverlay()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(180, 0, 0, 0))
        }
        container.addView(
            TextView(this).apply {
                text = if (channelName.isBlank()) "Casting…" else "Casting $channelName…"
                gravity = Gravity.CENTER
                setPadding(32, 16, 32, 16)
            },
        )
        root.addView(
            container,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        errorOverlay = container
    }

    private fun hideCastingOverlay() {
        hideErrorOverlay()
    }

    /** v0.4 S1: leaving the app during playback moves it into a PiP window. */
    override fun onUserLeaveHint() {
        if (started && engine != null && channelId > 0) enterPip()
        super.onUserLeaveHint()
    }

    private fun enterPip() {
        if (android.os.Build.VERSION.SDK_INT < 26) return
        val (w, h) = engine?.videoSize() ?: (16 to 9)
        // System accepts only ratios between 1:2.39 and 2.39:1; clamp to stay in range.
        val ratio = (w.toDouble() / h).coerceIn(1.0 / 2.39, 2.39)
        val params = android.app.PictureInPictureParams.Builder()
            .setAspectRatio(android.util.Rational((ratio * 1000).toInt(), 1000))
            .build()
        runCatching { enterPictureInPictureMode(params) }
    }

    companion object {
        private const val EXTRA_URL = "extra_url"
        private const val EXTRA_CHANNEL_ID = "extra_channel_id"
        private const val EXTRA_NAME = "extra_name"

        fun start(context: Context, url: String, channelId: Long = -1L, name: String = "") {
            context.startActivity(
                Intent(context, PlayerActivity::class.java)
                    .putExtra(EXTRA_URL, url)
                    .putExtra(EXTRA_CHANNEL_ID, channelId)
                    .putExtra(EXTRA_NAME, name)
            )
        }
    }
}
