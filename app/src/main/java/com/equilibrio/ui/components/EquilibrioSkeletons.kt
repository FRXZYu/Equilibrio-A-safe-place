package com.equilibrio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.equilibrio.ui.theme.equilibrioColors

@Composable
private fun rememberSkeletonEntranceAlpha(): Float {
  val animScale = rememberAnimatorDurationScale()
  val alphaAnim = remember { Animatable(if (animScale <= 0f) 1f else 0.45f) }
  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      alphaAnim.snapTo(1f)
    } else {
      alphaAnim.animateTo(1f, equilibrioTween(200, animScale))
    }
  }
  return alphaAnim.value
}

@Composable
fun EquilibrioCardSkeleton(
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val entranceAlpha = rememberSkeletonEntranceAlpha()

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier
      .fillMaxWidth()
      .alpha(entranceAlpha)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(eqColors.surfaceElevated)
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(0.62f)
              .height(14.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(eqColors.surfaceElevated)
          )
          Box(
            modifier = Modifier
              .fillMaxWidth(0.38f)
              .height(10.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(eqColors.surfaceVariant)
          )
        }
      }
      Box(
        modifier = Modifier
          .fillMaxWidth(0.88f)
          .height(12.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant)
      )
    }
  }
}

@Composable
fun EquilibrioRestorationSkeleton(
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val entranceAlpha = rememberSkeletonEntranceAlpha()

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier
      .fillMaxWidth()
      .alpha(entranceAlpha)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(eqColors.accentPrimary.copy(alpha = 0.45f))
        )
        Box(
          modifier = Modifier
            .width(156.dp)
            .height(13.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(eqColors.surfaceElevated)
        )
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(11.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant)
      )
      Box(
        modifier = Modifier
          .fillMaxWidth(0.72f)
          .height(11.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant)
      )
    }
  }
}

@Composable
fun EquilibrioDailyDeckSkeleton(
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val entranceAlpha = rememberSkeletonEntranceAlpha()

  Column(
    modifier = modifier
      .fillMaxWidth()
      .alpha(entranceAlpha),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    repeat(2) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = eqColors.surfaceCard,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(eqColors.surfaceElevated)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(13.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(eqColors.surfaceElevated)
            )
            Box(
              modifier = Modifier
                .fillMaxWidth(0.42f)
                .height(10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(eqColors.surfaceVariant)
            )
          }
        }
      }
    }
  }
}
