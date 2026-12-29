package com.example.data.prefs

/** Exact action labels from TiviMate 6.0.0 Remote control settings (27 TV guide + 37 Player assigned rows). */
enum class RemoteAction(val label: String) {
  IGNORE("Ignore"),
  WATCH_CHANNEL("Watch channel"),
  SHOW_MENU("Show menu"),
  GO_BACK("Go back"),
  RETURN_TO_PLAYER("Return to player"),
  SHOW_GROUPS("Show groups"),
  SCROLL_TO_NEXT_PROGRAMS("Scroll to next programs"),
  SCROLL_CHANNELS_PAGE_UP("Scroll channels one page up"),
  SCROLL_CHANNELS_PAGE_DOWN("Scroll channels one page down"),
  SEARCH("Search"),
  SHOW_PROGRAM_DESCRIPTION("Show program description"),
  OPEN_IN_EXTERNAL_PLAYER("Open in external player"),
  CHANGE_FAVORITE_STATUS("Change Favorite status"),
  SHOW_INFO_PANEL("Show info panel"),
  SHOW_INFO_PANEL_AND_CONTROL_PANEL("Show info panel and control panel"),
  SHOW_INFO_PANEL_FOR_NEXT_CHANNEL("Show info panel for next channel"),
  SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL("Show info panel for previous channel"),
  CHANNEL_OPTIONS("Channel options"),
  GROUP_OPTIONS("Group options"),
  SHOW_CHANNEL_LIST_IN_OVERLAY_MODE("Show channel list in overlay mode"),
  SHOW_CHANNEL_LIST_IN_PREVIEW_MODE("Show channel list in preview mode"),
  SHOW_TV_GUIDE_IN_OVERLAY_MODE("Show TV guide in overlay mode"),
  SHOW_TV_GUIDE_GROUPS_IN_OVERLAY_MODE("Show TV guide groups in overlay mode"),
  SHOW_CONTROL_PANEL("Show control panel"),
  TURN_ON_MOST_RECENT_CHANNEL("Turn on most recent channel"),
  TURN_ON_NEXT_CHANNEL("Turn on next channel"),
  TURN_ON_PREVIOUS_CHANNEL("Turn on previous channel"),
  HISTORY("History"),
  PLAY_PAUSE("Play/pause"),
  STOP_PLAYBACK("Stop playback"),
  GO_TO_LIVE_STREAM("Go to live stream"),
  START_STOP_RECORDING("Start/stop recording"),
  RECORD("Record"),
  VOLUME_UP("Volume up"),
  VOLUME_DOWN("Volume down"),
  VOLUME_MUTE("Volume mute"),
  SETTINGS("Settings"),
  CLOSED_CAPTIONS_ON_OFF("Closed captions on/off"),
  AUDIO_TRACKS("Audio tracks"),
  ENTER_CHANNEL_NUMBERS("Enter channel numbers");

  companion object {
    fun fromLabel(label: String): RemoteAction? = entries.firstOrNull { it.label == label }
  }
}

enum class RemoteContext(val id: String) { PLAYER("player"), TV_GUIDE("tv_guide") }

/** Mirrors TiviMate RemoteButtonOtherKey(keyCode, scanCode, action). */
data class RemoteKey(
  val keyCode: Int,
  val scanCode: Int = -1,
  val longPress: Boolean = false,
)

