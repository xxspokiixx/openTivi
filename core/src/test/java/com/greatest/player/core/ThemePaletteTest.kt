package com.greatest.player.core

import com.greatest.player.core.theme.AccentPalette
import com.greatest.player.core.theme.BackgroundPalette
import com.greatest.player.core.theme.GreatestPalette
import com.greatest.player.core.theme.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun `measured palette tokens stay stable`() {
        assertEquals(0xFF2196F3.toInt(), GreatestPalette.ACCENT)
        assertEquals(0xFF062033.toInt(), GreatestPalette.ON_ACCENT)
        assertEquals(0xFF232629.toInt(), GreatestPalette.BACKGROUND)
        assertEquals(0xFF333639.toInt(), GreatestPalette.SURFACE)
        assertEquals(0xFF384248.toInt(), GreatestPalette.SURFACE_VARIANT)
        assertEquals(0xFFE0E2E4.toInt(), GreatestPalette.SELECTED)
        assertEquals(0xFF5E5E5E.toInt(), GreatestPalette.MUTED)
        assertEquals(0xFF82B6E0.toInt(), GreatestPalette.EPG_DATE_ACTIVE)
        assertEquals(0xFF747576.toInt(), GreatestPalette.PROGRAM_ACTIVE)
    }

    @Test
    fun `accent palette has 17 swatches in documented order`() {
        assertEquals(
            listOf(
                "Blue", "LightBlue", "Cyan", "Teal", "Green", "TiviMateGreen", "Lime",
                "Yellow", "Amber", "Orange", "DeepOrange", "Red", "Pink", "Purple",
                "Indigo", "Brown", "BlueGrey",
            ),
            AccentPalette.ALL.map { it.label },
        )
    }

    @Test
    fun `accent triplets are exact with 38 percent dim`() {
        assertEquals(
            listOf(
                Triple(0xFF90CAF9.toInt(), 0xFF2196F3.toInt(), 0x602196F3.toInt()),
                Triple(0xFF90CAF9.toInt(), 0xFF0288D1.toInt(), 0x600288D1.toInt()),
                Triple(0xFF80DEEA.toInt(), 0xFF00BCD4.toInt(), 0x6000BCD4.toInt()),
                Triple(0xFF80CBC4.toInt(), 0xFF009688.toInt(), 0x60009688.toInt()),
                Triple(0xFFA5D6A7.toInt(), 0xFF4CAF50.toInt(), 0x604CAF50.toInt()),
                Triple(0xFFE6EE9C.toInt(), 0xFF86C739.toInt(), 0x6086C739.toInt()),
                Triple(0xFFE6EE9C.toInt(), 0xFFCDDC39.toInt(), 0x60CDDC39.toInt()),
                Triple(0xFFFFF59D.toInt(), 0xFFFFEB3B.toInt(), 0x60FFEB3B.toInt()),
                Triple(0xFFFFE082.toInt(), 0xFFFFC107.toInt(), 0x60FFC107.toInt()),
                Triple(0xFFFFCC80.toInt(), 0xFFFF9800.toInt(), 0x60FF9800.toInt()),
                Triple(0xFFFFCC80.toInt(), 0xFFFF5722.toInt(), 0x60FF5722.toInt()),
                Triple(0xFFEF9A9A.toInt(), 0xFFFF44336.toInt(), 0x60F44336.toInt()),
                Triple(0xFFF48FB1.toInt(), 0xFFE91E63.toInt(), 0x60E91E63.toInt()),
                Triple(0xFFCE93D8.toInt(), 0xFF9C27B0.toInt(), 0x609C27B0.toInt()),
                Triple(0xFF9FA8DA.toInt(), 0xFF3F51B5.toInt(), 0x603F51B5.toInt()),
                Triple(0xFFBCA9A4.toInt(), 0xFF795548.toInt(), 0x60795548.toInt()),
                Triple(0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 0x60607D8B.toInt()),
            ),
            AccentPalette.ALL.map { Triple(it.light, it.primary, it.dim) },
        )
    }

    @Test
    fun `unknown blank and legacy hex accents fall back to blue`() {
        assertEquals("Blue", AccentPalette.DEFAULT_LABEL)
        val default = AccentPalette.ALL.first()
        assertEquals(default, AccentPalette.forName("Blue"))
        listOf("no-such-accent", "", "   ", "#2196F3", "#FF2196F3", "0xFF2196F3").forEach { name ->
            assertEquals(default, AccentPalette.forName(name))
        }
    }

    @Test
    fun `background palette has 17 swatches in documented order`() {
        assertEquals(
            listOf(
                "TiviMate", "Blue", "Cyan", "Teal", "Green", "Lime", "Yellow", "Amber",
                "Orange", "Red", "Pink", "Purple", "Indigo", "Brown", "BlueGrey",
                "Grey", "Black",
            ),
            BackgroundPalette.ALL.map { it.label },
        )
    }

    @Test
    fun `background triplets are exact`() {
        assertEquals(
            listOf(
                Triple(0xFF2C333C.toInt(), 0xFF232629.toInt(), 0xFF333639.toInt()),
                Triple(0xFF1F415C.toInt(), 0xFF142B3D.toInt(), 0xFF29577B.toInt()),
                Triple(0xFF174247.toInt(), 0xFF0F2C2F.toInt(), 0xFF1F585F.toInt()),
                Triple(0xFF164440.toInt(), 0xFF0E2D2A.toInt(), 0xFF1D5B55.toInt()),
                Triple(0xFF194C1B.toInt(), 0xFF103312.toInt(), 0xFF216624.toInt()),
                Triple(0xFF575C1F.toInt(), 0xFF3A3D14.toInt(), 0xFF747B29.toInt()),
                Triple(0xFF696223.toInt(), 0xFF464117.toInt(), 0xFF8D822F.toInt()),
                Triple(0xFF58491D.toInt(), 0xFF3A3113.toInt(), 0xFF756226.toInt()),
                Triple(0xFF553E1C.toInt(), 0xFF392912.toInt(), 0xFF725325.toInt()),
                Triple(0xFF6B2523.toInt(), 0xFF471817.toInt(), 0xFF8F312F.toInt()),
                Triple(0xFF642138.toInt(), 0xFF431625.toInt(), 0xFF862D4A.toInt()),
                Triple(0xFF4E1D57.toInt(), 0xFF34133A.toInt(), 0xFF692674.toInt()),
                Triple(0xFF1F295F.toInt(), 0xFF151B3F.toInt(), 0xFF2A377F.toInt()),
                Triple(0xFF362923.toInt(), 0xFF201913.toInt(), 0xFF4C3933.toInt()),
                Triple(0xFF2C333C.toInt(), 0xFF1C232C.toInt(), 0xFF3C434C.toInt()),
                Triple(0xFF232629.toInt(), 0xFF131619.toInt(), 0xFF333639.toInt()),
                Triple(0xFF131313.toInt(), 0xFF060606.toInt(), 0xFF202020.toInt()),
            ),
            BackgroundPalette.ALL.map { Triple(it.light, it.primary, it.dim) },
        )
    }

    @Test
    fun `unknown blank and legacy hex backgrounds fall back to tivimate`() {
        assertEquals("TiviMate", BackgroundPalette.DEFAULT_LABEL)
        val default = BackgroundPalette.ALL.first()
        assertEquals(default, BackgroundPalette.forName("TiviMate"))
        listOf("no-such-background", "", "   ", "#232629", "#FF232629", "0xFF232629").forEach { name ->
            assertEquals(default, BackgroundPalette.forName(name))
        }
    }

    @Test
    fun `theme settings default to palette names and full alpha`() {
        val settings = ThemeSettings()
        assertEquals("Blue", settings.accent)
        assertEquals("TiviMate", settings.background)
        assertEquals(1f, settings.uiAlpha, 0f)
    }

    @Test
    fun `ui alpha clamps into supported range`() {
        assertEquals(0.4f, ThemeSettings.clampUiAlpha(0.1f), 0f)
        assertEquals(0.4f, ThemeSettings.clampUiAlpha(0.39f), 0f)
        assertEquals(0.4f, ThemeSettings.clampUiAlpha(-2f), 0f)
        assertEquals(1f, ThemeSettings.clampUiAlpha(1.5f), 0f)
        assertEquals(1f, ThemeSettings.clampUiAlpha(Float.MAX_VALUE), 0f)
        assertEquals(0.75f, ThemeSettings.clampUiAlpha(0.75f), 0f)
        assertEquals(0.4f, ThemeSettings.clampUiAlpha(ThemeSettings.MIN_UI_ALPHA), 0f)
        assertEquals(1f, ThemeSettings.clampUiAlpha(ThemeSettings.MAX_UI_ALPHA), 0f)
    }
}
