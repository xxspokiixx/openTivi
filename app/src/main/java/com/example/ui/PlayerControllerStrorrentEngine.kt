package com.example.ui

import com.example.data.prefs.AppPreferences
import com.example.data.prefs.PlayerEngine
import com.example.player.PlayerController
import com.example.strorrent.StrorrentPlaybackEngine

/** Wraps PlayerController + MpvRxController behind the Strorrent playback boundary. */
class PlayerControllerStrorrentEngine(
  private val controller: PlayerController,
  private val prefsProvider: () -> AppPreferences,
) : StrorrentPlaybackEngine {
  override fun isMpvSupported(): Boolean = controller.mpvController.isSupportedOnDevice()

  override fun defaultEngine(): PlayerEngine = prefsProvider().playerEngine

  override fun play(url: String, title: String, engine: PlayerEngine, startPositionMs: Long) {
    controller.playMedia(url, title, prefsProvider().copy(playerEngine = engine), startPositionMs)
  }

  override fun stop() = controller.stop()

  override fun currentPositionMs(): Long = controller.progress.value.positionMs

  override fun setExternalSubtitle(uri: String, mimeType: String, language: String?, label: String?) {
    controller.setExternalSubtitle(uri, mimeType, language, label)
  }

  override fun clearExternalSubtitle() = controller.clearExternalSubtitle()

  override fun setSubtitleDelayMs(ms: Long) = controller.setSubtitleDelayMs(ms)
}
