package com.example.strorrent

import android.content.Context

/** Where a Stremio stream's bytes come from. */
sealed interface StreamSource {
  data class DirectUrl(val url: String, val hls: Boolean = false) : StreamSource
  data class Torrent(val infoHash: String, val fileIdx: Int?, val trackers: List<String>) : StreamSource
  data class Usenet(val url: String) : StreamSource
}

object StreamSources {
  private val HLS = Regex("\\.m3u8(\\?|$)", RegexOption.IGNORE_CASE)
  private val USENET = Regex("(\\.nzb)(\\?|$)|[?&](nzb|nzbget|sabnzbd)", RegexOption.IGNORE_CASE)

  fun isHlsUrl(url: String): Boolean = HLS.containsMatchIn(url)

  fun isUsenetUrl(url: String): Boolean = url.startsWith("nzb:", ignoreCase = true) || USENET.containsMatchIn(url)

  fun classify(stream: StremioStream): StreamSource? = when {
    !stream.url.isNullOrBlank() && isUsenetUrl(stream.url) -> StreamSource.Usenet(stream.url)
    !stream.url.isNullOrBlank() -> StreamSource.DirectUrl(stream.url, isHlsUrl(stream.url))
    !stream.infoHash.isNullOrBlank() -> StreamSource.Torrent(
      infoHash = stream.infoHash,
      fileIdx = stream.fileIdx,
      trackers = stream.sources.filter { it.startsWith("tracker:") }.map { it.removePrefix("tracker:") },
    )
    else -> null
  }
}

interface StreamResolver {
  suspend fun resolve(context: Context, stream: StremioStream, source: StreamSource): ResolveOutcome
}

/** Direct links (HTTP/HLS) play as-is; Stremio external-player redirects are already resolved URLs here. */
object DirectStreamResolver : StreamResolver {
  override suspend fun resolve(context: Context, stream: StremioStream, source: StreamSource): ResolveOutcome =
    when (source) {
      is StreamSource.DirectUrl -> ResolveOutcome.Ready(source.url, source)
      else -> ResolveOutcome.Failed(PlaybackIssue.Unsupported("direct"))
    }
}

/** NZB needs an external downloader; reported as a typed unsupported issue instead of failing silently. */
object UsenetStreamResolver : StreamResolver {
  override suspend fun resolve(context: Context, stream: StremioStream, source: StreamSource): ResolveOutcome =
    ResolveOutcome.Failed(PlaybackIssue.Unsupported("usenet"))
}

object TorrentStreamResolver : StreamResolver {
  override suspend fun resolve(context: Context, stream: StremioStream, source: StreamSource): ResolveOutcome {
    if (source !is StreamSource.Torrent) return ResolveOutcome.Failed(PlaybackIssue.Unsupported("torrent"))
    TorrentStreamBridge.lastIssue = null
    val url = runCatching { TorrentStreamBridge.resolve(context, stream) }.getOrNull()
    return if (url != null) {
      ResolveOutcome.Ready(url, source)
    } else {
      ResolveOutcome.Failed(TorrentStreamBridge.lastIssue ?: PlaybackIssue.ResolveTimeout(30))
    }
  }
}

object StreamResolverRegistry {
  private val resolvers: Map<Class<*>, StreamResolver> = mapOf(
    StreamSource.DirectUrl::class.java to DirectStreamResolver,
    StreamSource.Torrent::class.java to TorrentStreamResolver,
    StreamSource.Usenet::class.java to UsenetStreamResolver,
  )

  fun resolverFor(source: StreamSource): StreamResolver? = resolvers[source::class.java]

  suspend fun resolve(context: Context, stream: StremioStream): ResolveOutcome {
    val source = StreamSources.classify(stream)
      ?: return ResolveOutcome.Failed(PlaybackIssue.Unsupported("unknown"))
    val resolver = resolverFor(source)
      ?: return ResolveOutcome.Failed(PlaybackIssue.Unsupported(source::class.simpleName.orEmpty()))
    return resolver.resolve(context, stream, source)
  }
}
