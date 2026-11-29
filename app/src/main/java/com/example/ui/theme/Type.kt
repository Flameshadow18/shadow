package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Polices système avec graisses complètes (Normal, Medium, SemiBold, Bold, ExtraBold)
// garantissant un contraste et une netteté optimaux en mode clair comme en mode sombre.
val DisplayFontFamily = FontFamily.Serif
val BodyFontFamily = FontFamily.SansSerif

val Typography =
  Typography(
    displaySmall = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      lineHeight = 40.sp
    ),
    headlineLarge = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      lineHeight = 32.sp
    ),
    headlineSmall = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 21.sp,
      lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 20.sp,
      lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp,
      lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 14.5.sp,
      lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 15.5.sp,
      lineHeight = 23.sp,
      letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 14.5.sp,
      lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 12.5.sp,
      lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.5.sp,
      lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 12.sp,
      lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 11.5.sp,
      lineHeight = 15.sp
    )
  )

