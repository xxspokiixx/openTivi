package com.greatest.player.core.domain

/**
 * Builds catch-up replay URLs (S2 v0.4). Two capability shapes:
 *  - an explicit provider template (`catchup-source`) with `{utc}`, `{lutc}` and
 *    `{duration}` placeholders (epoch seconds, seconds);
 *  - the standard Xtream timeshift pattern derived from a `/live/u/p/<id>.m3u8` channel
 *    URL when the panel advertises `tv_archive` (no template).
 * Returns null when the channel has no usable catch-up or the programme is older than
 * the advertised window.
 */
object CatchupUrl {

    private val xtreamUrlRegex =
        Regex("""^(https?://[^/]+)/live/([^/]+)/([^/]+)/(\d+)(?:\.m3u8|\.ts)?$""")

    fun resolve(
        channelUrl: String,
        catchupSource: String?,
        catchupDays: Int?,
        startMs: Long,
        nowMs: Long,
        durationMs: Long,
    ): String? {
        if (catchupDays == null || catchupDays <= 0) return null
        if (startMs < nowMs - catchupDays * DAY_MS) return null

        val utcSeconds = startMs / 1000
        val nowSeconds = nowMs / 1000
        val durationSeconds = durationMs / 1000

        if (!catchupSource.isNullOrBlank()) {
            val substituted = catchupSource
                .replace("{utc}", utcSeconds.toString())
                .replace("{lutc}", nowSeconds.toString())
                .replace("{duration}", durationSeconds.toString())
            // Relative templates resolve against the channel's own origin.
            if (substituted.startsWith("/")) {
                val schemeEnd = channelUrl.indexOf("://")
                if (schemeEnd > 0) {
                    val originEnd = channelUrl.indexOf('/', schemeEnd + 3)
                    if (originEnd > 0) {
                        return channelUrl.take(originEnd) + substituted
                    }
                }
            }
            return substituted
        }

        val match = xtreamUrlRegex.find(channelUrl.trim()) ?: return null
        val (host, user, pass, streamId) = match.destructured
        return "${host}/streaming/timeshift.php" +
            "?username=$user&password=$pass&stream=$streamId" +
            "&utc=$utcSeconds&duration=${durationMs / 60_000}"
    }

    private const val DAY_MS = 86_400_000L
}
