package com.example.strorrent

/** Quick filters applied to the streams panel; persisted in StrorrentPrefs. */
data class StreamFilter(
  val quality: String = "", // "", "2160p", "1080p", "720p", "480p"
  val language: String = "", // "", "es", "en"
  val directOnly: Boolean = false,
)

object StreamClassifier {
  private val RE_2160 = Regex("(2160p?|\\b4k\\b|\\buhd\\b)", RegexOption.IGNORE_CASE)
  private val RE_1080 = Regex("1080p?", RegexOption.IGNORE_CASE)
  private val RE_720 = Regex("720p?", RegexOption.IGNORE_CASE)
  private val RE_480 = Regex("(480p?|576p?)", RegexOption.IGNORE_CASE)
  private val RE_360 = Regex("360p?", RegexOption.IGNORE_CASE)
  private val RE_SIZE = Regex("(\\d+(?:[.,]\\d+)?)\\s*(GB|GiB|MB|MiB)\\b", RegexOption.IGNORE_CASE)

  private val SPANISH = listOf(
    "latino", "castellano", "español", "espanol", "spanish", "mexic",
    "\uD83C\uDDEA\uD83C\uDDF8", "\uD83C\uDDF2\uD83C\uDDFD", "\uD83C\uDDE6\uD83C\uDDF7",
  )
  private val ENGLISH = listOf(
    "english", "inglés", "ingles",
    "\uD83C\uDDEC\uD83C\uDDE7", "\uD83C\uDDFA\uD83C\uDDF8",
  )
  private val OTHER = listOf(
    "français", "francais", "portugu", "deutsch", "italiano", "russian", "рус",
    "japonés", "japones", "coreano", "turkish", "türkçe", "hindi", "polish", "arabic", "العربية",
  )

  fun text(stream: StremioStream): String = "${stream.name} ${stream.title}".lowercase()

  fun resolutionFromText(text: String): String? = when {
    RE_2160.containsMatchIn(text) -> "2160p"
    RE_1080.containsMatchIn(text) -> "1080p"
    RE_720.containsMatchIn(text) -> "720p"
    RE_480.containsMatchIn(text) -> "480p"
    RE_360.containsMatchIn(text) -> "360p"
    else -> null
  }

  fun resolution(stream: StremioStream): String? = resolutionFromText(text(stream))

  fun sizeBytes(raw: String): Long? {
    val match = RE_SIZE.findAll(raw).lastOrNull() ?: return null
    val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    val unit = match.groupValues[2].uppercase()
    val multiplier = if (unit.startsWith("G")) 1024L * 1024L * 1024L else 1024L * 1024L
    return (value * multiplier).toLong()
  }

  fun isSeasonPackText(text: String): Boolean =
    text.contains("complete") || text.contains("season") || text.contains("s01.e")

  fun isSeasonPack(stream: StremioStream): Boolean = isSeasonPackText(text(stream))

  fun languageTag(stream: StremioStream): String {
    val body = "${stream.name} ${stream.title} ${stream.bingeGroup}".lowercase()
    return when {
      SPANISH.any { body.contains(it) } -> "es"
      body.contains("multi") -> "multi"
      ENGLISH.any { body.contains(it) } -> "en"
      OTHER.any { body.contains(it) } -> "other"
      else -> "" // addons leave unmarked streams as English by default
    }
  }

  /** Original allow-list: Spanish/Latino/Mexican/English/multi, drop clearly other languages. */
  fun languageAllowed(stream: StremioStream): Boolean {
    val body = "${stream.name} ${stream.title} ${stream.bingeGroup}".lowercase()
    val hasWanted = (SPANISH + ENGLISH).any { body.contains(it) } || body.contains("multi")
    val hasOther = OTHER.any { body.contains(it) }
    return hasWanted || !hasOther
  }

  fun enrich(stream: StremioStream): StremioStream = stream.copy(
    quality = resolution(stream),
    languageTag = languageTag(stream),
    sizeBytes = sizeBytes("${stream.name} ${stream.title}"),
  )

  fun matches(stream: StremioStream, filter: StreamFilter): Boolean {
    if (filter.directOnly && stream.url.isNullOrBlank()) return false
    if (filter.quality.isNotBlank() && (stream.quality ?: resolution(stream)) != filter.quality) return false
    val language = stream.languageTag.ifEmpty { languageTag(stream) }
    if (filter.language == "es" && language !in setOf("es", "multi")) return false
    if (filter.language == "en" && language !in setOf("en", "multi", "")) return false
    return true
  }
}

fun filterStreams(streams: List<StremioStream>, filter: StreamFilter): List<StremioStream> =
  streams.filter { StreamClassifier.matches(it, filter) }

fun formatSize(bytes: Long?): String {
  if (bytes == null || bytes <= 0L) return ""
  val gb = bytes / (1024.0 * 1024.0 * 1024.0)
  return if (gb >= 1.0) String.format(java.util.Locale.US, "%.1f GB", gb)
  else String.format(java.util.Locale.US, "%d MB", (bytes / (1024L * 1024L)).toInt())
}
