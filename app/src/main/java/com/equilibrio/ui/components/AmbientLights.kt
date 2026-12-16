package com.equilibrio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val LIGHT_COUNT = 5

/**
 * Luces ambientales suaves detrás del contenido.
 *
 * - [constellationSeed] reacomoda y recolorea la constelación (p. ej. la dimensión actual).
 * - [converged] lleva todas las luces al centro con una animación lenta.
 * - [fade] permite desvanecerlas sin recomponer la pantalla (se lee en fase de dibujo).
 */
@Composable
fun AmbientLights(
  palette: List<Color>,
  modifier: Modifier = Modifier,
  constellationSeed: Int = 0,
  converged: Boolean = false,
  fade: () -> Float = { 1f }
) {
  if (palette.isEmpty()) return

  val converge = animateFloatAsState(
    targetValue = if (converged) 1f else 0f,
    animationSpec = tween(650),
    label = "lights_converge"
  )
  val drift = rememberInfiniteTransition(label = "lights_drift").animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(16000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "lights_drift_phase"
  )

  Box(modifier = modifier.fillMaxSize()) {
    for (index in 0 until LIGHT_COUNT) {
      LightOrb(
        index = index,
        palette = palette,
        seed = constellationSeed,
        converge = converge,
        drift = drift,
        fade = fade
      )
    }
  }
}

@Composable
private fun LightOrb(
  index: Int,
  palette: List<Color>,
  seed: Int,
  converge: State<Float>,
  drift: State<Float>,
  fade: () -> Float
) {
  val color = animateColorAsState(
    targetValue = palette[index % palette.size],
    animationSpec = tween(700),
    label = "light_color_$index"
  )
  val angle = animateFloatAsState(
    targetValue = index * (2f * PI.toFloat() / LIGHT_COUNT) + seed * 0.85f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessVeryLow
    ),
    label = "light_angle_$index"
  )
  val spread = animateFloatAsState(
    targetValue = 0.30f + 0.10f * ((index + seed) % 3) / 2f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessVeryLow
    ),
    label = "light_spread_$index"
  )

  Canvas(modifier = Modifier.fillMaxSize()) {
    val phase = drift.value
    val convergence = converge.value
    val baseAngle = angle.value + sin(phase + index * 1.7f) * 0.05f

    val centerX = size.width * 0.5f
    val centerY = size.height * 0.42f
    val orbitX = centerX + cos(baseAngle) * size.width * spread.value
    val orbitY = centerY + sin(baseAngle) * size.height * spread.value * 0.62f

    val x = centerX + (orbitX - centerX) * (1f - convergence)
    val y = size.height * 0.48f + (orbitY - size.height * 0.48f) * (1f - convergence)
    val radius = size.minDimension * 0.22f * (1f + convergence * 1.8f)

    val alpha = (0.30f * fade()).coerceIn(0f, 1f)
    if (alpha <= 0.001f) return@Canvas

    val lightColor = color.value
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          lightColor.copy(alpha = alpha),
          lightColor.copy(alpha = alpha * 0.35f),
          Color.Transparent
        ),
        center = Offset(x, y),
        radius = radius
      ),
      radius = radius,
      center = Offset(x, y)
    )
  }
}
