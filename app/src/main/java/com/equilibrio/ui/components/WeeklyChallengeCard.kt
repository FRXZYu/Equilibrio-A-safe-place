package com.equilibrio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.BalanceMission
import com.equilibrio.ui.theme.equilibrioColors

/**
 * Tarjeta compacta "Reto de la semana" para Explorar y Semana.
 * Muestra título, resumen breve (máx. 2 líneas) y "Ver más" para abrir el detalle completo.
 */
@Composable
fun WeeklyChallengeCard(
  challenge: BalanceMission,
  isAccepted: Boolean,
  isCompleted: Boolean,
  onAcceptChallenge: () -> Unit,
  onViewDetails: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val accentColor = eqColors.dimensionColor(challenge.dimensionIndex)
  val acceptInteraction = rememberBounceInteractionSource()
  val detailsInteraction = rememberBounceInteractionSource()
  val cardInteraction = rememberBounceInteractionSource()

  val cardBg by animateColorAsState(
    targetValue = if (isCompleted) eqColors.completedCard else eqColors.surfaceCard,
    animationSpec = equilibrioTween(220, animScale),
    label = "weekly_card_bg"
  )

  Surface(
    onClick = onViewDetails,
    interactionSource = cardInteraction,
    shape = RoundedCornerShape(20.dp),
    color = cardBg,
    border = BorderStroke(0.8.dp, if (isCompleted) eqColors.completedBorder else eqColors.hairlineBorder),
    modifier = modifier
      .fillMaxWidth()
      .bouncyScale(cardInteraction, scaleDown = 0.99f)
      .testTag("weekly_challenge_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = eqColors.surfaceVariant
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Outlined.Explore,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "RETO SEMANAL · ${challenge.dimensionTitle.uppercase()}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
              ),
              color = accentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (isCompleted) eqColors.completedBadge else eqColors.warningContainer
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Default.Bolt,
              contentDescription = null,
              tint = if (isCompleted) eqColors.completedContent else eqColors.warningText,
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = if (isCompleted) "Completado" else "+${challenge.expReward} EXP · ${challenge.durationLabel}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
              ),
              color = if (isCompleted) eqColors.completedContent else eqColors.warningText,
              maxLines = 1
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = challenge.title,
        style = MaterialTheme.typography.titleLarge,
        color = if (isCompleted) eqColors.completedTitle else eqColors.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(3.dp))

      Text(
        text = challenge.summary.ifBlank { challenge.description },
        style = MaterialTheme.typography.bodyMedium,
        color = if (isCompleted) eqColors.completedSubtitle else eqColors.textSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (!isAccepted) {
          Button(
            onClick = onAcceptChallenge,
            interactionSource = acceptInteraction,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = eqColors.ctaPill,
              contentColor = eqColors.onCtaPill
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .height(40.dp)
              .bouncyScale(acceptInteraction, scaleDown = 0.96f)
              .testTag("btn_accept_weekly_challenge")
          ) {
            Text(
              text = "Aceptar reto",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(15.dp)
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(50),
            color = if (isCompleted) eqColors.completedBadge else eqColors.successBadge,
            modifier = Modifier.weight(1f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isCompleted) eqColors.completedContent else eqColors.successText,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isCompleted) "Reto completado" else "En Hoy y Semana",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isCompleted) eqColors.completedContent else eqColors.successText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        Button(
          onClick = onViewDetails,
          interactionSource = detailsInteraction,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = eqColors.surfaceVariant,
            contentColor = eqColors.textPrimary
          ),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .bouncyScale(detailsInteraction, scaleDown = 0.96f)
            .testTag("btn_details_weekly_challenge")
        ) {
          Text(
            text = "Ver más",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1
          )
        }
      }
    }
  }
}
