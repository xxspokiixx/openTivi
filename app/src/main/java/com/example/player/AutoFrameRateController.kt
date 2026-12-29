package com.example.player

import android.os.Build
import android.view.Display
import android.view.Window
import kotlin.math.abs

data class DisplayModeSpec(
  val modeId: Int,
  val width: Int,
  val height: Int,
  val refreshRate: Float,
)

/** TiviMate AFR: match the stream frame rate to a supported display mode (50/60 FPS only option). */
object AutoFrameRateController {
  private var originalModeId: Int? = null

  fun selectMode(
    modes: List<DisplayModeSpec>,
    currentWidth: Int,
    currentHeight: Int,
    fps: Float,
    fiftySixtyOnly: Boolean,
  ): DisplayModeSpec? {
    if (fps <= 0f) return null
    return modes
      .filter { it.width == currentWidth && it.height == currentHeight }
      .filter { !fiftySixtyOnly || (it.refreshRate >= 49.5f && it.refreshRate <= 60.5f) }
      .filter { abs(it.refreshRate - fps) <= 1.5f }
      .minByOrNull { abs(it.refreshRate - fps) }
  }

  fun apply(
    window: Window,
    display: Display,
    fps: Float,
    fiftySixtyOnly: Boolean,
    enabled: Boolean,
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
    val current = display.mode
    if (originalModeId == null) originalModeId = current.modeId
    if (!enabled || fps <= 0f) {
      restore(window)
      return
    }
    val modes = display.supportedModes.map {
      DisplayModeSpec(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate)
    }
    val target = selectMode(modes, current.physicalWidth, current.physicalHeight, fps, fiftySixtyOnly)
      ?: return
    val attrs = window.attributes
    if (attrs.preferredDisplayModeId == target.modeId) return
    attrs.preferredDisplayModeId = target.modeId
    window.attributes = attrs
  }

  fun restore(window: Window) {
    val id = originalModeId ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) runCatching {
      val attrs = window.attributes
      attrs.preferredDisplayModeId = id
      window.attributes = attrs
    }
    originalModeId = null
  }
}
