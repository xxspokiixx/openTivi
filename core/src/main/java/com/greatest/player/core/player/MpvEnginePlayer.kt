package com.greatest.player.core.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import `is`.xyz.mpv.MPVLib
import `is`.xyz.mpv.MPVNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.io.File

/**
 * mpv engine (the same libmpv family used by mpvRx) rendered into the shared TextureView.
 * Initialization is process-wide: media3/VLC fallbacks can recreate this engine, so create/init
 * run only once. Ordering follows mpvlib's BaseMPVView (options before init, surface before load).
 */
class MpvEnginePlayer(
    private val context: Context,
    private val textureView: TextureView,
    private val shaderPrefs: MpvShaderPrefs,
) : EnginePlayer {

    override var onError: ((message: String?) -> Unit)? = null
    override var onReady: (() -> Unit)? = null
    private val main = Handler(Looper.getMainLooper())
    private var readyFired = false
    private var errorCount = 0
    private var bufferingCount = 0
    private var attachedSurface: Surface? = null
    private var shaderProblemListener: ((String) -> Unit)? = null
    private var shaderProblemHandled = false
    private var upscalerEnabled = false
    private var lastShaderPaths: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val logObserver = object : MPVLib.LogObserver {
        override fun logMessage(prefix: String, level: Int, text: String) {
            if (shaderProblemHandled) return
            val gpuFailure = text.contains("Failed initializing any suitable GPU context") ||
                text.contains("Error opening/initializing the VO window") ||
                text.contains("Missing surface pointer")
            val shaderFailure = text.contains("Unrecognized PARAM TYPE") ||
                text.contains("no hooked textures")
            // mpv logs some fatal VO lines at verbose level; match by text first.
            if (!gpuFailure && !shaderFailure && level < MPVLib.MpvLogLevel.MPV_LOG_LEVEL_ERROR) {
                return
            }
            shaderProblemHandled = true
            main.post {
                val current = shaderPrefs.state.value
                val cleaned = if (gpuFailure) {
                    MpvShaderPrefs.State()
                } else {
                    current.copy(
                        enabled = current.enabled - MpvShaderPrefs.State.CAS -
                            MpvShaderPrefs.State.SSIM_SUPERRES,
                        fsrcnnx = MpvShaderPrefs.State.FSRCNNX_NONE,
                    )
                }
                shaderPrefs.save(cleaned)
                shaderProblemListener?.invoke(
                    if (gpuFailure) "GPU filters failed; filters disabled"
                    else "Incompatible shader disabled",
                )
                if (gpuFailure) onError?.invoke("mpv GPU context failed")
            }
        }
    }

    private val observer = object : MPVLib.EventObserver {
        override fun eventProperty(property: String) = Unit
        override fun eventProperty(property: String, value: Long) = Unit
        override fun eventProperty(property: String, value: Boolean) = Unit
        override fun eventProperty(property: String, value: String) = Unit
        override fun eventProperty(property: String, value: Double) = Unit
        override fun eventProperty(property: String, value: MPVNode) = Unit
        override fun event(eventId: Int, data: MPVNode) {
            when (eventId) {
                MPVLib.MpvEvent.MPV_EVENT_FILE_LOADED -> main.post {
                    if (!readyFired) {
                        readyFired = true
                        onReady?.invoke()
                    }
                }
                MPVLib.MpvEvent.MPV_EVENT_VIDEO_RECONFIG -> main.post {
                    attachedSurface?.let { MPVLib.attachSurface(it) }
                }
                MPVLib.MpvEvent.MPV_EVENT_END_FILE -> main.post {
                    if (!readyFired) {
                        errorCount++
                        onError?.invoke("mpv could not open the stream")
                    }
                }
            }
        }
    }

    init {
        synchronized(INIT_LOCK) {
            if (!initialized) {
                MPVLib.create(context.applicationContext)
                MPVLib.setOptionString("config", "no")
                // IPTV URLs are plain HLS; the youtube-dl hook only adds failed subprocesses.
                MPVLib.setOptionString("ytdl", "no")
                MPVLib.setOptionString("vo", "gpu")
                MPVLib.setOptionString("hwdec", "mediacodec")
                MPVLib.setOptionString("profile", "fast")
                MPVLib.setOptionString("idle", "once")
                MPVLib.setOptionString("force-window", "no")
                MPVLib.init()
                initialized = true
            }
        }
        MPVLib.addObserver(observer)
        MPVLib.addLogObserver(logObserver)
        scope.launch { shaderPrefs.state.collect { applyShaders() } }
        textureView.surfaceTexture?.let { attach(Surface(it)) }
    }

    private fun attach(surface: Surface) {
        attachedSurface = surface
        MPVLib.attachSurface(surface)
        MPVLib.setOptionString("force-window", "yes")
        MPVLib.setPropertyString(
            "android-surface-size", "${textureView.width}x${textureView.height}",
        )
    }

    /** Called from TextureView size changes; mpv needs the new output size. */
    /** Mirror mpv-android's surface lifecycle: release the VO before the surface dies. */
    fun onSurfaceDestroyed() {
        MPVLib.setPropertyString("vo", "null")
        MPVLib.setOptionString("force-window", "no")
        MPVLib.detachSurface()
        attachedSurface = null
        lastShaderPaths = null
    }

    fun onSurfaceSizeChanged(width: Int, height: Int) {
        MPVLib.setPropertyString("android-surface-size", "${width}x${height}")
        // mpv reinitializes its VO on resize and needs a live surface pointer again.
        // Always hand mpv a fresh Surface after a resize: the old one may be stale.
        textureView.surfaceTexture?.let { texture ->
            attachedSurface?.release()
            attach(Surface(texture))
        }
    }

    override fun start(uri: String) {
        // A layout change can invalidate the old surface; always verify before loadfile.
        if (attachedSurface == null || attachedSurface?.isValid != true) {
            textureView.surfaceTexture?.let {
                attachedSurface?.release()
                attach(Surface(it))
            }
        }
        // Stop first: changing glsl-shaders on a live VO can reinitialize GPU without
        // a surface pointer and leave a black screen with no audio.
        MPVLib.command("stop")
        applyShaders(force = true)
        MPVLib.command("loadfile", uri, "replace")
        MPVLib.setPropertyBoolean("pause", false)
    }

    private fun applyShaders(force: Boolean = false) {
        val names = PlayerFilters.resolve(
            shaderPrefs.state.value, upscalerEnabled, PlaybackEngineId.MPV,
        ).shaders
        val paths = if (names.isEmpty()) {
            ""
        } else {
            val dir = File(context.filesDir, "mpv-shaders").also { it.mkdirs() }
            names.mapNotNull { name ->
                val target = File(dir, name)
                runCatching {
                    context.assets.open("mpv-shaders/$name").use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    }
                }.getOrNull()
                target.absolutePath.takeIf { target.exists() }
            }.joinToString(":")
        }
        if (!force && paths == lastShaderPaths) return
        lastShaderPaths = paths
        MPVLib.setPropertyString("glsl-shaders", paths)
    }

    override fun setUpscalerEnabled(enabled: Boolean) {
        upscalerEnabled = enabled
        applyShaders()
    }

    override fun setPlaying(playing: Boolean) {
        MPVLib.setPropertyBoolean("pause", !playing)
    }

    override fun setAudioEnabled(enabled: Boolean) {
        MPVLib.setPropertyBoolean("mute", !enabled)
    }

    override fun setShaderProblemListener(listener: (String) -> Unit) {
        shaderProblemListener = listener
    }

    override fun seekTo(positionMs: Long) {
        MPVLib.command("seek", (positionMs / 1000.0).toString(), "absolute")
    }

    override fun currentPositionMs(): Long =
        ((MPVLib.getPropertyDouble("time-pos") ?: 0.0) * 1000).toLong().coerceAtLeast(0)

    override fun durationMs(): Long =
        ((MPVLib.getPropertyDouble("duration") ?: 0.0) * 1000).toLong().coerceAtLeast(0)

    /** Reapply filters after the user changes them without restarting playback. */
    override fun refreshFilters() {
        applyShaders()
    }

    override fun tracks(): List<PlayerTrack> = runCatching {
        val count = MPVLib.getPropertyInt("track-list/count") ?: return@runCatching emptyList()
        (0 until count).mapNotNull { index ->
            val prefix = "track-list/$index/"
            val kind = when (MPVLib.getPropertyString("${prefix}type")) {
                "audio" -> TrackKind.AUDIO
                "sub" -> TrackKind.SUBTITLE
                "video" -> TrackKind.VIDEO
                else -> return@mapNotNull null
            }
            val id = MPVLib.getPropertyInt("${prefix}id") ?: (index + 1)
            val label = MPVLib.getPropertyString("${prefix}title")
                ?.takeIf { it.isNotBlank() }
                ?: MPVLib.getPropertyString("${prefix}lang")
                    ?.takeIf { it.isNotBlank() }
                ?: "$kind $id"
            val selected = MPVLib.getPropertyBoolean("${prefix}selected")
                ?: (MPVLib.getPropertyString("${prefix}selected") == "yes")
            PlayerTrack(id, kind, label, selected)
        }
    }.getOrDefault(emptyList())

    override fun selectTrack(track: PlayerTrack): Boolean = runCatching {
        val property = when (track.type) {
            TrackKind.AUDIO -> "aid"
            TrackKind.SUBTITLE -> "sid"
            TrackKind.VIDEO -> "vid"
        }
        MPVLib.command("set", property, if (track.id > 0) track.id.toString() else "no")
        true
    }.getOrDefault(false)

    override fun setAspect(mode: AspectMode) {
        MPVLib.setOptionString(
            "keepaspect-window",
            if (mode == AspectMode.FILL) "no" else "yes",
        )
        MPVLib.setPropertyString("video-aspect-override", "no")
        when (mode) {
            AspectMode.ZOOM -> MPVLib.setPropertyDouble("video-zoom", 0.25)
            AspectMode.ORIGINAL -> {
                MPVLib.setPropertyDouble("video-zoom", 0.0)
                MPVLib.setPropertyDouble("video-pan-x", 0.0)
                MPVLib.setPropertyDouble("video-pan-y", 0.0)
            }
            AspectMode.FIT, AspectMode.FILL -> MPVLib.setPropertyDouble("video-zoom", 0.0)
        }
    }

    override fun bufferingCount(): Int = bufferingCount

    override fun errorCount(): Int = errorCount

    override fun release() {
        scope.cancel()
        MPVLib.removeObserver(observer)
        MPVLib.removeLogObserver(logObserver)
        MPVLib.command("stop")
        attachedSurface?.let {
            MPVLib.detachSurface()
            it.release()
        }
        attachedSurface = null
    }

    private companion object {
        val INIT_LOCK = Any()
        @Volatile var initialized = false
    }
}
