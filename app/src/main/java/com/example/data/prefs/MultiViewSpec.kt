package com.example.data.prefs

import kotlin.math.roundToInt

/** Mirrors TiviMate 6.0.0 MultiViewScreen (ar.tvplayer.core.util.MultiViewScreen). */
data class MultiViewScreen(
  val channelId: Long,
  val groupTypeId: Int = 0,
  val groupPlaylistId: Long = 0L,
  val groupId: Long = 0L,
  val isEnlarged: Boolean = false,
  val isKeepingSound: Boolean = false,
)

/** Mirrors TiviMate 6.0.0 MultiViewScreenSet (persisted as lastMultiViewScreenSet). */
data class MultiViewScreenSet(
  val screens: List<MultiViewScreen>,
  val isCornerLayout: Boolean,
)

/** Millimetric Multiview geometry, command preconditions and JSON schema from TiviMate 6.0.0. */
object MultiViewSpec {
  const val MAX_SCREENS = 9
  const val MARGIN_DP = 24

  const val CMD_KEEP_SOUND_MODE = 1
  const val CMD_ADD_SCREEN = 2
  const val CMD_LET_SOUND_FOLLOW = 3
  const val CMD_REMOVE_SCREEN = 4
  const val CMD_ENLARGE_REDUCE = 5
  const val CMD_MOVE_TO_CORNER = 6
  const val CMD_REMOVE_RESELECT = 7
  const val CMD_KEEP_SOUND_ON_SCREEN = 8
  const val CMD_MOVE_TO_ANOTHER_CORNER = 9
  const val CMD_RESTORE_LAST = 10

  /** C0138.m1260: height = width * 9 / 16. */
  fun heightFor(widthPx: Int): Int = (widthPx * 9) / 16

  /** C2006.m7310: corner PiP width for 2..8 screens = (W-7m)/4, 9 screens = (W-6m)/5. */
  fun cornerWidth(widthPx: Int, screenCount: Int, marginPx: Int = MARGIN_DP): Int =
    if (screenCount >= 9) ((widthPx - marginPx * 6) / 5.0f).roundToInt()
    else ((widthPx - marginPx * 7) / 4.0f).roundToInt()

  /** C2006.m7310: grid width for 2..4 screens = (W-3m)/2 (2 cols), 5..9 = (W-4m)/3 (3 cols). */
  fun gridWidth(widthPx: Int, screenCount: Int, marginPx: Int = MARGIN_DP): Int =
    if (screenCount <= 4) ((widthPx - marginPx * 3) / 2.0f).roundToInt()
    else ((widthPx - marginPx * 4) / 3.0f).roundToInt()

  /** C2006.m7312: enlarged 2-screen tile width = 30% of container. */
  fun enlargedWidth(widthPx: Int): Int = (widthPx * 0.30f).roundToInt()

  /** C0138.m1292 case 9: (C0451.m2079() + 1) % 4. */
  fun nextCorner(corner: Int): Int = (corner + 1) % 4

  /** C0138.m1279 command preconditions. */
  fun canExecute(command: Int, screenCount: Int, hasSavedSet: Boolean): Boolean = when (command) {
    CMD_KEEP_SOUND_MODE, CMD_ADD_SCREEN -> screenCount < MAX_SCREENS
    CMD_LET_SOUND_FOLLOW -> true
    CMD_REMOVE_SCREEN, CMD_ENLARGE_REDUCE, CMD_MOVE_TO_CORNER,
    CMD_REMOVE_RESELECT, CMD_KEEP_SOUND_ON_SCREEN -> screenCount > 1
    CMD_MOVE_TO_ANOTHER_CORNER -> screenCount == 2
    CMD_RESTORE_LAST -> screenCount == 1 && hasSavedSet
    else -> false
  }

  fun toJson(set: MultiViewScreenSet): String = buildString {
    append("{\"screens\":[")
    set.screens.forEachIndexed { i, s ->
      if (i > 0) append(',')
      append("{\"channelId\":").append(s.channelId)
      append(",\"groupTypeId\":").append(s.groupTypeId)
      append(",\"groupPlaylistId\":").append(s.groupPlaylistId)
      append(",\"groupId\":").append(s.groupId)
      append(",\"isEnlarged\":").append(s.isEnlarged)
      append(",\"isKeepingSound\":").append(s.isKeepingSound)
      append('}')
    }
    append("],\"isCornerLayout\":").append(set.isCornerLayout).append('}')
  }

