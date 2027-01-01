package com.example.player

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.DecoderMode
import com.example.data.prefs.MpvDebandMode
import dev.jdtech.mpv.MPVLib
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MpvRxSnapshot(
  val isAvailable: Boolean = false,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val videoWidth: Int = 0,
  val videoHeight: Int = 0,
  val fps: Float = 0f,
  val videoBitrateKbps: Int = 0,
  val errorMessage: String? = null,
  val audioTracks: List<TrackOption> = emptyList(),
  val videoTracks: List<TrackOption> = emptyList(),
  val subtitleTracks: List<TrackOption> = emptyList(),
)

/**
 * Wraps dev.jdtech.mpv.MPVLib for the optional mpvRx playback engine with equalizer,
 * debanding, HDR tone-mapping, deinterlacing, and custom GLSL shader filters.
 *
 * Uses hwdec=mediacodec with vo=mediacodec_embed (direct Surface output) for hardware playback.
 * Ensures loadfile & vo are deferred until a valid SurfaceView Surface + size are attached,
 * preventing native SIGSEGV crashes on null/unconfigured ANativeWindow.
 */
class MpvRxController(private val context: Context) : MPVLib.EventObserver {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val _snapshot = MutableStateFlow(MpvRxSnapshot())
  val snapshot: StateFlow<MpvRxSnapshot> = _snapshot.asStateFlow()
  private val _playbackEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val playbackEnded: SharedFlow<Unit> = _playbackEnded.asSharedFlow()

  private var mpv: MPVLib? = null
  private var attachedSurface: Surface? = null
  private var boundSurface: Surface? = null
  private var activeSurfaceToken: Any? = null
  private var surfaceWidth = 0
  private var surfaceHeight = 0
  private var hasValidSurface = false
  private var lastPrefs: AppPreferences = AppPreferences()
  private var pendingUrl: String? = null
  private var currentLoadedUrl: String? = null
  private var activeHttpHeaders: Map<String, String> = emptyMap()
  private var userPaused = false
  private var pendingSeekOnLoadedSec: Double = 0.0
  private var isPausedByEof = false
  private var loadStartedAtMs = 0L
  private val mainHandler = Handler(Looper.getMainLooper())
  private var initializing = false
  private var initGeneration = 0

