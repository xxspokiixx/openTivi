package com.example.data.parser

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

data class ParsedXmltvChannel(
  val xmltvId: String,
  val displayName: String,
  val iconUrl: String?,
)

data class ParsedXmltvProgram(
  val xmltvChannelId: String,
  val startEpochSeconds: Long,
  val stopEpochSeconds: Long,
  val title: String,
  val description: String,
  val category: String,
)

data class ParsedXmltvResult(
  val channels: List<ParsedXmltvChannel>,
  val programs: List<ParsedXmltvProgram>,
)

object XmltvParser {
  fun parse(
    rawInputStream: InputStream,
    minStopEpochSeconds: Long = 0L,
    maxStartEpochSeconds: Long = Long.MAX_VALUE,
    storeDescriptions: Boolean = true,
  ): ParsedXmltvResult {
    val buffered = BufferedInputStream(rawInputStream)
    buffered.mark(4)
    val b0 = buffered.read()
    val b1 = buffered.read()
    buffered.reset()
    val stream: InputStream = if (b0 == 0x1f && b1 == 0x8b) {
      GZIPInputStream(buffered)
    } else {
      buffered
    }

    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
    parser.setInput(stream, "UTF-8")

    val channels = mutableListOf<ParsedXmltvChannel>()
    val programs = mutableListOf<ParsedXmltvProgram>()

    var currentChannelId: String? = null
    var channelDisplayName = ""
    var channelIcon: String? = null

    var currentProgChannel: String? = null
    var progStart = 0L
    var progStop = 0L
    var progTitle = ""
    var progDesc = ""
    var progCategory = ""
    var currentTag = ""

    val textBuilder = StringBuilder()

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.START_TAG -> {
          textBuilder.clear()
          currentTag = parser.name.orEmpty().lowercase()
          when (currentTag) {
            "channel" -> {
              currentChannelId = parser.getAttributeValue(null, "id")
              channelDisplayName = ""
              channelIcon = null
            }
            "icon" -> {
              if (currentChannelId != null) {
                channelIcon = parser.getAttributeValue(null, "src")
              }
            }
            "programme" -> {
              currentProgChannel = parser.getAttributeValue(null, "channel")
              progStart = parseXmltvTimestamp(parser.getAttributeValue(null, "start"))
              progStop = parseXmltvTimestamp(parser.getAttributeValue(null, "stop"))
              progTitle = ""
              progDesc = ""
              progCategory = ""
            }
          }
        }
        XmlPullParser.TEXT -> {
          textBuilder.append(parser.text.orEmpty())
        }
        XmlPullParser.END_TAG -> {
          val tag = parser.name.orEmpty().lowercase()
          val text = textBuilder.toString().trim()
          when (tag) {
            "display-name" -> if (currentChannelId != null && channelDisplayName.isEmpty()) {
              channelDisplayName = text
            }
            "channel" -> {
              val id = currentChannelId
              if (!id.isNullOrBlank()) {
                channels.add(ParsedXmltvChannel(id, channelDisplayName.ifBlank { id }, channelIcon))
              }
              currentChannelId = null
            }
            "title" -> if (currentProgChannel != null && progTitle.isEmpty()) {
              progTitle = text
            }
            "desc" -> if (currentProgChannel != null && storeDescriptions && progDesc.isEmpty()) {
              progDesc = text
            }
            "category" -> if (currentProgChannel != null && progCategory.isEmpty()) {
              progCategory = text
            }
            "programme" -> {
              val ch = currentProgChannel
              if (!ch.isNullOrBlank() && progStart > 0L && progStop >= progStart &&
                progStop >= minStopEpochSeconds && progStart <= maxStartEpochSeconds &&
                progTitle.isNotBlank()
              ) {
                programs.add(
                  ParsedXmltvProgram(
                    xmltvChannelId = ch,
                    startEpochSeconds = progStart,
                    stopEpochSeconds = progStop,
                    title = progTitle,
                    description = if (storeDescriptions) progDesc else "",
                    category = progCategory,
                  ),
                )
              }
              currentProgChannel = null
            }
          }
          currentTag = ""
        }
      }
      event = parser.next()
    }
    return ParsedXmltvResult(channels, programs)
  }

  fun parseXmltvTimestamp(raw: String?): Long {
    if (raw.isNullOrBlank()) return 0L
    val trimmed = raw.trim()
    return try {
      if (trimmed.contains(" ") || trimmed.contains("+") || (trimmed.length > 14 && trimmed[14] == '-')) {
        val normalized = trimmed.replace(" ", "")
        val sdf = SimpleDateFormat("yyyyMMddHHmmssZ", Locale.US)
        sdf.parse(normalized)?.time?.div(1000L) ?: 0L
      } else {
        val datePart = trimmed.take(14)
        val sdf = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(datePart)?.time?.div(1000L) ?: 0L
      }
    } catch (_: Exception) {
      0L
    }
  }
}
