package com.example.auto

import kotlin.math.abs

object VideoMotionGuard {
  const val MIN_THRESHOLD_KMH = 150
  const val MAX_THRESHOLD_KMH = 200
  const val DEFAULT_THRESHOLD_KMH = MIN_THRESHOLD_KMH

  fun isGuarded(speedMetersPerSecond: Float, videoInMotion: Boolean, thresholdKmh: Int): Boolean {
    if (videoInMotion) return false
    // No speed source means the device cannot detect driving (TV, denied location, no fix).
    if (speedMetersPerSecond.isNaN()) return false
    val threshold = thresholdKmh.coerceIn(MIN_THRESHOLD_KMH, MAX_THRESHOLD_KMH) / 3.6f
    return abs(speedMetersPerSecond) > threshold
  }
}
