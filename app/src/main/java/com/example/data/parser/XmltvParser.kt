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

private const val BATCH_SIZE = 500

object XmltvParser {
  /** In-memory parse for small inputs/tests. Large feeds should use [parseStreaming]. */
  suspend fun parse(
    rawInputStream: InputStream,
    minStopEpochSeconds: Long = 0L,
    maxStartEpochSeconds: Long = Long.MAX_VALUE,
    storeDescriptions: Boolean = true,
  ): ParsedXmltvResult {
    val channels = mutableListOf<ParsedXmltvChannel>()
    val programs = mutableListOf<ParsedXmltvProgram>()
    parseStreaming(
      rawInputStream = rawInputStream,
      minStopEpochSeconds = minStopEpochSeconds,
      maxStartEpochSeconds = maxStartEpochSeconds,
      storeDescriptions = storeDescriptions,
      onChannels = { batch -> channels.addAll(batch) },
      onPrograms = { batch -> programs.addAll(batch) },
    )
    return ParsedXmltvResult(channels, programs)
  }

  /**
   * Streaming parse: delivers channels/programmes in small batches so large feeds are never
   * materialized in memory at once. Batch callbacks may suspend (e.g. Room inserts).
   */
  suspend fun parseStreaming(
    rawInputStream: InputStream,
    minStopEpochSeconds: Long = 0L,
    maxStartEpochSeconds: Long = Long.MAX_VALUE,
    storeDescriptions: Boolean = true,
    onChannels: suspend (List<ParsedXmltvChannel>) -> Unit,
    onPrograms: suspend (List<ParsedXmltvProgram>) -> Unit,
  ) {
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

    val channelBatch = ArrayList<ParsedXmltvChannel>(BATCH_SIZE)
    val programBatch = ArrayList<ParsedXmltvProgram>(BATCH_SIZE)

    var currentChannelId: String? = null
    var channelDisplayName = ""
    var channelIcon: String? = null

    var currentProgChannel: String? = null
    var progStart = 0L
    var progStop = 0L
    var progTitle = ""
    var progDesc = ""
    var progCategory = ""

    val textBuilder = StringBuilder()

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.START_TAG -> {
          textBuilder.clear()
          val tag = parser.name.orEmpty().lowercase()
          when (tag) {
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
                channelBatch.add(ParsedXmltvChannel(id, channelDisplayName.ifBlank { id }, channelIcon))
                if (channelBatch.size >= BATCH_SIZE) {
                  onChannels(ArrayList(channelBatch))
                  channelBatch.clear()
                }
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
                programBatch.add(
                  ParsedXmltvProgram(
                    xmltvChannelId = ch,
                    startEpochSeconds = progStart,
                    stopEpochSeconds = progStop,
                    title = progTitle,
                    description = if (storeDescriptions) progDesc else "",
                    category = progCategory,
                  ),
                )
                if (programBatch.size >= BATCH_SIZE) {
                  onPrograms(ArrayList(programBatch))
                  programBatch.clear()
                }
              }
              currentProgChannel = null
            }
          }
        }
      }
      event = parser.next()
    }
    if (channelBatch.isNotEmpty()) onChannels(ArrayList(channelBatch))
    if (programBatch.isNotEmpty()) onPrograms(ArrayList(programBatch))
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
