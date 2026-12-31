package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core observed runtime tokens (10-evidencia-runtime.md & 04-colores-y-estilos.md)
val VideoBlack = Color(0xFF000000)
val PanelBgDefault = Color(0xFF232629)
val WindowBgDefault = Color(0xFF131619)
val PanelHeaderBgDefault = Color(0xFF333639)

// Single visual direction: burnt red #9A342C with neutral grays. White text is retained.
val AccentPrimary = Color(0xFFC25349)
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
val TextDisabled = Color(0x8CFFFFFF)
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
  val selectionColor: Color = SelectedHighlight,
  val isWhiteSelectionColor: Boolean = true,
  val isLight: Boolean = false,
)

val TvAccentSchemes = listOf(
  TvAccentScheme("burnt", "Burnt red", Color(0xFFD98D85), Color(0xFFC25349), Color(0x80C25349)),
  TvAccentScheme("ember", "Ember", Color(0xFFE08A80), Color(0xFFC95548), Color(0x80C95548)),
  TvAccentScheme("rust", "Rust", Color(0xFFC97A70), Color(0xFFB65850), Color(0x80B65850)),
  TvAccentScheme("rose", "Dusty rose", Color(0xFFD9A39D), Color(0xFFBA6258), Color(0x80BA6258)),
  TvAccentScheme("ash", "Ash", Color(0xFFC7C7C7), Color(0xFF8A8A8A), Color(0x808A8A8A)),
  TvAccentScheme("slate", "Slate", Color(0xFFA9A9A9), Color(0xFF7A7A7A), Color(0x807A7A7A)),
  TvAccentScheme("charcoal", "Charcoal", Color(0xFF8E8E8E), Color(0xFF767676), Color(0x80767676)),
  TvAccentScheme("black", "Black", Color(0xFF757575), Color(0xFF737373), Color(0x80737373)),
)

val TvBackgroundSchemes = listOf(
  TvBackgroundScheme("dark_blue", "Dark • Blue", Color(0xFF142B3D), Color(0xFF102037), Color(0xFF1B304E), Color(0xFF1F415C), false),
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

/** Foreground used on light highlight/highlight-like backgrounds. */
val SelectedItemTextDark = Color(0xFF131619)

data class TvFocusColorOption(
  val id: String,
  val label: String,
)

val TvFocusColorOptions = listOf(
  TvFocusColorOption("scheme", "Scheme"),
  TvFocusColorOption("white", "White"),
  TvFocusColorOption("accent", "Accent"),
  TvFocusColorOption("accent_light", "Accent light"),
  TvFocusColorOption("yellow", "Yellow"),
  TvFocusColorOption("green", "Green"),
  TvFocusColorOption("cyan", "Cyan"),
  TvFocusColorOption("pink", "Pink"),
  TvFocusColorOption("purple", "Purple"),
)

/** Resolves a focus/highlight color option against the active accent and background schemes. */
fun resolveTvFocusColor(
  focusColorId: String,
  accent: TvAccentScheme,
  background: TvBackgroundScheme,
): Color = when (focusColorId) {
  "white" -> Color(0xFFFFFFFF)
  "accent" -> accent.primary
  "accent_light" -> accent.light
  "yellow" -> Color(0xFFF2C94C)
  "green" -> Color(0xFF4CAF50)
  "cyan" -> Color(0xFF4DD0E1)
  "pink" -> Color(0xFFE85D9E)
  "purple" -> Color(0xFF9B6BF2)
  else -> background.selectionColor
}

data class TvTextColorScheme(
  val id: String,
  val label: String,
  val color: Color,
)

val TvTextColorSchemes = listOf(
  TvTextColorScheme("white", "White", Color(0xFFFFFFFF)),
  TvTextColorScheme("warm", "Warm", Color(0xFFFFF1DE)),
  TvTextColorScheme("soft", "Soft", Color(0xFFE6EAF0)),
  TvTextColorScheme("amber", "Amber", Color(0xFFFFE08A)),
  TvTextColorScheme("sky", "Sky", Color(0xFFCFE8FF)),
  TvTextColorScheme("mint", "Mint", Color(0xFFD6F5E3)),
  TvTextColorScheme("rose", "Rose", Color(0xFFFFDCE6)),
)

private fun tvRelativeLuminance(color: Color): Double {
  fun linear(c: Float): Double {
    val v = c.toDouble()
    return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
  }
  return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
}

/** Picks the higher-contrast foreground (dark or white) for a highlight background. */
fun tvReadableTextOn(background: Color): Color =
  if (tvRelativeLuminance(background) > 0.198) SelectedItemTextDark else Color.White
