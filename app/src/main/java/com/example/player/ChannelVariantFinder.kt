package com.example.player

import com.example.data.db.ChannelEntity
import java.util.Locale

/**
 * Finds alternative live feeds of the same channel at a different resolution/quality tag,
 * restricted to the same source family (XuGar TV stays in XuGar TV; provider channels stay in
 * the same provider playlist).
 */
object ChannelVariantFinder {
  private val qualityTokens = setOf(
    "uhd", "fhd", "hd", "sd", "hq", "lq", "4k", "8k",
    "1080p", "720p", "480p", "576p", "360p", "2160p",
    "hevc", "h265", "x265", "h264", "h254", "x264", "avc", "mpeg2", "mp2",
  )
  private val noiseTokens = setOf(
    "dual", "audio", "mx", "latino", "espanol", "español", "castellano", "multi",
  )
  private val tokenRegex = Regex("[\\p{L}\\p{N}+]+")
  private val optionRegex = Regex(
    "\\(\\s*(?:opci[oó]n|opc\\.?)\\s*\\d+\\s*\\)|\\b(?:opci[oó]n|opc\\.?)\\s*\\d+\\b",
    RegexOption.IGNORE_CASE,
  )
  private val plusSpacing = Regex("\\s*\\+\\s*")
  private val whitespace = Regex("\\s+")

  data class ChannelNameKey(
    val base: String,
    val qualities: Set<String>,
  )

  /** Normalizes a channel name into its base identity plus its quality/codec tags. */
  fun nameKey(name: String): ChannelNameKey {
    val cleaned = optionRegex.replace(name, " ")
    val tokens = tokenRegex.findAll(cleaned).map { it.value.lowercase(Locale.ROOT) }.toList()
    val qualities = tokens.filter { it in qualityTokens }.toSet()
    val baseTokens = tokens.filter { it !in qualityTokens && it !in noiseTokens }
    val base = whitespace.replace(plusSpacing.replace(baseTokens.joinToString(" "), "+"), " ").trim()
    return ChannelNameKey(base, qualities)
  }

  /**
   * Next unconsumed channel matching [current]'s base name with a different quality signature in
   * the same source. XuGar channels never match provider channels and provider variants are
   * scoped to [current]'s playlist.
   */
  fun findNextVariant(
    current: ChannelEntity,
    channels: List<ChannelEntity>,
    mihogarPlaylistIds: Set<Long>,
    triedIds: Set<Long>,
  ): ChannelEntity? {
    val currentKey = nameKey(current.name)
    if (currentKey.base.isBlank()) return null
    val currentIsMihogar = current.playlistId in mihogarPlaylistIds
    return channels.asSequence()
      .filter { it.id != current.id && it.id !in triedIds }
      .filter { it.isVisible && !it.isBlocked && !it.useExternalPlayer }
      .filter { (it.playlistId in mihogarPlaylistIds) == currentIsMihogar }
      .filter { currentIsMihogar || it.playlistId == current.playlistId }
      .filter { candidate ->
        val key = nameKey(candidate.name)
        key.base == currentKey.base && key.qualities != currentKey.qualities
      }
      .sortedWith(compareBy({ it.positionInPlaylist }, { it.id }))
      .firstOrNull()
  }
}
