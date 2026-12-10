package com.example

import com.example.data.network.updatePercent
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateProgressTest {

  @Test
  fun `progress maps bytes to a bounded percentage`() {
    assertEquals(0, updatePercent(0L, 200L))
    assertEquals(50, updatePercent(100L, 200L))
    assertEquals(100, updatePercent(250L, 200L))
    assertEquals(0, updatePercent(100L, 0L))
  }
}
