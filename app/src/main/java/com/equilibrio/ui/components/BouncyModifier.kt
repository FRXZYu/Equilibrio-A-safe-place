package com.equilibrio.ui.components

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.delay

/**
 * Lee la escala del sistema (Settings.Global.ANIMATOR_DURATION_SCALE).
 * Si el usuario activó "Reducir movimiento" o desactivó animaciones (0f),
 * todas las microanimaciones usan snap() o duración 0.
 */
@Composable
fun rememberAnimatorDurationScale(): Float {
  val context = LocalContext.current
  return remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f
      )
    }.getOrDefault(1.0f).coerceAtLeast(0f)
  }
}

fun <T> equilibrioSpring(
  animatorScale: Float,
  dampingRatio: Float = 0.75f,
  stiffness: Float = 400f
): FiniteAnimationSpec<T> = if (animatorScale <= 0f) {
  snap()
} else {
  spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

fun <T> equilibrioTween(
  durationMillis: Int,
  animatorScale: Float,
  easing: Easing = FastOutSlowInEasing
): FiniteAnimationSpec<T> {
  val scaled = (durationMillis * animatorScale).toInt()
  return if (animatorScale <= 0f || scaled <= 0) {
    snap()
  } else {
    tween(durationMillis = scaled, easing = easing)
  }
}

@Composable
fun rememberBounceInteractionSource(): MutableInteractionSource = remember {
  MutableInteractionSource()
}

/**
 * Entrada escalonada sutil (30ms por elemento por defecto) respetando Animator Duration Scale.
 */
@Composable
fun StaggeredEntrance(
  index: Int,
  modifier: Modifier = Modifier,
  stepMs: Int = 30,
  initialOffsetY: Dp = 10.dp,
  content: @Composable () -> Unit
) {
  val animScale = rememberAnimatorDurationScale()
  val clampedIndex = index.coerceIn(0, 8)
  var visible by remember { mutableStateOf(animScale <= 0f) }

  LaunchedEffect(clampedIndex, animScale) {
    if (animScale <= 0f) {
      visible = true
    } else if (!visible) {
      delay((clampedIndex * stepMs * animScale).toLong().coerceAtLeast(0L))
      visible = true
    }
  }

  val progress by animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "staggered_entrance_$clampedIndex"
  )
  val offsetYPx = with(LocalDensity.current) { initialOffsetY.toPx() }

  Box(
    modifier = modifier.graphicsLayer {
      alpha = progress.coerceIn(0f, 1f)
      translationY = (1f - progress) * offsetYPx
    }
  ) {
    content()
  }
}

/**
 * Aplica escala táctil con spring(0.75, 400) respetando Animator Duration Scale.
 */
fun Modifier.bouncyScale(
  interactionSource: InteractionSource,
  scaleDown: Float = 0.96f,
  dampingRatio: Float = 0.75f,
  stiffness: Float = 400f
): Modifier = composed {
  val isPressed by interactionSource.collectIsPressedAsState()
  val animScale = rememberAnimatorDurationScale()

  val scale by animateFloatAsState(
    targetValue = if (isPressed && animScale > 0f) scaleDown else 1f,
    animationSpec = equilibrioSpring(animScale, dampingRatio = dampingRatio, stiffness = stiffness),
    label = "bouncy_scale_shared"
  )

  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Modificador táctil con animación spring(0.75, 400) para tarjetas sin onClick propio.
 */
fun Modifier.bouncyClick(
  scaleDown: Float = 0.96f,
  onClick: (() -> Unit)? = null
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val animScale = rememberAnimatorDurationScale()

  val scale by animateFloatAsState(
    targetValue = if (isPressed && animScale > 0f) scaleDown else 1f,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "bouncy_scale"
  )

  val baseModifier = this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }

  if (onClick != null) {
    baseModifier.clickable(
      interactionSource = interactionSource,
      indication = null,
      onClick = onClick
    )
  } else {
    baseModifier
  }
}

/**
 * Checkmark con morphing progresivo y rebote sutil único al completar una acción.
 */
@Composable
fun MorphCheckBadge(
  checked: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 20.dp,
  uncheckedColor: Color = MaterialTheme.equilibrioColors.textSecondary,
  checkedContainerColor: Color = MaterialTheme.equilibrioColors.accentPrimary,
  checkedMarkColor: Color = MaterialTheme.equilibrioColors.onAccentPrimary
) {
  val animScale = rememberAnimatorDurationScale()
  val progress by animateFloatAsState(
    targetValue = if (checked) 1f else 0f,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "morph_check_progress"
  )
  val ringColor by animateColorAsState(
    targetValue = if (checked) checkedContainerColor else uncheckedColor,
    animationSpec = equilibrioTween(220, animScale),
    label = "morph_check_ring"
  )
  var wasChecked by remember { mutableStateOf(checked) }
  val bounceScale = remember { Animatable(1f) }
  LaunchedEffect(checked, animScale) {
    if (checked && !wasChecked && animScale > 0f) {
      bounceScale.snapTo(1.16f)
      bounceScale.animateTo(
        targetValue = 1f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
      )
    } else if (!checked) {
      bounceScale.snapTo(1f)
    }
    wasChecked = checked
  }

  Canvas(
    modifier = modifier
      .size(size)
      .graphicsLayer {
        scaleX = bounceScale.value
        scaleY = bounceScale.value
      }
  ) {
    val radius = this.size.minDimension / 2f
    val center = Offset(this.size.width / 2f, this.size.height / 2f)
    val clamped = progress.coerceIn(0f, 1f)

    // Relleno que crece desde el centro al completarse
    if (clamped > 0.02f) {
      drawCircle(
        color = checkedContainerColor.copy(alpha = clamped),
        radius = radius * (0.35f + 0.65f * clamped),
        center = center
      )
    }

    // Anillo exterior
    drawCircle(
      color = ringColor,
      radius = radius - 1.dp.toPx(),
      center = center,
      style = Stroke(width = 1.5.dp.toPx())
    )

    // Trazo progresivo del check con PathMeasure
    if (clamped > 0.05f) {
      val checkPath = Path().apply {
        moveTo(this@Canvas.size.width * 0.28f, this@Canvas.size.height * 0.52f)
        lineTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.68f)
        lineTo(this@Canvas.size.width * 0.74f, this@Canvas.size.height * 0.35f)
      }
      val partialPath = Path()
      val measure = PathMeasure().apply { setPath(checkPath, false) }
      measure.getSegment(0f, measure.length * clamped, partialPath, true)
      drawPath(
        path = partialPath,
        color = checkedMarkColor.copy(alpha = clamped.coerceIn(0.2f, 1f)),
        style = Stroke(
          width = 2.dp.toPx(),
          cap = StrokeCap.Round,
          join = StrokeJoin.Round
        )
      )
    }
  }
}
