package com.example.data.prefs

enum class BufferSizeOption(val labelKey: String, val minBufferMs: Int, val maxBufferMs: Int, val playBufferMs: Int) {
  SMALL("small", 2_500, 10_000, 1_000),
  MEDIUM("medium", 5_000, 20_000, 2_000),
  LARGE("large", 10_000, 35_000, 3_500),
  VERY_LARGE("very_large", 15_000, 50_000, 5_000),
}

enum class DecoderMode(val id: String) {
  HARDWARE("hardware"),
  SOFTWARE("software"),
}

enum class DisplayMode(val id: Int) {
  NORMAL(0),
  FULL(1),
  ZOOM(2),
  RATIO_16_9(3),
  RATIO_4_3(4),
}

enum class ChannelSortOrder(val id: Int) {
  PLAYLIST_ORDER(0),
  NAME(1),
  WATCH_TIME(2),
  DATE_ADDED(3),
  MANUAL(4),
}

enum class PinUnlockDuration(val id: String) {
  ALWAYS_REQUIRE("always"),
  UNTIL_NEXT_APP_USE("next_use"),
  UNTIL_UNBLOCKED_CHANNEL("unblocked_channel"),
}

enum class PinInputMethod(val id: String) {
  PICKER("picker"),
  KEYPAD("keypad"),
}

enum class PlayerEngine(val id: String) {
  EXOPLAYER("exoplayer"),
  MPVRX("mpvrx"),
  JUSTPLAYER("justplayer"),
}

enum class MpvPreset(
  val id: String,
  val brightness: Int,
  val contrast: Int,
  val saturation: Int,
  val gamma: Int,
  val hue: Int,
  val sharpness: Float,
) {
  DEFAULT("default", 0, 0, 0, 0, 0, 0f),
  VIVID("vivid", 2, 14, 24, 4, 0, 0.35f),
  CINEMATIC("cinematic", -4, 12, -6, -4, 2, 0.2f),
  DRAMATIC("dramatic", -6, 22, 8, -8, 0, 0.45f),
  GHIBLI("ghibli", 6, 8, 28, 8, -4, 0.25f),
  NEON_POP("neon_pop", 4, 18, 36, 6, 4, 0.5f),
  DEEP_BLACK("deep_black", -10, 20, 4, -6, 0, 0.3f),
}

enum class MpvDebandMode(val id: String) {
  OFF("off"),
  CPU("cpu"),
  GPU("gpu"),
}

enum class MpvShaderPreset(val id: String) {
  OFF("off"),
  FAST("fast"),
  BALANCED("balanced"),
  HIGH("high"),
}

enum class MpvToneMapping(val id: String) {
  AUTO("auto"),
  HABLE("hable"),
  BT_2390("bt.2390"),
  SPLINE("spline"),
  CLIP("clip"),
}

