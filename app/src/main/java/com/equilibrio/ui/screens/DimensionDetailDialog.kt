package com.equilibrio.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors

/**
 * Diálogo sereno con la lectura de una dimensión del hexágono
 * y la opción de marcarla como área de enfoque actual.
 */
@Composable
fun DimensionDetailDialog(
  dimensionIndex: Int,
  report: AssessmentReport,
  realScore: Int = 0,
  actionsLast14d: Int = 0,
  isChosenFocus: Boolean = false,
  onToggleFocus: (() -> Unit)? = null,
  onDismiss: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dimension = DimensionsProvider.dimensions.getOrNull(dimensionIndex)
  if (dimension == null) {
    LaunchedEffect(dimensionIndex) {
      onDismiss()
    }
    return
  }
  val diagnostic = report.diagnostics.find { it.dimension.index == dimensionIndex }
  val perceivedScore = (report.scores[dimensionIndex] ?: 5).coerceIn(1, 10)
  val safeRealScore = realScore.coerceIn(0, 10)

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(26.dp),
    containerColor = eqColors.surfaceCard,
    titleContentColor = eqColors.textPrimary,
    textContentColor = eqColors.textSecondary,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(14.dp)
              .clip(CircleShape)
              .background(eqColors.dimensionColor(dimension.index))
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = dimension.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
        }

        val closeInteraction = rememberBounceInteractionSource()
        IconButton(
          onClick = onDismiss,
          interactionSource = closeInteraction,
          modifier = Modifier
            .size(40.dp)
            .bouncyScale(closeInteraction, scaleDown = 0.88f)
        ) {
          Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = eqColors.textSecondary)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = eqColors.surfaceVariant,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "PERCIBIDO",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textSecondary
              )
              Text(
                text = "$perceivedScore / 10",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textPrimary
              )
              Text(
                text = "Tu punto de partida",
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textSecondary
              )
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(36.dp)
                .background(eqColors.surfaceElevated)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "PRÁCTICA (14 DÍAS)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textSecondary
              )
              Text(
                text = if (actionsLast14d > 0) "$actionsLast14d ${if (actionsLast14d == 1) "acción" else "acciones"}" else "$realScore / 10",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (realScore > 0 || actionsLast14d > 0) eqColors.accentPrimary else eqColors.textSecondary
              )
              Text(
                text = if (actionsLast14d > 0) "Práctica actual: $realScore/10" else "Sin pasos aún",
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textSecondary
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (diagnostic != null) {
          Text(
            text = diagnostic.diagnosisSummary,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.textPrimary
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = diagnostic.currentImpact,
            style = MaterialTheme.typography.bodyMedium,
            color = eqColors.textSecondary,
            lineHeight = 20.sp
          )

          Spacer(modifier = Modifier.height(14.dp))

          Surface(
            shape = RoundedCornerShape(18.dp),
            color = eqColors.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.Lightbulb,
                  contentDescription = null,
                  tint = eqColors.dimensionColor(dimension.index),
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Paso amable sugerido",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = diagnostic.actionableImprovements.firstOrNull() ?: diagnostic.corePhilosophy,
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textSecondary,
                lineHeight = 18.sp
              )
            }
          }
        }
      }
    },
    dismissButton = if (onToggleFocus != null) {
      {
        val focusInteraction = rememberBounceInteractionSource()
        val dimAccent = eqColors.dimensionColor(dimension.index)
        Button(
          onClick = onToggleFocus,
          interactionSource = focusInteraction,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isChosenFocus) dimAccent.copy(alpha = 0.16f) else eqColors.surfaceVariant,
            contentColor = if (isChosenFocus) dimAccent else eqColors.textPrimary
          ),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          modifier = Modifier.bouncyScale(focusInteraction)
        ) {
          Icon(
            imageVector = if (isChosenFocus) Icons.Filled.Check else Icons.Outlined.Explore,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isChosenFocus) "En tu enfoque" else "Elegir enfoque")
        }
      }
    } else null,
    confirmButton = {
      val okInteraction = rememberBounceInteractionSource()
      Button(
        onClick = onDismiss,
        interactionSource = okInteraction,
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.accentPrimary,
          contentColor = eqColors.onAccentPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.bouncyScale(okInteraction)
      ) {
        Text("Entendido")
      }
    }
  )
}
