package com.example.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

class EpgRetentionTest {

  @Test
  fun `low ram devices keep a 12h past and 72h future window`() {
    val now = 1_000_000L
    assertEquals((now - 12 * 3600L) to (now + 72 * 3600L), epgRetentionWindow(now, lowRam = true, pastDaysToKeep = 7))
  }

  @Test
  fun `full devices keep the configured past days and 7 future days`() {
    val now = 1_000_000L
    assertEquals((now - 3 * 86_400L) to (now + 7 * 86_400L), epgRetentionWindow(now, lowRam = false, pastDaysToKeep = 3))
    // Zero/invalid pref clamps to at least one past day.
    assertEquals((now - 86_400L) to (now + 7 * 86_400L), epgRetentionWindow(now, lowRam = false, pastDaysToKeep = 0))
  }
}
