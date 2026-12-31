package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.Dp

@Immutable
data class TvPalette(
  val windowBg: Color = WindowBgDefault,
  val panelBg: Color = PanelBgDefault,
  val panelHeaderBg: Color = PanelHeaderBgDefault,
  val accent: Color = AccentPrimary,
  val accentLight: Color = AccentLight,
  val accentTranslucent: Color = Color(0x809A342C),
  val logoBlue: Color = LogoAccent,
  val brandLight: Color = BrandLight,
  val brandDark: Color = BrandDark,
  val selectedItemBg: Color = SelectedHighlight,
  val selectionColor: Color = SelectedHighlight,
  val isWhiteSelectionColor: Boolean = true,
  val focusHighlight: Color = Color.White,
  val focusRing: Color = Color.White,
  val onAccent: Color = Color.White,
  val selectedItemText: Color = Color(0xFF131619),
  val activeProgramBg: Color = ActiveProgramBg,
  val activeDateText: Color = ActiveDateAccent,
  val textPrimary: Color = TextPrimary,
  val textSecondary: Color = TextSecondary,
  val textDisabled: Color = TextDisabled,
  val toggleOff: Color = ToggleOffGrey,
  val divider: Color = DividerWhite10,
  val dividerStrong: Color = DividerWhite18,
  val videoBlack: Color = VideoBlack,
  val danger: Color = DangerRed,
  val warning: Color = WarningRose,
  val brandGreen: Color = NeutralAccent,
  val panelAlpha: Float = 1.0f,
)

val LocalTvPalette = staticCompositionLocalOf { TvPalette() }

/** High-contrast TV focus ring; static so reduced-motion settings need no special path. */
@Composable
fun Modifier.tvFocusRing(focused: Boolean, corner: Dp = 8.dp): Modifier {
  val ringColor = LocalTvPalette.current.focusRing
  return this.then(if (focused) Modifier.border(3.dp, ringColor, RoundedCornerShape(corner)) else Modifier)
}

/** DPAD OK/ENTER activation; must precede focusable() in the modifier chain on TVs. */
fun Modifier.tvDpadActivate(focused: Boolean, onClick: () -> Unit): Modifier =
  this.onPreviewKeyEvent { event ->
    val native = event.nativeKeyEvent
    if (focused && native.keyCode in setOf(
        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
        android.view.KeyEvent.KEYCODE_ENTER,
        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
      )
    ) {
      if (native.action == android.view.KeyEvent.ACTION_DOWN && native.repeatCount == 0) onClick()
      // Consume KeyUp as well, otherwise clickable() fires onClick a second time.
      true
    } else false
  }

private val TvShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(6.dp),
  medium = RoundedCornerShape(8.dp),
  large = RoundedCornerShape(12.dp),
  extraLarge = RoundedCornerShape(16.dp),
)

/** Effective typography scale: explicit percentage when set (60..200), else the legacy preset. */
fun tvFontSizeScale(fontSizeOption: String, fontScalePct: Int = 0): Float {
  if (fontScalePct in 60..200) return fontScalePct / 100f
  return when (fontSizeOption) {
    "small" -> 0.88f
    "large" -> 1.14f
    "very_large" -> 1.28f
    else -> 1.0f
  }
}

@Composable
fun TiviPlayerTheme(
  backgroundSchemeId: String = "dark",
  accentSchemeId: String = "burnt",
  fontSizeOption: String = "medium",
  uiTransparencyPct: Int = 0,
  focusColorId: String = "scheme",
  textColorId: String = "white",
  fontScalePct: Int = 0,
  content: @Composable () -> Unit,
) {
  val bg = TvBackgroundSchemes.find { it.id == backgroundSchemeId } ?: TvBackgroundSchemes.first()
  val accent = TvAccentSchemes.find { it.id == accentSchemeId } ?: TvAccentSchemes.first()
  val textScheme = TvTextColorSchemes.find { it.id == textColorId } ?: TvTextColorSchemes.first()
  val focusColor = resolveTvFocusColor(focusColorId, accent, bg)
  val textPrimary = textScheme.color
  val textSecondary = textPrimary.copy(alpha = TextSecondary.alpha)
  val textDisabled = textPrimary.copy(alpha = TextDisabled.alpha)
  val selectedItemText = tvReadableTextOn(focusColor)
  val focusRing = if (focusColorId == "scheme") Color.White else focusColor
  val onAccent = tvReadableTextOn(accent.primary)

  val alpha = ((100 - uiTransparencyPct.coerceIn(0, 75)) / 100f).coerceIn(0.55f, 1f)
  val scale = tvFontSizeScale(fontSizeOption, fontScalePct)

  val palette = TvPalette(
    windowBg = bg.windowBg,
    panelBg = bg.primaryDark.copy(alpha = alpha),
    panelHeaderBg = bg.surfaceHeader,
    accent = accent.primary,
    accentLight = accent.light,
    accentTranslucent = accent.translucent,
    activeDateText = accent.light,
    selectedItemBg = focusColor,
    selectionColor = focusColor,
    isWhiteSelectionColor = selectedItemText == SelectedItemTextDark,
    focusHighlight = focusColor,
    focusRing = focusRing,
    onAccent = onAccent,
    selectedItemText = selectedItemText,
    textPrimary = textPrimary,
    textSecondary = textSecondary,
    textDisabled = textDisabled,
    panelAlpha = alpha,
  )

  val colorScheme = darkColorScheme(
    primary = accent.primary,
    onPrimary = onAccent,
    primaryContainer = bg.surfaceHeader,
    onPrimaryContainer = accent.light,
    secondary = accent.light,
    onSecondary = tvReadableTextOn(accent.light),
    background = VideoBlack,
    onBackground = textPrimary,
    surface = bg.primaryDark,
    onSurface = textPrimary,
    surfaceVariant = bg.surfaceHeader,
    onSurfaceVariant = textSecondary,
    error = DangerRed,
    onError = Color.White,
    outline = DividerWhite18,
  )

  CompositionLocalProvider(LocalTvPalette provides palette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = buildTvTypography(scale),
      shapes = TvShapes,
      content = content,
    )
  }
}
