@file:OptIn(ExperimentalTextApi::class)

package com.equilibrio.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.equilibrio.R

/**
 * Manrope: sans geométrica moderna y premium para toda la app.
 * Variable font con pesos 400–800 vía FontVariation.
 */
val Manrope = FontFamily(
  Font(
    resId = R.font.manrope,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(400))
  ),
  Font(
    resId = R.font.manrope,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(FontVariation.weight(500))
  ),
  Font(
    resId = R.font.manrope,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(600))
  ),
  Font(
    resId = R.font.manrope,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(FontVariation.weight(700))
  ),
  Font(
    resId = R.font.manrope,
    weight = FontWeight.ExtraBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(800))
  )
)

// Escala tipográfica: 32 ExtraBold título / 20 Bold tarjeta / 15 cuerpo / 13 meta / 11 micro
val Typography = Typography(
  displayLarge = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.7).sp
  ),
  displayMedium = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.7).sp
  ),
  headlineLarge = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.6).sp
  ),
  headlineMedium = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.35).sp
  ),
  headlineSmall = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.3).sp
  ),
  titleLarge = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.3).sp
  ),
  titleMedium = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 21.sp,
    letterSpacing = (-0.1).sp
  ),
  titleSmall = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodyLarge = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 23.sp,
    letterSpacing = 0.1.sp
  ),
  bodyMedium = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.15.sp
  ),
  bodySmall = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.15.sp
  ),
  labelLarge = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp
  ),
  labelMedium = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp
  ),
  labelSmall = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.35.sp
  )
)
