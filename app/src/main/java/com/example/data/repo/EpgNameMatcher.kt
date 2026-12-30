package com.example.data.repo

import com.example.data.db.ChannelEntity
import com.example.data.db.TvgChannelEntity
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Matches channels without an explicit EPG id (e.g. XuGar TV portal channels) to synced XMLTV
 * channel names. Full normalized name matches win; a second pass ignores generic words
 * (canal/channel/tv) and articles, but rejects purely numeric or one-character keys.
 */
object EpgNameMatcher {
  private val BRACKETS = Regex("\\([^)]*\\)|\\[[^\\]]*\\]")
  private val OPTION = Regex("(?i)opci[oó]n\\s*\\d+|opc\\.?\\s*\\d+|\\*\\d+")
  private val NON_ALNUM = Regex("[^a-z0-9]+")
  private val DIACRITICS = Regex("\\p{M}+")
  private val NOISE = setOf(
    "hd", "fhd", "uhd", "sd", "hq", "lq", "4k", "8k", "1080p", "1080i", "720p", "576p",
    "480p", "360p", "240p", "hevc", "h264", "h265", "x264", "265", "avc", "ac3", "mp4",
    "raw", "lat", "multi", "respaldo", "backup", "auto", "opcion", "opc", "option", "dual",
    "audio", "sat", "u", "amp", "apos", "quot",
  )
  private val ARTICLES = setOf("de", "del", "la", "el", "los", "las", "lo", "y", "and", "the", "of", "a", "en")
  private val GENERIC = setOf("canal", "channel", "tv")
  private val REGION_SUFFIXES = setOf(
    "ar", "mx", "cl", "co", "pe", "es", "cr", "ec", "pa", "uy", "ve", "us", "br", "bo", "py",
    "gt", "hn", "ni", "sv", "do", "pr",
  )

  private val fullKeyCache = ConcurrentHashMap<String, String>()
  private val coreKeyCache = ConcurrentHashMap<String, String>()

  fun fullKey(raw: String): String = fullKeyCache.getOrPut(raw) { key(tokens(raw)) }

  fun coreKey(raw: String): String = coreKeyCache.getOrPut(raw) {
    val k = key(coreTokens(raw))
    if (k.length >= 2 && !k.all { it.isDigit() }) k else ""
  }

  private fun coreTokens(raw: String): List<String> {
    val base = tokens(raw).filter { it !in GENERIC }
    val stripped = base.filter { it !in ARTICLES }
    // Keep articles when dropping them would leave a one-character key (e.g. A&E -> "e").
    return if (key(stripped).length >= 2) stripped else base
  }

  private fun tokens(raw: String): List<String> {
    var s = raw
    val pipe = s.lastIndexOf('|')
    if (pipe >= 0) s = s.substring(pipe + 1)
    s = BRACKETS.replace(s, " ")
    s = s.replace('·', ' ').replace('•', ' ')
    s = Normalizer.normalize(s, Normalizer.Form.NFKD)
    s = DIACRITICS.replace(s, "").lowercase(Locale.ROOT)
    s = OPTION.replace(s, " ")
    s = NON_ALNUM.replace(s, " ").trim()
    if (s.isEmpty()) return emptyList()
    val out = ArrayList<String>()
    for (token in s.split(' ')) {
      if (token.isEmpty() || token in NOISE) continue
      out.add(token)
    }
    // epgshare display names end with a region code (e.g. Canal.ESPN.(Argentina).ar).
    if (out.size >= 2 && out.last() in REGION_SUFFIXES) out.removeAt(out.size - 1)
    if (out.size >= 3 && out[0].length == 1 && out[0][0].isLetter()) out.removeAt(0)
    return out
  }

  private fun key(tokens: List<String>): String = tokens.sorted().joinToString("")
}

/** Index of XMLTV channel display names; only ids present in [activeIds] (with programs) are returned. */
class EpgNameIndex(
  channels: List<Pair<String, String>>,
  private val activeIds: Set<String>,
) {
  private val full = HashMap<String, MutableList<String>>()
  private val core = HashMap<String, MutableList<String>>()

  init {
    for ((id, name) in channels) {
      if (id.isBlank()) continue
      add(full, EpgNameMatcher.fullKey(name), id)
      val coreKey = EpgNameMatcher.coreKey(name)
      if (coreKey.isNotEmpty()) add(core, coreKey, id)
    }
  }

  private fun add(map: HashMap<String, MutableList<String>>, key: String, id: String) {
    if (key.isEmpty()) return
    val list = map.getOrPut(key) { ArrayList(2) }
    if (!list.contains(id)) list.add(id)
  }

  fun match(rawName: String): String? {
    pick(full[EpgNameMatcher.fullKey(rawName)])?.let { return it }
    val coreKey = EpgNameMatcher.coreKey(rawName)
    return if (coreKey.isEmpty()) null else pick(core[coreKey])
  }

  private fun pick(ids: List<String>?): String? {
    if (ids == null) return null
    for (id in ids) if (id in activeIds) return id
    return null
  }
}

/** Name-based EPG id per channel for channels lacking tvgId/userTvgId; explicit ids are left alone. */
fun buildEpgMatchMap(
  channels: List<ChannelEntity>,
  index: EpgNameIndex?,
): Map<Long, String> {
  if (index == null || channels.isEmpty()) return emptyMap()
  val out = HashMap<Long, String>()
  for (ch in channels) {
    if (!ch.userTvgId.isNullOrBlank() || !ch.tvgId.isNullOrBlank()) continue
    val id = index.match(ch.displayName) ?: continue
    out[ch.id] = id
  }
  return out
}

/** EPG channel id used by the guide/current program: explicit ids first, then name matching. */
fun epgKeyFor(channel: ChannelEntity?, matchMap: Map<Long, String>): String? {
  channel ?: return null
  return channel.userTvgId?.takeIf { it.isNotBlank() }
    ?: channel.tvgId?.takeIf { it.isNotBlank() }
    ?: matchMap[channel.id]
}

fun epgChannelPairs(rows: List<TvgChannelEntity>): List<Pair<String, String>> =
  rows.map { it.xmltvChannelId to it.displayName }
