package com.example.strorrent

import com.example.data.prefs.PlayerEngine

/** Pure planning helpers for Strorrent playback: engine order and error classification. */
object StrorrentPlaybackPlanner {
  private val HTTP_CODE = Regex("HTTP\\s*(\\d{3})", RegexOption.IGNORE_CASE)

  /**
   * Engine fallback chain. Local torrent files start with MPV because Media3's Matroska
   * extractor chokes on sparse files; direct links start with the user/global default.
   */
  fun engineChain(
    preference: String,
    isLocalFile: Boolean,
    mpvSupported: Boolean,
    globalDefault: PlayerEngine = PlayerEngine.EXOPLAYER,
  ): List<PlayerEngine> {
    val chain = when (preference.trim().lowercase()) {
      "mpv" -> listOf(PlayerEngine.MPVRX, PlayerEngine.EXOPLAYER)
      "exo" -> listOf(PlayerEngine.EXOPLAYER, PlayerEngine.MPVRX)
      else -> when {
        isLocalFile -> listOf(PlayerEngine.MPVRX, PlayerEngine.EXOPLAYER)
        globalDefault == PlayerEngine.MPVRX -> listOf(PlayerEngine.MPVRX, PlayerEngine.EXOPLAYER)
        globalDefault == PlayerEngine.JUSTPLAYER -> listOf(PlayerEngine.JUSTPLAYER, PlayerEngine.EXOPLAYER, PlayerEngine.MPVRX)
        else -> listOf(PlayerEngine.EXOPLAYER, PlayerEngine.MPVRX)
      }
    }
    return if (mpvSupported) chain else chain.filter { it != PlayerEngine.MPVRX }
  }

  /** Classifies a PlayerController error message into a typed issue. */
  fun issueFromErrorMessage(message: String?): PlaybackIssue? {
    if (message.isNullOrBlank()) return null
    HTTP_CODE.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return PlaybackIssue.Http(it) }
    val lower = message.lowercase()
    return when {
      lower.contains("no external players") -> PlaybackIssue.Unsupported("external")
      lower.contains("timeout") || lower.contains("timed out") -> PlaybackIssue.Network(message)
      lower.contains("decoder") || lower.contains("codec") || lower.contains("format") ||
        lower.contains("unsupported") || lower.contains("playback error") -> PlaybackIssue.Engine("engine")
      else -> PlaybackIssue.Engine("engine")
    }
  }

  /** HTTP errors are deterministic (another engine gets the same 404); engine errors get one retry. */
  fun canFallback(issue: PlaybackIssue, nextEngine: PlayerEngine?): Boolean =
    nextEngine != null && issue !is PlaybackIssue.Http

  /** Cycles engine preference for the "Change engine" action: auto → exo → mpv → auto. */
  fun nextEnginePreference(current: String): String = when (current.trim().lowercase()) {
    "auto" -> "exo"
    "exo" -> "mpv"
    else -> "auto"
  }

  fun enginePreferenceLabel(preference: String): String = when (preference.trim().lowercase()) {
    "mpv" -> "mpv"
    "exo" -> "exo"
    else -> "auto"
  }
}

/** Next episode after (season, episode) in the series list, or null when the season finale is last. */
fun nextStrorrentEpisode(episodes: List<StremioEpisode>, season: Int, episode: Int): StremioEpisode? {
  if (episodes.isEmpty()) return null
  val index = episodes.indexOfFirst { it.season == season && it.number == episode }
  if (index >= 0) return episodes.getOrNull(index + 1)
  return episodes.firstOrNull { it.season > season || (it.season == season && it.number > episode) }
}

/**
 * Visibility of the Stremio-style up-next card: last [windowSec] seconds of a VOD episode
 * that has a next episode, unless dismissed for that episode or guarded while driving.
 */
fun shouldShowUpNextCard(
  isVodFullscreen: Boolean,
  hasNextEpisode: Boolean,
  durationMs: Long,
  positionMs: Long,
  windowSec: Int,
  dismissed: Boolean,
  guarded: Boolean = false,
): Boolean = isVodFullscreen && hasNextEpisode && !guarded && !dismissed &&
  durationMs > 0L && positionMs >= durationMs - windowSec * 1000L && positionMs < durationMs
