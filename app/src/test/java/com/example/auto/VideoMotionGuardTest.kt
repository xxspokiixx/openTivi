package com.example.auto

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoMotionGuardTest {
  @Test
  fun `unknown speed is treated as parked so playback works without a speed source`() {
    assertFalse(VideoMotionGuard.isGuarded(Float.NaN, videoInMotion = false, thresholdKmh = 150))
    assertFalse(VideoMotionGuard.isGuarded(Float.NaN, videoInMotion = true, thresholdKmh = 150))
  }

  @Test
  fun `video in motion pref disables guard at any speed`() {
    assertFalse(VideoMotionGuard.isGuarded(50f, videoInMotion = true, thresholdKmh = 150))
    assertFalse(VideoMotionGuard.isGuarded(Float.MAX_VALUE, videoInMotion = true, thresholdKmh = 150))
  }

  @Test
  fun `guard engages only above threshold between 150 and 200 km per hour`() {
    assertFalse(VideoMotionGuard.isGuarded(0f, videoInMotion = false, thresholdKmh = 150))
    assertFalse(VideoMotionGuard.isGuarded(40f, videoInMotion = false, thresholdKmh = 150))
    assertTrue(VideoMotionGuard.isGuarded(42f, videoInMotion = false, thresholdKmh = 150))
    // Below-minimum values are clamped to 150 km/h.
    assertFalse(VideoMotionGuard.isGuarded(40f, videoInMotion = false, thresholdKmh = 1))
    // Above-maximum values are clamped to 200 km/h.
    assertTrue(VideoMotionGuard.isGuarded(60f, videoInMotion = false, thresholdKmh = 999))
  }

  @Test
  fun `reverse speed uses absolute value`() {
    assertTrue(VideoMotionGuard.isGuarded(-45f, videoInMotion = false, thresholdKmh = 150))
  }

  @Test
  fun `non positive threshold falls back to 150 km per hour`() {
    assertFalse(VideoMotionGuard.isGuarded(40f, videoInMotion = false, thresholdKmh = 0))
    assertTrue(VideoMotionGuard.isGuarded(45f, videoInMotion = false, thresholdKmh = -5))
  }
}
