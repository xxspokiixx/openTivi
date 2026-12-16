package com.example.auto

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoMotionGuardTest {
  @Test
  fun `unknown speed is treated as parked so playback works without a speed source`() {
    assertFalse(VideoMotionGuard.isGuarded(Float.NaN, videoInMotion = false, thresholdKmh = 1))
    assertFalse(VideoMotionGuard.isGuarded(Float.NaN, videoInMotion = true, thresholdKmh = 1))
  }

  @Test
  fun `video in motion pref disables guard at any speed`() {
    assertFalse(VideoMotionGuard.isGuarded(30f, videoInMotion = true, thresholdKmh = 1))
    assertFalse(VideoMotionGuard.isGuarded(Float.MAX_VALUE, videoInMotion = true, thresholdKmh = 1))
  }

  @Test
  fun `guard engages only above threshold`() {
    assertFalse(VideoMotionGuard.isGuarded(0f, videoInMotion = false, thresholdKmh = 1))
    assertFalse(VideoMotionGuard.isGuarded(0.2777778f, videoInMotion = false, thresholdKmh = 1))
    assertTrue(VideoMotionGuard.isGuarded(0.3f, videoInMotion = false, thresholdKmh = 1))
  }

  @Test
  fun `reverse speed uses absolute value`() {
    assertTrue(VideoMotionGuard.isGuarded(-1f, videoInMotion = false, thresholdKmh = 1))
  }

  @Test
  fun `non positive threshold falls back to one km per hour`() {
    assertFalse(VideoMotionGuard.isGuarded(0.27f, videoInMotion = false, thresholdKmh = 0))
    assertTrue(VideoMotionGuard.isGuarded(0.3f, videoInMotion = false, thresholdKmh = -5))
  }
}
