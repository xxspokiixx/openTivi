package com.example.strorrent

import com.example.data.prefs.PlayerEngine

/**
 * Playback boundary used by the Strorrent pipeline. The app implementation wraps
 * PlayerController + MpvRxController so Strorrent orchestration (engine fallback, subtitles,
 * position prioritization) never talks to a concrete player engine directly.
 */
interface StrorrentPlaybackEngine {
  fun isMpvSupported(): Boolean
  fun defaultEngine(): PlayerEngine
  fun play(url: String, title: String, engine: PlayerEngine, startPositionMs: Long)
  fun stop()
  fun currentPositionMs(): Long
  fun setExternalSubtitle(uri: String, mimeType: String, language: String?, label: String?)
  fun clearExternalSubtitle()
  fun setSubtitleDelayMs(ms: Long)
}
