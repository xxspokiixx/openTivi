package com.example.auto

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarPlaybackSourceTest {
  @Test
  fun `set and clear publish the url consumed by the projection session`() = runTest {
    CarPlaybackSource.set("http://example.test/stream.m3u8")
    assertEquals("http://example.test/stream.m3u8", CarPlaybackSource.url.first())
    CarPlaybackSource.clear()
    assertNull(CarPlaybackSource.url.first())
  }
}
