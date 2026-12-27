package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.prefs.AppPreferences
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
  private fun relativeLuminance(color: Color): Double {
    fun channel(c: Float): Double {
      val v = c.toDouble()
      return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
  }

  private fun contrast(a: Color, b: Color): Double {
    val l1 = relativeLuminance(a)
    val l2 = relativeLuminance(b)
    return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05)
  }

  private fun over(fg: Color, bg: Color): Color {
    val a = fg.alpha
    return Color(
      red = fg.red * a + bg.red * (1f - a),
      green = fg.green * a + bg.green * (1f - a),
      blue = fg.blue * a + bg.blue * (1f - a),
    )
  }

  @Test
  fun defaultSchemeIdsResolve() {
    val prefs = AppPreferences()
    assertTrue(TvBackgroundSchemes.any { it.id == prefs.colorBackgroundId })
    assertTrue(TvAccentSchemes.any { it.id == prefs.colorAccentId })
  }

  @Test
  fun accentPrimariesMeetUiContrastOnPanelBackground() {
    val panel = PanelBgDefault
    TvAccentSchemes.forEach { scheme ->
      val ratio = contrast(scheme.primary, panel)
      assertTrue("Accent ${scheme.id} contrast $ratio < 3.0", ratio >= 3.0)
    }
  }

  @Test
  fun disabledTextMeetsReadableContrast() {
    assertTrue(contrast(over(TextDisabled, PanelBgDefault), PanelBgDefault) >= 4.5)
  }
}