data class AppPreferences(
  // Appearance & Guide
  val colorBackgroundId: String = "dark",
  val colorAccentId: String = "burnt",
  val focusColorId: String = "scheme",
  val textColorId: String = "white",
  val fontSize: String = "medium",
  val language: String = "system",
  val uiTransparencyPct: Int = 0,
  val fontScalePct: Int = 0,
  val showAllChannels: Boolean = true,
  val showAllPlaylists: Boolean = true,
  val showFavorites: Boolean = true,
  val showHistoryButton: Boolean = true,
  val showTvGuideButton: Boolean = true,
  val showFavoriteChannelsFirst: Boolean = false,
  val showChannelsFromHiddenGroups: Boolean = false,
  val shouldGroupChannelsByPlaylists: Boolean = true,
  val showChannelNumbers: Boolean = true,
  val showChannelNames: Boolean = true,
  val twoLineChannelTitles: Boolean = false,
  val twoLineProgramTitles: Boolean = false,
  val showCatchupIconInChannelsList: Boolean = true,
  val dimPastProgramsInChannelsList: Boolean = false,
  val highlightCurrentChannelInColor: Boolean = true,
  val highlightCurrentPrograms: Boolean = true,
  val highlightProgressOnly: Boolean = true,
  val showClockInInfoPanel: Boolean = true,
  val showDateOnClockInInfoPanel: Boolean = true,
  val isPlayerClockEnabled: Boolean = false,
  val showMediaPropertiesInInfoPanel: Boolean = true,
  val showPlaylistAndGroupNameInInfoPanel: Boolean = true,
  val showProgramDescriptionInInfoPanel: Boolean = true,
  val showInfoPanelAtBottom: Boolean = false,
  val showBlackScreen: Boolean = false,
  val showVideoResolution: Boolean = false,
  val showBitrate: Boolean = false,
  val stayOnTvGuideInPreview: Boolean = true,
  val stayOnSearchScreen: Boolean = false,
  val isAnimatedTvGuidePreview: Boolean = true,
  val isAnimatedChannelsScrolling: Boolean = true,
  val infoPanelTimeoutSec: Int = 8,
  val logosFolder: String = "",
  val logosPriority: String = "epg", // epg | playlist | folder

  // General
  val autoStartOnBoot: Boolean = false,
  val autoStartOnWakeUp: Boolean = false,
  val turnOnLastChannel: Boolean = false,
  val lastPlayedChannelId: Long = -1L,
  val switchToPipOnHome: Boolean = false,
  val confirmExitBySecondBack: Boolean = true,
  val userAgent: String = "",
  val udpProxy: String = "",
  val acceptedTermsOfUseVersion: Int = 0,
  val termsAcceptedOnce: Boolean = false,
  val termsDialogShownOnce: Boolean = false,

  // Playback
  val bufferSize: BufferSizeOption = BufferSizeOption.SMALL,
  val audioDecoder: DecoderMode = DecoderMode.HARDWARE,
  val videoDecoder: DecoderMode = DecoderMode.HARDWARE,
  val forceSwDecoder: Boolean = false,
  val isAutoFrameRateEnabled: Boolean = false,
  val switchScreenRefreshRate: Boolean = true,
  val isAudioPassthroughEnabled: Boolean = false,
  val isTunneledPlaybackEnabled: Boolean = false,
  val selectSurroundAudioTrackByDefault: Boolean = false,
  val useExternalPlayer: Boolean = false,
  val autoPlayNextEpisode: Boolean = true,
  val maxConnections: Int = 1,
  val playerEngine: PlayerEngine = PlayerEngine.EXOPLAYER,
  val mpvPreset: MpvPreset = MpvPreset.DEFAULT,
  val mpvBrightness: Int = 0,
  val mpvContrast: Int = 0,
  val mpvSaturation: Int = 0,
  val mpvGamma: Int = 0,
  val mpvHue: Int = 0,
  val mpvSharpness: Float = 0f,
  val mpvDebandMode: MpvDebandMode = MpvDebandMode.OFF,
  val mpvDebandIterations: Int = 2,
  val mpvDebandThreshold: Int = 48,
  val mpvDebandRange: Int = 16,
  val mpvDebandGrain: Int = 24,
  val mpvShaderPreset: MpvShaderPreset = MpvShaderPreset.OFF,
  val mpvToneMapping: MpvToneMapping = MpvToneMapping.AUTO,
  val mpvDeinterlace: Boolean = false,
  val mpvHwDec: String = "auto-copy-safe",
  val videoInMotion: Boolean = false,
  val videoMotionThresholdKmh: Int = 150,
  val carHostAllowAny: Boolean = true,

  // EPG
  val epgPastDaysToKeep: Int = 7,
  val shouldStoreProgramDescriptions: Boolean = true,
  val epgUpdateIntervalHours: Int = 0, // 0 = None
  val shouldUpdateTvGuideOnAppStart: Boolean = false,
  val shouldUpdateTvGuideOnPlaylistsChange: Boolean = false,
  val lastTvGuideUpdateTime: Long = 0L,
  val lastTvGuideUpdateChannelCount: Int = 0,

  // Remote Control & Seeking
  val useRwFfPauseInCatchup: Boolean = true,
  val useLeftRightForVideoSeeking: Boolean = false,
  val useDownUpForVideoSeeking: Boolean = false,
  val useBackForQuickProgramsReturn: Boolean = true,
  val skipStepFfSeconds: Int = 30,
  val skipStepRwSeconds: Int = 10,
  val skipStepFfUpSeconds: Int = 30,
  val skipStepRwDownSeconds: Int = 10,
  val skipStepTimeBarForwardSeconds: Int = 30,
  val skipStepTimeBarBackwardSeconds: Int = 10,

  // Parental Controls
  val parentalEnabled: Boolean = false,
  val pinHash: String = "",
  val pinInputMethod: PinInputMethod = PinInputMethod.PICKER,
  val pinUnlockDuration: PinUnlockDuration = PinUnlockDuration.ALWAYS_REQUIRE,
  val dontRequireForChannelsOnly: Boolean = false,
  val requirePinForSettings: Boolean = false,
  val requirePinForPlaylists: Boolean = false,
  val requirePinForTvGuide: Boolean = false,
  val requirePinForChannelOptions: Boolean = false,
  val requirePinForGroupOptions: Boolean = false,
  val requirePinOnStart: Boolean = false,
  val pinFailedAttempts: Int = 0,
  val pinLockoutUntilMs: Long = 0L,

  // Other: Recordings, Reminders, Search
  val recordingsFolder: String = "",
  val recordingBeforeMinutes: Int = 0,
  val recordingAfterMinutes: Int = 0,
  val reminderBeforeMinutes: Int = 5,
  val reminderPopupTimeoutSec: Int = 15,
  val wakeUpOnReminder: Boolean = false,
  val showSearchHistory: Boolean = true,
  val preferVoiceSearch: Boolean = true,
  val showFavoriteChannelsFirstOnSearch: Boolean = true,
  val showPastProgramsWithoutCatchupOnSearch: Boolean = false,
  val globalChannelSorting: ChannelSortOrder = ChannelSortOrder.PLAYLIST_ORDER,
  val channelPrefixesToRemove: String = "",
  val channelSuffixesToRemove: String = "",

  // Multiview (TiviMate parity)
  val multiViewCorner: Int = 0,
  val lastMultiViewScreenSet: String = "",
  val remoteBindingsJson: String = "",
  val remoteInactivitySec: Int = 0,
  val screenMarginsPerMille: Int = 0,
  val isTimeshiftEnabled: Boolean = false,
  val timeshiftMaxCacheMb: Int = 256,
  val autoDeleteRecordingsDays: Int = 30,
  val isIncognitoEnabled: Boolean = false,
)