/** Android keycodes + stable virtual codes for remote-specific buttons. */
object RemoteKeys {
  const val OK = 66
  const val BACK = 4
  const val DPAD_LEFT = 21
  const val DPAD_RIGHT = 22
  const val DPAD_UP = 19
  const val DPAD_DOWN = 20
  const val PAGE_UP = 92
  const val PAGE_DOWN = 93
  const val CHANNEL_UP = 166
  const val CHANNEL_DOWN = 167
  const val MENU = 82
  const val PLAY_PAUSE = 85
  const val STOP = 86
  const val REWIND = 89
  const val FAST_FORWARD = 90
  const val VOLUME_UP = 24
  const val VOLUME_DOWN = 25
  const val MUTE = 91
  const val BACKSPACE = 67
  const val INFO = 165
  const val GUIDE = 172
  const val RED = 183
  const val GREEN = 184
  const val YELLOW = 185
  const val BLUE = 186
  const val SUBTITLES = 1000
  const val AUDIO = 1001
  const val LAST_CHANNEL = 1002
  const val BOOKMARK = 1003
  const val RECORD = 1004
  const val NUMBER_KEYS = -10
  const val OTHER_KEYS = -11

  fun displayName(keyCode: Int, longPress: Boolean): String {
    val base = when (keyCode) {
      OK -> "OK"; BACK -> "Back"; DPAD_LEFT -> "Left"; DPAD_RIGHT -> "Right"
      DPAD_UP -> "Up"; DPAD_DOWN -> "Down"; PAGE_UP -> "Pg+ (Ch+)"; PAGE_DOWN -> "Pg- (Ch-)"
      MENU -> "Menu"; PLAY_PAUSE -> "Play/Pause"; STOP -> "Stop"
      REWIND -> "Rewind (RW)"; FAST_FORWARD -> "Fast forward (FF)"
      VOLUME_UP -> "Volume up"; VOLUME_DOWN -> "Volume down"; MUTE -> "Mute"
      BACKSPACE -> "Backspace"; INFO -> "Info"; GUIDE -> "Guide"
      RED -> "Red"; GREEN -> "Green"; YELLOW -> "Yellow"; BLUE -> "Blue"
      SUBTITLES -> "Subtitles (CC)"; AUDIO -> "Audio"; LAST_CHANNEL -> "Last channel"
      BOOKMARK -> "Bookmark"; RECORD -> "Record"
      NUMBER_KEYS -> "Number keys"; OTHER_KEYS -> "Other keys"
      in 7..16 -> "Number $keyCode"
      else -> "Key $keyCode"
    }
    return if (longPress) "Hold $base" else base
  }
}

/** Default binding tables + custom-binding resolution/serialization (TiviMate 6.0 parity). */
object RemoteBindings {
  fun defaults(context: RemoteContext): Map<RemoteKey, RemoteAction> = when (context) {
    RemoteContext.PLAYER -> playerDefaults
    RemoteContext.TV_GUIDE -> guideDefaults
  }

  fun resolve(
    context: RemoteContext,
    keyCode: Int,
    scanCode: Int = -1,
    longPress: Boolean = false,
    custom: Map<RemoteContext, Map<RemoteKey, RemoteAction>> = emptyMap(),
  ): RemoteAction? {
    val ctxCustom = custom[context].orEmpty()
    val ctxDefaults = defaults(context)
    val exact = RemoteKey(keyCode, scanCode, longPress)
    val anyScan = RemoteKey(keyCode, -1, longPress)
    return ctxCustom[exact] ?: ctxCustom[anyScan]
      ?: ctxDefaults[exact] ?: ctxDefaults[anyScan]
  }

  /** TiviMate "This key can't be added": a key slot already assigned in this context. */
  fun isConflicting(
    context: RemoteContext,
    key: RemoteKey,
    custom: Map<RemoteContext, Map<RemoteKey, RemoteAction>> = emptyMap(),
  ): Boolean {
    val anyScan = RemoteKey(key.keyCode, -1, key.longPress)
    return defaults(context).containsKey(anyScan) ||
      custom[context].orEmpty().keys.any {
        it.keyCode == key.keyCode && it.longPress == key.longPress && it.scanCode != key.scanCode
      }
  }