  /**
   * Parses the exact Moser schema; all 8 keys are mandatory as in MultiViewScreenJsonAdapter /
   * MultiViewScreenSetJsonAdapter. Returns null on any missing or malformed field.
   */
  fun fromJson(json: String): MultiViewScreenSet? {
    val root = parseObject(json) ?: return null
    val isCorner = root["isCornerLayout"] as? Boolean ?: return null
    val rawScreens = root["screens"] as? List<*> ?: return null
    val screens = mutableListOf<MultiViewScreen>()
    for (item in rawScreens) {
      val o = item as? Map<*, *> ?: return null
      val channelId = (o["channelId"] as? Number)?.toLong() ?: return null
      val groupTypeId = (o["groupTypeId"] as? Number)?.toInt() ?: return null
      val groupPlaylistId = (o["groupPlaylistId"] as? Number)?.toLong() ?: return null
      val groupId = (o["groupId"] as? Number)?.toLong() ?: return null
      val isEnlarged = o["isEnlarged"] as? Boolean ?: return null
      val isKeepingSound = o["isKeepingSound"] as? Boolean ?: return null
      screens += MultiViewScreen(channelId, groupTypeId, groupPlaylistId, groupId, isEnlarged, isKeepingSound)
    }
    return MultiViewScreenSet(screens, isCorner)
  }

  /** Minimal strict JSON reader for the flat Multiview schema (no external dependency). */
  private class Reader(private val s: String) {
    var pos = 0
    fun ws() { while (pos < s.length && s[pos].isWhitespace()) pos++ }
    fun peek(): Char { ws(); return if (pos < s.length) s[pos] else '\u0000' }
    fun expect(c: Char): Boolean { if (peek() != c) return false; pos++; return true }
    fun readString(): String? {
      if (!expect('"')) return null
      val sb = StringBuilder()
      while (pos < s.length) {
        val c = s[pos++]
        if (c == '"') return sb.toString()
        if (c == '\\') {
          if (pos >= s.length) return null
          when (val e = s[pos++]) {
            '"', '\\', '/' -> sb.append(e)
            'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
            'b' -> sb.append('\b'); 'f' -> sb.append('\u000C')
            'u' -> {
              if (pos + 4 > s.length) return null
              val hex = s.substring(pos, pos + 4)
              pos += 4
              sb.append(hex.toIntOrNull(16)?.toChar() ?: return null)
            }
            else -> return null
          }
        } else sb.append(c)
      }
      return null
    }
    fun readLiteral(lit: String): Boolean {
      if (!s.startsWith(lit, pos)) return false
      pos += lit.length
      return true
    }
    fun readValue(): Any? = when (peek()) {
      '"' -> readString()
      '{' -> parseObject(this)
      '[' -> {
        if (!expect('[')) return null
        val list = mutableListOf<Any?>()
        if (expect(']')) return list
        while (true) {
          list += readValue() ?: return null
          if (expect(']')) return list
          if (!expect(',')) return null
        }
      }
      't' -> if (readLiteral("true")) true else null
      'f' -> if (readLiteral("false")) false else null
      'n' -> if (readLiteral("null")) null else return null
      else -> {
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '-' || s[pos] == '+' || s[pos] == '.' || s[pos] == 'e' || s[pos] == 'E')) pos++
        if (start == pos) return null
        val token = s.substring(start, pos)
        token.toIntOrNull() ?: token.toLongOrNull() ?: token.toDoubleOrNull()
      }
    }
  }

  private fun parseObject(json: String): Map<String, Any?>? {
    val r = Reader(json)
    val map = parseObject(r) ?: return null
    r.ws()
    return if (r.pos == json.length) map else null
  }

  private fun parseObject(r: Reader): Map<String, Any?>? {
    if (!r.expect('{')) return null
    val map = mutableMapOf<String, Any?>()
    if (r.expect('}')) return map
    while (true) {
      val key = r.readString() ?: return null
      if (!r.expect(':')) return null
      map[key] = r.readValue() ?: return null
      if (r.expect('}')) return map
      if (!r.expect(',')) return null
    }
  }
}
