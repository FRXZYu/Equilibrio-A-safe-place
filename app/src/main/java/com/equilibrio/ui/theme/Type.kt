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

private fun frauncesFamily(opticalSize: TextUnit): FontFamily = FontFamily(
  Font(
    resId = R.font.fraunces,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(400),
      FontVariation.opticalSizing(opticalSize)
    )
  ),
  Font(
    resId = R.font.fraunces,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(500),
      FontVariation.opticalSizing(opticalSize)
    )
  ),
  Font(
    resId = R.font.fraunces,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(600),
      FontVariation.opticalSizing(opticalSize)
    )
  ),
  Font(
    resId = R.font.fraunces,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(700),
      FontVariation.opticalSizing(opticalSize)
    )
  )
)

val InstrumentSans = FontFamily(
  Font(
    resId = R.font.instrument_sans,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(400))
  ),
  Font(
    resId = R.font.instrument_sans,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(FontVariation.weight(500))
  ),
  Font(
    resId = R.font.instrument_sans,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(600))
  ),
  Font(
    resId = R.font.instrument_sans,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(FontVariation.weight(700))
  )
)

// Display / editorial serif con optical size para títulos, cifras y nombre
val FrauncesDisplay: FontFamily = frauncesFamily(opticalSize = 40.sp)
val FrauncesHeadline: FontFamily = frauncesFamily(opticalSize = 24.sp)
val EditorialSerif: FontFamily = FrauncesDisplay

// Escala tipográfica editorial:
// 32 Bold título / 20 SemiBold tarjeta / 15 cuerpo / 13 meta / 11 micro
val Typography = Typography(
  displayLarge = TextStyle(
    fontFamily = FrauncesDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.6).sp
  ),
  displayMedium = TextStyle(
    fontFamily = FrauncesDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.5).sp
  ),
  headlineLarge = TextStyle(
    fontFamily = FrauncesDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.5).sp
  ),
  headlineMedium = TextStyle(
    fontFamily = FrauncesHeadline,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.3).sp
  ),
  headlineSmall = TextStyle(
    fontFamily = FrauncesHeadline,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.25).sp
  ),
  titleLarge = TextStyle(
    fontFamily = FrauncesHeadline,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.25).sp
  ),
  titleMedium = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 21.sp,
    letterSpacing = (-0.1).sp
  ),
  titleSmall = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
  ),
  bodyLarge = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 23.sp,
    letterSpacing = 0.1.sp
  ),
  bodyMedium = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.15.sp
  ),
  bodySmall = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.15.sp
  ),
  labelLarge = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp
  ),
  labelMedium = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp
  ),
  labelSmall = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.35.sp
  )
)
