package com.example.strorrent

data class StremioMeta(
  val imdbId: String,
  val name: String,
  val year: String,
  val type: String,
  val poster: String,
  val plot: String = "",
  val backdrop: String = "",
)

data class StremioEpisode(
  val id: String,
  val season: Int,
  val number: Int,
  val title: String,
  val description: String = "",
  val thumbnail: String = "",
)

/** Intro/outro timestamps from IntroDB. */
data class IntroSegment(val startMs: Long, val endMs: Long)

/** Manifest summary of a Stremio addon (fetched from `<transportUrl>/manifest.json`). */
data class AddonManifest(
  val name: String,
  val logo: String = "",
  val types: List<String> = listOf("movie", "series"),
  val resources: List<String> = listOf("catalog", "meta", "stream"),
)

/**
 * A Stremio addon descriptor. Built-in defaults keep the historical companion names so
 * existing call sites/tests (`StremioAddon.TORRENTIO`, ...) stay valid; custom addons are
 * equal by value (id/label/baseUrl/...).
 */
data class StremioAddon(
  val id: String,
  val label: String,
  val baseUrl: String,
  val transportUrl: String = "",
  val builtin: Boolean = false,
  val enabled: Boolean = true,
  val manifestName: String = "",
  val manifestLogo: String = "",
  val resources: List<String> = listOf("catalog", "meta", "stream"),
  val types: List<String> = listOf("movie", "series"),
) {
  /** Base used to build `/{resource}/{id}.json`; custom addons keep the manifest-derived URL. */
  val streamBaseUrl: String
    get() = baseUrl.trim().trimEnd('/').ifBlank {
      transportUrl.removeSuffix("/manifest.json").trimEnd('/')
    }

  fun supports(resource: String): Boolean = resources.any { it.equals(resource, ignoreCase = true) }

  companion object {
    const val RES_STREAM = "stream"
    const val RES_SUBTITLES = "subtitles"
    const val RES_CATALOG = "catalog"

    val TORRENTIO = StremioAddon(
      id = "torrentio",
      label = "Torrentio",
      baseUrl = "https://torrentio.strem.fun",
      transportUrl = "https://torrentio.strem.fun/manifest.json",
      builtin = true,
    )
    val REAL_DEBRID = StremioAddon(
      id = "realdebrid",
      label = "Real-Debrid",
      baseUrl = "https://torrentio.strem.fun",
      transportUrl = "https://torrentio.strem.fun/manifest.json",
      builtin = true,
    )
    val SPANISH_STREAMS = StremioAddon(
      id = "spanish_streams",
      label = "Spanish Streams",
      baseUrl = "https://965d83ef8484-stremio-latino.baby-beamup.club",
      transportUrl = "https://965d83ef8484-stremio-latino.baby-beamup.club/manifest.json",
      builtin = true,
    )
    val ENOROZCO = StremioAddon(
      id = "addon_latam",
      label = "Addon Latam",
      baseUrl = "https://addonlatam.duckdns.org/Gi-Ipl_szz0ltFgZvyLWfWjp",
      transportUrl = "https://addonlatam.duckdns.org/Gi-Ipl_szz0ltFgZvyLWfWjp/manifest.json",
      builtin = true,
    )
    val COMET = StremioAddon(
      id = "comet",
      label = "Comet",
      baseUrl = "https://comet.elfhosted.com",
      transportUrl = "https://comet.elfhosted.com/manifest.json",
      builtin = true,
      resources = listOf("stream"),
    )
    val JACKETTIO = StremioAddon(
      id = "jackettio",
      label = "Jackettio",
      baseUrl = "https://jackettio.elfhosted.com",
      transportUrl = "https://jackettio.elfhosted.com/manifest.json",
      builtin = true,
      resources = listOf("stream"),
    )
    val LATINOBOX = StremioAddon(
      id = "latinobox",
      label = "LatinoBox",
      baseUrl = "https://latinobox.daleplay.biz",
      transportUrl = "https://latinobox.daleplay.biz/manifest.json",
      builtin = true,
      resources = listOf("stream"),
    )
    val EASTFRAME = StremioAddon(
      id = "eastframe",
      label = "Eastframe",
      baseUrl = "https://stremio-asian-movies.onrender.com",
      transportUrl = "https://stremio-asian-movies.onrender.com/manifest.json",
      builtin = true,
      resources = listOf("catalog"),
      types = listOf("movie"),
    )
    val BUILTINS: List<StremioAddon> =
      listOf(TORRENTIO, REAL_DEBRID, SPANISH_STREAMS, ENOROZCO, COMET, JACKETTIO, LATINOBOX, EASTFRAME)
  }

  /** True for addons whose stream endpoint needs a Real-Debrid or TorBox key configured in Strorrent settings. */
  val needsDebridKey: Boolean
    get() = id == REAL_DEBRID.id || id == COMET.id || id == JACKETTIO.id
}

data class StremioStream(
  val name: String,
  val title: String,
  val infoHash: String?,
  val fileIdx: Int?,
  val url: String?,
  val sources: List<String>,
  val bingeGroup: String,
  val addon: StremioAddon,
  val quality: String? = null,
  val languageTag: String = "",
  val sizeBytes: Long? = null,
  val health: StreamHealth? = null,
) {
  val stableKey: String
    get() = listOf(addon.id, infoHash, url, title, name).joinToString("|") { it.orEmpty() }
}

/** Typed playback failure for the Strorrent pipeline (mapped to localized strings in the UI). */
sealed class PlaybackIssue(val detail: String = "") {
  data class Http(val code: Int) : PlaybackIssue()
  data class Engine(val engine: String) : PlaybackIssue()
  data class ResolveTimeout(val seconds: Int) : PlaybackIssue()
  data class Unsupported(val source: String) : PlaybackIssue()
  data class Network(val reason: String = "") : PlaybackIssue(reason)
  data class Unknown(val reason: String = "") : PlaybackIssue(reason)
}

/** Result of turning a stream into a playable URL. */
sealed interface ResolveOutcome {
  data class Ready(val url: String, val source: StreamSource) : ResolveOutcome
  data class Failed(val issue: PlaybackIssue) : ResolveOutcome
}
