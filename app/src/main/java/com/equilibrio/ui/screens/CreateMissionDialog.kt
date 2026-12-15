package com.equilibrio.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors
import java.util.UUID

/**
 * Diálogo limpio y sin presión para crear una acción o hábito propio,
 * eligiendo el área, duración realista (5-30 min) y repetición opcional.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateMissionDialog(
  initialDimensionIndex: Int = 0,
  onDismiss: () -> Unit,
  onMissionCreated: (BalanceMission) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var selectedDimIndex by remember { mutableIntStateOf(initialDimensionIndex.coerceIn(0, 5)) }
  var selectedMinutes by remember { mutableIntStateOf(10) }
  var selectedFrequency by remember { mutableStateOf("Diariamente") }
  var isHabit by remember { mutableStateOf(false) }

  var showHabitCartel by remember { mutableStateOf(false) }
  var habitRepeatWeeks by remember { mutableIntStateOf(1) }
  var habitDays = remember { mutableStateListOf("Lun", "Mié", "Vie") }
  var habitEndRule by remember { mutableStateOf("Nunca") }
  var isSubmitting by remember { mutableStateOf(false) }

  val allDimensions = DimensionsProvider.dimensions
  val safeDimIndex = selectedDimIndex.coerceIn(0, (allDimensions.size - 1).coerceAtLeast(0))
  val selectedDimension = allDimensions.getOrElse(safeDimIndex) { allDimensions.first() }

  val weekDays = listOf(
    "Lun" to "L", "Mar" to "M", "Mié" to "X", "Jue" to "J", "Vie" to "V", "Sáb" to "S", "Dom" to "D"
  )
  val durationOptions = listOf(5, 10, 15, 30)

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
          .heightIn(max = 680.dp)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Nueva acción",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold
                ),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Define algo concreto y alcanzable para cuidarte",
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textSecondary
              )
            }

            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(CircleShape)
                .background(eqColors.surfaceVariant)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cerrar",
                tint = eqColors.textPrimary,
                modifier = Modifier.size(18.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Column(
            modifier = Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // Nombre
            Column {
              Text(
                text = "Acción concreta",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(6.dp))
              OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                  Text(
                    "Ej: Caminar 10 min sin teléfono",
                    style = MaterialTheme.typography.bodyMedium,
                    color = eqColors.textTertiary
                  )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = eqColors.surfaceElevated,
                  unfocusedContainerColor = eqColors.surfaceVariant,
                  focusedTextColor = eqColors.textPrimary,
                  unfocusedTextColor = eqColors.textPrimary,
                  focusedLabelColor = eqColors.accentPrimary,
                  unfocusedLabelColor = eqColors.textSecondary,
                  cursorColor = eqColors.accentPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_mission_title")
              )
            }

            // Detalles opcionales
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Nota o contexto",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.textPrimary
                )
                Text(
                  text = "Opcional",
                  style = MaterialTheme.typography.labelSmall,
                  color = eqColors.textTertiary
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = {
                  Text(
                    "¿Cuándo o cómo prefieres hacerlo?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = eqColors.textTertiary
                  )
                },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = eqColors.surfaceElevated,
                  unfocusedContainerColor = eqColors.surfaceVariant,
                  focusedTextColor = eqColors.textPrimary,
                  unfocusedTextColor = eqColors.textPrimary,
                  focusedLabelColor = eqColors.accentPrimary,
                  unfocusedLabelColor = eqColors.textSecondary,
                  cursorColor = eqColors.accentPrimary
                ),
                modifier = Modifier.fillMaxWidth()
              )
            }

            // Área
            Column {
              Text(
                text = "Área que cuida",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(8.dp))

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                allDimensions.forEach { dim ->
                  val isSelected = selectedDimIndex == dim.index
                  val dimAccent = eqColors.dimensionColor(dim.index)
                  Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) dimAccent.copy(alpha = 0.22f) else eqColors.surfaceVariant,
                    modifier = Modifier
                      .bouncyClick { selectedDimIndex = dim.index }
                      .testTag("dim_chip_${dim.index}")
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Box(
                        modifier = Modifier
                          .size(8.dp)
                          .clip(CircleShape)
                          .background(dimAccent)
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = dim.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) eqColors.textPrimary else eqColors.textSecondary
                      )
                    }
                  }
                }
              }
            }

            // Duración estimada
            Column {
              Text(
                text = "Tiempo realista",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                durationOptions.forEach { mins ->
                  val isSelected = selectedMinutes == mins
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) eqColors.accentPrimary else eqColors.surfaceVariant,
                    modifier = Modifier
                      .weight(1f)
                      .bouncyClick { selectedMinutes = mins }
                  ) {
                    Box(
                      modifier = Modifier.padding(vertical = 11.dp),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = "$mins min",
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) eqColors.onAccentPrimary else eqColors.textPrimary
                      )
                    }
                  }
                }
              }
            }

            // Frecuencia
            Column {
              Text(
                text = "Ritmo deseado",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                listOf("Diariamente", "Semanalmente").forEach { freq ->
                  val isSelected = selectedFrequency == freq
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) eqColors.accentPrimary else eqColors.surfaceVariant,
                    modifier = Modifier
                      .weight(1f)
                      .bouncyClick { selectedFrequency = freq }
                  ) {
                    Box(
                      modifier = Modifier.padding(vertical = 11.dp),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = freq,
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) eqColors.onAccentPrimary else eqColors.textPrimary
                      )
                    }
                  }
                }
              }
            }

            // ¿Hábito?
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "¿Convertir en hábito?",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = "Prioriza esta acción en tus días elegidos",
                    style = MaterialTheme.typography.labelSmall,
                    color = eqColors.textTertiary
                  )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(eqColors.surfaceVariant)
                    .padding(3.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  val noChipInteraction = rememberBounceInteractionSource()
                  Surface(
                    onClick = {
                      isHabit = false
                      showHabitCartel = false
                    },
                    interactionSource = noChipInteraction,
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isHabit) eqColors.accentPrimary else Color.Transparent,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bouncyScale(noChipInteraction, scaleDown = 0.96f)
                      .testTag("habit_no_chip")
                  ) {
                    Text(
                      text = "No",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (!isHabit) eqColors.onAccentPrimary else eqColors.textSecondary,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                  }

                  val yesChipInteraction = rememberBounceInteractionSource()
                  Surface(
                    onClick = {
                      isHabit = true
                      showHabitCartel = true
                    },
                    interactionSource = yesChipInteraction,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isHabit) eqColors.accentPrimary else Color.Transparent,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bouncyScale(yesChipInteraction, scaleDown = 0.96f)
                      .testTag("habit_yes_chip")
                  ) {
                    Text(
                      text = "Sí",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (isHabit) eqColors.onAccentPrimary else eqColors.textSecondary,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                  }
                }
              }

              if (isHabit) {
                val editHabitInteraction = rememberBounceInteractionSource()
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                  onClick = { showHabitCartel = true },
                  interactionSource = editHabitInteraction,
                  shape = RoundedCornerShape(12.dp),
                  color = eqColors.surfaceVariant,
                  modifier = Modifier
                    .fillMaxWidth()
                    .bouncyScale(editHabitInteraction, scaleDown = 0.96f)
                    .testTag("habit_schedule_summary_chip")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = eqColors.accentPrimary,
                        modifier = Modifier.size(18.dp)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = "Cada $habitRepeatWeeks sem. · ${habitDays.joinToString(", ")} · $habitEndRule",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = eqColors.textPrimary
                      )
                    }
                    Icon(
                      imageVector = Icons.Default.Edit,
                      contentDescription = "Editar hábito",
                      tint = eqColors.textSecondary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          val createBtnInteraction = rememberBounceInteractionSource()
          Button(
            onClick = {
              if (isSubmitting) return@Button
              isSubmitting = true
              val clampedWeeks = habitRepeatWeeks.coerceIn(1, 8)
              val safeHabitDays = habitDays.toList().ifEmpty { listOf("Lun") }
              val finalTitle = title.trim().ifEmpty { "Paso de ${selectedDimension.title}" }
              val desc = description.trim().ifEmpty {
                "Acción personal para cuidar tu área de ${selectedDimension.title}."
              }
              val durationLabel = "$selectedMinutes min"
              val newMission = BalanceMission(
                id = UUID.randomUUID().toString(),
                dimensionIndex = safeDimIndex,
                dimensionTitle = selectedDimension.title,
                title = finalTitle,
                summary = desc.take(90),
                description = desc,
                steps = listOf(
                  "Reserva $durationLabel sin prisas.",
                  desc,
                  "Al terminar, anota cómo te hizo sentir."
                ),
                benefit = "Pequeños pasos elegidos por ti sostienen tu bienestar real.",
                durationLabel = durationLabel,
                durationMinutes = selectedMinutes,
                isPriorityFocus = false,
                isCompleted = false,
                isCustom = true,
                frequency = selectedFrequency,
                isHabit = isHabit,
                habitRepeatWeeks = if (isHabit) clampedWeeks else 1,
                habitDays = if (isHabit) safeHabitDays else emptyList(),
                habitEndRule = if (isHabit) habitEndRule else "Nunca",
                createdAtMillis = System.currentTimeMillis()
              )
              onMissionCreated(newMission)
            },
            enabled = !isSubmitting,
            interactionSource = createBtnInteraction,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = eqColors.accentPrimary,
              contentColor = eqColors.onAccentPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .bouncyScale(createBtnInteraction)
              .testTag("btn_submit_create_mission")
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Guardar acción",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
        }
      }

      if (showHabitCartel) {
        Dialog(
          onDismissRequest = { showHabitCartel = false },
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
                .widthIn(max = 500.dp)
                .heightIn(max = 620.dp)
                .testTag("habit_cartel_dialog")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .verticalScroll(rememberScrollState())
                  .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(eqColors.surfaceVariant),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Outlined.EventRepeat,
                  contentDescription = null,
                  tint = eqColors.accentPrimary,
                  modifier = Modifier.size(24.dp)
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = "Frecuencia del hábito",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold
                ),
                color = eqColors.textPrimary
              )

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(eqColors.surfaceVariant, RoundedCornerShape(18.dp))
                  .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Cada:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.textSecondary
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  IconButton(
                    onClick = { if (habitRepeatWeeks > 1) habitRepeatWeeks-- },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(eqColors.surfaceElevated)
                  ) {
                    Icon(
                      Icons.Default.Remove,
                      contentDescription = "Menos semanas",
                      tint = eqColors.textPrimary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                  Text(
                    text = "$habitRepeatWeeks ${if (habitRepeatWeeks == 1) "semana" else "semanas"}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.textPrimary
                  )
                  IconButton(
                    onClick = { if (habitRepeatWeeks < 8) habitRepeatWeeks++ },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(eqColors.surfaceElevated)
                  ) {
                    Icon(
                      Icons.Default.Add,
                      contentDescription = "Más semanas",
                      tint = eqColors.textPrimary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(eqColors.surfaceVariant, RoundedCornerShape(18.dp))
                  .padding(14.dp)
              ) {
                Text(
                  text = "Días preferidos:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  weekDays.forEach { (abbr, letter) ->
                    val isDaySelected = habitDays.contains(abbr)
                    Surface(
                      shape = CircleShape,
                      color = if (isDaySelected) eqColors.accentPrimary else eqColors.surfaceElevated,
                      modifier = Modifier
                        .size(38.dp)
                        .bouncyClick {
                          if (isDaySelected) {
                            if (habitDays.size > 1) habitDays.remove(abbr)
                          } else {
                            habitDays.add(abbr)
                          }
                        }
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = letter,
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          color = if (isDaySelected) eqColors.onAccentPrimary else eqColors.textPrimary
                        )
                      }
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(eqColors.surfaceVariant, RoundedCornerShape(18.dp))
                  .padding(14.dp)
              ) {
                Text(
                  text = "Revisión:",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  listOf("Nunca", "El día 30", "En 30 días", "En 90 días").forEach { rule ->
                    val isRuleSelected = habitEndRule == rule
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = if (isRuleSelected) eqColors.accentPrimary else eqColors.surfaceElevated,
                      modifier = Modifier
                        .bouncyClick { habitEndRule = rule }
                        .testTag("habit_end_rule_$rule")
                    ) {
                      Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = rule,
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isRuleSelected) FontWeight.Bold else FontWeight.Medium
                          ),
                          color = if (isRuleSelected) eqColors.onAccentPrimary else eqColors.textPrimary
                        )
                      }
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(18.dp))

              val saveHabitInteraction = rememberBounceInteractionSource()
              Button(
                onClick = { showHabitCartel = false },
                interactionSource = saveHabitInteraction,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.accentPrimary,
                  contentColor = eqColors.onAccentPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .bouncyScale(saveHabitInteraction)
                  .testTag("btn_confirm_habit_cartel")
              ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Guardar hábito",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
              }
            }
          }
        }
      }
    }
  }
}
}
