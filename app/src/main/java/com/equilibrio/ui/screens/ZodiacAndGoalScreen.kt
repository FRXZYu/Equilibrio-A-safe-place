package com.equilibrio.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.AllZodiacSigns
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors

/**
 * Pantalla final del registro inicial:
 * selección de signo y meta del mes con Material Design 3 puro y transiciones suaves.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZodiacAndGoalScreen(
  initialZodiac: String = "",
  initialGoal: String = "Quiero ser mi mejor versión",
  onFinished: (zodiacSign: String, zodiacSymbol: String, monthlyGoal: String) -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  var selectedSignName by remember(initialZodiac) {
    mutableStateOf(
      AllZodiacSigns.firstOrNull { it.name.equals(initialZodiac, ignoreCase = true) }?.name
        ?: AllZodiacSigns.first().name
    )
  }
  var monthlyGoal by remember(initialGoal) { mutableStateOf(initialGoal) }
  val scrollState = rememberScrollState()

  val selectedSign = AllZodiacSigns.firstOrNull { it.name == selectedSignName } ?: AllZodiacSigns.first()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(scrollState)
    ) {
      Spacer(modifier = Modifier.height(10.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = eqColors.surfaceCard,
          modifier = Modifier.size(46.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(24.dp)
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = "Últimos detalles",
            style = MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Bold
            ),
            color = eqColors.textPrimary
          )
          Text(
            text = "Personaliza tu perfil y propósito mensual",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.NightsStay,
          contentDescription = null,
          tint = eqColors.accentPrimary,
          modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Tu signo",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        AllZodiacSigns.forEach { sign ->
          val isSelected = sign.name == selectedSignName
          val interaction = rememberBounceInteractionSource()
          val bg by animateColorAsState(
            targetValue = if (isSelected) eqColors.accentPrimary else eqColors.surfaceCard,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "zodiac_bg_${sign.name}"
          )
          Surface(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              selectedSignName = sign.name
            },
            interactionSource = interaction,
            shape = RoundedCornerShape(12.dp),
            color = bg,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .bouncyScale(interaction, scaleDown = 0.93f)
              .testTag("zodiac_chip_${sign.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(
                    if (isSelected) eqColors.onAccentPrimary.copy(alpha = 0.16f)
                    else eqColors.surfaceVariant
                  ),
                contentAlignment = Alignment.Center
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = eqColors.onAccentPrimary,
                    modifier = Modifier.size(13.dp)
                  )
                } else {
                  Text(
                    text = sign.name.take(2).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold
                    ),
                    color = eqColors.accentPrimary
                  )
                }
              }
              Spacer(modifier = Modifier.width(6.dp))
              Column {
                Text(
                  text = sign.name,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                  ),
                  color = if (isSelected) eqColors.onAccentPrimary else eqColors.textPrimary
                )
                Text(
                  text = sign.dates,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isSelected) eqColors.onAccentPrimary.copy(alpha = 0.72f) else eqColors.textSecondary
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.Flag,
          contentDescription = null,
          tint = eqColors.accentPrimary,
          modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Tu meta para el mes",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant)
          .padding(horizontal = 10.dp, vertical = 6.dp)
      ) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = null,
          tint = eqColors.textSecondary,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Puedes cambiarlo después cuando quieras desde tu panel",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = eqColors.textSecondary
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = monthlyGoal,
        onValueChange = { monthlyGoal = it },
        placeholder = { Text("Ej. Dormir mejor y moverme 15 minutos al día", color = eqColors.textTertiary) },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = eqColors.surfaceVariant,
          unfocusedContainerColor = eqColors.surfaceCard,
          focusedBorderColor = Color.Transparent,
          unfocusedBorderColor = Color.Transparent,
          focusedTextColor = eqColors.textPrimary,
          unfocusedTextColor = eqColors.textPrimary,
          cursorColor = eqColors.accentPrimary
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_monthly_goal")
      )

      Spacer(modifier = Modifier.height(16.dp))
    }

    val finishInteraction = rememberBounceInteractionSource()
    Button(
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val trimmedGoal = monthlyGoal.trim().ifEmpty { "Quiero ser mi mejor versión" }
        onFinished(selectedSign.name, selectedSign.symbol, trimmedGoal)
      },
      interactionSource = finishInteraction,
      shape = RoundedCornerShape(18.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = eqColors.accentPrimary,
        contentColor = eqColors.onAccentPrimary
      ),
      elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .bouncyScale(finishInteraction)
        .testTag("btn_finish_onboarding")
    ) {
      Text(
        text = "Entrar a mi panel",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}
