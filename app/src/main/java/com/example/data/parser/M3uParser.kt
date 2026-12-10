package com.example.data.parser

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class ParsedM3uChannel(
  val name: String,
  val url: String,
  val groupTitle: String,
  val tvgId: String?,
  val tvgName: String?,
  val tvgLogo: String?,
  val tvgChNo: Int,
  val tvgShift: Int,
  val catchupType: Int,
  val catchupHours: Int,
  val catchupSource: String?,
  val isVod: Boolean,
)

data class ParsedM3uPlaylist(
  val headerTvgUrls: List<String>,
  val channels: List<ParsedM3uChannel>,
  val vodItems: List<ParsedM3uChannel>,
)

object M3uParser {
  private val attrRegex = Regex("""([A-Za-z0-9_-]+)="([^"]*)"""")
  private val vodExtensions = listOf(".mp4", ".mkv", ".avi", ".mov", ".m4v", ".flv", ".wmv")

  fun parse(
    inputStream: InputStream,
    prefixesToRemove: String = "",
    suffixesToRemove: String = "",
    forceVodOnly: Boolean = false,
  ): ParsedM3uPlaylist {
    val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
    val headerEpgUrls = mutableListOf<String>()
    val liveChannels = mutableListOf<ParsedM3uChannel>()
    val vodItems = mutableListOf<ParsedM3uChannel>()

    val prefixes = prefixesToRemove.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val suffixes = suffixesToRemove.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    var pendingName = ""
    var pendingAttrs: Map<String, String> = emptyMap()
    var pendingExtGrp = ""

    reader.useLines { lines ->
      for (rawLine in lines) {
        val line = rawLine.trim()
        if (line.isEmpty()) continue

        if (line.startsWith("#EXTM3U")) {
          val attrs = extractAttributes(line)
          listOf("url-tvg", "x-tvg-url", "tvg-url").forEach { key ->
            attrs[key]?.split(",")?.forEach { url ->
              val trimmed = url.trim()
              if (trimmed.isNotEmpty()) headerEpgUrls.add(trimmed)
            }
          }
        } else if (line.startsWith("#EXTINF:")) {
          pendingAttrs = extractAttributes(line)
          val commaIdx = findTitleCommaIndex(line)
          val rawName = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
            line.substring(commaIdx + 1).trim()
          } else {
            pendingAttrs["tvg-name"].orEmpty().trim()
          }
          pendingName = cleanChannelName(rawName, prefixes, suffixes)
        } else if (line.startsWith("#EXTGRP:")) {
          pendingExtGrp = line.removePrefix("#EXTGRP:").trim()
        } else if (!line.startsWith("#")) {
          val url = line
          if (pendingName.isNotEmpty() || pendingAttrs.isNotEmpty()) {
            val group = pendingAttrs["group-title"]?.takeIf { it.isNotBlank() }
              ?: pendingExtGrp.takeIf { it.isNotBlank() }
              ?: "Uncategorized"
            val chNo = pendingAttrs["tvg-chno"]?.toIntOrNull()
              ?: pendingAttrs["chno"]?.toIntOrNull()
              ?: 0
            val shift = pendingAttrs["tvg-shift"]?.toIntOrNull() ?: 0
            val catchupRaw = pendingAttrs["catchup"].orEmpty()
            val catchupDays = pendingAttrs["catchup-days"]?.toIntOrNull()
              ?: pendingAttrs["tvg-rec"]?.toIntOrNull()
              ?: 0
            val catchupSource = pendingAttrs["catchup-source"]
            val catchupType = when {
              catchupRaw.equals("default", true) || catchupRaw.equals("append", true) -> 1
              catchupRaw.equals("flussonic", true) -> 2
              catchupRaw.equals("shift", true) -> 3
              catchupDays > 0 || !catchupSource.isNullOrBlank() -> 1
              else -> 0
            }
            val lowerUrl = url.lowercase()
            val isVod = forceVodOnly ||
              lowerUrl.contains("/movie/") ||
              lowerUrl.contains("/series/") ||
              vodExtensions.any { lowerUrl.substringBefore('?').endsWith(it) }

            val item = ParsedM3uChannel(
              name = pendingName.ifBlank { "Channel ${liveChannels.size + vodItems.size + 1}" },
              url = url,
              groupTitle = group,
              tvgId = pendingAttrs["tvg-id"]?.takeIf { it.isNotBlank() },
              tvgName = pendingAttrs["tvg-name"]?.takeIf { it.isNotBlank() },
              tvgLogo = pendingAttrs["tvg-logo"]?.takeIf { it.isNotBlank() },
              tvgChNo = chNo,
              tvgShift = shift,
              catchupType = catchupType,
              catchupHours = catchupDays * 24,
              catchupSource = catchupSource,
              isVod = isVod,
            )
            if (isVod) vodItems.add(item) else liveChannels.add(item)
          }
          pendingName = ""
          pendingAttrs = emptyMap()
          pendingExtGrp = ""
        }
      }
    }
    return ParsedM3uPlaylist(
      headerTvgUrls = headerEpgUrls.distinct(),
      channels = liveChannels,
      vodItems = vodItems,
    )
  }

  private fun extractAttributes(line: String): Map<String, String> {
    val map = mutableMapOf<String, String>()
    for (match in attrRegex.findAll(line)) {
      map[match.groupValues[1].lowercase()] = match.groupValues[2]
    }
    return map
  }

  private fun findTitleCommaIndex(line: String): Int {
    var inQuotes = false
    for (i in line.indices) {
      when (line[i]) {
        '"' -> inQuotes = !inQuotes
        ',' -> if (!inQuotes) return i
      }
    }
    return -1
  }

  private fun cleanChannelName(
    rawName: String,
    prefixes: List<String>,
    suffixes: List<String>,
  ): String {
    var result = rawName.trim()
    for (prefix in prefixes) {
      if (result.startsWith(prefix, ignoreCase = true)) {
        result = result.substring(prefix.length).trim()
      }
    }
    for (suffix in suffixes) {
      if (result.endsWith(suffix, ignoreCase = true)) {
        result = result.substring(0, result.length - suffix.length).trim()
      }
    }
    return result.ifBlank { rawName.trim() }
  }
}
