package com.greatest.player.core.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.Toast
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.ui.PlayerView
import com.greatest.player.core.playlists.PlaybackRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fullscreen video playback shared by the mobile and TV apps. Drives the engine
 * fallback chain: mpv first, ExoPlayer second, per-channel override first.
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
    lateinit var epgDao: com.greatest.player.core.data.db.EpgDao

    @Inject
    lateinit var httpClient: okhttp3.OkHttpClient

    @Inject
    lateinit var upscalerPrefs: UpscalerPrefs

    @Inject
    lateinit var shaderPrefs: MpvShaderPrefs

    private var liveTop: View? = null
    private var liveBottom: View? = null
    private var overlaySeeking = false
    private var overlayPlaying = true
    private val overlayHideHandler = Handler(Looper.getMainLooper())
    private val hideOverlayRunnable = Runnable {
        liveTop?.visibility = View.GONE
        liveBottom?.visibility = View.GONE
        centralControls?.visibility = View.GONE
        topRightPanel?.visibility = View.GONE
    }
    private var overlayChannels: List<com.greatest.player.core.data.db.ChannelEntity> = emptyList()
    private var fxBadge: TextView? = null
    private var upscalerButton: Button? = null
    private var fourKButton: Button? = null
    private var overlayNameText: TextView? = null
    private var overlayEpgTitle: TextView? = null
    private var sleepText: TextView? = null
    private var centralControls: LinearLayout? = null
    private var topRightPanel: LinearLayout? = null
    private var centralPlayButton: ImageButton? = null
    private var bottomPlayButton: ImageButton? = null
    private val sleepHandler = Handler(Looper.getMainLooper())
    private var sleepRunnable: Runnable? = null
    private var sleepDeadlineMs = 0L
    private var sleepRemainingMs = 0L

    @Inject
    lateinit var navInjector: java.util.Optional<PlayerNavigation>

    private var controls: LinearLayout? = null
    private var progressBar: android.widget.ProgressBar? = null
    private var progressText: TextView? = null
    private var controlsJob: kotlinx.coroutines.Job? = null

    @Inject
    lateinit var castInjector: java.util.Optional<CastController>

    @Inject
    lateinit var remoteButtonPrefs: com.greatest.player.core.remotebuttons.RemoteButtonPrefs

    @Inject
    lateinit var recordingRepository: com.greatest.player.core.recording.RecordingRepository

    @Inject
    lateinit var multiViewPrefs: com.greatest.player.core.player.MultiViewPrefs

    @Inject
    lateinit var sleepTimerPrefs: com.greatest.player.core.player.SleepTimerPrefs

    @Inject
    lateinit var playerPrefs: PlayerPrefs

    private var engine: EnginePlayer? = null
    private var pendingEngines: List<PlaybackEngineId> = emptyList()
    private var currentEngineId: PlaybackEngineId? = null
    private var url: String? = null
    private var originalUrl: String? = null
    private var originalChannelName: String = ""
    private var channelId: Long = -1L
    private var channelName: String = ""
    private var isVod = false
    private var castController: CastController? = null
    private var resumeMs = 0L
    private var started = false
    private var sessionStartedAt = 0L
    private var externalLaunched = false

    private lateinit var root: FrameLayout
    private lateinit var panels: LinearLayout
    private lateinit var panelA: FrameLayout
    private lateinit var panelB: FrameLayout
    private lateinit var playerView: PlayerView
    private lateinit var textureView: TextureView
    private var secondPlayerView: PlayerView? = null
    private var secondLabel: TextView? = null
    private var secondEngine: EnginePlayer? = null
    private var activePanel = 0
    private var mpvSurface: android.view.Surface? = null
    private var surfacePendingStart = false
    private var errorOverlay: LinearLayout? = null

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        url = intent.getStringExtra(EXTRA_URL)
        channelId = intent.getLongExtra(EXTRA_CHANNEL_ID, -1L)
        channelName = intent.getStringExtra(EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra(EXTRA_NAME)
            ?: ""
        isVod = intent.getBooleanExtra(EXTRA_IS_VOD, false)
        originalUrl = url
        originalChannelName = channelName
        if (url.isNullOrEmpty()) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this).also { setContentView(it) }
        panels = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        root.addView(
            panels,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        panelA = FrameLayout(this)
        panelB = FrameLayout(this).apply { visibility = View.GONE }
        panels.addView(
            panelA,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
        )
        panels.addView(
            panelB,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
        )
        playerView = PlayerView(this)
        textureView = TextureView(this)
        panelA.addView(
            playerView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        panelA.addView(
            textureView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        secondPlayerView = PlayerView(this).apply { useController = false }
        panelB.addView(
            secondPlayerView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        secondLabel = TextView(this).apply {
            text = "Exo"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.argb(160, 8, 32, 54))
            val d = resources.displayMetrics.density
            setPadding((6 * d).toInt(), (4 * d).toInt(), (6 * d).toInt(), (4 * d).toInt())
        }
        panelB.addView(
            secondLabel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START,
            ).apply {
                topMargin = (8 * resources.displayMetrics.density).toInt()
                leftMargin = (8 * resources.displayMetrics.density).toInt()
            },
        )
        applyMultiViewLayout()
        panelA.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) setActivePanel(0)
            false
        }
        panelB.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) setActivePanel(1)
            false
        }
        applyAudioFocus()
        // mpv renders into the TextureView surface; ExoPlayer uses PlayerView.
        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(
                surfaceTexture: android.graphics.SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                mpvSurface = android.view.Surface(surfaceTexture)
                if (engine is MpvEnginePlayer && !url.isNullOrBlank()) {
                    // Resizing/reorienting the panels recreates the TextureView surface;
                    // restart the primary stream so mpv renders into the new one.
                    runCatching { engine?.start(url!!) }
                }
                if (surfacePendingStart) {
                    surfacePendingStart = false
                    startCurrentEngine()
                }
            }

            override fun onSurfaceTextureSizeChanged(
                surfaceTexture: android.graphics.SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                (engine as? MpvEnginePlayer)?.onSurfaceSizeChanged(width, height)
            }

            override fun onSurfaceTextureDestroyed(
                surfaceTexture: android.graphics.SurfaceTexture,
            ): Boolean {
                (engine as? com.greatest.player.core.player.MpvEnginePlayer)?.onSurfaceDestroyed()
                mpvSurface = null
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
                upscalerButton = this
                text = if (upscalerPrefs.enabled.value) "4K ON" else "4K OFF"
                textSize = 12f
                setBackgroundColor(Color.argb(180, 8, 32, 54))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    val enabled = text == "4K OFF"
                    text = if (enabled) "4K ON" else "4K OFF"
                    upscalerPrefs.setEnabled(enabled)
                }
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ).apply { topMargin = (200 * resources.displayMetrics.density).toInt() },
        )

        lifecycleScope.launch {
            val override = if (channelId > 0) {
                playbackRepository.engineOverride(channelId)
            } else {
                null
            }
            val preferred = playerPrefs.default.value
            if (override == null && preferred == DefaultPlayer.EXTERNAL && launchExternal()) {
                return@launch
            }
            pendingEngines = EngineFallback.chain(override, preferred)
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

        // Filters are reapplied in place: changing a preference never restarts playback,
        // and the badge follows the engine actually in use.
        lifecycleScope.launch {
            shaderPrefs.state.collect {
                engine?.refreshFilters()
                updateFxBadge()
            }
        }
        lifecycleScope.launch {
            upscalerPrefs.enabled.collect { enabled ->
                val label = if (enabled) "4K ON" else "4K OFF"
                upscalerButton?.text = label
                fourKButton?.text = label
                engine?.setUpscalerEnabled(enabled)
                engine?.refreshFilters()
                updateFxBadge()
            }
        }

        if (navInjector.isPresent) {
            // TiviMate-style bottom control strip on the phone (S2 ui-polish).
            addPlayerControls()
        } else if (channelId > 0 || isVod) {
            // Same full overlay for live channels and VOD (S5).
            addLivePlaybackOverlay()
        }
    }

    private fun activeEngine(): PlaybackEngineId =
        currentEngineId ?: PlaybackEngineId.MPV

    private fun updateFxBadge() {
        fxBadge?.text = PlayerFilters.resolve(
            shaderPrefs.state.value, upscalerPrefs.enabled.value, activeEngine(),
        ).badge
    }

    /** Remote actions are honored while playing; unmapped keys keep default handling. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
            val longOk = (
                event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                    event.keyCode == android.view.KeyEvent.KEYCODE_ENTER
                ) && event.repeatCount > 0
            if (!longOk && RemoteKeyGuard.shouldDelegate(event)) {
                return super.dispatchKeyEvent(event)
            }
            if (secondEngine != null &&
                event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT
            ) {
                setActivePanel(0)
                return true
            }
            if (secondEngine != null &&
                event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            ) {
                setActivePanel(1)
                return true
            }
            val key = when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                android.view.KeyEvent.KEYCODE_ENTER -> "ok"
                android.view.KeyEvent.KEYCODE_DPAD_UP -> "dpad_up"
                android.view.KeyEvent.KEYCODE_DPAD_DOWN -> "dpad_down"
                android.view.KeyEvent.KEYCODE_DPAD_LEFT -> "dpad_left"
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> "dpad_right"
                android.view.KeyEvent.KEYCODE_BACK -> "back"
                else -> null
            }
            if (key != null) {
                val lookup = if (longOk) "${key}_long" else key
                when (remoteButtonPrefs.actions.value[lookup]) {
                    "Select" -> Unit
                    "Rewind" -> {
                        engine?.seekTo((engine?.currentPositionMs() ?: 0L) - 10_000L)
                        return true
                    }
                    "Forward" -> {
                        engine?.seekTo((engine?.currentPositionMs() ?: 0L) + 10_000L)
                        return true
                    }
                    "Back" -> {
                        finish()
                        return true
                    }
                    "Info" -> {
                        overlayHideHandler.removeCallbacks(hideOverlayRunnable)
                        liveTop?.visibility = View.VISIBLE
                        liveBottom?.visibility = View.VISIBLE
                        overlayHideHandler.postDelayed(hideOverlayRunnable, 4_000)
                        return true
                    }
                    "Guide" -> {
                        val launch = packageManager.getLaunchIntentForPackage(packageName)
                        if (launch != null) {
                            launch.putExtra("goto_section", "GUIDE")
                            launch.addFlags(
                                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP,
                            )
                            startActivity(launch)
                            finish()
                        }
                        return launch != null
                    }
                    "Record" -> {
                        if (channelId > 0 && url != null) {
                            lifecycleScope.launch {
                                recordingRepository.schedule(
                                    channelId, channelName, url!!,
                                    System.currentTimeMillis(), 30 * 60_000L,
                                )
                            }
                            Toast.makeText(this, "Recording scheduled", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Recording is available for live TV", Toast.LENGTH_SHORT).show()
                        }
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun revealExtras() {
        centralControls?.visibility = View.VISIBLE
        topRightPanel?.visibility = View.VISIBLE
        centralControls?.startAnimation(
            android.view.animation.AnimationUtils.loadAnimation(
                this, com.greatest.player.core.R.anim.player_fade_in,
            ),
        )
        topRightPanel?.startAnimation(
            android.view.animation.AnimationUtils.loadAnimation(
                this, com.greatest.player.core.R.anim.player_slide_up,
            ),
        )
    }

    private fun togglePlayback() {
        overlayPlaying = !overlayPlaying
        engine?.setPlaying(overlayPlaying)
        val icon = if (overlayPlaying) {
            com.greatest.player.core.R.drawable.ic_player_pause
        } else {
            com.greatest.player.core.R.drawable.ic_player_play
        }
        bottomPlayButton?.setImageResource(icon)
        centralPlayButton?.setImageResource(icon)
    }

    /** Real engine/video/filter/sleep state shown in the player info panel. */
    private fun showProperties() {
        val size = engine?.videoSize()
        val plan = PlayerFilters.resolve(
            shaderPrefs.state.value, upscalerPrefs.enabled.value, activeEngine(),
        )
        val sleep = if (sleepRunnable != null) {
            "${sleepRemainingMs / 60_000L}m ${(sleepRemainingMs / 1_000L) % 60}s"
        } else {
            "off"
        }
        val text = listOf(
            "Engine: ${activeEngine().name}",
            "Video: ${size?.first ?: "?"} x ${size?.second ?: "?"}",
            "Video filters: ${plan.badge}",
            "Sleep timer: $sleep",
            "Panels: ${if (secondEngine != null) "2" else "1"}",
        ).joinToString("\n")
        android.app.AlertDialog.Builder(this)
            .setTitle("Playback properties")
            .setMessage(text)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    /** Only the focused panel produces audio; the other is muted but keeps playing. */
    private fun applyAudioFocus() {
        engine?.setAudioEnabled(activePanel == 0)
        secondEngine?.setAudioEnabled(activePanel == 1)
        val accent = android.graphics.Color.rgb(0x21, 0x96, 0xF3)
        fun focusBorder() = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            setStroke((2 * resources.displayMetrics.density).toInt(), accent)
            cornerRadius = 8 * resources.displayMetrics.density
        }
        panelA.foreground = if (activePanel == 0) focusBorder() else null
        panelB.foreground = if (activePanel == 1) focusBorder() else null
    }

    private fun setActivePanel(panel: Int) {
        if (activePanel == panel) return
        activePanel = panel
        applyAudioFocus()
    }

    /** Two panels play at once: primary keeps its engine, secondary is a private Exo engine. */
    private fun applyMultiViewLayout() {
        val mode = multiViewPrefs.state.value.mode
        panels.orientation = if (mode == com.greatest.player.core.player.MultiViewLayout.STACKED) {
            LinearLayout.VERTICAL
        } else {
            LinearLayout.HORIZONTAL
        }
        val weights = com.greatest.player.core.player.MultiViewPrefs.weights(mode)
        val vertical = panels.orientation == LinearLayout.VERTICAL
        listOf(panelA to weights.first, panelB to weights.second).forEach { (panel, weight) ->
            (panel.layoutParams as LinearLayout.LayoutParams).apply {
                this.weight = weight
                if (vertical) {
                    width = LinearLayout.LayoutParams.MATCH_PARENT
                    height = 0
                } else {
                    width = 0
                    height = LinearLayout.LayoutParams.MATCH_PARENT
                }
            }
        }
        panelA.requestLayout()
        panelB.requestLayout()
    }

    private fun releaseSecondPanel() {
        secondEngine?.release()
        secondEngine = null
        activePanel = 0
        panelB.visibility = View.GONE
        applyMultiViewLayout()
        applyAudioFocus()
    }

    private fun startSecondPanel(target: String, name: String) {
        val view = secondPlayerView ?: return
        releaseSecondPanel()
        val created = runCatching {
            engineFactory.create(PlaybackEngineId.EXOPLAYER, view, textureView)
        }.getOrElse { error ->
            Toast.makeText(this, "Second panel failed: ${error.message}", Toast.LENGTH_LONG).show()
            return
        }
        created.onError = { message ->
            runOnUiThread {
                Toast.makeText(this, "Second panel stopped: $message", Toast.LENGTH_LONG).show()
                // A failed second panel must not steal focus or silence the primary stream.
                multiViewPrefs.clear()
                releaseSecondPanel()
            }
        }
        created.setUpscalerEnabled(upscalerPrefs.enabled.value)
        created.refreshFilters()
        secondEngine = created
        secondLabel?.text = "Exo · $name"
        multiViewPrefs.setSecond(target, name)
        activePanel = 1
        panelB.visibility = View.VISIBLE
        applyMultiViewLayout()
        applyAudioFocus()
        runCatching { created.start(target) }
            .onFailure {
                Toast.makeText(this, "Second panel could not start", Toast.LENGTH_LONG).show()
                multiViewPrefs.clear()
                releaseSecondPanel()
            }
    }

    /** Category -> channel picker plus a layout selector; second panel uses Exo. */
    private fun showMultiViewDialog() {
        if (overlayChannels.isEmpty()) {
            Toast.makeText(this, "No channels available", Toast.LENGTH_SHORT).show()
            return
        }
        val groups = overlayChannels
            .map { it.groupName?.takeIf { it.isNotBlank() } ?: "Other" }
            .distinct()
            .sorted()
        val modes = com.greatest.player.core.player.MultiViewLayout.entries
        val builder = android.app.AlertDialog.Builder(this)
            .setTitle("Multi-view - choose layout")
            .setItems(modes.map { it.name.replace('_', ' ') }.toTypedArray()) { _, which ->
                val mode = modes[which]
                multiViewPrefs.setMode(mode)
                applyMultiViewLayout()
                showChannelPicker(groups)
            }
            .setNeutralButton("Close second panel") { _, _ ->
                releaseSecondPanel()
                multiViewPrefs.clear()
            }
            .setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun showChannelPicker(groups: List<String>) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Second panel - category")
            .setItems(groups.toTypedArray()) { _, which ->
                val category = groups[which]
                val members = overlayChannels.filter {
                    (it.groupName?.takeIf { it.isNotBlank() } ?: "Other") == category
                }
                android.app.AlertDialog.Builder(this)
                    .setTitle(category)
                    .setItems(members.map { it.name }.toTypedArray()) { _, index ->
                        val channel = members[index]
                        startSecondPanel(channel.url, channel.name)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /** Main-thread sleep timer: ticks once a second, then pauses and hides the overlay. */
    private fun scheduleSleep(minutes: Long) {
        cancelSleep()
        sleepRemainingMs = minutes * 60_000L
        sleepDeadlineMs = System.currentTimeMillis() + sleepRemainingMs
        val runnable = object : Runnable {
            override fun run() {
                if (isFinishing || isDestroyed) return
                sleepRemainingMs = sleepDeadlineMs - System.currentTimeMillis()
                if (sleepRemainingMs <= 0) {
                    sleepRemainingMs = 0L
                    sleepRunnable = null
                    overlayPlaying = false
                    engine?.setPlaying(false)
                    hideOverlayRunnable.run()
                    updateSleepText()
                } else {
                    updateSleepText()
                    sleepHandler.postDelayed(this, 1_000L)
                }
            }
        }
        sleepRunnable = runnable
        sleepTimerPrefs.start(minutes.toInt())
        updateSleepText()
        sleepHandler.postDelayed(runnable, 1_000L)
    }

    private fun cancelSleep() {
        sleepRunnable?.let { sleepHandler.removeCallbacks(it) }
        sleepRunnable = null
        sleepDeadlineMs = 0L
        sleepRemainingMs = 0L
        sleepTimerPrefs.clear()
        updateSleepText()
    }

    private fun updateSleepText() {
        val active = sleepRunnable != null
        sleepText?.text = if (!active) {
            "Sleep: off"
        } else {
            val seconds = sleepRemainingMs / 1_000L
            "Sleep: ${seconds / 60}m ${seconds % 60}s"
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
        updateFxBadge()
        hideErrorOverlay()
        textureView.visibility = if (next == PlaybackEngineId.MPV) {
            View.VISIBLE
        } else {
            View.GONE
        }
        playerView.visibility = if (next == PlaybackEngineId.EXOPLAYER) View.VISIBLE else View.GONE
        releaseEngine()
        if (next == PlaybackEngineId.MPV && mpvSurface == null) {
            // Surface not ready yet; the SurfaceTextureListener triggers the start.
            surfacePendingStart = true
            return
        }
        startCurrentEngine()
    }

    private fun startCurrentEngine() {
        val id = currentEngineId ?: return
        val uri = url ?: return
        val created = runCatching { engineFactory.create(id, playerView, textureView) }
            .getOrElse { error ->
                onEngineFailed(error.message)
                return
            }
        created.onError = { message ->
            runOnUiThread { onEngineFailed(message) }
        }
        created.setShaderProblemListener { message ->
            runOnUiThread { Toast.makeText(this, message, Toast.LENGTH_LONG).show() }
        }
        created.onReady = {
            runOnUiThread {
                if (resumeMs > 0) created.seekTo(resumeMs)
            }
        }
        // A fallback engine (or a restart) must inherit the current filter selection.
        created.setUpscalerEnabled(upscalerPrefs.enabled.value)
        created.refreshFilters()
        engine = created
        applyAudioFocus()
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
                text = "Retry with ${when (id) {
                    PlaybackEngineId.MPV -> "mpv"
                    PlaybackEngineId.EXOPLAYER -> "ExoPlayer"
                }}"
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

    /** External player owns the screen; coming back means the session is over. */
    override fun onResume() {
        super.onResume()
        if (externalLaunched) finish()
    }

    /** Returns true when an external app accepted the stream. */
    private fun launchExternal(): Boolean {
        val target = url?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return false
        val intent = Intent(Intent.ACTION_VIEW, target)
        if (runCatching { startActivity(intent) }.isFailure) {
            Toast.makeText(this, "No external video player installed", Toast.LENGTH_LONG).show()
            return false
        }
        externalLaunched = true
        return true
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
        overlayHideHandler.removeCallbacks(hideOverlayRunnable)
        cancelSleep()
        castController?.removeListener(castListener)
        castController = null
        releaseSecondPanel()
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
        val MATCH_PARENT = android.view.ViewGroup.LayoutParams.MATCH_PARENT
        val WRAP_CONTENT = android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        fun rounded(color: String, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(radius).toFloat()
        }
        fun time(millis: Long) =
            java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(millis))
        fun progressBar(interactive: Boolean = false) = android.widget.SeekBar(this).apply {
            max = 1000
            isEnabled = interactive
            progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#2E8DEF"))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#B7DCFF"))
            if (interactive) {
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: android.widget.SeekBar?, p: Int, fromUser: Boolean) = Unit
                    override fun onStartTrackingTouch(sb: android.widget.SeekBar?) { overlaySeeking = true }
                    override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {
                        overlaySeeking = false
                        val duration = engine?.durationMs() ?: 0L
                        if (sb != null && duration > 0) {
                            engine?.seekTo((sb.progress.toLong() * duration) / 1000)
                        }
                    }
                })
            }
        }
        fun loadLogo(url: String, into: ImageView) {
            lifecycleScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        val request = okhttp3.Request.Builder().url(url).build()
                        httpClient.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                android.graphics.BitmapFactory.decodeStream(response.body?.byteStream())
                            } else null
                        }
                    }.getOrNull()
                }
                if (bitmap != null) into.setImageBitmap(bitmap)
            }
        }

        // Top: group + clock, big channel name and programme on the left (4.jpeg).
        val group = TextView(this).apply { textSize = 12f; setTextColor(Color.parseColor("#B7DCFF")) }
        val clock = TextView(this).apply {
            textSize = 14f; setTextColor(Color.WHITE); gravity = Gravity.END
        }
        val fx = TextView(this).apply {
            fxBadge = this
            textSize = 12f
            setTextColor(Color.parseColor("#5CB4F2"))
            gravity = Gravity.CENTER
        }
        val sleep = TextView(this).apply {
            sleepText = this
            textSize = 12f
            setTextColor(Color.parseColor("#A9CCE8"))
            gravity = Gravity.END
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        header.addView(group, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(fx, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(sleep, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(clock, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        updateFxBadge()
        updateSleepText()
        val name = TextView(this).apply {
            overlayNameText = this
            text = channelName
            textSize = 30f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            maxLines = 1
        }
        val programme = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#D7EAFA"))
            maxLines = 1
        }
        val topBar = progressBar()
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(8))
        }
        top.addView(header)
        top.addView(name, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
        top.addView(programme, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(2) })
        top.addView(topBar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
        root.addView(top, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
        liveTop = top

        // Bottom: TV icon + EPG info, progress, big quick cards and channel strip.
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded("#D91A1A1A", 4)
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        info.addView(TextView(this).apply {
            text = "TV"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            background = rounded("#4A4A4A", 6)
        }, LinearLayout.LayoutParams(dp(52), dp(52)))
        val epgTitle = TextView(this).apply {
            overlayEpgTitle = this
            text = channelName
            textSize = 20f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            maxLines = 1
        }
        val epgMeta = TextView(this).apply { textSize = 12f; setTextColor(Color.parseColor("#A9CCE8")) }
        val badges = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("TV-US", "SD 720", "1080p").forEach { label ->
            badges.addView(TextView(this).apply {
                text = label
                textSize = 9f
                setTextColor(Color.parseColor("#D7EAFA"))
                setPadding(dp(5), dp(2), dp(5), dp(2))
                background = rounded("#424242", 6)
            }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(4) })
        }
        val infoText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        infoText.addView(epgTitle)
        infoText.addView(epgMeta)
        infoText.addView(badges)
        info.addView(infoText, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        bottom.addView(info)
        val seekBar = progressBar(interactive = true)
        bottom.addView(seekBar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = dp(8)
        })

        fun iconButton(icon: Int, action: () -> Unit) = ImageButton(this).apply {
            setImageResource(icon)
            setColorFilter(Color.WHITE)
            setBackgroundResource(com.greatest.player.core.R.drawable.player_control_bg)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener { action() }
        }
        fun seek(deltaMs: Long) {
            engine?.let { it.seekTo((it.currentPositionMs() + deltaMs).coerceAtLeast(0)) }
        }
        fun nextChannel() {
            val next = overlayChannels.firstOrNull { it.id != channelId } ?: overlayChannels.firstOrNull()
            next?.let { PlayerActivity.start(this, it.url, it.id, it.name); finish() }
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_rew) { seek(-10_000L) },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        lateinit var playButton: ImageButton
        playButton = iconButton(
            if (overlayPlaying) com.greatest.player.core.R.drawable.ic_player_pause
            else com.greatest.player.core.R.drawable.ic_player_play,
        ) {
            togglePlayback()
        }
        bottomPlayButton = playButton
        controls.addView(playButton, LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_ff) { seek(10_000L) },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_stop) { finish() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_prev) {
            overlayChannels.firstOrNull()?.let { PlayerActivity.start(this, it.url, it.id, it.name); finish() }
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_next) { nextChannel() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_record) {
            if (channelId > 0 && !url.isNullOrBlank()) {
                lifecycleScope.launch {
                    recordingRepository.schedule(
                        channelId, channelName, url!!, System.currentTimeMillis(), 30 * 60_000L,
                    )
                }
                Toast.makeText(this, "Recording scheduled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Recording is available for live TV", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        bottom.addView(controls, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = dp(6)
        })

        fun textButton(label: String, icon: Int? = null, action: () -> Unit) = Button(this).apply {
            text = label
            textSize = 11f
            if (icon != null) setCompoundDrawablesWithIntrinsicBounds(icon, 0, 0, 0)
            setBackgroundResource(com.greatest.player.core.R.drawable.player_control_bg)
            setTextColor(Color.WHITE)
            setOnClickListener { action() }
        }
        val tools = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tools.addView(textButton("Tracks", com.greatest.player.core.R.drawable.ic_player_tracks) {
            val tracks = engine?.tracks().orEmpty()
            if (tracks.isEmpty()) {
                Toast.makeText(this@PlayerActivity, "No tracks available", Toast.LENGTH_SHORT).show()
                return@textButton
            }
            val options = mutableListOf<Pair<String, PlayerTrack?>>()
            if (tracks.any { it.type == TrackKind.SUBTITLE }) {
                options += "Subtitles: Off" to PlayerTrack(0, TrackKind.SUBTITLE, "Off", false)
            }
            tracks.forEach { track ->
                options += "${track.type}: ${track.label}${if (track.selected) " •" else ""}" to track
            }
            android.app.AlertDialog.Builder(this@PlayerActivity)
                .setTitle("Tracks")
                .setItems(options.map { it.first }.toTypedArray()) { _, which ->
                    options[which].second?.let { engine?.selectTrack(it) }
                }
                .show()
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        tools.addView(textButton(
            "Subtitles",
            com.greatest.player.core.R.drawable.ic_player_subtitles,
        ) {
            val subs = engine?.tracks().orEmpty().filter { it.type == TrackKind.SUBTITLE }
            if (subs.isEmpty()) {
                Toast.makeText(this, "No subtitles available", Toast.LENGTH_SHORT).show()
                return@textButton
            }
            val options = mutableListOf<Pair<String, PlayerTrack?>>()
            options += "Subtitles: Off" to PlayerTrack(0, TrackKind.SUBTITLE, "Off", false)
            subs.forEach { options += it.label to it }
            android.app.AlertDialog.Builder(this)
                .setTitle("Subtitles")
                .setItems(options.map { it.first }.toTypedArray()) { _, which ->
                    options[which].second?.let { engine?.selectTrack(it) }
                }
                .show()
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        tools.addView(textButton("Aspect", com.greatest.player.core.R.drawable.ic_player_aspect) {
            val modes = AspectMode.entries
            android.app.AlertDialog.Builder(this@PlayerActivity)
                .setTitle("Aspect")
                .setItems(modes.map { it.name }.toTypedArray()) { _, which ->
                    engine?.setAspect(modes[which])
                }
                .show()
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        listOf(10L, 30L, 60L).forEach { minutes ->
            tools.addView(textButton(
                "Sleep ${minutes}m",
                com.greatest.player.core.R.drawable.ic_player_sleep,
            ) { scheduleSleep(minutes) },
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        tools.addView(textButton("Sleep off", com.greatest.player.core.R.drawable.ic_player_sleep) { cancelSleep() },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        tools.addView(textButton(
            "Multi-view",
            com.greatest.player.core.R.drawable.ic_player_multiview,
        ) { showMultiViewDialog() },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        fourKButton = textButton(
            if (upscalerPrefs.enabled.value) "4K ON" else "4K OFF",
            com.greatest.player.core.R.drawable.ic_player_aspect,
        ) {
            upscalerPrefs.setEnabled(!upscalerPrefs.enabled.value)
        }
        tools.addView(fourKButton, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        bottom.addView(
            HorizontalScrollView(this).apply { addView(tools) },
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) },
        )

        fun sectionCard(label: String, icon: Int, section: String) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded("#1B1B1B", 4)
            setPadding(dp(8), dp(10), dp(8), dp(10))
            addView(ImageView(this@PlayerActivity).apply { setImageResource(icon) },
                LinearLayout.LayoutParams(dp(28), dp(28)))
            addView(TextView(this@PlayerActivity).apply {
                text = label
                textSize = 12f
                setTextColor(Color.WHITE)
            })
            setOnClickListener {
                val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    putExtra("goto_section", section)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                } ?: return@setOnClickListener
                startActivity(intent)
                finish()
            }
        }
        val cards = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        cards.addView(sectionCard("TV guide", android.R.drawable.ic_dialog_dialer, "GUIDE"),
            LinearLayout.LayoutParams(dp(150), dp(80)))
        cards.addView(sectionCard("History", android.R.drawable.ic_menu_recent_history, "HISTORY"),
            LinearLayout.LayoutParams(dp(150), dp(80)).apply { leftMargin = dp(6) })
        val channelCards = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        cards.addView(channelCards, LinearLayout.LayoutParams(WRAP_CONTENT, dp(80)).apply {
            leftMargin = dp(6)
        })
        bottom.addView(HorizontalScrollView(this).apply { addView(cards) },
            LinearLayout.LayoutParams(MATCH_PARENT, dp(80)).apply { topMargin = dp(10) })

        val icons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            android.R.drawable.ic_dialog_dialer to "GUIDE",
            android.R.drawable.ic_menu_search to "GUIDE",
            android.R.drawable.ic_menu_share to "HISTORY",
            android.R.drawable.ic_lock_silent_mode_off to "HISTORY",
        ).forEach { (icon, section) ->
            icons.addView(ImageView(this).apply {
                setImageResource(icon)
                setColorFilter(Color.parseColor("#B7DCFF"))
                setOnClickListener {
                    val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                        putExtra("goto_section", section)
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    } ?: return@setOnClickListener
                    startActivity(intent)
                    finish()
                }
            }, LinearLayout.LayoutParams(0, dp(28), 1f))
        }
        bottom.addView(icons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = dp(6)
        })
        root.addView(bottom, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM)
            .apply { bottomMargin = dp(56) })
        liveBottom = bottom

        // TiviMate-style central playback block: five icon buttons over the video.
        centralControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded("#99000000", 20)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            visibility = View.GONE
        }
        centralControls?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_prev) {
            overlayChannels.firstOrNull()?.let { PlayerActivity.start(this, it.url, it.id, it.name); finish() }
        }, LinearLayout.LayoutParams(dp(56), dp(56)))
        centralControls?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_rew) { seek(-10_000L) },
            LinearLayout.LayoutParams(dp(56), dp(56)))
        centralPlayButton = iconButton(
            if (overlayPlaying) com.greatest.player.core.R.drawable.ic_player_pause
            else com.greatest.player.core.R.drawable.ic_player_play,
        ) { togglePlayback() }
        centralControls?.addView(centralPlayButton, LinearLayout.LayoutParams(dp(56), dp(56)))
        centralControls?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_ff) { seek(10_000L) },
            LinearLayout.LayoutParams(dp(56), dp(56)))
        centralControls?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_stop) { finish() },
            LinearLayout.LayoutParams(dp(56), dp(56)))
        root.addView(
            centralControls,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )

        // Top-right utility panel: guide, properties, multi-view and PiP.
        topRightPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded("#99000000", 20)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            visibility = View.GONE
        }
        topRightPanel?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_guide) {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            launch?.let {
                it.putExtra("goto_section", "GUIDE")
                it.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(it)
                finish()
            }
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        topRightPanel?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_info) { showProperties() },
            LinearLayout.LayoutParams(dp(44), dp(44)))
        topRightPanel?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_multiview) { showMultiViewDialog() },
            LinearLayout.LayoutParams(dp(44), dp(44)))
        topRightPanel?.addView(iconButton(com.greatest.player.core.R.drawable.ic_player_pip) {
            if (android.os.Build.VERSION.SDK_INT >= 26 && packageManager.hasSystemFeature(
                    android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE,
                )
            ) {
                enterPictureInPictureMode()
            }
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(
            topRightPanel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ).apply { topMargin = dp(180) },
        )

        playerView.setControllerVisibilityListener(
            androidx.media3.ui.PlayerView.ControllerVisibilityListener { visibility ->
                liveTop?.visibility = visibility
                liveBottom?.visibility = visibility
                if (visibility == View.VISIBLE) revealExtras()
            },
        )
        // Deterministic auto-hide: any touch reveals the overlay, then it hides after 4 s.
        root.setOnTouchListener { _, _ ->
            liveTop?.visibility = View.VISIBLE
            liveBottom?.visibility = View.VISIBLE
            revealExtras()
            overlayHideHandler.removeCallbacks(hideOverlayRunnable)
            overlayHideHandler.postDelayed(hideOverlayRunnable, 4_000)
            false
        }
        overlayHideHandler.postDelayed(hideOverlayRunnable, 4_000)

        lifecycleScope.launch {
            while (true) {
                clock.text = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                    .format(java.util.Date())
                updateFxBadge()
                engine?.let { current ->
                    val pos = current.currentPositionMs().coerceAtLeast(0)
                    val dur = current.durationMs()
                    val fraction = if (dur > 0) ((pos * 1000) / dur).toInt().coerceIn(0, 1000) else 0
                    if (!overlaySeeking) {
                        topBar.progress = fraction
                        (bottom.getChildAt(1) as? android.widget.SeekBar)?.progress = fraction
                    }
                }
                kotlinx.coroutines.delay(1000)
            }
        }
        lifecycleScope.launch {
            val id = playlistRepository.observeActivePlaylistId().first() ?: return@launch
            val channels = playlistRepository.observeChannels(id).first()
            val epg = epgDao.observeNowForPlaylist(id, System.currentTimeMillis()).first()
                .associateBy { it.tvgId }
            val current = channels.firstOrNull { it.id == channelId }
            val nowTitle = current?.let { epg[it.tvgId]?.title }
            group.text = current?.groupName?.takeIf { it.isNotBlank() }
                ?: if (isVod) "VOD" else "Group 1"
            programme.text = nowTitle ?: if (isVod) "ON DEMAND" else "LIVE"
            epgTitle.text = nowTitle ?: channelName
            val currentEpg = current?.let { epg[it.tvgId] }
            epgMeta.text = listOfNotNull(
                currentEpg?.let { "${time(it.start)} – ${it.stop?.let(::time) ?: time(it.start + 3_600_000)}" },
                current?.groupName?.takeIf { it.isNotBlank() },
                "Channel $channelId",
            ).joinToString("  ·  ")
            overlayChannels = playbackRepository.recent()
                .mapNotNull { position -> channels.firstOrNull { it.id == position.channelId } }
                .distinctBy { it.id }
            val savedMultiView = multiViewPrefs.state.value
            if (savedMultiView.enabled && !savedMultiView.secondUrl.isNullOrBlank()) {
                startSecondPanel(
                    savedMultiView.secondUrl,
                    savedMultiView.secondName ?: "Second panel",
                )
            }
            overlayChannels.forEachIndexed { index, channel ->
                val logo = channel.logo
                channelCards.addView(LinearLayout(this@PlayerActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        background = rounded("#1B1B1B", 4)
                        setPadding(dp(8), dp(6), dp(8), dp(6))
                        if (!logo.isNullOrBlank()) {
                            addView(ImageView(this@PlayerActivity).apply {
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                adjustViewBounds = true
                                loadLogo(logo, this)
                            }, LinearLayout.LayoutParams(dp(44), dp(26)))
                        } else {
                            addView(TextView(this@PlayerActivity).apply {
                                text = "TV"
                                textSize = 14f
                                setTextColor(Color.WHITE)
                                setTypeface(null, android.graphics.Typeface.BOLD)
                            })
                        }
                        addView(TextView(this@PlayerActivity).apply {
                            text = "${index + 1} ${channel.name}"
                            textSize = 11f
                            setTextColor(Color.WHITE)
                            maxLines = 1
                        })
                        addView(TextView(this@PlayerActivity).apply {
                            text = epg[channel.tvgId]?.title ?: "Sample program"
                            textSize = 10f
                            setTextColor(Color.parseColor("#A9CCE8"))
                            maxLines = 1
                        })
                        setOnClickListener {
                            PlayerActivity.start(
                                this@PlayerActivity, channel.url, channel.id, channel.name,
                            )
                            finish()
                        }
                    }, LinearLayout.LayoutParams(dp(150), dp(80)))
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
        private const val EXTRA_IS_VOD = "extra_is_vod"
        private const val EXTRA_TITLE = "extra_title"

        fun start(
            context: Context,
            url: String,
            channelId: Long = -1L,
            name: String = "",
            isVod: Boolean = false,
            title: String? = null,
        ) {
            context.startActivity(
                Intent(context, PlayerActivity::class.java)
                    .putExtra(EXTRA_URL, url)
                    .putExtra(EXTRA_CHANNEL_ID, channelId)
                    .putExtra(EXTRA_NAME, name)
                    .putExtra(EXTRA_IS_VOD, isVod)
                    .putExtra(EXTRA_TITLE, title)
            )
        }
    }
}


