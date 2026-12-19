package com.equilibrio.ui.screens

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilibrio.ui.components.AmbientLights
import com.equilibrio.ui.components.ExpandedHexagonRadarChart
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.equilibrioColors
import kotlin.math.max

/**
 * Ritual entre el cuestionario y el informe:
 * las luces convergen al centro y el hexágono aparece ahí mismo con blur y fade,
 * sin recorridos desde las esquinas.
 */
@Composable
fun TransitionScreen(
  scores: Map<Int, Int>,
  onComplete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val progress = remember { Animatable(if (animScale <= 0f) 1f else 0f) }
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      onComplete()
    } else {
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(
          durationMillis = (1600 * animScale).toInt().coerceAtLeast(1),
          easing = FastOutSlowInEasing
        )
      )
      onComplete()
    }
  }

  val p = progress.value
  val hexReveal = ((p - 0.12f) / 0.30f).coerceIn(0f, 1f)
  val textReveal = ((p - 0.35f) / 0.30f).coerceIn(0f, 1f)
  val lightsFade = (1f - ((p - 0.75f) / 0.25f)).coerceIn(0f, 1f)
  val blurDp = (1f - hexReveal) * 22f

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
      .testTag("transition_screen"),
    contentAlignment = Alignment.Center
  ) {
    // Las luces llegan al centro y se apagan suavemente al final.
    AmbientLights(
      palette = (0..5).map { eqColors.dimensionColor(it) },
      constellationSeed = 3,
      converged = true,
      fade = { lightsFade },
      modifier = Modifier.fillMaxSize()
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 24.dp)
    ) {
      Box(
        modifier = Modifier
          .size(300.dp)
          .scale(0.88f + 0.12f * hexReveal)
          .alpha(hexReveal)
          .then(
            if (supportsNativeBlur) {
              Modifier.blur(max(blurDp, 0.01f).dp)
            } else {
              Modifier
            }
          ),
        contentAlignment = Alignment.Center
      ) {
        ExpandedHexagonRadarChart(
          scores = scores,
          selectedDimensionIndex = null,
          onDimensionSelect = {}
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      Column(
        modifier = Modifier.alpha(textReveal),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "Preparando tu hexágono",
          style = MaterialTheme.typography.titleLarge.copy(
            fontFamily = EditorialSerif,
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
    }
  }
}
