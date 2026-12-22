package com.equilibrio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilibrio.domain.HelpfulnessRating
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.GamificationStats
import com.equilibrio.ui.components.StaggeredEntrance
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors

/**
 * Modal sereno para explorar una acción cotidiana, sus pasos prácticos y
 * revisar después si realmente te sirvió ("Me ayudó", "Fue neutro", "Se sintió pesado").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionDetailModal(
  mission: BalanceMission,
  stats: GamificationStats = GamificationStats(),
  initialDateLabel: String = "Hoy",
  onDismiss: () -> Unit,
  onMarkCompleted: () -> Unit,
  onUnmarkCompleted: () -> Unit,
  onSaveReflection: (HelpfulnessRating?, String) -> Unit,
  onSaveForLater: () -> Unit,
  onSwitchToTwoMinute: (() -> Unit)? = null,
  isPausedToday: Boolean = false,
  onTogglePauseToday: (() -> Unit)? = null
) {
  val eqColors = MaterialTheme.equilibrioColors
  val accentColor = eqColors.dimensionColor(mission.dimensionIndex)
  val animScale = rememberAnimatorDurationScale()
  val density = LocalDensity.current
  val dialogEnterOffsetPx = with(density) { 14.dp.toPx() }

  var isCompletedNow by remember(mission.id, mission.isCompleted) { mutableStateOf(mission.isCompleted) }
  var selectedRating by remember(mission.id, mission.helpfulRating) { mutableStateOf(mission.helpfulRating) }
  var reflectionNote by remember(mission.id, mission.reflectionNote) { mutableStateOf(mission.reflectionNote) }
  var isActionInFlight by remember(mission.id) { mutableStateOf(false) }
  var checkedSteps by remember(mission.id) { mutableStateOf(emptySet<Int>()) }

  // Entrada del diálogo misión con spring (escala + fade + subida suave)
  var dialogEntered by remember(mission.id) { mutableStateOf(animScale <= 0f) }
  LaunchedEffect(mission.id) { dialogEntered = true }
  val dialogProgress by animateFloatAsState(
    targetValue = if (dialogEntered) 1f else 0f,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.78f, stiffness = 380f),
    label = "mission_dialog_enter"
  )
  LaunchedEffect(mission.id, mission.isCompleted) {
    isActionInFlight = false
  }
  val isOffDayHabit = mission.isHabit && !mission.isHabitScheduledToday && !isCompletedNow

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(eqColors.scrim)
        .padding(16.dp),
      contentAlignment = Alignment.Center
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = eqColors.surfaceCard,
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 540.dp)
          .heightIn(max = 740.dp)
          .graphicsLayer {
            val enterScale = 0.94f + 0.06f * dialogProgress
            scaleX = enterScale
            scaleY = enterScale
            alpha = dialogProgress.coerceIn(0f, 1f)
            translationY = (1f - dialogProgress) * dialogEnterOffsetPx
          }
          .testTag("mission_detail_modal")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
          // Encabezado: Área + Enfoque + Cerrar
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.14f)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(accentColor)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = mission.dimensionTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.5.sp
                    ),
                    color = accentColor
                  )
                }
              }

              if (mission.isPriorityFocus) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = eqColors.surfaceVariant
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Explore,
                      contentDescription = null,
                      tint = eqColors.textPrimary,
                      modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "En tu enfoque",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = eqColors.textPrimary
                    )
                  }
                }
              }
            }

            val closeInteraction = rememberBounceInteractionSource()
            IconButton(
              onClick = onDismiss,
              interactionSource = closeInteraction,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(CircleShape)
                .background(eqColors.iconChipBg)
                .bouncyScale(closeInteraction, scaleDown = 0.96f)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cerrar",
                tint = eqColors.textPrimary,
                modifier = Modifier.size(18.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Contenido con scroll
          Column(
            modifier = Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            StaggeredEntrance(index = 0) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = mission.title,
                  style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 34.sp
                  ),
                  color = eqColors.textPrimary
                )
                Box(
                  modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
                )
              }
            }

            // Descripción solo si aporta algo distinto al título.
            if (!mission.description.isBlank() && !mission.description.equals(mission.title, ignoreCase = true)) {
              StaggeredEntrance(index = 1) {
                Text(
                  text = mission.description,
                  style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                  color = eqColors.textSecondary
                )
              }
            }

            // Duración, EXP y frecuencia
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = eqColors.surfaceVariant
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = eqColors.textTertiary,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = mission.durationLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textPrimary
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (mission.hasMultiplier) eqColors.warningContainer else eqColors.surfaceVariant
              ) {
                Text(
                  text = if (mission.hasMultiplier) "+${mission.expReward} EXP (1.5x)" else "+${mission.expReward} EXP",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (mission.hasMultiplier) eqColors.warningText else eqColors.textPrimary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }

              if (mission.isHabit) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = eqColors.surfaceVariant
                ) {
                  val daysInfo = if (mission.habitDays.isNotEmpty()) {
                    "Hábito · ${mission.habitDays.joinToString("·")}"
                  } else {
                    "Hábito · ${mission.frequency}"
                  }
                  Text(
                    text = daysInfo,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                  )
                }
              }
            }

            if (isOffDayHabit) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = eqColors.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("modal_habit_offday_banner")
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Outlined.EventRepeat,
                    contentDescription = null,
                    tint = eqColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Este hábito descansa hoy (${mission.habitDays.joinToString(", ")}). Vuelve el ${mission.nextHabitDayLabel ?: "próximo día elegido"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = eqColors.textSecondary
                  )
                }
              }
            }

            if (stats.isDailyCapReached && !isCompletedNow && !isOffDayHabit) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = eqColors.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = "Alcanzaste el tope de ${GamificationStats.DAILY_EXP_CAP} EXP diarios. Completarla seguirá sumando a tu hexágono y racha.",
                  style = MaterialTheme.typography.bodySmall,
                  color = eqColors.textSecondary,
                  modifier = Modifier.padding(12.dp)
                )
              }
            }

            // ¿Cómo hacerlo?
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = eqColors.surfaceCard,
              border = androidx.compose.foundation.BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(CircleShape)
                      .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.FormatListNumbered,
                      contentDescription = null,
                      tint = accentColor,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = "¿Cómo hacerlo?",
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold
                    ),
                    color = eqColors.textPrimary
                  )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (mission.steps.isNotEmpty()) {
                  mission.steps.forEachIndexed { idx, stepText ->
                  val isStepDone = idx in checkedSteps
                  val stepCircleScale by animateFloatAsState(
                    targetValue = if (isStepDone) 1.14f else 1f,
                    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.65f, stiffness = 420f),
                    label = "step_done_scale_$idx"
                  )
                  val stepCircleBg by animateColorAsState(
                    targetValue = if (isStepDone) accentColor else accentColor.copy(alpha = 0.14f),
                    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f),
                    label = "step_circle_bg_$idx"
                  )
                  val stepNumberTint by animateColorAsState(
                    targetValue = if (isStepDone) eqColors.onAccentPrimary else accentColor,
                    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f),
                    label = "step_number_tint_$idx"
                  )
                  val stepTextTint by animateColorAsState(
                    targetValue = if (isStepDone) eqColors.textTertiary else eqColors.textPrimary,
                    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f),
                    label = "step_text_tint_$idx"
                  )
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .bouncyClick(scaleDown = 0.98f) {
                        if (isStepDone) checkedSteps = checkedSteps - idx else checkedSteps = checkedSteps + idx
                      }
                      .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                  ) {
                    Box(
                      modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .graphicsLayer {
                          scaleX = stepCircleScale
                          scaleY = stepCircleScale
                        }
                        .background(stepCircleBg),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = stepNumberTint
                      )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = stepText,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                        textDecoration = if (isStepDone) TextDecoration.LineThrough else TextDecoration.None
                      ),
                      color = stepTextTint
                    )
                  }
                  }
                }
              }
            }

            // Por qué puede ayudarte
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = eqColors.successContainer,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.Spa,
                    contentDescription = null,
                    tint = eqColors.successText,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Por qué puede ayudarte",
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.4.sp
                    ),
                    color = eqColors.successStrongText
                  )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                  text = mission.benefit,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 19.sp
                  ),
                  color = eqColors.successBodyText
                )
              }
            }

            // Revisión amable posterior: "¿Te sirvió esta acción?"
            AnimatedVisibility(
              visible = isCompletedNow,
              enter = fadeIn(equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f)) +
                expandVertically(equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f)) +
                scaleIn(
                  initialScale = 0.97f,
                  animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
                ),
              exit = fadeOut(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f)) +
                shrinkVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f)) +
                scaleOut(
                  targetScale = 0.98f,
                  animationSpec = equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f)
                )
            ) {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = eqColors.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("mission_review_section")
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Outlined.EditNote,
                      contentDescription = null,
                      tint = accentColor,
                      modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "¿Te sirvió esta acción? ($initialDateLabel)",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = eqColors.textPrimary
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Tu respuesta ajusta las sugerencias futuras para que no se sientan como una carga.",
                    style = MaterialTheme.typography.bodySmall,
                    color = eqColors.textSecondary
                  )
                  Spacer(modifier = Modifier.height(10.dp))

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    HelpfulnessOptionChip(
                      label = HelpfulnessRating.HELPFUL.label,
                      icon = Icons.Outlined.ThumbUp,
                      selected = selectedRating == HelpfulnessRating.HELPFUL,
                      selectedColor = eqColors.successText,
                      onClick = {
                        selectedRating = HelpfulnessRating.HELPFUL
                      },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("rating_helpful")
                    )
                    HelpfulnessOptionChip(
                      label = HelpfulnessRating.NEUTRAL.shortLabel,
                      icon = Icons.Outlined.Remove,
                      selected = selectedRating == HelpfulnessRating.NEUTRAL,
                      selectedColor = eqColors.accentPrimary,
                      onClick = {
                        selectedRating = HelpfulnessRating.NEUTRAL
                      },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("rating_neutral")
                    )
                    HelpfulnessOptionChip(
                      label = HelpfulnessRating.HEAVY.shortLabel,
                      icon = Icons.Outlined.HourglassEmpty,
                      selected = selectedRating == HelpfulnessRating.HEAVY,
                      selectedColor = eqColors.warningAccent,
                      onClick = {
                        selectedRating = HelpfulnessRating.HEAVY
                      },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("rating_heavy")
                    )
                  }

                  Spacer(modifier = Modifier.height(10.dp))

                  OutlinedTextField(
                    value = reflectionNote,
                    onValueChange = { reflectionNote = it },
                    placeholder = {
                      Text(
                        text = "Nota breve opcional: ¿qué notaste?",
                        style = MaterialTheme.typography.bodySmall,
                        color = eqColors.textTertiary
                      )
                    },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = Color.Transparent,
                      unfocusedBorderColor = Color.Transparent,
                      focusedContainerColor = eqColors.surfaceElevated,
                      unfocusedContainerColor = eqColors.surfaceElevated,
                      focusedTextColor = eqColors.textPrimary,
                      unfocusedTextColor = eqColors.textPrimary,
                      focusedLabelColor = eqColors.accentPrimary,
                      unfocusedLabelColor = eqColors.textSecondary,
                      cursorColor = eqColors.accentPrimary
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("input_reflection_note")
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Botones finales
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val primaryInteraction = rememberBounceInteractionSource()
            if (!isCompletedNow) {
              Button(
                onClick = {
                  if (isActionInFlight) return@Button
                  isActionInFlight = true
                  isCompletedNow = true
                  onMarkCompleted()
                },
                enabled = !isOffDayHabit && !isActionInFlight,
                interactionSource = primaryInteraction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.accentPrimary,
                  contentColor = eqColors.onAccentPrimary,
                  disabledContainerColor = eqColors.surfaceVariant,
                  disabledContentColor = eqColors.textTertiary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .then(if (!isOffDayHabit) Modifier.bouncyScale(primaryInteraction) else Modifier)
                  .testTag("btn_complete_mission_detail")
              ) {
                Icon(
                  imageVector = if (isOffDayHabit) Icons.Outlined.EventRepeat else Icons.Filled.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = when {
                    isOffDayHabit -> "Vuelve el ${mission.nextHabitDayLabel ?: "próximo día"}"
                    stats.isDailyCapReached -> "Completar misión"
                    else -> "Completar (+${mission.expReward} EXP)"
                  },
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
              }

              val saveInteraction = rememberBounceInteractionSource()
              val bookmarkScale by animateFloatAsState(
                targetValue = if (mission.isSavedForLater) 1.18f else 1f,
                animationSpec = equilibrioSpring(animScale, dampingRatio = 0.65f, stiffness = 420f),
                label = "bookmark_pop"
              )
              Button(
                onClick = {
                  if (isActionInFlight) return@Button
                  isActionInFlight = true
                  onSaveForLater()
                },
                enabled = !isActionInFlight,
                interactionSource = saveInteraction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.surfaceVariant,
                  contentColor = eqColors.accentText
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .bouncyScale(saveInteraction)
                  .testTag("btn_save_for_later_mission_detail")
              ) {
                Icon(
                  imageVector = if (mission.isSavedForLater) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                  contentDescription = null,
                  modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                      scaleX = bookmarkScale
                      scaleY = bookmarkScale
                    },
                  tint = eqColors.accentText
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (mission.isSavedForLater) "Quitar de guardadas" else "Guardar para otro momento",
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
              }

              if (mission.isHabit && onTogglePauseToday != null) {
                val pauseInteraction = rememberBounceInteractionSource()
                val pauseIconScale by animateFloatAsState(
                  targetValue = if (isPausedToday) 1.15f else 1f,
                  animationSpec = equilibrioSpring(animScale, dampingRatio = 0.65f, stiffness = 420f),
                  label = "pause_icon_pop"
                )
                Button(
                  onClick = {
                    if (isActionInFlight) return@Button
                    isActionInFlight = true
                    onTogglePauseToday()
                  },
                  enabled = !isActionInFlight,
                  interactionSource = pauseInteraction,
                  shape = RoundedCornerShape(50),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPausedToday) {
                      eqColors.accentPrimary.copy(alpha = 0.16f)
                    } else {
                      eqColors.surfaceVariant
                    },
                    contentColor = eqColors.accentText
                  ),
                  elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .bouncyScale(pauseInteraction)
                    .testTag("btn_pause_habit_today")
                ) {
                  Icon(
                    imageVector = if (isPausedToday) Icons.Filled.PlayArrow else Icons.Outlined.PauseCircleOutline,
                    contentDescription = null,
                    modifier = Modifier
                      .size(18.dp)
                      .graphicsLayer {
                        scaleX = pauseIconScale
                        scaleY = pauseIconScale
                      },
                    tint = eqColors.accentText
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (isPausedToday) {
                      "Reanudar hábito hoy"
                    } else {
                      "Pausar hoy, sin romper la racha"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                  )
                }
              }

              if (!isOffDayHabit && onSwitchToTwoMinute != null) {
                val twoMinuteInteraction = rememberBounceInteractionSource()
                TextButton(
                  onClick = {
                    if (!isActionInFlight) {
                      isActionInFlight = true
                      onSwitchToTwoMinute()
                    }
                  },
                  enabled = !isActionInFlight,
                  interactionSource = twoMinuteInteraction,
                  modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .bouncyScale(twoMinuteInteraction, scaleDown = 0.96f)
                    .testTag("btn_two_minute_mission_detail")
                ) {
                  Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = eqColors.accentText,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "¿Sin energía? Cambiar a Solo 2 min",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.accentText
                  )
                }
              }
            } else {
              Button(
                onClick = {
                  if (isActionInFlight) return@Button
                  isActionInFlight = true
                  onSaveReflection(selectedRating, reflectionNote)
                },
                enabled = !isActionInFlight,
                interactionSource = primaryInteraction,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.accentPrimary,
                  contentColor = eqColors.onAccentPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .bouncyScale(primaryInteraction)
                  .testTag("btn_save_reflection_detail")
              ) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Guardar y cerrar",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
              }

              val undoInteraction = rememberBounceInteractionSource()
              TextButton(
                onClick = {
                  if (isActionInFlight) return@TextButton
                  isActionInFlight = true
                  isCompletedNow = false
                  onUnmarkCompleted()
                },
                enabled = !isActionInFlight,
                interactionSource = undoInteraction,
                modifier = Modifier
                  .align(Alignment.CenterHorizontally)
                  .minimumInteractiveComponentSize()
                  .bouncyScale(undoInteraction)
                  .testTag("btn_unmark_mission_detail")
              ) {
                Text(
                  text = "Desmarcar registro",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                  color = eqColors.textSecondary
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HelpfulnessOptionChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  selectedColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  val bg by animateColorAsState(
    targetValue = if (selected) selectedColor.copy(alpha = 0.16f) else eqColors.surfaceElevated,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "help_chip_bg_$label"
  )
  val contentScale by animateFloatAsState(
    targetValue = if (selected) 1.08f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "help_chip_scale_$label"
  )
  val iconTint by animateColorAsState(
    targetValue = if (selected) selectedColor else eqColors.textSecondary,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "help_chip_icon_$label"
  )
  val textTint by animateColorAsState(
    targetValue = if (selected) selectedColor else eqColors.textPrimary,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "help_chip_text_$label"
  )

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(48.dp)
      .bouncyScale(interaction, scaleDown = 0.96f)
  ) {
    Row(
      modifier = Modifier
        .graphicsLayer {
          scaleX = contentScale
          scaleY = contentScale
        }
        .padding(horizontal = 6.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(15.dp)
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        ),
        color = textTint,
        maxLines = 1
      )
    }
  }
}
