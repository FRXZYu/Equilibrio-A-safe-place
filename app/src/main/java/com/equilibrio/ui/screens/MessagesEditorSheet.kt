package com.equilibrio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.data.RemoteContentRepository
import com.equilibrio.domain.DayKey
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.launch

/**
 * Editor del contenido vivo: el mensaje del día y el reto de la semana.
 * Se escribe en Firestore bajo el usuario actual; sin sesión no se puede publicar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesEditorSheetContent() {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current

  var messageDate by remember { mutableStateOf(DayKey.DEFAULT.today()) }
  var messageTitle by remember { mutableStateOf("") }
  var messageBody by remember { mutableStateOf("") }
  var messageStatus by remember { mutableStateOf<String?>(null) }
  var isMessageError by remember { mutableStateOf(false) }
  var isSavingMessage by remember { mutableStateOf(false) }

  var challengeDim by remember { mutableIntStateOf(0) }
  var challengeTitle by remember { mutableStateOf("") }
  var challengeSummary by remember { mutableStateOf("") }
  var challengeDescription by remember { mutableStateOf("") }
  var challengeSteps by remember { mutableStateOf("") }
  var challengeBenefit by remember { mutableStateOf("") }
  var challengeMinutes by remember { mutableIntStateOf(15) }
  var challengeStatus by remember { mutableStateOf<String?>(null) }
  var isChallengeError by remember { mutableStateOf(false) }
  var isSavingChallenge by remember { mutableStateOf(false) }

  val publishMessageInteraction = rememberBounceInteractionSource()
  val publishChallengeInteraction = rememberBounceInteractionSource()

  Column(
    modifier = Modifier.testTag("sheet_messages"),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Mensajes",
        style = MaterialTheme.typography.headlineLarge.copy(
          fontFamily = com.equilibrio.ui.theme.EditorialSerif,
          fontWeight = FontWeight.Bold
        ),
        color = eqColors.textPrimary
      )
      Text(
        text = "Escribe lo que se verá en la app, sin publicar una versión nueva.",
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary
      )
    }

    // Mensaje del día
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = androidx.compose.foundation.BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        EditorOverline("MENSAJE DEL DÍA", eqColors.accentText)
        EditorField(
          value = messageDate,
          onValueChange = { messageDate = it },
          label = "Fecha (yyyy-MM-dd)"
        )
        EditorField(
          value = messageTitle,
          onValueChange = { messageTitle = it },
          label = "Título (opcional)"
        )
        EditorField(
          value = messageBody,
          onValueChange = { messageBody = it },
          label = "Mensaje",
          minLines = 3
        )
        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch {
              isSavingMessage = true
              val result = RemoteContentRepository.publishDailyMessage(
                context = context,
                dateKey = messageDate,
                title = messageTitle,
                body = messageBody
              )
              isMessageError = result.isFailure
              messageStatus = result.fold(
                onSuccess = { "Mensaje publicado para $messageDate" },
                onFailure = { it.message ?: "No se pudo publicar" }
              )
              isSavingMessage = false
            }
          },
          enabled = !isSavingMessage && (messageTitle.isNotBlank() || messageBody.isNotBlank()),
          interactionSource = publishMessageInteraction,
          shape = RoundedCornerShape(50),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          modifier = Modifier
            .fillMaxWidth()
            .bouncyScale(publishMessageInteraction, scaleDown = 0.96f)
            .testTag("btn_publish_message")
        ) {
          if (isSavingMessage) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = eqColors.onAccentPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
          }
          Text("Publicar mensaje", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
        EditorStatus(messageStatus, isMessageError)
      }
    }

    // Reto de la semana
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = androidx.compose.foundation.BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        EditorOverline("RETO DE LA SEMANA", eqColors.accentText)

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          DimensionsProvider.dimensions.forEach { dim ->
            val selected = challengeDim == dim.index
            val accent = eqColors.dimensionColor(dim.index)
            val dimChipInteraction = rememberBounceInteractionSource()
            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                challengeDim = dim.index
              },
              interactionSource = dimChipInteraction,
              shape = RoundedCornerShape(50),
              color = if (selected) accent.copy(alpha = 0.2f) else eqColors.surfaceVariant,
              border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (selected) accent else Color.Transparent
              ),
              modifier = Modifier.bouncyScale(dimChipInteraction, scaleDown = 0.94f)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(
                  imageVector = dim.icon,
                  contentDescription = null,
                  tint = if (selected) accent else eqColors.textSecondary,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = dim.title,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) accent else eqColors.textSecondary
                )
              }
            }
          }
        }

        EditorField(
          value = challengeTitle,
          onValueChange = { challengeTitle = it },
          label = "Título del reto"
        )
        EditorField(
          value = challengeSummary,
          onValueChange = { challengeSummary = it },
          label = "Resumen corto"
        )
        EditorField(
          value = challengeDescription,
          onValueChange = { challengeDescription = it },
          label = "Descripción",
          minLines = 2
        )
        EditorField(
          value = challengeSteps,
          onValueChange = { challengeSteps = it },
          label = "Pasos (uno por línea)",
          minLines = 3
        )
        EditorField(
          value = challengeBenefit,
          onValueChange = { challengeBenefit = it },
          label = "Beneficio (opcional)"
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(5, 10, 15, 30, 45, 60).forEach { minutes ->
            val selected = challengeMinutes == minutes
            val minuteChipInteraction = rememberBounceInteractionSource()
            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                challengeMinutes = minutes
              },
              interactionSource = minuteChipInteraction,
              shape = RoundedCornerShape(50),
              color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
              modifier = Modifier.bouncyScale(minuteChipInteraction, scaleDown = 0.94f)
            ) {
              Text(
                text = "$minutes min",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) eqColors.onAccentPrimary else eqColors.textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
              )
            }
          }
        }

        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch {
              isSavingChallenge = true
              val result = RemoteContentRepository.publishWeeklyChallenge(
                context = context,
                dimensionIndex = challengeDim,
                title = challengeTitle,
                summary = challengeSummary,
                description = challengeDescription,
                steps = challengeSteps.split("\n"),
                benefit = challengeBenefit,
                durationMinutes = challengeMinutes
              )
              isChallengeError = result.isFailure
              challengeStatus = result.fold(
                onSuccess = { "Reto de esta semana publicado" },
                onFailure = { it.message ?: "No se pudo publicar" }
              )
              isSavingChallenge = false
            }
          },
          enabled = !isSavingChallenge && challengeTitle.isNotBlank(),
          interactionSource = publishChallengeInteraction,
          shape = RoundedCornerShape(50),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          modifier = Modifier
            .fillMaxWidth()
            .bouncyScale(publishChallengeInteraction, scaleDown = 0.96f)
            .testTag("btn_publish_weekly")
        ) {
          if (isSavingChallenge) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = eqColors.onAccentPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
          }
          Text("Publicar reto", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
        EditorStatus(challengeStatus, isChallengeError)
      }
    }
  }
}

@Composable
private fun EditorOverline(text: String, color: Color) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.sp
    ),
    color = color
  )
}

@Composable
private fun EditorField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  minLines: Int = 1
) {
  val eqColors = MaterialTheme.equilibrioColors
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
    minLines = minLines,
    shape = RoundedCornerShape(14.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = Color.Transparent,
      unfocusedBorderColor = Color.Transparent,
      focusedContainerColor = eqColors.surfaceElevated,
      unfocusedContainerColor = eqColors.surfaceVariant,
      focusedTextColor = eqColors.textPrimary,
      unfocusedTextColor = eqColors.textPrimary,
      cursorColor = eqColors.accentPrimary
    ),
    modifier = Modifier.fillMaxWidth()
  )
}

@Composable
private fun EditorStatus(status: String?, isError: Boolean) {
  if (status == null) return
  val eqColors = MaterialTheme.equilibrioColors
  Text(
    text = status,
    style = MaterialTheme.typography.labelSmall,
    color = if (isError) eqColors.alertText else eqColors.successText
  )
}
