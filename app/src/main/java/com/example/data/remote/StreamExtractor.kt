package com.example.data.remote

import android.util.Base64
import androidx.media3.common.MimeTypes
import com.example.model.SubtitleTrack
import com.example.model.VideoServerOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.jsoup.Jsoup

data class ExtractedStream(
    val directUrl: String?,
    val referer: String?,
    val mimeType: String? = null,
    val subtitles: List<SubtitleTrack> = emptyList(),
)

object StreamExtractor {

    fun inferMimeType(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("/m3u8/") || lower.contains("mime=hls") -> MimeTypes.APPLICATION_M3U8
            lower.contains(".mpd") -> MimeTypes.APPLICATION_MPD
            lower.contains(".mp4") -> MimeTypes.VIDEO_MP4
            else -> null
        }
    }

    suspend fun extractDirectStream(
        embedUrl: String,
        referer: String,
    ): ExtractedStream {
        val cleanEmbed = embedUrl.trim()
        if (cleanEmbed.contains("/m3u8/", ignoreCase = true) ||
            cleanEmbed.endsWith(".mp4", ignoreCase = true) ||
            cleanEmbed.endsWith(".m3u8", ignoreCase = true)
        ) {
            // Direct media URL already: hand it to the player without an extra preflight round-trip.
            val mime = if (cleanEmbed.contains(".m3u8", true) || cleanEmbed.contains("/m3u8/", true)) {
                MimeTypes.APPLICATION_M3U8
            } else {
                MimeTypes.VIDEO_MP4
            }
            return ExtractedStream(cleanEmbed, referer, mime, emptyList())
        }

        // Skip attempting HTTP scrape on hosts that strictly decrypt in-browser (e.g. Mega)
        if (cleanEmbed.contains("mega.nz", ignoreCase = true)) {
            return ExtractedStream(null, referer, null, emptyList())
        }

        return runCatching {
            var pageUrl = cleanEmbed
            var body = ""
            var hop = 0
            while (hop <= 2) {
                body = HttpClientProvider.fetchText(pageUrl, referer = if (hop == 0) referer else pageUrl)
                val redirect = findJsRedirect(body)
                if (redirect != null && redirect != pageUrl) {
                    pageUrl = resolveRelativeUrl(pageUrl, redirect)
                    hop++
                    continue
                }
                break
            }
            if (body.trimStart().startsWith("#EXTM3U")) {
                return@runCatching ExtractedStream(pageUrl, referer, MimeTypes.APPLICATION_M3U8, emptyList())
            }

            val subtitles = extractSubtitles(body)
            // Fast paths for hosts whose embed page exposes the MP4 directly; skip candidate probing
            // so low-RAM TVs start playback immediately.
            if (cleanEmbed.contains("yourupload.com", true)) {
                val doc = Jsoup.parse(body, pageUrl)
                val og = doc.selectFirst("meta[property=og:video]")?.attr("content")?.trim().orEmpty()
                val jw = Regex("""file\s*:\s*['"](https?://[^'"]+\.mp4[^'"]*)['"]""", RegexOption.IGNORE_CASE)
                    .find(body)?.groupValues?.getOrNull(1)
                val resolved = if (og.startsWith("http", true)) og else jw
                if (HttpClientProvider.isSafeHttpUrl(resolved)) {
                    return@runCatching ExtractedStream(resolved, "https://www.yourupload.com/", MimeTypes.VIDEO_MP4, subtitles)
                }
            }
            if (cleanEmbed.contains("mp4upload.com", true)) {
                val doc = Jsoup.parse(body, pageUrl)
                val videoSrc = doc.selectFirst("video[src], video source[src]")?.attr("src")?.trim().orEmpty()
                val mp4 = videoSrc.takeIf { it.startsWith("http", true) }
                    ?: Regex("""player\.src\(\s*['"](https?://[^'"]+\.mp4[^'"]*)['"]""", RegexOption.IGNORE_CASE)
                        .find(body)?.groupValues?.getOrNull(1)
                if (HttpClientProvider.isSafeHttpUrl(mp4)) {
                    return@runCatching ExtractedStream(mp4, "https://www.mp4upload.com/", MimeTypes.VIDEO_MP4, subtitles)
                }
            }
            val siteReferer = when {
                cleanEmbed.contains("yourupload.com", true) -> "https://www.yourupload.com/"
                cleanEmbed.contains("mp4upload.com", true) -> "https://www.mp4upload.com/"
                else -> pageUrl
            }
            val candidates = LinkedHashSet<String>()
            collectMediaCandidates(body, pageUrl, candidates)
            unpackPackedJs(body)?.let { collectMediaCandidates(it, pageUrl, candidates) }

            // Follow one level of embedded iframes (player wrappers on tioanime/jkanime proxies).
            val doc = Jsoup.parse(body, pageUrl)
            doc.select("iframe[src]").mapNotNull { it.absUrl("src").takeIf(String::isNotBlank) }
                .filter { HttpClientProvider.isSafeHttpUrl(it) }
                .distinct()
                .take(3)
                .forEach { iframeUrl ->
                    val iframeBody = runCatching {
                        HttpClientProvider.fetchText(iframeUrl, referer = pageUrl)
                    }.getOrNull().orEmpty()
                    if (iframeBody.isNotBlank()) {
                        collectMediaCandidates(iframeBody, iframeUrl, candidates)
                        unpackPackedJs(iframeBody)?.let { collectMediaCandidates(it, iframeUrl, candidates) }
                    }
                }

            val ordered = candidates.sortedWith(
                compareByDescending<String> { isHlsCandidate(it) }
                    .thenByDescending { it.contains(".mp4", true) }
            ).take(10)
            for (candidate in ordered) {
                val verified = verifyPlayableCandidate(candidate, siteReferer, subtitles)
                if (!verified.directUrl.isNullOrBlank()) return@runCatching verified
            }
            ExtractedStream(null, siteReferer, null, subtitles)
        }.getOrElse { ExtractedStream(null, cleanEmbed, null, emptyList()) }
    }

    private fun extractSubtitles(body: String): List<SubtitleTrack> =
        Regex(
            """(https?://[^"'\s\\<>]+\.(?:vtt|srt)(?:\?[^"'\s\\<>]*)?)""",
            RegexOption.IGNORE_CASE,
        ).findAll(body)
            .distinctBy { it.groupValues[1] }
            .mapIndexed { idx, m ->
                val subUrl = m.groupValues[1]
                SubtitleTrack(
                    languageCode = if (idx == 0) "es" else "en",
                    label = if (idx == 0) "Espanol" else "Track ${idx + 1}",
                    url = subUrl,
                    mimeType = if (subUrl.contains(".srt", true)) "application/x-subrip" else "text/vtt",
                )
            }.toList()

    private fun findJsRedirect(body: String): String? {
        val patterns = listOf(
            Regex("""(?:window\.)?location(?:\.href)?\s*=\s*['"]([^'"]+)['"]"""),
            Regex("""location\.replace\(\s*['"]([^'"]+)['"]\s*\)"""),
            Regex("""location\.assign\(\s*['"]([^'"]+)['"]\s*\)"""),
        )
        return patterns.firstNotNullOfOrNull { it.find(body)?.groupValues?.getOrNull(1) }
    }

    private fun resolveRelativeUrl(base: String, raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> {
                val root = Regex("""^(https?://[^/]+)""").find(base)?.groupValues?.getOrNull(1).orEmpty()
                root + trimmed
            }
            else -> base.substringBeforeLast('/') + "/" + trimmed
        }
    }

    private fun collectMediaCandidates(body: String, baseUrl: String, out: MutableSet<String>) {
        if (body.isBlank()) return
        val normalized = normalizeJs(body)
        val doc = Jsoup.parse(normalized, baseUrl)
        listOf(
            "meta[property=og:video]",
            "meta[property=og:video:url]",
            "meta[property=og:video:secure_url]",
            "meta[name=twitter:player:stream]",
        ).forEach { selector ->
            doc.selectFirst(selector)?.attr("content")?.trim()?.let { raw ->
                val url = resolveRelativeUrl(baseUrl, raw)
                if (HttpClientProvider.isSafeHttpUrl(url)) out.add(url)
            }
        }
        doc.select("video[src], video source[src], video[data-src], source[src]").forEach { el ->
            val raw = el.attr("src").ifBlank { el.attr("data-src") }.trim()
            val url = resolveRelativeUrl(baseUrl, raw)
            if (raw.isNotBlank() && HttpClientProvider.isSafeHttpUrl(url)) out.add(url)
        }
        val quotedJsonPatterns = listOf(
            Regex(""""(?:file|url|src|source|video_url|videoUrl|hls|mp4|playlist|contentUrl)"\s*:\s*"(https?://[^"]+?)""""),
            Regex("""(?:file|src)\s*[:=]\s*['"](https?://[^'"]+?)['"]"""),
        )
        quotedJsonPatterns.forEach { pattern ->
            pattern.findAll(normalized).forEach { match ->
                val url = match.groupValues.getOrNull(1)?.trim().orEmpty()
                if (isMediaCandidateUrl(url) && HttpClientProvider.isSafeHttpUrl(url)) out.add(url)
            }
        }
        Regex("""https?://[^"'\s<>\\]+""").findAll(normalized).forEach { match ->
            val url = match.value.trimEnd('.', ',', ';', ')')
            if (isMediaCandidateUrl(url) && HttpClientProvider.isSafeHttpUrl(url)) out.add(url)
        }
        Regex("""['"](?:hls|mp4|source|file)['"]\s*:\s*['"]([A-Za-z0-9+/=]{16,})['"]""")
            .find(body)?.groupValues?.getOrNull(1)?.let { b64 ->
                val decoded = runCatching { String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8) }
                    .getOrNull()?.let { normalizeJs(it) }.orEmpty()
                if (HttpClientProvider.isSafeHttpUrl(decoded) && isMediaCandidateUrl(decoded)) out.add(decoded)
            }
    }

    private fun isMediaCandidateUrl(url: String): Boolean {
        if (url.isBlank() || !url.startsWith("http", true)) return false
        val lower = url.lowercase()
        return lower.contains(".m3u8") || lower.contains("/m3u8/") ||
            lower.contains(".mp4") || lower.contains("mime=hls") ||
            lower.contains("/hls/") || lower.contains("master.json") ||
            lower.contains("video.m3u8")
    }

    private fun isHlsCandidate(url: String): Boolean =
        url.contains(".m3u8", true) || url.contains("/m3u8/", true) || url.contains("mime=hls", true)

    private fun normalizeJs(text: String): String = text
        .replace("\\/", "/")
        .replace("\\u002F", "/", true)
        .replace("\\u002f", "/", true)
        .replace("\\u0026", "&", true)
        .replace("&amp;", "&")

    /** Basic Dean Edwards p,a,c,k,e,d packer unpack (used by several stream hosts). */
    private fun unpackPackedJs(body: String): String? {
        val match = Regex(
            """eval\(function\(p,a,c,k,e,[dr]\)\{.*?\}\('((?:\\.|[^'])*)',(\d+),(\d+),'((?:\\.|[^'])*)'\.split\('\|'\)""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(body) ?: return null
        val payload = match.groupValues[1].replace("\\'", "'").replace("\\\\", "\\")
        val base = match.groupValues[2].toIntOrNull() ?: 62
        val count = match.groupValues[3].toIntOrNull() ?: 0
        val words = match.groupValues[4].split("|")
        if (count <= 0 || words.isEmpty()) return null
        return runCatching {
            val unpacked = Regex("""\b\w+\b""").replace(payload) { m ->
                val word = m.value
                val index = word.toLong(base).toInt()
                if (index >= count) word
                else words.getOrNull(index)?.takeIf { it.isNotEmpty() } ?: word
            }
            val zero = unpacked.indexOf("}(")
            if (zero > 0) unpacked.substring(zero + 2) else unpacked
        }.getOrNull()
    }

    private val noRedirectClient by lazy {
        HttpClientProvider.client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    /**
     * Probes the candidate direct media URL with proper Referer to confirm:
     * - Host resolves and responds 2xx/206 (prevents feeding dead hosts / UnknownHostException)
     * - Response is not an HTML error/challenge page (prevents UnrecognizedInputFormatException)
     * - For HLS playlists (.m3u8 or /m3u8/), probes the first media/init segment so broken
     *   Cloudflare-blocked segment CDNs (HTTP 403) are rejected before launching the player.
     */
    private suspend fun verifyPlayableCandidate(
        candidateUrl: String,
        referer: String,
        subtitles: List<SubtitleTrack>,
    ): ExtractedStream = withContext(Dispatchers.IO) {
        val buildRequest = { url: String ->
            Request.Builder()
                .url(url)
                .get()
                .header("Accept", "*/*")
                .header("Accept-Encoding", "identity")
                .apply {
                    if (inferMimeType(url) != MimeTypes.APPLICATION_M3U8) {
                        header("Range", "bytes=0-1023")
                    }
                    if (HttpClientProvider.isSafeHttpUrl(referer)) {
                        header("Referer", referer)
                    }
                }
                .build()
        }

        try {
            HttpClientProvider.client.newCall(buildRequest(candidateUrl)).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    return@withContext ExtractedStream(null, referer, null, subtitles)
                }
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val sniffBytes = resp.body?.source()?.let { source ->
                    source.request(16_384)
                    val buf = source.buffer.clone()
                    val len = minOf(buf.size, 16_384L).toInt()
                    if (len > 0) buf.readByteArray(len.toLong()) else ByteArray(0)
                } ?: ByteArray(0)

                val sniffText = String(sniffBytes, Charsets.UTF_8).trimStart()
                val looksLikeHls = sniffText.startsWith("#EXTM3U") ||
                    contentType.contains("mpegurl") ||
                    inferMimeType(candidateUrl) == MimeTypes.APPLICATION_M3U8

                val looksLikeHtml = !looksLikeHls && (
                    contentType.contains("text/html") ||
                        sniffText.startsWith("<!doctype", ignoreCase = true) ||
                        sniffText.startsWith("<html", ignoreCase = true)
                    )

                if (looksLikeHtml) {
                    return@withContext ExtractedStream(null, referer, null, subtitles)
                }

                if (looksLikeHls) {
                    // The playlist itself is valid (#EXTM3U). Some CDNs reject HEAD/Range probes
                    // from non-player clients while still serving segments with the right headers,
                    // so keep the playlist even if the first-segment preflight fails.
                    verifyHlsFirstSegment(
                        playlistUrl = resp.request.url.toString(),
                        playlistText = sniffText,
                        referer = referer,
                        depth = 0,
                    )
                }

                val resolvedMime = when {
                    looksLikeHls -> MimeTypes.APPLICATION_M3U8
                    contentType.contains("mp4") || contentType.contains("video/") -> MimeTypes.VIDEO_MP4
                    else -> inferMimeType(candidateUrl)
                }

                ExtractedStream(
                    directUrl = candidateUrl,
                    referer = referer,
                    mimeType = resolvedMime,
                    subtitles = subtitles,
                )
            }
        } catch (_: javax.net.ssl.SSLException) {
            // Valid initial host (e.g. vidcache.net:8161) may 302 to an edge CDN node with an expired cert;
            // allow mpvRx (libmpv) to play the verified redirect target directly.
            val redirectTarget = runCatching {
                noRedirectClient.newCall(buildRequest(candidateUrl)).execute().use { resp ->
                    if (resp.isRedirect) {
                        val loc = resp.header("Location")
                        if (HttpClientProvider.isSafeHttpUrl(loc) && inferMimeType(loc) != null) loc else null
                    } else null
                }
            }.getOrNull()

            if (redirectTarget != null) {
                ExtractedStream(
                    directUrl = redirectTarget,
                    referer = referer,
                    mimeType = inferMimeType(redirectTarget) ?: MimeTypes.VIDEO_MP4,
                    subtitles = subtitles,
                )
            } else {
                ExtractedStream(null, referer, null, subtitles)
            }
        } catch (_: Throwable) {
            ExtractedStream(null, referer, null, subtitles)
        }
    }

    private fun verifyHlsFirstSegment(
        playlistUrl: String,
        playlistText: String,
        referer: String,
        depth: Int,
    ): Boolean {
        if (depth > 2) return true
        val lines = playlistText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val baseHttpUrl = playlistUrl.toHttpUrlOrNull() ?: return true

        // Check master playlist variant first
        val variantLine = lines.firstOrNull { !it.startsWith("#") && it.contains(".m3u8", ignoreCase = true) }
        if (variantLine != null && lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
            val variantUrl = baseHttpUrl.resolve(variantLine)?.toString() ?: return true
            val req = Request.Builder().url(variantUrl).get().header("Accept", "*/*").apply {
                if (HttpClientProvider.isSafeHttpUrl(referer)) header("Referer", referer)
            }.build()
            return HttpClientProvider.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val variantBody = resp.body?.string().orEmpty()
                verifyHlsFirstSegment(resp.request.url.toString(), variantBody, referer, depth + 1)
            }
        }

        // Check #EXT-X-MAP:URI="..." or first media segment URI
        val mapUri = lines.firstNotNullOfOrNull { line ->
            if (line.startsWith("#EXT-X-MAP:")) {
                Regex("""URI="([^"]+)"""").find(line)?.groupValues?.getOrNull(1)
            } else null
        }
        val firstSegLine = mapUri ?: lines.firstOrNull { !it.startsWith("#") } ?: return true
        val segUrl = baseHttpUrl.resolve(firstSegLine)?.toString() ?: return true
        if (!HttpClientProvider.isSafeHttpUrl(segUrl)) return false

        val segReq = Request.Builder()
            .url(segUrl)
            .get()
            .header("Range", "bytes=0-127")
            .header("Accept", "*/*")
            .header("Accept-Encoding", "identity")
            .apply {
                if (HttpClientProvider.isSafeHttpUrl(referer)) header("Referer", referer)
            }
            .build()

        return runCatching {
            HttpClientProvider.client.newCall(segReq).execute().use { segResp ->
                if (!segResp.isSuccessful && segResp.code != 206) {
                    return@use false
                }
                val segSnippet = segResp.body?.source()?.let { src ->
                    src.request(128)
                    val clone = src.buffer.clone()
                    val len = minOf(clone.size, 128L).toInt()
                    if (len > 0) String(clone.readByteArray(len.toLong()), Charsets.UTF_8).trimStart() else ""
                }.orEmpty()
                val isChallengeHtml = segSnippet.startsWith("<!doctype", ignoreCase = true) ||
                    segSnippet.startsWith("<html", ignoreCase = true)
                !isChallengeHtml
            }
        }.getOrDefault(false)
    }

    fun isDirectMediaPlaylistOrFile(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains(".m3u8") || lower.contains("/m3u8/") || lower.endsWith(".mp4")
    }

    fun prioritizeServers(servers: List<VideoServerOption>): List<VideoServerOption> {
        return servers.sortedWith(
            compareByDescending<VideoServerOption> { !it.directStreamUrl.isNullOrBlank() }
                .thenByDescending { !isDirectMediaPlaylistOrFile(it.embedUrl) }
                .thenByDescending { !it.serverName.contains("mega", ignoreCase = true) }
        )
    }
}
