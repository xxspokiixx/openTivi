package com.example

import com.example.data.prefs.AppPreferences
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.TvBackgroundSchemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppearanceSpecTest {
  @Test fun `dark blue preset matches TiviMate tokens`() {
    val blue = TvBackgroundSchemes.first { it.id == "dark_blue" }
    assertEquals(Color(0xFF102037), blue.windowBg)
    assertEquals(Color(0xFF142B3D), blue.primaryDark)
    assertEquals(Color(0xFF1B304E), blue.surfaceHeader)
    assertEquals(Color(0xFF1F415C), blue.selectionColor)
    assertFalse(blue.isWhiteSelectionColor)
  }

  @Test fun `screen margins default to zero`() {
    assertEquals(0, AppPreferences().screenMarginsPerMille)
  }

  @Test fun `new ui customization defaults preserve current look`() {
    val prefs = AppPreferences()
    assertEquals("scheme", prefs.focusColorId)
    assertEquals("white", prefs.textColorId)
    assertEquals(0, prefs.fontScalePct)
  }
}
