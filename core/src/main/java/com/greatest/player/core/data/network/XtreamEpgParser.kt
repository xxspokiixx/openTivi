package com.greatest.player.core.data.network

import com.greatest.player.core.domain.ProgrammeDraft
import org.tukaani.xz.XZInputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.SequenceInputStream
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.zip.GZIPInputStream

/**
 * Streams an XMLTV document into programme drafts. Never DOM: panels ship tens of MB of
 * guide data. Accepts plain, gzip (0x1f 0x8b) and xz (0xFD '7zXZ' 0x00) bytes, sniffed
 * by magic. Malformed entries are skipped; any parse failure yields an empty list.
 */
object XtreamEpgParser {

    private val timestamp = Regex("""(\d{14}|\d{12})""")
    private val xmlFactory by lazy { XmlPullParserFactory.newInstance() }

    fun parse(input: InputStream): List<ProgrammeDraft> =
        runCatching {
            decompress(input).use { stream ->
                val parser = xmlFactory.newPullParser()
                parser.setInput(stream, null)
                readProgrammes(parser)
            }
        }.getOrDefault(emptyList())

    private fun readProgrammes(parser: XmlPullParser): MutableList<ProgrammeDraft> {
        val programmes = mutableListOf<ProgrammeDraft>()
        var current: MutableProgramme? = null
        var capturedTitle: String? = null
        var capturedDesc: String? = null

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "programme" -> {
                        current = MutableProgramme(
                            tvgId = parser.getAttributeValue(null, "channel")?.trim().orEmpty(),
                            start = parseTimestamp(parser.getAttributeValue(null, "start")),
                            stop = parseTimestamp(parser.getAttributeValue(null, "stop")),
                        )
                        capturedTitle = null
                        capturedDesc = null
                    }

                    "title" -> if (current != null && capturedTitle == null) {
                        capturedTitle = parser.nextText().trim().ifEmpty { null }
                    }

                    "desc" -> if (current != null && capturedDesc == null) {
                        capturedDesc = parser.nextText().trim().ifEmpty { null }
                    }
                }

                XmlPullParser.END_TAG -> if (parser.name == "programme") {
                    val p = current
                    if (p != null && p.tvgId.isNotEmpty() && p.start != null) {
                        programmes += ProgrammeDraft(
                            tvgId = p.tvgId,
                            start = p.start,
                            stop = p.stop,
                            title = capturedTitle ?: "",
                            desc = capturedDesc,
                        )
                    }
                    current = null
                }
            }
            parser.next()
        }
        return programmes
    }

    /** XMLTV timestamps: `yyyyMMddHHmmss [+-]hhmm`; offset absent means UTC. */
    private fun parseTimestamp(raw: String?): Long? {
        val value = raw?.trim() ?: return null
        val digits = timestamp.find(value)?.groupValues?.get(1)
            ?.takeIf { it.length == 14 } ?: return null
        val offsetToken = value.substringAfterLast(' ', "")
        return runCatching {
            val offset = if (offsetToken.matches(Regex("""[+-]\d{4}"""))) {
                ZoneOffset.of(offsetToken)
            } else {
                ZoneOffset.UTC
            }
            OffsetDateTime.parse("$digits$offset", DateTimeFormatter.ofPattern("yyyyMMddHHmmssXXX"))
                .toInstant().toEpochMilli()
        }.getOrNull()
    }

    private fun decompress(input: InputStream): InputStream {
        val head = input.readNBytes(6)
        val rest = SequenceInputStream(head.inputStream(), input)
        val isGzip = head.size >= 2 && head[0] == 0x1f.toByte() && head[1] == 0x8b.toByte()
        val isXz = head.size >= 6 && head[0] == 0xfd.toByte() && head[1] == '7'.code.toByte() &&
            head[2] == 'z'.code.toByte() && head[3] == 'X'.code.toByte() &&
            head[4] == 'Z'.code.toByte() && head[5] == 0x00.toByte()
        return when {
            isGzip -> GZIPInputStream(rest)
            isXz -> XZInputStream(rest)
            else -> rest
        }
    }

    private data class MutableProgramme(
        val tvgId: String,
        val start: Long?,
        val stop: Long?,
    )
}
