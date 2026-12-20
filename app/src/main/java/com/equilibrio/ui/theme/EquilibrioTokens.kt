package com.equilibrio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Escala única de formas de la app.
 * Usar estos tokens en lugar de radios sueltos por pantalla.
 */
object EquilibrioShapes {
  val cardLarge = RoundedCornerShape(28.dp)
  val cardMedium = RoundedCornerShape(22.dp)
  val cardSmall = RoundedCornerShape(16.dp)
  val option = RoundedCornerShape(16.dp)
  val optionLarge = RoundedCornerShape(20.dp)
  val sheetTop = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  val pill = RoundedCornerShape(50)
}

/** Escala de espaciados de la app. */
object EquilibrioSpacing {
  val xSmall = 4.dp
  val small = 8.dp
  val medium = 12.dp
  val large = 16.dp
  val xLarge = 20.dp
  val screenPadding = 20.dp
}
