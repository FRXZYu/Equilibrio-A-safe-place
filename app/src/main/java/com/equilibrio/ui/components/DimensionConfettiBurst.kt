package com.equilibrio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class DimensionConfettiTrigger(
  val id: Long,
  val dimensionColor: Color
)

private data class BurstParticle(
  val angleRad: Float,
  val distanceFraction: Float,
  val sizeDp: Float,
  val color: Color,
  val spinDeg: Float,
  val isCircle: Boolean
)

/**
 * Estallido de confeti no bloqueante del color de la dimensión al completar una misión.
 * Respeta Animator Duration Scale y finaliza automáticamente tras ~1050 ms.
 */
@Composable
fun DimensionConfettiBurst(
  trigger: DimensionConfettiTrigger?,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (trigger == null) return
  val animScale = rememberAnimatorDurationScale()
  val progress = remember(trigger.id) { Animatable(0f) }

  val palette = remember(trigger.dimensionColor) {
    listOf(
      trigger.dimensionColor,
      lerp(trigger.dimensionColor, Color.White, 0.34f),
      lerp(trigger.dimensionColor, Color(0xFFD8B87A), 0.25f),
      lerp(trigger.dimensionColor, Color.Black, 0.14f)
    )
  }

  val particles = remember(trigger.id, palette) {
    List(28) { idx ->
      val spreadAngle = ((idx.toFloat() / 28f) * 2f * PI.toFloat()) + ((idx % 3) * 0.12f)
      BurstParticle(
        angleRad = spreadAngle,
        distanceFraction = 0.24f + ((idx * 37) % 100) / 290f,
        sizeDp = 5.5f + (idx % 4) * 2.1f,
        color = palette[idx % palette.size],
        spinDeg = (if (idx % 2 == 0) 1f else -1f) * (160f + (idx % 5) * 35f),
        isCircle = idx % 3 == 0
      )
    }
  }

  LaunchedEffect(trigger.id, animScale) {
    if (animScale <= 0f) {
      onFinished()
      return@LaunchedEffect
    }
    progress.snapTo(0f)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = equilibrioTween(1050, animScale, easing = FastOutSlowInEasing)
    )
    onFinished()
  }

  Canvas(
    modifier = modifier
      .fillMaxSize()
      .testTag("dimension_confetti_burst")
  ) {
    val t = progress.value.coerceIn(0f, 1f)
    val origin = Offset(size.width * 0.5f, size.height * 0.54f)
    val maxRadius = size.minDimension * 0.72f
    val gravityDrop = size.height * 0.14f * t * t
    val fade = if (t > 0.65f) ((1f - t) / 0.35f).coerceIn(0f, 1f) else 1f

    particles.forEach { p ->
      val r = maxRadius * p.distanceFraction * t
      val cx = origin.x + cos(p.angleRad) * r
      val cy = origin.y + sin(p.angleRad) * r + gravityDrop
      val pxSize = p.sizeDp.dp.toPx() * (1f - t * 0.25f)
      val drawColor = p.color.copy(alpha = 0.88f * fade)

      rotate(degrees = t * p.spinDeg, pivot = Offset(cx, cy)) {
        if (p.isCircle) {
          drawCircle(
            color = drawColor,
            radius = pxSize * 0.45f,
            center = Offset(cx, cy)
          )
        } else {
          drawRoundRect(
            color = drawColor,
            topLeft = Offset(cx - pxSize / 2f, cy - pxSize * 0.32f),
            size = Size(pxSize, pxSize * 0.64f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
          )
        }
      }
    }
  }
}
