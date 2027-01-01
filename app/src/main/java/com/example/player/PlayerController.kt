package com.example.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.util.Log
import java.io.File
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.extractor.ts.TsExtractor
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioCapabilities
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.MediaSession
import com.example.R
import com.example.auto.CarPlaybackSource
import com.example.auto.DrivingGuard
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.DecoderMode
import com.example.data.prefs.DisplayMode
import com.example.data.prefs.PlayerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TrackOption(
  val group: TrackGroup?,
  val trackIndex: Int,
  val label: String,
  val isSelected: Boolean,
  val mpvId: Int? = null,
)

data class PlaybackProgress(
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
)

data class PlaybackUiState(
  val activeEngine: PlayerEngine = PlayerEngine.EXOPLAYER,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val currentUrl: String = "",
  val currentTitle: String = "",
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val videoWidth: Int = 0,
  val videoHeight: Int = 0,
  val audioCodec: String = "",
  val audioChannels: Int = 0,
  val videoFrameRate: Float = 0f,
  val videoBitrateKbps: Int = 0,
  val playbackSpeed: Float = 1.0f,
  val displayMode: DisplayMode = DisplayMode.NORMAL,
  val errorMessage: String? = null,
  val audioTracks: List<TrackOption> = emptyList(),
  val videoTracks: List<TrackOption> = emptyList(),
  val subtitleTracks: List<TrackOption> = emptyList(),
  val sleepRemainingMinutes: Int? = null,
  val externalSubtitleLabel: String = "",
  val subtitleDelayMs: Long = 0L,
) {
  fun resolutionBadge(showExactResolution: Boolean): String {
    if (videoWidth <= 0 || videoHeight <= 0) return ""
    if (showExactResolution) return "${videoWidth}x${videoHeight}"
    return when {
      videoHeight >= 2160 -> "4K"
      videoHeight >= 1080 -> "FHD"
      videoHeight >= 720 -> "HD"
      else -> "SD"
    }
  }

  fun audioBadge(): String {
    if (audioChannels <= 0 && audioCodec.isBlank()) return ""
    val ch = when {
      audioChannels >= 6 -> "5.1"
      audioChannels == 2 -> "Stereo"
      audioChannels == 1 -> "Mono"
      else -> ""
    }
    val codec = audioCodec.substringAfter("/").uppercase()
    return listOf(codec, ch).filter { it.isNotBlank() }.joinToString(" ")
  }
}

@OptIn(UnstableApi::class)
private const val JUST_PLAYER_PACKAGE = "com.brouken.player"

