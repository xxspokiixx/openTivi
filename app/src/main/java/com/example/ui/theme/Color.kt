package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core observed runtime tokens (10-evidencia-runtime.md & 04-colores-y-estilos.md)
val VideoBlack = Color(0xFF000000)
val PanelBgDefault = Color(0xFF232629)
val WindowBgDefault = Color(0xFF131619)
val PanelHeaderBgDefault = Color(0xFF333639)

val AccentBlue = Color(0xFF2196F3)
val AccentBlueLight = Color(0xFF90CAF9)
val LogoBlue = Color(0xFF2180CB)
val BrandBlueLight = Color(0xFF0288D1)
val BrandBlueDark = Color(0xFF0D3F5A)

val SelectedHighlight = Color(0xFFE0E2E4)
val ToggleOffGrey = Color(0xFF5E5E5E)
val ActiveEpgDate = Color(0xFF82B6E0)
val ActiveProgramBg = Color(0xFF747576)
val DividerWhite10 = Color(0x10FFFFFF)
val DividerWhite18 = Color(0x2EFFFFFF)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xA0FFFFFF)
val TextTertiary = Color(0xB3FFFFFF)
val TextDisabled = Color(0x60FFFFFF)
val BrandGreen = Color(0xFF86C739)
val DangerRed = Color(0xFFF44336)
val RecordingRed = Color(0xFFFF4343)
val WarningAmber = Color(0xFFFFC107)

data class TvAccentScheme(
  val id: String,
  val label: String,
  val light: Color,
  val primary: Color,
  val translucent: Color,
)

data class TvBackgroundScheme(
  val id: String,
  val label: String,
  val primaryDark: Color,
  val windowBg: Color,
  val surfaceHeader: Color,
  val isLight: Boolean = false,
)

val TvAccentSchemes = listOf(
  TvAccentScheme("blue", "Blue", Color(0xFF90CAF9), Color(0xFF2196F3), Color(0x602196F3)),
  TvAccentScheme("amber", "Amber", Color(0xFFFFE082), Color(0xFFFFC107), Color(0x60FFC107)),
  TvAccentScheme("cyan", "Cyan", Color(0xFF80DEEA), Color(0xFF00BCD4), Color(0x6000BCD4)),
  TvAccentScheme("teal", "Teal", Color(0xFF80CBC4), Color(0xFF009688), Color(0x60009688)),
  TvAccentScheme("green", "Green", Color(0xFFA5D6A7), Color(0xFF4CAF50), Color(0x604CAF50)),
  TvAccentScheme("lime", "Lime", Color(0xFFE6EE9C), Color(0xFFCDDC39), Color(0x60CDDC39)),
  TvAccentScheme("yellow", "Yellow", Color(0xFFFFF59D), Color(0xFFFFEB3B), Color(0x60FFEB3B)),
  TvAccentScheme("orange", "Orange", Color(0xFFFFCC80), Color(0xFFFF9800), Color(0x60FF9800)),
  TvAccentScheme("red", "Red", Color(0xFFEF9A9A), Color(0xFFF44336), Color(0x60F44336)),
  TvAccentScheme("pink", "Pink", Color(0xFFF48FB1), Color(0xFFE91E63), Color(0x60E91E63)),
  TvAccentScheme("purple", "Purple", Color(0xFFCE93D8), Color(0xFF9C27B0), Color(0x609C27B0)),
  TvAccentScheme("indigo", "Indigo", Color(0xFF9FA8DA), Color(0xFF3F51B5), Color(0x603F51B5)),
  TvAccentScheme("brown", "Brown", Color(0xFFBCAAA4), Color(0xFF795548), Color(0x60795548)),
  TvAccentScheme("blue_grey", "Blue Grey", Color(0xFFB0BEC5), Color(0xFF607D8B), Color(0x60607D8B)),
  TvAccentScheme("light_grey", "Grey", Color(0xFFEEEEEE), Color(0xFF9E9E9E), Color(0x609E9E9E)),
  TvAccentScheme("tivimate_green", "Lime Green", Color(0xFFB8E986), Color(0xFF86C739), Color(0x6086C739)),
  TvAccentScheme("black", "Black", Color(0xFF757575), Color(0xFF000000), Color(0x60000000)),
)

val TvBackgroundSchemes = listOf(
  TvBackgroundScheme("dark", "Dark", Color(0xFF232629), Color(0xFF131619), Color(0xFF333639)),
  TvBackgroundScheme("black", "Black", Color(0xFF131313), Color(0xFF060606), Color(0xFF202020)),
  TvBackgroundScheme("grey", "Grey", Color(0xFF262626), Color(0xFF161616), Color(0xFF363636)),
  TvBackgroundScheme("dark_grey", "Dark Grey", Color(0xFF363636), Color(0xFF262626), Color(0xFF464646)),
  TvBackgroundScheme("blue", "Blue", Color(0xFF1F415C), Color(0xFF142B3D), Color(0xFF29577B)),
  TvBackgroundScheme("blue_grey", "Blue Grey", Color(0xFF2C333C), Color(0xFF1C232C), Color(0xFF3C434C)),
  TvBackgroundScheme("cyan", "Cyan", Color(0xFF174247), Color(0xFF0F2C2F), Color(0xFF1F585F)),
  TvBackgroundScheme("teal", "Teal", Color(0xFF164440), Color(0xFF0E2D2A), Color(0xFF1D5B55)),
  TvBackgroundScheme("green", "Green", Color(0xFF194C1B), Color(0xFF103312), Color(0xFF216624)),
  TvBackgroundScheme("lime", "Lime", Color(0xFF575C1F), Color(0xFF3A3D14), Color(0xFF747B29)),
  TvBackgroundScheme("yellow", "Yellow", Color(0xFF696223), Color(0xFF464117), Color(0xFF8D822F)),
  TvBackgroundScheme("amber", "Amber", Color(0xFF58491D), Color(0xFF3A3113), Color(0xFF756226)),
  TvBackgroundScheme("orange", "Orange", Color(0xFF553E1C), Color(0xFF392912), Color(0xFF725325)),
  TvBackgroundScheme("red", "Red", Color(0xFF6B2523), Color(0xFF471817), Color(0xFF8F312F)),
  TvBackgroundScheme("pink", "Pink", Color(0xFF642138), Color(0xFF431625), Color(0xFF862D4A)),
  TvBackgroundScheme("purple", "Purple", Color(0xFF4E1D57), Color(0xFF34133A), Color(0xFF692674)),
  TvBackgroundScheme("indigo", "Indigo", Color(0xFF1F295F), Color(0xFF151B3F), Color(0xFF2A377F)),
  TvBackgroundScheme("brown", "Brown", Color(0xFF362923), Color(0xFF201913), Color(0xFF4C3933)),
)
