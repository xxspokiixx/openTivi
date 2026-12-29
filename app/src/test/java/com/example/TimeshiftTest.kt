package com.example

import com.example.player.TimeshiftController
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeshiftTest {
  @Test fun `backward seek requires 10 seconds of buffer`() {
    assertFalse(TimeshiftController.canSeekBackward(9_000L, 0L))
    assertTrue(TimeshiftController.canSeekBackward(10_000L, 0L))
    assertTrue(TimeshiftController.canSeekBackward(35_000L, 25_000L))
  }

  @Test fun `forward seek is allowed without backward guard`() {
    assertTrue(TimeshiftController.canSeek(0L, 0L, 30_000L))
    assertFalse(TimeshiftController.canSeek(5_000L, 0L, -10_000L))
  }
}
