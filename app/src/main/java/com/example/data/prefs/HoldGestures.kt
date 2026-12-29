package com.example.data.prefs

/** TiviMate 6.0 hold-gesture timings (C0138/CustomVerticalGridView.m461, CustomPlayerControlView.m499). */
object HoldGestures {
  const val STEP_2_MS = 3_000L
  const val STEP_4_MS = 5_000L
  const val STEP_8_MS = 7_000L
  const val SEEK_IDLE_RESET_MS = 1_000L

  /** Progressive hold-scroll multiplier: ×2 at 3 s, ×4 at 5 s, ×8 at 7 s. */
  fun scrollStep(heldMs: Long): Int = when {
    heldMs >= STEP_8_MS -> 8
    heldMs >= STEP_4_MS -> 4
    heldMs >= STEP_2_MS -> 2
    else -> 1
  }

  /** Proportional hold-to-seek (CustomPlayerControlView.m488/m499): 1s hold ≈ base step, capped at 8×. */
  fun holdSeekMs(heldMs: Long, baseSeekMs: Long): Long {
    val seconds = (heldMs / SEEK_IDLE_RESET_MS).coerceIn(1L, 8L)
    return baseSeekMs * seconds
  }
}
