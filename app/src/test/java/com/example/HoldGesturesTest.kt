package com.example

import com.example.data.prefs.HoldGestures
import org.junit.Assert.assertEquals
import org.junit.Test

class HoldGesturesTest {
  @Test fun `hold scroll accelerates at 3 5 and 7 seconds`() {
    assertEquals(1, HoldGestures.scrollStep(0))
    assertEquals(1, HoldGestures.scrollStep(2_999))
    assertEquals(2, HoldGestures.scrollStep(3_000))
    assertEquals(4, HoldGestures.scrollStep(5_000))
    assertEquals(8, HoldGestures.scrollStep(7_000))
    assertEquals(8, HoldGestures.scrollStep(30_000))
  }

  @Test fun `hold seek scales with pressed duration and caps at 8x`() {
    assertEquals(10_000L, HoldGestures.holdSeekMs(1_000, 10_000))
    assertEquals(30_000L, HoldGestures.holdSeekMs(3_000, 10_000))
    assertEquals(80_000L, HoldGestures.holdSeekMs(20_000, 10_000))
  }
}
