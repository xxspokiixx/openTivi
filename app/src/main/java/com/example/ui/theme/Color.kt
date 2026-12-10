package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core observed runtime tokens (10-evidencia-runtime.md & 04-colores-y-estilos.md)
val VideoBlack = Color(0xFF000000)
val PanelBgDefault = Color(0xFF232629)
val WindowBgDefault = Color(0xFF131619)
val PanelHeaderBgDefault = Color(0xFF333639)

// Single visual direction: burnt red #9A342C with neutral grays. White text is retained.
val AccentPrimary = Color(0xFF9A342C)
val AccentLight = Color(0xFFD98D85)
val LogoAccent = Color(0xFFB23E35)
val BrandLight = Color(0xFFB8473C)
val BrandDark = Color(0xFF5E1F1B)

val SelectedHighlight = Color(0xFFE0E2E4)
val ToggleOffGrey = Color(0xFF5E5E5E)
val ActiveDateAccent = Color(0xFFD98D85)
val ActiveProgramBg = Color(0xFF747576)
val DividerWhite10 = Color(0x10FFFFFF)
val DividerWhite18 = Color(0x2EFFFFFF)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xA0FFFFFF)
val TextTertiary = Color(0xB3FFFFFF)
val TextDisabled = Color(0x60FFFFFF)
val NeutralAccent = Color(0xFF8C8C8C)
val DangerRed = Color(0xFFD0453B)
val RecordingRed = Color(0xFFC5372D)
val WarningRose = Color(0xFFC9746B)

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
  TvAccentScheme("burnt", "Burnt red", Color(0xFFD98D85), Color(0xFF9A342C), Color(0x809A342C)),
  TvAccentScheme("ember", "Ember", Color(0xFFE08A80), Color(0xFFB04538), Color(0x80B04538)),
  TvAccentScheme("rust", "Rust", Color(0xFFC97A70), Color(0xFF7E2823), Color(0x807E2823)),
  TvAccentScheme("rose", "Dusty rose", Color(0xFFD9A39D), Color(0xFFA8544A), Color(0x80A8544A)),
  TvAccentScheme("ash", "Ash", Color(0xFFC7C7C7), Color(0xFF8A8A8A), Color(0x808A8A8A)),
  TvAccentScheme("slate", "Slate", Color(0xFFA9A9A9), Color(0xFF6E6E6E), Color(0x806E6E6E)),
  TvAccentScheme("charcoal", "Charcoal", Color(0xFF8E8E8E), Color(0xFF4A4A4A), Color(0x804A4A4A)),
  TvAccentScheme("black", "Black", Color(0xFF757575), Color(0xFF000000), Color(0x80000000)),
)

val TvBackgroundSchemes = listOf(
  TvBackgroundScheme("dark", "Dark", Color(0xFF232629), Color(0xFF131619), Color(0xFF333639)),
  TvBackgroundScheme("black", "Black", Color(0xFF131313), Color(0xFF060606), Color(0xFF202020)),
  TvBackgroundScheme("grey", "Grey", Color(0xFF262626), Color(0xFF161616), Color(0xFF363636)),
  TvBackgroundScheme("dark_grey", "Dark grey", Color(0xFF363636), Color(0xFF262626), Color(0xFF464646)),
  TvBackgroundScheme("wine", "Wine", Color(0xFF3A1A18), Color(0xFF24100F), Color(0xFF5A2621)),
  TvBackgroundScheme("rust", "Rust", Color(0xFF3E2320), Color(0xFF281614), Color(0xFF5E332C)),
  TvBackgroundScheme("ember", "Ember", Color(0xFF42201D), Color(0xFF2B1311), Color(0xFF63302A)),
  TvBackgroundScheme("ash", "Ash", Color(0xFF2E2E2E), Color(0xFF1C1C1C), Color(0xFF414141)),
  TvBackgroundScheme("slate", "Slate", Color(0xFF303334), Color(0xFF1E2021), Color(0xFF45494A)),
  TvBackgroundScheme("charcoal", "Charcoal", Color(0xFF252525), Color(0xFF101010), Color(0xFF383838)),
)