  fun isSupportedOnDevice(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

  fun ensureInitialized(prefs: AppPreferences): Boolean {
    lastPrefs = prefs
    if (mpv != null) return true
    if (!isSupportedOnDevice()) {
      _snapshot.update { it.copy(isAvailable = false, errorMessage = "mpvRx requires Android 8.0+") }
      return false
    }
    if (initializing) return false
    initializing = true
    val generation = initGeneration
    // libmpv create/init can block for seconds on low-RAM TVs and stall the main thread (ANR on
    // first play), so start it on a worker thread and adopt the instance when mpv is ready.
    Thread({
      val created = runCatching { createMpvInstance(prefs) }
      mainHandler.post {
        if (generation != initGeneration) {
          created.getOrNull()?.let { stale -> runCatching { stale.destroy() } }
          return@post
        }
        initializing = false
        val instance = created.getOrNull()
        if (instance == null) {
          val err = created.exceptionOrNull()
          _snapshot.update {
            it.copy(isAvailable = false, errorMessage = err?.localizedMessage ?: "libmpv unavailable")
          }
        } else {
          adoptMpv(instance)
        }
      }
    }, "mpv-init").start()
    return false
  }

  private fun usesDirectSurface(prefs: AppPreferences): Boolean =
    prefs.videoDecoder != DecoderMode.SOFTWARE && !prefs.forceSwDecoder

  private fun hwdecFor(prefs: AppPreferences): String =
    if (usesDirectSurface(prefs)) "mediacodec" else "no"

  private fun videoOutputFor(prefs: AppPreferences): String =
    if (usesDirectSurface(prefs)) "mediacodec_embed" else "gpu"

  private fun createMpvInstance(prefs: AppPreferences): MPVLib {
    val instance = MPVLib.create(context.applicationContext)
      ?: throw IllegalStateException("libmpv unavailable")
    // mpv.conf equivalent: hwdec=mediacodec + vo=mediacodec_embed (direct Surface output, no OpenGL).
    // Software decoding keeps the gpu output path; vo stays null until a Surface is attached.
    instance.setOptionString("config", "no")
    instance.setOptionString("vo", "null")
    instance.setOptionString("gpu-context", "android")
    instance.setOptionString("gpu-api", "opengl")
    instance.setOptionString("opengl-es", "yes")
    instance.setOptionString("hwdec", hwdecFor(prefs))
    instance.setOptionString("ao", "audiotrack,opensles")
    instance.setOptionString("tls-verify", "no")
    instance.setOptionString("cache", "yes")
    instance.setOptionString("demuxer-max-bytes", "${prefs.bufferSize.maxBufferMs * 1024}")
    instance.setOptionString("keep-open", "yes")
    instance.setOptionString("user-agent", prefs.userAgent.ifBlank { "VLC/3.0.18 LibVLC/3.0.18" })
    instance.setOptionString("audio-spdif", if (prefs.isAudioPassthroughEnabled) "ac3,eac3,dts,dts-hd,truehd" else "")
    instance.init()
    return instance
  }

  private fun adoptMpv(instance: MPVLib) {
    instance.observeProperty("pause", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
    instance.observeProperty("time-pos", MPVLib.MpvFormat.MPV_FORMAT_INT64)
    instance.observeProperty("duration", MPVLib.MpvFormat.MPV_FORMAT_INT64)
    instance.observeProperty("video-params/w", MPVLib.MpvFormat.MPV_FORMAT_INT64)
    instance.observeProperty("video-params/h", MPVLib.MpvFormat.MPV_FORMAT_INT64)
    instance.observeProperty("container-fps", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
    instance.observeProperty("video-bitrate", MPVLib.MpvFormat.MPV_FORMAT_INT64)
    instance.observeProperty("paused-for-cache", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
    instance.observeProperty("eof-reached", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
    instance.observeProperty("track-list/count", MPVLib.MpvFormat.MPV_FORMAT_INT64)
    instance.addObserver(this)
    mpv = instance
    _snapshot.update { it.copy(isAvailable = true, errorMessage = null) }
    // Resume the surface/output that was requested while mpv was starting.
    val surf = attachedSurface
    if (surf != null && surf.isValid && surfaceWidth > 0 && surfaceHeight > 0) {
      activateSurface(surf, surfaceWidth, surfaceHeight)
    }
  }

  fun updatePrefs(prefs: AppPreferences) {
    lastPrefs = prefs
    runCatching {
      mpv?.setPropertyString(
        "audio-spdif",
        if (prefs.isAudioPassthroughEnabled) "ac3,eac3,dts,dts-hd,truehd" else "",
      )
      mpv?.setPropertyString("hwdec", hwdecFor(prefs))
      if (hasValidSurface) mpv?.setPropertyString("vo", videoOutputFor(prefs))
    }
  }

  /** Adds an external subtitle file and selects it immediately. */
  fun addSubtitle(url: String, language: String? = null, label: String? = null) {
    runCatching {
      val args = mutableListOf("sub-add", url, "select")
      if (!label.isNullOrBlank() || !language.isNullOrBlank()) {
        args += label.orEmpty()
        if (!language.isNullOrBlank()) args += language
      }
      mpv?.command(args.toTypedArray())
    }
  }

  fun disableSubtitle() {
    runCatching { mpv?.setPropertyString("sid", "no") }
  }

  fun setSubtitleDelayMs(ms: Long) {
    runCatching { mpv?.setPropertyDouble("sub-delay", ms / 1000.0) }
  }

  fun setVolume(value: Int) {
    runCatching { mpv?.setPropertyInt("volume", value.coerceIn(0, 100)) }
  }

  fun attachSurfaceView(surfaceView: SurfaceView, prefs: AppPreferences) {
    lastPrefs = prefs
    // The newest SurfaceView owns the video output. Guide preview and fullscreen overlay swap
    // quickly; stale callbacks from the previous SurfaceView must not steal or clear the output.
    val token = Any()
    activeSurfaceToken = token
    surfaceView.holder.addCallback(
      object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
          if (activeSurfaceToken !== token) return
          activateSurface(holder.surface, surfaceView.width, surfaceView.height)
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
          if (activeSurfaceToken !== token) return
          activateSurface(holder.surface, width, height)
        }

        override fun surfaceDestroyed(holder: SurfaceHolder) {
          // Only the surface currently driving video matters, even if its view lost ownership.
          if (attachedSurface !== holder.surface) return
          hasValidSurface = false
          attachedSurface = null
          boundSurface = null
          // Keep audio/decoding alive but release the dead renderer so the next surface can take it.
          runCatching {
            mpv?.setPropertyString("vo", "null")
            mpv?.detachSurface()
          }
        }
      },
    )
    val existing = surfaceView.holder.surface
    if (existing != null && existing.isValid && surfaceView.width > 0 && surfaceView.height > 0) {
      activateSurface(existing, surfaceView.width, surfaceView.height)
    }
  }

  private fun activateSurface(surf: Surface?, width: Int, height: Int) {
    if (width <= 0 || height <= 0 || surf == null || !surf.isValid) return
    attachedSurface = surf
    surfaceWidth = width
    surfaceHeight = height
    if (!ensureInitialized(lastPrefs)) return
    runCatching {
      val newSurface = boundSurface !== surf
      // A fresh surface gets a clean video output: reusing the previous gpu context after its
      // SurfaceView died leaves mpv on vo=null (audio only, black fullscreen).
      if (newSurface) {
        mpv?.setPropertyString("vo", "null")
        mpv?.attachSurface(surf)
        boundSurface = surf
      }
      mpv?.setPropertyString("android-surface-size", "${width}x${height}")
      mpv?.setPropertyString("vo", videoOutputFor(lastPrefs))
      hasValidSurface = true
      applyFilters(lastPrefs)
      val nextPending = pendingUrl
      if (nextPending != null) {
        pendingUrl = null
        loadInternal(nextPending, pendingSeekOnLoadedSec)
      } else if (currentLoadedUrl != null && !userPaused) {
        mpv?.setPropertyBoolean("pause", false)
      }
    }
  }

  /** Recovers video output if mpv started/restarted playback while the surface was mid-switch. */
  private fun reassertVideoOutput() {
    if (!hasValidSurface) return
    val surf = attachedSurface ?: return
    if (!surf.isValid) return
    val instance = mpv ?: return
    val w = surfaceWidth
    val h = surfaceHeight
    if (w <= 0 || h <= 0) return
    runCatching {
      instance.setPropertyString("android-surface-size", "${w}x${h}")
      instance.setPropertyString("vo", videoOutputFor(lastPrefs))
    }
  }

  fun play(
    url: String,
    prefs: AppPreferences,
    startPositionMs: Long = 0L,
    headers: Map<String, String> = emptyMap(),
  ) {
    if (url.isBlank()) return
    activeHttpHeaders = headers
    updatePrefs(prefs)
    pendingSeekOnLoadedSec = (startPositionMs / 1000.0).coerceAtLeast(0.0)
    if (!ensureInitialized(prefs) || !hasValidSurface || attachedSurface?.isValid != true) {
      pendingUrl = url
      _snapshot.update { it.copy(isBuffering = true, errorMessage = null) }
      return
    }
    applyFilters(prefs)
    loadInternal(url, pendingSeekOnLoadedSec)
  }

  private fun loadInternal(url: String, startSec: Double) {
    val instance = mpv ?: return
    if (!hasValidSurface || attachedSurface?.isValid != true) {
      pendingUrl = url
      pendingSeekOnLoadedSec = startSec
      return
    }
    isPausedByEof = false
    loadStartedAtMs = System.currentTimeMillis()
    userPaused = false
    currentLoadedUrl = url
    pendingSeekOnLoadedSec = startSec
    _snapshot.update { it.copy(isBuffering = true, errorMessage = null, videoBitrateKbps = 0) }
    val headerField = activeHttpHeaders.entries.joinToString(",") { "${it.key}: ${it.value}" }
    runCatching { instance.setPropertyString("http-header-fields", headerField) }
    runCatching {
      instance.command(arrayOf("loadfile", url, "replace"))
      instance.setPropertyBoolean("pause", false)
    }.onFailure { err ->
      _snapshot.update { it.copy(isBuffering = false, errorMessage = err.localizedMessage) }
    }
  }

  fun applyFilters(prefs: AppPreferences) {
    lastPrefs = prefs
    val instance = mpv ?: return
    if (!hasValidSurface) return
    // vo=mediacodec_embed renders directly to the Surface; mpv video filters/shaders need the gpu vo.
    if (usesDirectSurface(prefs)) return
    runCatching {
      instance.setPropertyInt("brightness", prefs.mpvBrightness)
      instance.setPropertyInt("contrast", prefs.mpvContrast)
      instance.setPropertyInt("saturation", prefs.mpvSaturation)
      instance.setPropertyInt("gamma", prefs.mpvGamma)
      instance.setPropertyInt("hue", prefs.mpvHue)
      instance.setPropertyBoolean("deinterlace", prefs.mpvDeinterlace)
      instance.setPropertyString("tone-mapping", prefs.mpvToneMapping.id)

      val gpuDeband = prefs.mpvDebandMode == MpvDebandMode.GPU
      instance.setPropertyBoolean("deband", gpuDeband)
      if (gpuDeband) {
        instance.setPropertyInt("deband-iterations", prefs.mpvDebandIterations)
        instance.setPropertyInt("deband-threshold", prefs.mpvDebandThreshold)
        instance.setPropertyInt("deband-range", prefs.mpvDebandRange)
        instance.setPropertyInt("deband-grain", prefs.mpvDebandGrain)
      }

      val vfChain = MpvRxShaders.computeVfChain(prefs)
      if (vfChain.isBlank()) {
        instance.command(arrayOf("vf", "clr", ""))
      } else {
        instance.command(arrayOf("vf", "set", vfChain))
      }

      val shaderPaths = MpvRxShaders.resolveShaderPaths(context, prefs)
      if (shaderPaths.isEmpty()) {
        instance.command(arrayOf("change-list", "glsl-shaders", "clr", ""))
      } else {
        instance.command(arrayOf("change-list", "glsl-shaders", "set", shaderPaths.joinToString(":")))
      }
    }
  }

  fun togglePlayPause() {
    val instance = mpv ?: return
    runCatching {
      val paused = instance.getPropertyBoolean("pause") ?: false
      userPaused = !paused
      instance.setPropertyBoolean("pause", !paused)
    }
  }

  fun pause() {
    userPaused = true
    runCatching { mpv?.setPropertyBoolean("pause", true) }
  }

  fun stop() {
    pendingUrl = null
    currentLoadedUrl = null
    userPaused = false
    runCatching { mpv?.command(arrayOf("stop")) }
    _snapshot.update { it.copy(isPlaying = false, isBuffering = false) }
  }

  fun seekBy(deltaMs: Long) {
    val sec = deltaMs / 1000.0
    runCatching { mpv?.command(arrayOf("seek", sec.toString(), "relative")) }
  }

  fun seekTo(positionMs: Long) {
    val sec = (positionMs / 1000.0).coerceAtLeast(0.0)
    runCatching { mpv?.command(arrayOf("seek", sec.toString(), "absolute")) }
  }

  fun setSpeed(speed: Float) {
    runCatching { mpv?.setPropertyDouble("speed", speed.toDouble()) }
  }

  fun selectTrack(trackType: String, mpvTrackId: Int?) {
    val prop = when (trackType) {
      "audio" -> "aid"
      "video" -> "vid"
      "sub" -> "sid"
      else -> return
    }
    val value = mpvTrackId?.toString() ?: if (trackType == "sub") "no" else "auto"
    runCatching {
      mpv?.setPropertyString(prop, value)
      refreshTrackList()
    }
  }

  private fun refreshTrackList() {
    val instance = mpv ?: return
    val count = runCatching { instance.getPropertyInt("track-list/count") ?: 0 }.getOrDefault(0)
    val audios = mutableListOf<TrackOption>()
    val videos = mutableListOf<TrackOption>()
    val subs = mutableListOf<TrackOption>()
    for (i in 0 until count) {
      val type = instance.getPropertyString("track-list/$i/type").orEmpty()
      val id = instance.getPropertyInt("track-list/$i/id") ?: continue
      val title = instance.getPropertyString("track-list/$i/title").orEmpty()
      val lang = instance.getPropertyString("track-list/$i/lang")?.uppercase().orEmpty()
      val codec = instance.getPropertyString("track-list/$i/codec")?.uppercase().orEmpty()
      val selected = instance.getPropertyBoolean("track-list/$i/selected") ?: false
      val label = listOf(title, lang, codec).filter { it.isNotBlank() }.distinct().joinToString(" • ")
        .ifBlank { "${type.replaceFirstChar { it.uppercase() }} #$id" }
      val opt = TrackOption(group = null, trackIndex = i, label = label, isSelected = selected, mpvId = id)
      when (type) {
        "audio" -> audios.add(opt)
        "video" -> videos.add(opt)
        "sub" -> subs.add(opt)
      }
    }
    _snapshot.update { it.copy(audioTracks = audios, videoTracks = videos, subtitleTracks = subs) }
  }

  fun release() {
    hasValidSurface = false
    pendingUrl = null
    activeSurfaceToken = null
    boundSurface = null
    surfaceWidth = 0
    surfaceHeight = 0
    initGeneration++
    initializing = false
    val instance = mpv ?: return
    mpv = null
    runCatching {
      instance.removeObserver(this)
      instance.setPropertyString("vo", "null")
      instance.detachSurface()
      instance.destroy()
    }
    attachedSurface = null
  }

  override fun eventProperty(property: String) = Unit

  override fun eventProperty(property: String, value: Long) {
    scope.launch {
      when (property) {
        "time-pos" -> _snapshot.update { it.copy(positionMs = (value * 1000L).coerceAtLeast(0L)) }
        "duration" -> _snapshot.update { it.copy(durationMs = (value * 1000L).coerceAtLeast(0L)) }
        "video-params/w" -> _snapshot.update { it.copy(videoWidth = value.toInt().coerceAtLeast(0)) }
        "video-params/h" -> _snapshot.update { it.copy(videoHeight = value.toInt().coerceAtLeast(0)) }
        "video-bitrate" -> _snapshot.update { it.copy(videoBitrateKbps = (value / 1000L).toInt().coerceAtLeast(0)) }
        "track-list/count" -> refreshTrackList()
      }
    }
  }

  override fun eventProperty(property: String, value: Double) {
    scope.launch {
      if (property == "container-fps") {
        _snapshot.update { it.copy(fps = value.toFloat()) }
      }
    }
  }

  override fun eventProperty(property: String, value: Boolean) {
    scope.launch {
      when (property) {
        "pause" -> _snapshot.update { it.copy(isPlaying = !value) }
        "paused-for-cache" -> _snapshot.update { it.copy(isBuffering = value) }
        // libmpv JNI does not forward MPV_EVENT_END_FILE to observers; eof-reached is reliable.
        // Ignore the stale "true" carried over from the previous file right after loadfile.
        "eof-reached" -> if (value && !isPausedByEof && currentLoadedUrl != null &&
          System.currentTimeMillis() - loadStartedAtMs >= 1_500L
        ) {
          isPausedByEof = true
          _snapshot.update { it.copy(isBuffering = false, isPlaying = false) }
          _playbackEnded.tryEmit(Unit)
        }
      }
    }
  }

  override fun eventProperty(property: String, value: String) = Unit

  override fun event(eventId: Int) {
    scope.launch {
      when (eventId) {
        MPVLib.MpvEvent.MPV_EVENT_FILE_LOADED -> {
          reassertVideoOutput()
          val seekSec = pendingSeekOnLoadedSec
          pendingSeekOnLoadedSec = 0.0
          if (seekSec > 0.5) {
            runCatching { mpv?.command(arrayOf("seek", seekSec.toString(), "absolute")) }
          }
          _snapshot.update { it.copy(isBuffering = false, isPlaying = true, errorMessage = null) }
          refreshTrackList()
        }
        MPVLib.MpvEvent.MPV_EVENT_PLAYBACK_RESTART -> {
          reassertVideoOutput()
          _snapshot.update { it.copy(isBuffering = false, isPlaying = true, errorMessage = null) }
          refreshTrackList()
        }
      }
    }
  }
}
