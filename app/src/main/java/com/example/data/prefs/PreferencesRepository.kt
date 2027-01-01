package com.example.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.example.isLowRamDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

class PreferencesRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val lowRamDevice: Boolean = isLowRamDevice(context)

  private val _state = MutableStateFlow(loadFromPrefs())
  val state: StateFlow<AppPreferences> = _state.asStateFlow()

  val current: AppPreferences
    get() = _state.value

  private fun loadFromPrefs(): AppPreferences =
    AppPreferences(
      colorBackgroundId = prefs.getString(KEY_COLOR_BG, "dark") ?: "dark",
      colorAccentId = prefs.getString(KEY_COLOR_ACCENT, "burnt") ?: "burnt",
      focusColorId = prefs.getString(KEY_FOCUS_COLOR, "scheme") ?: "scheme",
      textColorId = prefs.getString(KEY_TEXT_COLOR, "white") ?: "white",
      fontSize = prefs.getString(KEY_FONT_SIZE, "medium") ?: "medium",
      language = prefs.getString(KEY_LANGUAGE, "system") ?: "system",
      uiTransparencyPct = prefs.getInt(KEY_UI_TRANSPARENCY, 0),
      fontScalePct = prefs.getInt(KEY_FONT_SCALE, 0),
      showAllChannels = prefs.getBoolean("showAllChannels", true),
      showAllPlaylists = prefs.getBoolean("showAllPlaylists", true),
      showFavorites = prefs.getBoolean("showFavorites", true),
      showHistoryButton = prefs.getBoolean("showHistoryButton", true),
      showTvGuideButton = prefs.getBoolean("showTvGuideButton", true),
      showFavoriteChannelsFirst = prefs.getBoolean("showFavoriteChannelsFirst", false),
      showChannelsFromHiddenGroups = prefs.getBoolean("showChannelsFromHiddenGroups", false),
      shouldGroupChannelsByPlaylists = prefs.getBoolean("shouldGroupChannelsByPlaylists", true),
      showChannelNumbers = prefs.getBoolean("showChannelNumbers", true),
      showChannelNames = prefs.getBoolean("showChannelNames", true),
      twoLineChannelTitles = prefs.getBoolean("twoLineChannelTitles", false),
      twoLineProgramTitles = prefs.getBoolean("twoLineProgramTitles", false),
      showCatchupIconInChannelsList = prefs.getBoolean("showCatchupIconInChannelsList", true),
      dimPastProgramsInChannelsList = prefs.getBoolean("dimPastProgramsInChannelsList", false),
      highlightCurrentChannelInColor = prefs.getBoolean("highlightCurrentChannelInColor", true),
      highlightCurrentPrograms = prefs.getBoolean("highlightCurrentPrograms", true),
      highlightProgressOnly = prefs.getBoolean("highlightProgressOnly", true),
      showClockInInfoPanel = prefs.getBoolean("showClockInInfoPanel", true),
      showDateOnClockInInfoPanel = prefs.getBoolean("showDateOnClockInInfoPanel", true),
      isPlayerClockEnabled = prefs.getBoolean("isPlayerClockEnabled", false),
      showMediaPropertiesInInfoPanel = prefs.getBoolean("showMediaPropertiesInInfoPanel", true),
      showPlaylistAndGroupNameInInfoPanel = prefs.getBoolean("showPlaylistAndGroupNameInInfoPanel", true),
      showProgramDescriptionInInfoPanel = prefs.getBoolean("showProgramDescriptionInInfoPanel", true),
      showInfoPanelAtBottom = prefs.getBoolean("showInfoPanelAtBottom", false),
      showBlackScreen = prefs.getBoolean("showBlackScreen", false),
      showVideoResolution = prefs.getBoolean("showVideoResolution", false),
      showBitrate = prefs.getBoolean("showBitrate", false),
      stayOnTvGuideInPreview = prefs.getBoolean("stayOnTvGuideInPreview", true),
      stayOnSearchScreen = prefs.getBoolean("stayOnSearchScreen", false),
      isAnimatedTvGuidePreview = prefs.getBoolean("isAnimatedTvGuidePreview", true),
      isAnimatedChannelsScrolling = prefs.getBoolean("isAnimatedChannelsScrolling", true),
      infoPanelTimeoutSec = prefs.getInt("infoPanelTimeoutSec", 8),
      logosFolder = prefs.getString("logosFolder", "") ?: "",
      logosPriority = prefs.getString("logosPriority", "epg") ?: "epg",
      autoStartOnBoot = prefs.getBoolean("autoStartOnBoot", false),
      autoStartOnWakeUp = prefs.getBoolean("autoStartOnWakeUp", false),
      turnOnLastChannel = prefs.getBoolean("turnOnLastChannel", false),
      lastPlayedChannelId = prefs.getLong("lastPlayedChannelId", -1L),
      switchToPipOnHome = prefs.getBoolean("switchToPipOnHome", false),
      confirmExitBySecondBack = prefs.getBoolean("confirmExitBySecondBack", true),
      userAgent = prefs.getString("userAgent", "") ?: "",
      udpProxy = prefs.getString("udpProxy", "") ?: "",
      acceptedTermsOfUseVersion = prefs.getInt("acceptedTermsOfUseVersion", 0),
      termsAcceptedOnce = prefs.getBoolean("termsAcceptedOnce", false),
      termsDialogShownOnce = prefs.getBoolean("termsDialogShownOnce", false),
      bufferSize = BufferSizeOption.entries.getOrElse(prefs.getInt("bufferSize", 0)) { BufferSizeOption.SMALL },
      audioDecoder = DecoderMode.entries.find { it.id == prefs.getString("audioDecoder", "hardware") } ?: DecoderMode.HARDWARE,
      videoDecoder = DecoderMode.entries.find { it.id == prefs.getString("videoDecoder", "hardware") } ?: DecoderMode.HARDWARE,
      forceSwDecoder = prefs.getBoolean("force_sw_decoder", false),
      isAutoFrameRateEnabled = prefs.getBoolean("isAutoFrameRateEnabled", false),
      switchScreenRefreshRate = prefs.getBoolean("switchScreenRefreshRate", true),
      isAudioPassthroughEnabled = prefs.getBoolean("isAudioPassthroughEnabled", false),
      isTunneledPlaybackEnabled = prefs.getBoolean("isTunneledPlaybackEnabled", false),
      selectSurroundAudioTrackByDefault = prefs.getBoolean("selectSurroundAudioTrackByDefault", false),
      useExternalPlayer = prefs.getBoolean("useExternalPlayer", false),
      autoPlayNextEpisode = prefs.getBoolean("autoPlayNextEpisode", true),
      maxConnections = prefs.getInt("maxConnections", 1),
      playerEngine = PlayerEngine.entries.find { it.id == prefs.getString("playerEngine", "exoplayer") } ?: PlayerEngine.EXOPLAYER,
      mpvPreset = MpvPreset.entries.find { it.id == prefs.getString("mpvPreset", "default") } ?: MpvPreset.DEFAULT,
      mpvBrightness = prefs.getInt("mpvBrightness", 0),
      mpvContrast = prefs.getInt("mpvContrast", 0),
      mpvSaturation = prefs.getInt("mpvSaturation", 0),
      mpvGamma = prefs.getInt("mpvGamma", 0),
      mpvHue = prefs.getInt("mpvHue", 0),
      mpvSharpness = prefs.getFloat("mpvSharpness", 0f),
      mpvDebandMode = MpvDebandMode.entries.find { it.id == prefs.getString("mpvDebandMode", "off") } ?: MpvDebandMode.OFF,
      mpvDebandIterations = prefs.getInt("mpvDebandIterations", 2),
      mpvDebandThreshold = prefs.getInt("mpvDebandThreshold", 48),
      mpvDebandRange = prefs.getInt("mpvDebandRange", 16),
      mpvDebandGrain = prefs.getInt("mpvDebandGrain", 24),
      mpvShaderPreset = MpvShaderPreset.entries.find { it.id == prefs.getString("mpvShaderPreset", "off") } ?: MpvShaderPreset.OFF,
      mpvToneMapping = MpvToneMapping.entries.find { it.id == prefs.getString("mpvToneMapping", "auto") } ?: MpvToneMapping.AUTO,
      mpvDeinterlace = prefs.getBoolean("mpvDeinterlace", false),
      mpvHwDec = prefs.getString("mpvHwDec", "auto-copy-safe") ?: "auto-copy-safe",
      videoInMotion = prefs.getBoolean("videoInMotion", false),
      videoMotionThresholdKmh = prefs.getInt("videoMotionThresholdKmh", 150).coerceIn(150, 200),
      carHostAllowAny = prefs.getBoolean("carHostAllowAny", true),
      epgPastDaysToKeep = prefs.getInt("epgPastDaysToKeep", 7),
      // Full EPG descriptions across all global sources blew the TV database up to 672 MB.
      shouldStoreProgramDescriptions = prefs.getBoolean("shouldStoreProgramDescriptions", !lowRamDevice),
      epgUpdateIntervalHours = prefs.getInt("epgUpdateIntervalHours", 0),
      shouldUpdateTvGuideOnAppStart = prefs.getBoolean("shouldUpdateTvGuideOnAppStart", false),
      shouldUpdateTvGuideOnPlaylistsChange = prefs.getBoolean("shouldUpdateTvGuideOnPlaylistsChange", false),
      lastTvGuideUpdateTime = prefs.getLong("lastTvGuideUpdateTime", 0L),
      lastTvGuideUpdateChannelCount = prefs.getInt("lastTvGuideUpdateChannelCount", 0),
      useRwFfPauseInCatchup = prefs.getBoolean("useRwFfPauseInCatchup", true),
      useLeftRightForVideoSeeking = prefs.getBoolean("useLeftRightForVideoSeeking", false),
      useDownUpForVideoSeeking = prefs.getBoolean("useDownUpForVideoSeeking", false),
      useBackForQuickProgramsReturn = prefs.getBoolean("useBackForQuickProgramsReturn", true),
      skipStepFfSeconds = prefs.getInt("skipStepFfSeconds", 30),
      skipStepRwSeconds = prefs.getInt("skipStepRwSeconds", 10),
      skipStepFfUpSeconds = prefs.getInt("skipStepFfUpSeconds", 30),
      skipStepRwDownSeconds = prefs.getInt("skipStepRwDownSeconds", 10),
      skipStepTimeBarForwardSeconds = prefs.getInt("skipStepTimeBarForwardSeconds", 30),
      skipStepTimeBarBackwardSeconds = prefs.getInt("skipStepTimeBarBackwardSeconds", 10),
      parentalEnabled = prefs.getBoolean("parentalEnabled", false),
      pinHash = prefs.getString("pinHash", "") ?: "",
      pinInputMethod = PinInputMethod.entries.find { it.id == prefs.getString("pinInputMethod", "picker") } ?: PinInputMethod.PICKER,
      pinUnlockDuration = PinUnlockDuration.entries.find { it.id == prefs.getString("pinUnlockDuration", "always") } ?: PinUnlockDuration.ALWAYS_REQUIRE,
      dontRequireForChannelsOnly = prefs.getBoolean("dontRequireForChannelsOnly", false),
      requirePinForSettings = prefs.getBoolean("requirePinForSettings", false),
      requirePinForPlaylists = prefs.getBoolean("requirePinForPlaylists", false),
      requirePinForTvGuide = prefs.getBoolean("requirePinForTvGuide", false),
      requirePinForChannelOptions = prefs.getBoolean("requirePinForChannelOptions", false),
      requirePinForGroupOptions = prefs.getBoolean("requirePinForGroupOptions", false),
      requirePinOnStart = prefs.getBoolean("requirePinOnStart", false),
      pinFailedAttempts = prefs.getInt("pinFailedAttempts", 0),
      pinLockoutUntilMs = prefs.getLong("pinLockoutUntilMs", 0L),
      recordingsFolder = prefs.getString("recordingsFolder", "") ?: "",
      recordingBeforeMinutes = prefs.getInt("recordingBeforeMinutes", 0),
      recordingAfterMinutes = prefs.getInt("recordingAfterMinutes", 0),
      reminderBeforeMinutes = prefs.getInt("reminderBeforeMinutes", 5),
      reminderPopupTimeoutSec = prefs.getInt("reminderPopupTimeoutSec", 15),
      wakeUpOnReminder = prefs.getBoolean("wakeUpOnReminder", false),
      showSearchHistory = prefs.getBoolean("showSearchHistory", true),
      preferVoiceSearch = prefs.getBoolean("preferVoiceSearch", true),
      showFavoriteChannelsFirstOnSearch = prefs.getBoolean("showFavoriteChannelsFirstOnSearch", true),
      showPastProgramsWithoutCatchupOnSearch = prefs.getBoolean("showPastProgramsWithoutCatchupOnSearch", false),
      globalChannelSorting = ChannelSortOrder.entries.find { it.id == prefs.getInt("globalChannelSorting", 0) } ?: ChannelSortOrder.PLAYLIST_ORDER,
      channelPrefixesToRemove = prefs.getString("channelPrefixesToRemove", "") ?: "",
      channelSuffixesToRemove = prefs.getString("channelSuffixesToRemove", "") ?: "",
      multiViewCorner = prefs.getInt(KEY_MULTIVIEW_CORNER, 0),
      lastMultiViewScreenSet = prefs.getString(KEY_LAST_MULTIVIEW_SET, "") ?: "",
      remoteBindingsJson = prefs.getString(KEY_REMOTE_BINDINGS, "") ?: "",
      remoteInactivitySec = prefs.getInt(KEY_REMOTE_INACTIVITY_SEC, 0),
      screenMarginsPerMille = prefs.getInt(KEY_SCREEN_MARGINS, 0),
      isTimeshiftEnabled = prefs.getBoolean(KEY_TIMESHIFT_ENABLED, false),
      timeshiftMaxCacheMb = prefs.getInt(KEY_TIMESHIFT_CACHE_MB, 256),
      autoDeleteRecordingsDays = prefs.getInt(KEY_AUTO_DELETE_DAYS, 30),
      isIncognitoEnabled = prefs.getBoolean(KEY_INCOGNITO, false),
    )

  private fun patchState(key: String) {
    _state.value = when (key) {
      "uiTransparencyPct" -> _state.value.copy(uiTransparencyPct = prefs.getInt(key, 0))
      "fontSize" -> _state.value.copy(fontSize = prefs.getString(key, "medium") ?: "medium")
      "colorBackgroundId" -> _state.value.copy(colorBackgroundId = prefs.getString(key, "dark") ?: "dark")
      KEY_COLOR_ACCENT -> _state.value.copy(colorAccentId = prefs.getString(key, "burnt") ?: "burnt")
      KEY_FOCUS_COLOR -> _state.value.copy(focusColorId = prefs.getString(key, "scheme") ?: "scheme")
      KEY_TEXT_COLOR -> _state.value.copy(textColorId = prefs.getString(key, "white") ?: "white")
      KEY_FONT_SCALE -> _state.value.copy(fontScalePct = prefs.getInt(key, 0))
      "language" -> _state.value.copy(language = prefs.getString(key, "system") ?: "system")
      "autoPlayNextEpisode" -> _state.value.copy(autoPlayNextEpisode = prefs.getBoolean(key, true))
      "videoInMotion" -> _state.value.copy(videoInMotion = prefs.getBoolean(key, false))
      KEY_MULTIVIEW_CORNER -> _state.value.copy(multiViewCorner = prefs.getInt(key, 0))
      KEY_LAST_MULTIVIEW_SET -> _state.value.copy(lastMultiViewScreenSet = prefs.getString(key, "") ?: "")
      KEY_REMOTE_BINDINGS -> _state.value.copy(remoteBindingsJson = prefs.getString(key, "") ?: "")
      KEY_REMOTE_INACTIVITY_SEC -> _state.value.copy(remoteInactivitySec = prefs.getInt(key, 0))
      KEY_SCREEN_MARGINS -> _state.value.copy(screenMarginsPerMille = prefs.getInt(key, 0))
      KEY_TIMESHIFT_ENABLED -> _state.value.copy(isTimeshiftEnabled = prefs.getBoolean(key, false))
      KEY_TIMESHIFT_CACHE_MB -> _state.value.copy(timeshiftMaxCacheMb = prefs.getInt(key, 256))
      KEY_AUTO_DELETE_DAYS -> _state.value.copy(autoDeleteRecordingsDays = prefs.getInt(key, 30))
      KEY_INCOGNITO -> _state.value.copy(isIncognitoEnabled = prefs.getBoolean(key, false))
      "showBitrate" -> _state.value.copy(showBitrate = prefs.getBoolean(key, false))
      "skipStepFfUpSeconds" -> _state.value.copy(skipStepFfUpSeconds = prefs.getInt(key, 30))
      "skipStepRwDownSeconds" -> _state.value.copy(skipStepRwDownSeconds = prefs.getInt(key, 10))
      "skipStepTimeBarForwardSeconds" -> _state.value.copy(skipStepTimeBarForwardSeconds = prefs.getInt(key, 30))
      "skipStepTimeBarBackwardSeconds" -> _state.value.copy(skipStepTimeBarBackwardSeconds = prefs.getInt(key, 10))
      "requirePinOnStart" -> _state.value.copy(requirePinOnStart = prefs.getBoolean(key, false))
      "force_sw_decoder" -> _state.value.copy(forceSwDecoder = prefs.getBoolean(key, false))
      else -> loadFromPrefs()
    }
  }

  fun update(block: SharedPreferences.Editor.() -> Unit) {
    prefs.edit().apply(block).apply()
    _state.value = loadFromPrefs()
  }

  fun setBoolean(key: String, value: Boolean) {
    prefs.edit().putBoolean(key, value).apply()
    patchState(key)
  }

  fun setInt(key: String, value: Int) {
    prefs.edit().putInt(key, value).apply()
    patchState(key)
  }

  fun setLong(key: String, value: Long) {
    update { putLong(key, value) }
  }

  fun lastPlaylistSyncMs(): Long = prefs.getLong("lastPlaylistSyncMs", 0L)

  fun setLastPlaylistSyncMs(value: Long) {
    prefs.edit().putLong("lastPlaylistSyncMs", value).apply()
  }

  fun setString(key: String, value: String) {
    prefs.edit().putString(key, value).apply()
    patchState(key)
  }

  fun setFloat(key: String, value: Float) {
    update { putFloat(key, value) }
  }

  /** Guarantees the one-time terms flag survives an immediate process kill after accepting. */
  fun commitTermsAccepted() {
    prefs.edit()
      .putInt("acceptedTermsOfUseVersion", 1)
      .putBoolean("termsAcceptedOnce", true)
      .putBoolean("termsDialogShownOnce", true)
      .commit()
    _state.value = loadFromPrefs()
  }

  fun applyMpvPreset(preset: MpvPreset) {
    update {
      putString("mpvPreset", preset.id)
      putInt("mpvBrightness", preset.brightness)
      putInt("mpvContrast", preset.contrast)
      putInt("mpvSaturation", preset.saturation)
      putInt("mpvGamma", preset.gamma)
      putInt("mpvHue", preset.hue)
      putFloat("mpvSharpness", preset.sharpness)
    }
  }

  fun resetMpvFilters() {
    update {
      putString("mpvPreset", MpvPreset.DEFAULT.id)
      putInt("mpvBrightness", 0)
      putInt("mpvContrast", 0)
      putInt("mpvSaturation", 0)
      putInt("mpvGamma", 0)
      putInt("mpvHue", 0)
      putFloat("mpvSharpness", 0f)
      putString("mpvDebandMode", MpvDebandMode.OFF.id)
      putInt("mpvDebandIterations", 2)
      putInt("mpvDebandThreshold", 48)
      putInt("mpvDebandRange", 16)
      putInt("mpvDebandGrain", 24)
      putString("mpvShaderPreset", MpvShaderPreset.OFF.id)
      putString("mpvToneMapping", MpvToneMapping.AUTO.id)
      putBoolean("mpvDeinterlace", false)
    }
  }

  fun setPin(pin: String) {
    val hash = hashPin(pin)
    update {
      putString("pinHash", hash)
      putBoolean("parentalEnabled", true)
      putInt("pinFailedAttempts", 0)
      putLong("pinLockoutUntilMs", 0L)
    }
  }

  fun verifyPin(pin: String, nowMs: Long = System.currentTimeMillis()): PinVerifyResult {
    val currentPrefs = _state.value
    if (currentPrefs.pinLockoutUntilMs > nowMs) {
      val remainingSec = ((currentPrefs.pinLockoutUntilMs - nowMs) / 1000L).toInt().coerceAtLeast(1)
      return PinVerifyResult.LockedOut(remainingSec)
    }
    return if (currentPrefs.pinHash.isNotEmpty() && hashPin(pin) == currentPrefs.pinHash) {
      update {
        putInt("pinFailedAttempts", 0)
        putLong("pinLockoutUntilMs", 0L)
      }
      PinVerifyResult.Success
    } else {
      val attempts = currentPrefs.pinFailedAttempts + 1
      if (attempts >= 5) {
        val lockUntil = nowMs + 30_000L
        update {
          putInt("pinFailedAttempts", 0)
          putLong("pinLockoutUntilMs", lockUntil)
        }
        PinVerifyResult.LockedOut(30)
      } else {
        update { putInt("pinFailedAttempts", attempts) }
        PinVerifyResult.Invalid(5 - attempts)
      }
    }
  }

  fun resetAllToDefaults() {
    val acceptedTerms = current.acceptedTermsOfUseVersion
    prefs.edit().clear().putInt("acceptedTermsOfUseVersion", acceptedTerms).apply()
    _state.value = loadFromPrefs()
  }

  fun exportPrefsMap(): Map<String, Any?> = prefs.all

  fun importPrefsMap(entries: Map<String, Any?>) {
    prefs.edit().apply {
      clear()
      entries.forEach { (k, v) ->
        when (v) {
          is Boolean -> putBoolean(k, v)
          is Int -> putInt(k, v)
          is Long -> putLong(k, v)
          is Float -> putFloat(k, v)
          is Double -> putInt(k, v.toInt())
          is String -> putString(k, v)
        }
      }
    }.apply()
    _state.value = loadFromPrefs()
  }

  companion object {
    const val PREFS_NAME = "ar.tvplayer.tv_preferences"
    const val KEY_COLOR_BG = "colorBackgroundId"
    const val KEY_COLOR_ACCENT = "colorAccentId"
    const val KEY_FOCUS_COLOR = "focusColorId"
    const val KEY_TEXT_COLOR = "textColorId"
    const val KEY_FONT_SCALE = "fontScalePct"
    const val KEY_FONT_SIZE = "fontSize"
    const val KEY_LANGUAGE = "language"
    const val KEY_UI_TRANSPARENCY = "uiTransparencyPct"
    const val KEY_MULTIVIEW_CORNER = "multiViewCorner"
    const val KEY_LAST_MULTIVIEW_SET = "lastMultiViewScreenSet"
    const val KEY_REMOTE_BINDINGS = "remoteBindingsJson"
    const val KEY_REMOTE_INACTIVITY_SEC = "remoteInactivitySec"
    const val KEY_SCREEN_MARGINS = "screenMarginsPerMille"
    const val KEY_TIMESHIFT_ENABLED = "isTimeshiftEnabled"
    const val KEY_TIMESHIFT_CACHE_MB = "timeshiftMaxCacheMb"
    const val KEY_AUTO_DELETE_DAYS = "autoDeleteRecordingsDays"
    const val KEY_INCOGNITO = "isIncognitoEnabled"

    fun hashPin(pin: String): String {
      val bytes = MessageDigest.getInstance("SHA-256")
        .digest("tiviplayer_pin_salt:$pin".toByteArray(Charsets.UTF_8))
      return bytes.joinToString("") { "%02x".format(it) }
    }
  }
}

sealed class PinVerifyResult {
  data object Success : PinVerifyResult()
  data class Invalid(val remainingAttempts: Int) : PinVerifyResult()
  data class LockedOut(val remainingSeconds: Int) : PinVerifyResult()
}
