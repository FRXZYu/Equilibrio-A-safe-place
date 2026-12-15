package com.equilibrio.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.equilibrio.R
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.delay

object MotivationalQuotes {
  val onboarding = listOf(
    "Cada gran transformación comienza con un nombre y una decisión clara.",
    "Reconocer tu identidad es el primer paso hacia una autoestima inquebrantable.",
    "La autenticidad es tu mayor superpoder: muéstrate al mundo sin máscaras.",
    "Tus cimientos están listos. Es hora de conquistar tu mejor versión."
  )
}

@Composable
fun LoadingScreen(
  message: String,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val entranceScale = remember { Animatable(if (animScale <= 0f) 1f else 0.9f) }
  val entranceAlpha = remember { Animatable(if (animScale <= 0f) 1f else 0f) }
  val progressAnim = remember { Animatable(if (animScale <= 0f) 1f else 0f) }

  LaunchedEffect(message, animScale) {
    if (animScale <= 0f) {
      entranceScale.snapTo(1f)
      entranceAlpha.snapTo(1f)
      progressAnim.snapTo(1f)
      onFinished()
    } else {
      entranceScale.snapTo(0.9f)
      entranceAlpha.snapTo(0f)
      progressAnim.snapTo(0f)

      entranceAlpha.animateTo(1f, equilibrioTween(320, animScale, FastOutSlowInEasing))
      entranceScale.animateTo(
        1f,
        equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
      )
      progressAnim.animateTo(1f, equilibrioTween(1150, animScale, LinearEasing))
      delay((120 * animScale).toLong().coerceAtLeast(1L))
      onFinished()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 28.dp)
      .testTag("loading_screen"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxWidth()
        .scale(entranceScale.value)
        .alpha(entranceAlpha.value)
    ) {
      val orbitComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.lottie_calm_orbit)
      )

      Surface(
        shape = CircleShape,
        color = eqColors.surfaceCard,
        modifier = Modifier.size(96.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (orbitComposition != null) {
            LottieAnimation(
              composition = orbitComposition,
              isPlaying = animScale > 0f,
              iterations = 1,
              modifier = Modifier.size(84.dp)
            )
          } else {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(34.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      Surface(
        shape = RoundedCornerShape(26.dp),
        color = eqColors.surfaceCard,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
          Icon(
            imageVector = Icons.Outlined.FormatQuote,
            contentDescription = null,
            tint = eqColors.textSecondary.copy(alpha = 0.65f),
            modifier = Modifier.size(26.dp)
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = message,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.SemiBold,
              lineHeight = 22.sp
            ),
            color = eqColors.textPrimary,
            textAlign = TextAlign.Center
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      LinearProgressIndicator(
        progress = { progressAnim.value },
        color = eqColors.accentPrimary,
        trackColor = eqColors.surfaceVariant,
        strokeCap = StrokeCap.Round,
        modifier = Modifier
          .width(160.dp)
          .height(5.dp)
          .clip(CircleShape)
      )
    }
  }
}