class PlayerController(private val context: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val _uiState = MutableStateFlow(PlaybackUiState())
  val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()
  private val _progress = MutableStateFlow(PlaybackProgress())
  val progress: StateFlow<PlaybackProgress> = _progress.asStateFlow()
  private val _playbackEnded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val playbackEnded: SharedFlow<Unit> = _playbackEnded.asSharedFlow()

  val mpvController = MpvRxController(context)

  private var _exoPlayer: ExoPlayer? = null
  private var _mediaSession: MediaSession? = null
  private val multiviewPlayers = mutableMapOf<Int, ExoPlayer>()
  private var progressJob: Job? = null
  private var sleepJob: Job? = null
  private var lastPrefs: AppPreferences? = null
  private var lastHeaders: Map<String, String> = emptyMap()
  private var activeHeaders: Map<String, String> = emptyMap()
  private var retriedFallbackUrlFor: String? = null
  private var retriedSwDecoderFor: String? = null
  private var forceSoftwareDecoderActive = false
  private var externalSubtitle: MediaItem.SubtitleConfiguration? = null
  private var externalSubtitleLabel: String = ""
  private var subtitleDelayMs: Long = 0L

  /** Enables AC3/EAC3/DTS passthrough negotiation when the device advertises support. */
  @OptIn(UnstableApi::class)
  private class AudioCapabilitiesFactory(context: Context) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
      context: Context,
      enableFloatOutput: Boolean,
      enableAudioOutputPlaybackParameters: Boolean,
    ): AudioSink? = DefaultAudioSink.Builder(context)
      .setAudioCapabilities(AudioCapabilities.getCapabilities(context))
      .setEnableFloatOutput(enableFloatOutput)
      .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParameters)
      .build()
  }

  init {
    DrivingGuard.start(context)
    scope.launch {
      mpvController.playbackEnded.collect {
        if (_uiState.value.activeEngine == PlayerEngine.MPVRX) _playbackEnded.tryEmit(Unit)
      }
    }
    scope.launch {
      mpvController.snapshot.collect { snap ->
        if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
          val prev = _uiState.value
          val next = prev.copy(
            isPlaying = snap.isPlaying,
            isBuffering = snap.isBuffering,
            positionMs = snap.positionMs,
            durationMs = snap.durationMs,
            videoWidth = snap.videoWidth,
            videoHeight = snap.videoHeight,
            videoFrameRate = snap.fps,
            videoBitrateKbps = snap.videoBitrateKbps,
            errorMessage = snap.errorMessage,
            audioTracks = snap.audioTracks,
            videoTracks = snap.videoTracks,
            subtitleTracks = snap.subtitleTracks,
          )
          val nextProgress = PlaybackProgress(next.positionMs, next.durationMs)
          if (_progress.value != nextProgress) _progress.value = nextProgress
          // Position-only ticks must not invalidate the global uiState tree on low-RAM TVs.
          if (next.copy(positionMs = prev.positionMs, durationMs = prev.durationMs) != prev) {
            _uiState.value = next
          }
        }
      }
    }
  }

  // headers == null means "just bind the current player" (UI surface); only playMedia supplies the
  // real per-stream headers, so binding must not release/recreate the player started with them.
  fun getOrCreatePlayer(prefs: AppPreferences, headers: Map<String, String>? = null): ExoPlayer {
    val existing = _exoPlayer
    if (existing != null &&
      lastPrefs?.playerEngine == prefs.playerEngine &&
      lastPrefs?.bufferSize == prefs.bufferSize &&
      lastPrefs?.videoDecoder == prefs.videoDecoder &&
      lastPrefs?.isTunneledPlaybackEnabled == prefs.isTunneledPlaybackEnabled &&
      lastPrefs?.userAgent == prefs.userAgent &&
      lastPrefs?.forceSwDecoder == prefs.forceSwDecoder &&
      (headers == null || lastHeaders == headers)
    ) {
      return existing
    }
    _mediaSession?.release()
    _mediaSession = null
    existing?.release()
    lastPrefs = prefs
    val resolvedHeaders = headers ?: lastHeaders
    lastHeaders = resolvedHeaders
    val created = buildExoPlayer(prefs, attachListener = true, headers = resolvedHeaders)
    _exoPlayer = created
    _mediaSession = runCatching {
      MediaSession.Builder(context, created)
        .setId("tiviplayer_main_${System.identityHashCode(this)}")
        .build()
    }.getOrNull()
    startProgressTicker()
    return created
  }

  fun getOrCreateMultiviewPlayer(slot: Int, prefs: AppPreferences): ExoPlayer {
    // Secondary tiles must not request audio focus: Media3 would pause the other tiles.
    return multiviewPlayers[slot] ?: buildExoPlayer(prefs, attachListener = false, handleAudioFocus = false).also {
      it.volume = 0f
      multiviewPlayers[slot] = it
    }
  }

  fun playMultiviewSlot(slot: Int, url: String, prefs: AppPreferences, activeAudioSlot: Int) {
    if (url.isBlank() || slot !in 1..3) return
    val player = getOrCreateMultiviewPlayer(slot, prefs)
    player.setMediaItem(MediaItem.fromUri(url))
    player.prepare()
    player.playWhenReady = true
    updateMultiviewAudioFocus(activeAudioSlot)
  }

  fun isMultiviewSlotPlaying(slot: Int): Boolean =
    if (slot == 0) _uiState.value.isPlaying else multiviewPlayers[slot]?.isPlaying == true

  fun toggleMultiviewSlotPlay(slot: Int) {
    if (slot == 0) {
      togglePlayPause()
      return
    }
    val player = multiviewPlayers[slot] ?: return
    if (player.isPlaying) player.pause() else player.play()
  }

  fun updateMultiviewAudioFocus(activeAudioSlot: Int) {
    mpvController.setVolume(if (activeAudioSlot == 0) 100 else 0)
    _exoPlayer?.volume = if (activeAudioSlot == 0) 1f else 0f
    multiviewPlayers.forEach { (slot, player) ->
      player.volume = if (slot == activeAudioSlot) 1f else 0f
    }
  }

  fun trimMultiviewPlayers(activeSlotCount: Int) {
    val toRemove = multiviewPlayers.keys.filter { it >= activeSlotCount }
    toRemove.forEach { slot ->
      multiviewPlayers.remove(slot)?.release()
    }
    if (activeSlotCount <= 1) {
      _exoPlayer?.volume = 1f
    }
  }

  fun releaseAllMultiviewPlayers() {
    multiviewPlayers.values.forEach { it.release() }
    multiviewPlayers.clear()
    _exoPlayer?.volume = 1f
  }

  private fun buildExoPlayer(
    prefs: AppPreferences,
    attachListener: Boolean,
    handleAudioFocus: Boolean = true,
    headers: Map<String, String> = emptyMap(),
  ): ExoPlayer {
    val ua = prefs.userAgent.ifBlank { "VLC/3.0.18 LibVLC/3.0.18" }
    val requestProperties = buildMap {
      put("Accept", "*/*")
      putAll(headers)
    }
    val httpFactory = DefaultHttpDataSource.Factory()
      .setUserAgent(ua)
      .setDefaultRequestProperties(requestProperties)
      .setAllowCrossProtocolRedirects(true)
      .setConnectTimeoutMs(15_000)
      .setReadTimeoutMs(25_000)
    // Local recordings are file:// URIs; a plain HTTP factory alone reports source error.
    val upstreamFactory = DefaultDataSource.Factory(context, httpFactory)
    val dataSourceFactory: androidx.media3.datasource.DataSource.Factory =
      if (prefs.isTimeshiftEnabled &&
        TimeshiftController.hasEnoughSpace(File(context.filesDir, "timeshift"))
      ) TimeshiftController.cacheFactory(context, upstreamFactory, prefs.timeshiftMaxCacheMb)
      else upstreamFactory

    val loadControl = DefaultLoadControl.Builder()
      .setBufferDurationsMs(
        prefs.bufferSize.minBufferMs,
        prefs.bufferSize.maxBufferMs,
        prefs.bufferSize.playBufferMs,
        prefs.bufferSize.playBufferMs * 2,
      )
      .build()

    val extensionMode = if (prefs.videoDecoder == DecoderMode.SOFTWARE || prefs.audioDecoder == DecoderMode.SOFTWARE) {
      DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
    } else {
      DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
    }

    val renderersFactory: DefaultRenderersFactory =
      if (prefs.isAudioPassthroughEnabled) AudioCapabilitiesFactory(context)
      else DefaultRenderersFactory(context)
    renderersFactory
      .setExtensionRendererMode(extensionMode)
      .setEnableDecoderFallback(true)
      .experimentalSetEnableMediaCodecVideoRendererPrewarming(true)
    if (prefs.videoDecoder == DecoderMode.SOFTWARE || prefs.audioDecoder == DecoderMode.SOFTWARE ||
      prefs.forceSwDecoder || forceSoftwareDecoderActive
    ) {
      renderersFactory.setMediaCodecSelector(MediaCodecSelector.PREFER_SOFTWARE)
    }

    val trackSelector = DefaultTrackSelector(context)
    if (prefs.isTunneledPlaybackEnabled || prefs.selectSurroundAudioTrackByDefault) {
      val paramBuilder = trackSelector.buildUponParameters()
        .setTunnelingEnabled(prefs.isTunneledPlaybackEnabled)
      if (prefs.selectSurroundAudioTrackByDefault) {
        paramBuilder.setPreferredAudioMimeTypes("audio/ac3", "audio/eac3", "audio/vnd.dts")
      }
      trackSelector.setParameters(paramBuilder)
    }

    // JustPlayer defaults: HDMV DTS streams in TS and JustPlayer's TS timestamp search window.
    val mediaSourceFactory = if (prefs.playerEngine == PlayerEngine.JUSTPLAYER) {
      val extractors = DefaultExtractorsFactory()
        .setTsExtractorFlags(DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS)
        .setTsExtractorTimestampSearchBytes(1500 * TsExtractor.TS_PACKET_SIZE)
      DefaultMediaSourceFactory(context, extractors).setDataSourceFactory(dataSourceFactory)
    } else {
      DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory)
    }

    val player = ExoPlayer.Builder(context, renderersFactory)
      .setTrackSelector(trackSelector)
      .setMediaSourceFactory(mediaSourceFactory)
      .setLoadControl(loadControl)
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(C.USAGE_MEDIA)
          .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
          .build(),
        handleAudioFocus,
      )
      .build()

    if (attachListener) {
      player.addListener(
        object : Player.Listener {
          override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isExoBacked(_uiState.value.activeEngine)) {
              _uiState.update { it.copy(isPlaying = isPlaying) }
            }
          }

          override fun onPlaybackStateChanged(playbackState: Int) {
            if (isExoBacked(_uiState.value.activeEngine)) {
              _uiState.update {
                it.copy(
                  isBuffering = playbackState == Player.STATE_BUFFERING,
                  errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage,
                )
              }
              if (playbackState == Player.STATE_ENDED) _playbackEnded.tryEmit(Unit)
            }
          }

          override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (isExoBacked(_uiState.value.activeEngine)) {
              _uiState.update { it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height) }
            }
          }

          override fun onTracksChanged(tracks: Tracks) {
            if (isExoBacked(_uiState.value.activeEngine)) {
              updateTracksState(tracks)
            }
          }

          override fun onPlayerError(error: PlaybackException) {
            if (isExoBacked(_uiState.value.activeEngine)) {
              val httpErr = error.cause as? HttpDataSource.InvalidResponseCodeException
              val curUrl = _uiState.value.currentUrl
              val prefsForRetry = lastPrefs
              // TiviMate force_sw_decoder fallback: retry once with software decoders when MediaCodec fails.
              val decoderFailure = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED
              if (decoderFailure && prefsForRetry != null && retriedSwDecoderFor != curUrl) {
                retriedSwDecoderFor = curUrl
                forceSoftwareDecoderActive = true
                runCatching {
                  context.getSharedPreferences("ar.tvplayer.tv_preferences", Context.MODE_PRIVATE)
                    .edit().putBoolean("force_sw_decoder", true).apply()
                }
                Log.w("PlayerController", "Decoder failure ${error.errorCodeName}; retrying with software decoder")
                val title = _uiState.value.currentTitle
                val pos = _progress.value.positionMs
                scope.launch {
                  playMediaInternal(curUrl, title, prefsForRetry.copy(forceSwDecoder = true), pos, isFallbackRetry = true, headers = activeHeaders)
                }
                return
              }
              if (httpErr != null && httpErr.responseCode == 404 && prefsForRetry != null && retriedFallbackUrlFor != curUrl) {
                val altUrl = when {
                  curUrl.endsWith(".ts", ignoreCase = true) -> curUrl.dropLast(3) + ".m3u8"
                  curUrl.contains("/live/", ignoreCase = true) && curUrl.endsWith(".m3u8", ignoreCase = true) ->
                    curUrl.dropLast(5) + ".ts"
                  else -> null
                }
                if (altUrl != null) {
                  retriedFallbackUrlFor = altUrl
                  playMediaInternal(altUrl, _uiState.value.currentTitle, prefsForRetry, 0L, isFallbackRetry = true, headers = activeHeaders)
                  return
                }
              }
              val cleanMsg = when {
                httpErr != null -> "Stream unavailable (HTTP ${httpErr.responseCode})"
                else -> error.localizedMessage ?: "Playback error (${error.errorCodeName})"
              }
              _uiState.update {
                it.copy(
                  isBuffering = false,
                  isPlaying = false,
                  errorMessage = cleanMsg,
                )
              }
            }
          }
        },
      )
    }

    return player
  }

  private fun updateTracksState(tracks: Tracks) {
    val audioList = mutableListOf<TrackOption>()
    val videoList = mutableListOf<TrackOption>()
    val subList = mutableListOf<TrackOption>()
    var activeCodec = ""
    var activeChannels = 0
    var activeFps = 0f
    var activeBitrateKbps = 0

    for (group in tracks.groups) {
      for (i in 0 until group.length) {
        val format = group.getTrackFormat(i)
        val selected = group.isTrackSelected(i)
        when (group.type) {
          C.TRACK_TYPE_AUDIO -> {
            val lang = format.language?.uppercase() ?: "UND"
            val ch = if (format.channelCount > 0) "${format.channelCount}ch" else ""
            val label = listOf(format.label, lang, ch, format.sampleMimeType?.substringAfter("/"))
              .filterNotNull()
              .filter { it.isNotBlank() }
              .distinct()
              .joinToString(" â€¢ ")
            audioList.add(TrackOption(group.mediaTrackGroup, i, label.ifBlank { "Audio ${audioList.size + 1}" }, selected))
            if (selected) {
              activeCodec = format.sampleMimeType.orEmpty()
              activeChannels = format.channelCount
            }
          }
          C.TRACK_TYPE_VIDEO -> {
            val label = "${format.width}x${format.height}" +
              if (format.frameRate > 0) " ${format.frameRate.toInt()}fps" else ""
            videoList.add(TrackOption(group.mediaTrackGroup, i, label, selected))
            if (selected && format.frameRate > 0f) {
              activeFps = format.frameRate
            }
            if (selected && format.bitrate > 0) {
              activeBitrateKbps = (format.bitrate + 500) / 1000
            }
          }
          C.TRACK_TYPE_TEXT -> {
            val label = listOf(format.label, format.language?.uppercase())
              .filterNotNull()
              .filter { it.isNotBlank() }
              .joinToString(" â€¢ ")
              .ifBlank { "Subtitle ${subList.size + 1}" }
            subList.add(TrackOption(group.mediaTrackGroup, i, label, selected))
          }
        }
      }
    }

    _uiState.update {
      it.copy(
        audioTracks = audioList,
        videoTracks = videoList,
        subtitleTracks = subList,
        audioCodec = activeCodec,
        audioChannels = activeChannels,
        videoFrameRate = activeFps,
        videoBitrateKbps = activeBitrateKbps,
      )
    }
  }

  fun playMedia(
    url: String,
    title: String,
    prefs: AppPreferences,
    startPositionMs: Long = 0L,
    headers: Map<String, String> = emptyMap(),
  ) {
    externalSubtitle = null
    externalSubtitleLabel = ""
    subtitleDelayMs = 0L
    _uiState.update { it.copy(externalSubtitleLabel = "", subtitleDelayMs = 0L) }
    if (headers != activeHeaders) activeHeaders = headers
    playMediaInternal(url, title, prefs, startPositionMs, isFallbackRetry = false, headers = headers)
  }

  private fun playMediaInternal(
    url: String,
    title: String,
    prefs: AppPreferences,
    startPositionMs: Long = 0L,
    isFallbackRetry: Boolean = false,
    headers: Map<String, String> = activeHeaders,
  ) {
    if (url.isBlank()) return
    if (DrivingGuard.isGuarded(prefs)) {
      _uiState.update { it.copy(errorMessage = context.getString(R.string.video_disabled_while_driving)) }
      return
    }
    CarPlaybackSource.set(url)
    _progress.value = PlaybackProgress(startPositionMs)
    if (!isFallbackRetry) {
      retriedFallbackUrlFor = null
    }
    val targetEngine = when {
      prefs.playerEngine == PlayerEngine.MPVRX && mpvController.isSupportedOnDevice() -> PlayerEngine.MPVRX
      // JustPlayer runs through the in-app ExoPlayer pipeline with JustPlayer tuning so openTivi's
      // fullscreen controls and session handling stay available.
      prefs.playerEngine == PlayerEngine.JUSTPLAYER -> PlayerEngine.JUSTPLAYER
      else -> PlayerEngine.EXOPLAYER
    }

    _uiState.update {
      it.copy(
        activeEngine = targetEngine,
        currentUrl = url,
        currentTitle = title,
        isBuffering = true,
        errorMessage = null,
        videoWidth = 0,
        videoHeight = 0,
        videoBitrateKbps = 0,
      )
    }

    runCatching {
      context.getExternalFilesDir(null)?.let { dir ->
        File(dir, "playback-active.txt").writeText(
          "${System.currentTimeMillis()} engine=$targetEngine title=$title url=$url",
        )
      }
    }

    if (targetEngine == PlayerEngine.MPVRX) {
      _exoPlayer?.pause()
      mpvController.play(url, prefs, startPositionMs, headers)
    } else {
      mpvController.pause()
      val player = getOrCreatePlayer(prefs, headers)
      player.setMediaItem(buildMediaItem(url, title))
      if (startPositionMs > 0L) {
        player.seekTo(startPositionMs)
      }
      player.prepare()
      player.playWhenReady = true
    }
  }

  private fun buildMediaItem(url: String, title: String): MediaItem {
    val builder = MediaItem.Builder()
      .setUri(url)
      .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
    externalSubtitle?.let { builder.setSubtitleConfigurations(listOf(it)) }
    return builder.build()
  }

  /**
   * Picks an external subtitle for the current media: mpv receives sub-add, Media3 rebuilds the
   * current item with a SubtitleConfiguration keeping the playback position.
   */
  fun setExternalSubtitle(uri: String, mimeType: String, language: String?, label: String?) {
    if (uri.isBlank()) return
    val config = MediaItem.SubtitleConfiguration.Builder(Uri.parse(uri))
      .setMimeType(mimeType)
      .setLanguage(language)
      .setLabel(label ?: language ?: "")
      .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
      .setId(uri)
      .build()
    externalSubtitle = config
    externalSubtitleLabel = label ?: language ?: ""
    _uiState.update { it.copy(externalSubtitleLabel = externalSubtitleLabel) }
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.addSubtitle(uri, language, label)
      mpvController.setSubtitleDelayMs(subtitleDelayMs)
    } else {
      reloadCurrentItemWithSubtitle()
    }
  }

  fun clearExternalSubtitle() {
    externalSubtitle = null
    externalSubtitleLabel = ""
    _uiState.update { it.copy(externalSubtitleLabel = "") }
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.disableSubtitle()
    } else {
      reloadCurrentItemWithSubtitle()
    }
  }

  private fun reloadCurrentItemWithSubtitle() {
    val player = _exoPlayer ?: return
    val currentUrl = _uiState.value.currentUrl
    if (currentUrl.isBlank()) return
    val wasPlaying = player.playWhenReady
    val position = player.currentPosition
    player.setMediaItem(buildMediaItem(currentUrl, _uiState.value.currentTitle))
    if (position > 0L) player.seekTo(position)
    player.prepare()
    player.playWhenReady = wasPlaying
  }

  /**
   * Subtitle delay in ms: mpv applies `sub-delay`; Media3 has no public timeline offset API, so
   * the value is kept in UI state only for the ExoPlayer engine.
   */
  fun setSubtitleDelayMs(ms: Long) {
    subtitleDelayMs = ms
    _uiState.update { it.copy(subtitleDelayMs = ms) }
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.setSubtitleDelayMs(ms)
    }
  }

  private fun isExoBacked(engine: PlayerEngine): Boolean =
    engine == PlayerEngine.EXOPLAYER || engine == PlayerEngine.JUSTPLAYER

  fun switchEngine(engine: PlayerEngine, prefs: AppPreferences) {
    val state = _uiState.value
    val effectiveEngine = when {
      engine == PlayerEngine.MPVRX && mpvController.isSupportedOnDevice() -> PlayerEngine.MPVRX
      engine == PlayerEngine.MPVRX -> PlayerEngine.EXOPLAYER
      else -> engine
    }
    if (state.activeEngine == effectiveEngine) return
    val pos = _progress.value.positionMs
    if (state.currentUrl.isNotBlank()) {
      playMedia(state.currentUrl, state.currentTitle, prefs.copy(playerEngine = effectiveEngine), pos, headers = activeHeaders)
    } else {
      _uiState.update { it.copy(activeEngine = effectiveEngine) }
    }
  }

  fun applyMpvFilters(prefs: AppPreferences) {
    mpvController.applyFilters(prefs)
  }

  fun togglePlayPause() {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.togglePlayPause()
    } else {
      val player = _exoPlayer ?: return
      if (player.isPlaying) player.pause() else player.play()
    }
  }

  fun play() {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      if (!_uiState.value.isPlaying) mpvController.togglePlayPause()
    } else {
      _exoPlayer?.play()
    }
  }

  fun pause() {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.pause()
    } else {
      _exoPlayer?.pause()
    }
  }

  /** Emits a synthetic end-of-playback event; both engine listeners feed the same flow. */
  fun notifyPlaybackEnded() {
    _playbackEnded.tryEmit(Unit)
  }

  fun stop() {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.stop()
    } else {
      _exoPlayer?.stop()
    }
    externalSubtitle = null
    externalSubtitleLabel = ""
    _uiState.update {
      it.copy(
        isPlaying = false,
        isBuffering = false,
        externalSubtitleLabel = "",
      )
    }
    runCatching { context.getExternalFilesDir(null)?.let { File(it, "playback-active.txt").delete() } }
  }

  fun timeshiftBufferAvailable(): Boolean {
    val p = _exoPlayer ?: return false
    return TimeshiftController.canSeekBackward(p.bufferedPosition, p.currentPosition)
  }

  fun seekBy(deltaMs: Long) {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.seekBy(deltaMs)
    } else {
      val player = _exoPlayer ?: return
      val target = (player.currentPosition + deltaMs).coerceAtLeast(0L)
      val maxDur = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
      player.seekTo(target.coerceAtMost(maxDur))
    }
  }

  fun seekTo(positionMs: Long) {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.seekTo(positionMs)
    } else {
      _exoPlayer?.seekTo(positionMs.coerceAtLeast(0L))
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      mpvController.setSpeed(speed)
    } else {
      _exoPlayer?.setPlaybackSpeed(speed)
    }
    _uiState.update { it.copy(playbackSpeed = speed) }
  }

  fun setDisplayMode(mode: DisplayMode) {
    _uiState.update { it.copy(displayMode = mode) }
  }

  fun selectTrack(trackType: Int, option: TrackOption?) {
    if (_uiState.value.activeEngine == PlayerEngine.MPVRX) {
      val mpvType = when (trackType) {
        C.TRACK_TYPE_AUDIO -> "audio"
        C.TRACK_TYPE_VIDEO -> "video"
        C.TRACK_TYPE_TEXT -> "sub"
        else -> return
      }
      mpvController.selectTrack(mpvType, option?.mpvId)
      return
    }
    val player = _exoPlayer ?: return
    val builder = player.trackSelectionParameters.buildUpon()
    if (option == null || option.group == null) {
      if (trackType == C.TRACK_TYPE_TEXT) {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
      } else {
        builder.clearOverridesOfType(trackType)
      }
    } else {
      if (trackType == C.TRACK_TYPE_TEXT) {
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
      }
      builder.setOverrideForType(TrackSelectionOverride(option.group, option.trackIndex))
    }
    player.trackSelectionParameters = builder.build()
  }

  fun setSleepTimer(minutes: Int?) {
    sleepJob?.cancel()
    if (minutes == null || minutes <= 0) {
      _uiState.update { it.copy(sleepRemainingMinutes = null) }
      return
    }
    _uiState.update { it.copy(sleepRemainingMinutes = minutes) }
    sleepJob = scope.launch {
      var remaining = minutes
      while (remaining > 0 && isActive) {
        delay(60_000L)
        remaining -= 1
        _uiState.update { it.copy(sleepRemainingMinutes = remaining.takeIf { r -> r > 0 }) }
      }
      pause()
    }
  }

  fun openInExternalPlayer(url: String, title: String, startPositionMs: Long = 0L): Boolean {
    val base = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(Uri.parse(url), "video/*")
      putExtra("title", title)
      if (startPositionMs > 0L) {
        putExtra("position", startPositionMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
      }
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    // Prefer JustPlayer (com.brouken.player) as the default external player; fall back to the
    // system chooser / default handler when it is not installed.
    val justPlayer = Intent(base).setPackage(JUST_PLAYER_PACKAGE)
    if (runCatching { context.startActivity(justPlayer) }.isSuccess) return true
    return try {
      context.startActivity(base)
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun startProgressTicker() {
    progressJob?.cancel()
    progressJob = scope.launch {
      while (isActive) {
        lastPrefs?.let { prefs ->
          if (DrivingGuard.isGuarded(prefs)) {
            if (_exoPlayer?.isPlaying == true) _exoPlayer?.pause()
            runCatching { mpvController.pause() }
              .onFailure { Log.e("PlayerController", "mpv pause failed", it) }
            _uiState.update {
              it.copy(isPlaying = false, errorMessage = context.getString(R.string.video_disabled_while_driving))
            }
          }
        }
        if (isExoBacked(_uiState.value.activeEngine)) {
          val p = _exoPlayer
          if (p != null) {
            val next = PlaybackProgress(
              positionMs = p.currentPosition.coerceAtLeast(0L),
              durationMs = p.duration.takeIf { d -> d > 0 } ?: 0L,
            )
            if (_progress.value != next) _progress.value = next
          }
        }
        delay(500L)
      }
    }
  }

  fun releaseAll() {
    runCatching { context.getExternalFilesDir(null)?.let { File(it, "playback-active.txt").delete() } }
    progressJob?.cancel()
    sleepJob?.cancel()
    _mediaSession?.release()
    _mediaSession = null
    _exoPlayer?.release()
    _exoPlayer = null
    multiviewPlayers.values.forEach { it.release() }
    multiviewPlayers.clear()
    mpvController.release()
  }
}
