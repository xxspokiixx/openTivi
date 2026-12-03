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
import kotlinx.coroutines.withContext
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val logObserver = object : MPVLib.LogObserver {
        override fun logMessage(prefix: String, level: Int, text: String) {
            if (shaderProblemHandled || level < MPVLib.MpvLogLevel.MPV_LOG_LEVEL_ERROR) return
            if (!text.contains("Unrecognized PARAM TYPE") &&
                !text.contains("no hooked textures")
            ) return
            shaderProblemHandled = true
            main.post {
                shaderPrefs.save(
                    shaderPrefs.state.value.copy(
                        enabled = shaderPrefs.state.value.enabled - MpvShaderPrefs.State.CAS,
                    ),
                )
                shaderProblemListener?.invoke("Incompatible shader disabled (FidelityFX CAS)")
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
    fun onSurfaceSizeChanged(width: Int, height: Int) {
        MPVLib.setPropertyString("android-surface-size", "${width}x${height}")
    }

    override fun start(uri: String) {
        if (attachedSurface == null) {
            textureView.surfaceTexture?.let { attach(Surface(it)) }
        }
        applyShaders()
        MPVLib.command("stop")
        MPVLib.command("loadfile", uri, "replace")
        MPVLib.setPropertyBoolean("pause", false)
    }

    private fun applyShaders() {
        val names = MpvShaders.resolve(shaderPrefs.state.value)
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
        MPVLib.setPropertyString("glsl-shaders", paths)
    }

    override fun setPlaying(playing: Boolean) {
        MPVLib.setPropertyBoolean("pause", !playing)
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
    suspend fun refreshShaders() = withContext(Dispatchers.Main) { applyShaders() }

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
