package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val InterFontFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
)

fun buildTvTypography(scaleFactor: Float = 1.0f): Typography =
  Typography(
    displaySmall = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (32f * scaleFactor).sp,
      lineHeight = (38f * scaleFactor).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (24f * scaleFactor).sp,
      lineHeight = (30f * scaleFactor).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (20f * scaleFactor).sp,
      lineHeight = (26f * scaleFactor).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (18f * scaleFactor).sp,
      lineHeight = (24f * scaleFactor).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (16f * scaleFactor).sp,
      lineHeight = (22f * scaleFactor).sp,
    ),
    titleSmall = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (14f * scaleFactor).sp,
      lineHeight = (20f * scaleFactor).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (15f * scaleFactor).sp,
      lineHeight = (21f * scaleFactor).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (14f * scaleFactor).sp,
      lineHeight = (19f * scaleFactor).sp,
    ),
    bodySmall = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (12f * scaleFactor).sp,
      lineHeight = (16f * scaleFactor).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (14f * scaleFactor).sp,
      lineHeight = (18f * scaleFactor).sp,
    ),
    labelMedium = TextStyle(
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (12f * scaleFactor).sp,
      lineHeight = (16f * scaleFactor).sp,
    ),
    labelSmall = TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (10f * scaleFactor).sp,
      lineHeight = (14f * scaleFactor).sp,
    ),
  )

val Typography = buildTvTypography(1.0f)
