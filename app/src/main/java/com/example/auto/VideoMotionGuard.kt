package com.example.auto

import kotlin.math.abs

object VideoMotionGuard {
  const val DEFAULT_THRESHOLD_KMH = 1

  fun isGuarded(speedMetersPerSecond: Float, videoInMotion: Boolean, thresholdKmh: Int): Boolean {
    if (videoInMotion) return false
    // No speed source means the device cannot detect driving (TV, denied location, no fix).
    if (speedMetersPerSecond.isNaN()) return false
    val threshold = (if (thresholdKmh > 0) thresholdKmh else DEFAULT_THRESHOLD_KMH) / 3.6f
    return abs(speedMetersPerSecond) > threshold
  }
}
