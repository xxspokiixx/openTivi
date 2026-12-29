package com.example.player

/** Builds provider catch-up (archive) URLs from M3U `catchup-source` templates. */
object CatchupHelper {
  fun buildUrl(catchupSource: String?, startSec: Long, stopSec: Long): String? {
    val src = catchupSource?.trim().orEmpty()
    if (src.isBlank()) return null
    val durationSec = (stopSec - startSec).coerceAtLeast(0L)
    var substituted = false
    var url = src
      .replace("\${start}", startSec.toString())
      .replace("\${end}", stopSec.toString())
      .replace("\${duration}", durationSec.toString())
      .replace("\${start_unix}", startSec.toString())
      .replace("\${end_unix}", stopSec.toString())
      .also { substituted = it != src }
    if (!substituted) {
      // No template placeholders: append the range as query parameters.
      url += (if (url.contains("?")) "&" else "?") + "start=$startSec&end=$stopSec"
    }
    return url
  }
}