  /** JSON of custom overrides: {"context:keyCode:scanCode:longPress":"Action label"}. */
  fun toJson(custom: Map<RemoteContext, Map<RemoteKey, RemoteAction>>): String = buildString {
    append('{')
    var first = true
    custom.forEach { (ctx, entries) ->
      entries.forEach { (k, a) ->
        if (!first) append(',')
        first = false
        append("\"${ctx.id}:${k.keyCode}:${k.scanCode}:${if (k.longPress) 1 else 0}\":\"${a.label}\"")
      }
    }
    append('}')
  }

  /** Reads context-scoped overrides; legacy 3-part keys migrate to both contexts. */
  fun fromJson(json: String): Map<RemoteContext, Map<RemoteKey, RemoteAction>> {
    val result = RemoteContext.entries.associateWith { mutableMapOf<RemoteKey, RemoteAction>() }
    if (json.isBlank()) return result.mapValues { it.value.toMap() }
    val body = json.trim().removePrefix("{").removeSuffix("}")
    if (body.isBlank()) return result.mapValues { it.value.toMap() }
    Regex("\"([^\"]+)\"\\s*:\\s*\"([^\"]+)\"").findAll(body).forEach { m ->
      val parts = m.groupValues[1].split(':')
      val action = RemoteAction.fromLabel(m.groupValues[2]) ?: return@forEach
      val (contexts, offset) = if (parts.size == 4) {
        val ctx = RemoteContext.entries.firstOrNull { it.id == parts[0] } ?: return@forEach
        listOf(ctx) to 1
      } else if (parts.size == 3) RemoteContext.entries to 0
      else return@forEach
      val keyCode = parts[offset].toIntOrNull() ?: return@forEach
      val scanCode = parts[offset + 1].toIntOrNull() ?: return@forEach
      val longPress = parts[offset + 2] == "1"
      val key = RemoteKey(keyCode, scanCode, longPress)
      contexts.forEach { ctx -> result.getValue(ctx)[key] = action }
    }
    return result.mapValues { it.value.toMap() }
  }

  private val K = RemoteKeys
  private fun b(
    vararg pairs: Pair<Int, RemoteAction>,
    long: Map<Int, RemoteAction> = emptyMap(),
  ): Map<RemoteKey, RemoteAction> =
    pairs.associate { (code, action) -> RemoteKey(code) to action } +
      long.map { (code, action) -> RemoteKey(code, longPress = true) to action }

  private val playerDefaults = b(
    K.OK to RemoteAction.SHOW_INFO_PANEL_AND_CONTROL_PANEL,
    K.BACK to RemoteAction.GO_BACK,
    K.DPAD_LEFT to RemoteAction.SHOW_CHANNEL_LIST_IN_OVERLAY_MODE,
    K.DPAD_RIGHT to RemoteAction.TURN_ON_MOST_RECENT_CHANNEL,
    K.DPAD_UP to RemoteAction.TURN_ON_NEXT_CHANNEL,
    K.DPAD_DOWN to RemoteAction.TURN_ON_PREVIOUS_CHANNEL,
    K.PAGE_UP to RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL,
    K.PAGE_DOWN to RemoteAction.SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL,
    K.MENU to RemoteAction.SHOW_MENU,
    K.VOLUME_UP to RemoteAction.VOLUME_UP,
    K.VOLUME_DOWN to RemoteAction.VOLUME_DOWN,
    K.MUTE to RemoteAction.VOLUME_MUTE,
    K.PLAY_PAUSE to RemoteAction.PLAY_PAUSE,
    K.STOP to RemoteAction.STOP_PLAYBACK,
    K.REWIND to RemoteAction.SHOW_INFO_PANEL_FOR_PREVIOUS_CHANNEL,
    K.FAST_FORWARD to RemoteAction.SHOW_INFO_PANEL_FOR_NEXT_CHANNEL,
    K.RECORD to RemoteAction.START_STOP_RECORDING,
    K.BACKSPACE to RemoteAction.SHOW_TV_GUIDE_GROUPS_IN_OVERLAY_MODE,
    K.INFO to RemoteAction.SHOW_INFO_PANEL,
    K.GUIDE to RemoteAction.SHOW_TV_GUIDE_IN_OVERLAY_MODE,
    K.SUBTITLES to RemoteAction.CLOSED_CAPTIONS_ON_OFF,
    K.AUDIO to RemoteAction.AUDIO_TRACKS,
    K.LAST_CHANNEL to RemoteAction.TURN_ON_MOST_RECENT_CHANNEL,
    K.BOOKMARK to RemoteAction.CHANGE_FAVORITE_STATUS,
    K.RED to RemoteAction.SHOW_TV_GUIDE_IN_OVERLAY_MODE,
    K.GREEN to RemoteAction.SHOW_TV_GUIDE_GROUPS_IN_OVERLAY_MODE,
    K.YELLOW to RemoteAction.SHOW_CONTROL_PANEL,
    K.BLUE to RemoteAction.SETTINGS,
    K.NUMBER_KEYS to RemoteAction.ENTER_CHANNEL_NUMBERS,
    long = mapOf(
      K.OK to RemoteAction.SHOW_MENU,
      K.BACK to RemoteAction.STOP_PLAYBACK,
      K.DPAD_LEFT to RemoteAction.SHOW_CHANNEL_LIST_IN_PREVIEW_MODE,
      K.DPAD_RIGHT to RemoteAction.SHOW_PROGRAM_DESCRIPTION,
      K.DPAD_UP to RemoteAction.HISTORY,
      K.DPAD_DOWN to RemoteAction.SEARCH,
      K.MENU to RemoteAction.SHOW_TV_GUIDE_IN_OVERLAY_MODE,
      K.PLAY_PAUSE to RemoteAction.GO_TO_LIVE_STREAM,
    ),
  )

