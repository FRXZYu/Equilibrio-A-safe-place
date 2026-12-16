package com.equilibrio.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.equilibrio.R
import com.equilibrio.ui.components.AmbientLights
import com.equilibrio.ui.components.ExpandedHexagonRadarChart
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun TransitionScreen(
  scores: Map<Int, Int>,
  onComplete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val animProgress = remember { Animatable(if (animScale <= 0f) 1f else 0f) }
  val textAlpha = remember { Animatable(if (animScale <= 0f) 1f else 0f) }

  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      textAlpha.snapTo(1f)
      animProgress.snapTo(1f)
      onComplete()
    } else {
      launch {
        textAlpha.animateTo(
          targetValue = 1f,
          animationSpec = equilibrioTween(400, animScale, FastOutSlowInEasing)
        )
      }
      launch {
        delay((200 * animScale).toLong().coerceAtLeast(1L))
        animProgress.animateTo(
          targetValue = 1f,
          animationSpec = equilibrioSpring(animScale, dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
      }
      delay((1700 * animScale).toLong().coerceAtLeast(1L))
      onComplete()
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
      .testTag("transition_screen"),
    contentAlignment = Alignment.Center
  ) {
    val screenWidth = maxWidth
    val screenHeight = maxHeight

    // Compute interpolation:
    // At p=0: near top right (xOffset ~ 100.dp, yOffset ~ -240.dp, scale ~ 0.35f)
    // At p=1: center (xOffset = 0, yOffset = -20.dp, scale = 1f)
    val p = animProgress.value
    val startX = (screenWidth.value * 0.32f).dp
    val startY = (-screenHeight.value * 0.35f).dp
    val currentX = (startX.value * (1f - p)).dp
    val currentY = (startY.value * (1f - p) - (20f * p).dp.value).dp

    val currentScale = 0.32f + (0.68f * p)

    // Luces ya convergentes al centro; se desvanecen suavemente mientras el
    // hexágono termina de asentarse y la app pasa al informe.
    val lightFade = (1f - ((p - 0.65f) / 0.5f)).coerceIn(0f, 1f)
    AmbientLights(
      palette = (0..5).map { eqColors.dimensionColor(it) },
      constellationSeed = 3,
      converged = true,
      fade = { lightFade },
      modifier = Modifier.fillMaxSize()
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Spacer(modifier = Modifier.weight(0.15f))

      val orbitComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.lottie_calm_orbit)
      )

      // Center/Animated Hexagon
      Box(
        modifier = Modifier
          .offset {
            IntOffset(
              currentX.toPx().roundToInt(),
              currentY.toPx().roundToInt()
            )
          }
          .scale(currentScale),
        contentAlignment = Alignment.Center
      ) {
        if (orbitComposition != null) {
          LottieAnimation(
            composition = orbitComposition,
            isPlaying = animScale > 0f,
            iterations = 1,
            modifier = Modifier
              .size(290.dp)
              .alpha(0.32f)
          )
        }
        ExpandedHexagonRadarChart(
          scores = scores,
          selectedDimensionIndex = null,
          onDimensionSelect = {},
          modifier = Modifier.size(280.dp)
        )
      }

      Spacer(modifier = Modifier.weight(0.1f))

      // Informative status text
      Column(
        modifier = Modifier
          .alpha(textAlpha.value)
          .padding(bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "Preparando tu hexágono",
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold
          ),
          color = eqColors.textPrimary,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Armando tus misiones de hoy...",
          style = MaterialTheme.typography.bodyLarge,
          color = eqColors.textSecondary,
          textAlign = TextAlign.Center
        )
      }

      Spacer(modifier = Modifier.weight(0.05f))
    }
  }
}
