package com.example

import com.example.data.network.AppVersion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

  @Test
  fun `detects newer releases and ignores the v prefix`() {
    assertTrue(AppVersion.isNewer("v0.1.2", "0.1.1"))
    assertTrue(AppVersion.isNewer("v1.0", "0.1.2"))
    assertFalse(AppVersion.isNewer("0.1.1", "v0.1.1"))
    assertFalse(AppVersion.isNewer("0.1.0", "0.1.1"))
  }
}