  private val guideDefaults = b(
    K.OK to RemoteAction.WATCH_CHANNEL,
    K.BACK to RemoteAction.GO_BACK,
    // Left is reserved for focus navigation; the guide's categories button (or GUIDE key) opens groups.
    K.DPAD_RIGHT to RemoteAction.SCROLL_TO_NEXT_PROGRAMS,
    K.PAGE_UP to RemoteAction.SCROLL_CHANNELS_PAGE_UP,
    K.PAGE_DOWN to RemoteAction.SCROLL_CHANNELS_PAGE_DOWN,
    K.MENU to RemoteAction.SHOW_MENU,
    K.PLAY_PAUSE to RemoteAction.SHOW_PROGRAM_DESCRIPTION,
    K.STOP to RemoteAction.CHANGE_FAVORITE_STATUS,
    K.REWIND to RemoteAction.SCROLL_CHANNELS_PAGE_UP,
    K.FAST_FORWARD to RemoteAction.SCROLL_CHANNELS_PAGE_DOWN,
    K.RECORD to RemoteAction.RECORD,
    K.BACKSPACE to RemoteAction.RETURN_TO_PLAYER,
    K.INFO to RemoteAction.SHOW_PROGRAM_DESCRIPTION,
    K.GUIDE to RemoteAction.SHOW_GROUPS,
    K.AUDIO to RemoteAction.IGNORE,
    K.LAST_CHANNEL to RemoteAction.IGNORE,
    K.BOOKMARK to RemoteAction.CHANGE_FAVORITE_STATUS,
    K.RED to RemoteAction.CHANGE_FAVORITE_STATUS,
    K.GREEN to RemoteAction.CHANNEL_OPTIONS,
    K.YELLOW to RemoteAction.GROUP_OPTIONS,
    K.BLUE to RemoteAction.SETTINGS,
    K.NUMBER_KEYS to RemoteAction.ENTER_CHANNEL_NUMBERS,
    long = mapOf(
      K.OK to RemoteAction.SHOW_MENU,
      K.BACK to RemoteAction.RETURN_TO_PLAYER,
      K.MENU to RemoteAction.SEARCH,
      K.PLAY_PAUSE to RemoteAction.OPEN_IN_EXTERNAL_PLAYER,
    ),
  )
}
