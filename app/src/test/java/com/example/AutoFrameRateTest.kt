package com.example

import com.example.player.AutoFrameRateController
import com.example.player.DisplayModeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoFrameRateTest {
  private val modes = listOf(
    DisplayModeSpec(1, 1920, 1080, 24f),
    DisplayModeSpec(2, 1920, 1080, 50f),
    DisplayModeSpec(3, 1920, 1080, 60f),
    DisplayModeSpec(4, 3840, 2160, 60f),
  )

  @Test fun `picks closest mode at same resolution`() {
    assertEquals(2, AutoFrameRateController.selectMode(modes, 1920, 1080, 50f, false)?.modeId)
    assertEquals(3, AutoFrameRateController.selectMode(modes, 1920, 1080, 59.94f, false)?.modeId)
    assertEquals(1, AutoFrameRateController.selectMode(modes, 1920, 1080, 23.976f, false)?.modeId)
  }

  @Test fun `fifty sixty only excludes 24Hz and far rates`() {
    assertNull(AutoFrameRateController.selectMode(modes, 1920, 1080, 23.976f, true))
    assertNull(AutoFrameRateController.selectMode(modes, 1920, 1080, 30f, true))
    assertEquals(2, AutoFrameRateController.selectMode(modes, 1920, 1080, 50f, true)?.modeId)
  }
}
