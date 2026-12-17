package com.equilibrio.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.data.RemoteContentRepository
import com.equilibrio.data.StepSuggestionEngine
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.launch
import java.util.UUID

private val missionWeekDays = listOf(
  "Lun" to "L", "Mar" to "M", "Mié" to "X", "Jue" to "J",
  "Vie" to "V", "Sáb" to "S", "Dom" to "D"
)

private val missionExamples = mapOf(
  0 to listOf("Decir que no a algo secundario", "Anotar un logro de hoy", "Hablarte con respeto"),
  1 to listOf("Caminar 10 min sin teléfono", "Estirar al despertar", "Subir escaleras hoy"),
  2 to listOf("Apagar pantallas 15 min antes de dormir", "Pausa sin pantallas", "Respirar lento"),
  3 to listOf("Mensaje a alguien que quiero", "Comida sin teléfono", "Escuchar sin interrumpir"),
  4 to listOf("15 min de algo que disfruto", "Dibujar sin objetivo", "Leer por gusto"),
  5 to listOf("Una cosa a la vez", "Cerrar una tarea abierta", "10 min de foco profundo")
)

/**
 * Flujo de creación en 3 pasos: qué → área → cuándo.
 * Un solo CTA por paso, hábito configurado inline (sin diálogos anidados)
 * y opción de rutina sin tiempo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateMissionDialog(
  initialDimensionIndex: Int = 0,
  onDismiss: () -> Unit,
  onMissionCreated: (BalanceMission) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dimensions = DimensionsProvider.dimensions

  var step by remember { mutableIntStateOf(0) }
  var title by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var selectedDimIndex by remember { mutableIntStateOf(initialDimensionIndex.coerceIn(0, (dimensions.size - 1).coerceAtLeast(0))) }
  var isRoutine by remember { mutableStateOf(false) }
  var selectedMinutes by remember { mutableIntStateOf(10) }
  var repeatMode by remember { mutableIntStateOf(0) } // 0 solo hoy, 1 cada día, 2 días específicos
  var habitEndRule by remember { mutableStateOf("Nunca") }
  val habitDays = remember { mutableStateListOf("Lun", "Mié", "Vie") }
  val missionSteps = remember { mutableStateListOf<String>() }
  var newStepText by remember { mutableStateOf("") }
  var showTitleError by remember { mutableStateOf(false) }
  var showDaysError by remember { mutableStateOf(false) }
  val context = LocalContext.current
  val remoteIdeas = remember { RemoteContentRepository.cachedMissionIdeas(context) }
  val scope = rememberCoroutineScope()
  var isSuggestingSteps by remember { mutableStateOf(false) }
  var suggestionError by remember { mutableStateOf<String?>(null) }

  val safeDimIndex = selectedDimIndex.coerceIn(0, (dimensions.size - 1).coerceAtLeast(0))
  val selectedDimension = dimensions.getOrElse(safeDimIndex) { dimensions.first() }
  val isHabit = repeatMode > 0

  val progress by animateFloatAsState(
    targetValue = (step + 1) / 3f,
    animationSpec = tween(260),
    label = "create_mission_progress"
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(eqColors.scrim)
        .imePadding()
        .padding(16.dp),
      contentAlignment = Alignment.Center
    ) {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = eqColors.surfaceCard,
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 540.dp)
          .heightIn(max = 720.dp)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
          // Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = when (step) {
                  0 -> "Nueva misión"
                  1 -> "Área que cuida"
                  else -> "Cuándo y cuánto"
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = when (step) {
                  0 -> "Paso 1 de 3 · Define algo concreto y alcanzable"
                  1 -> "Paso 2 de 3 · Elige a qué dimensión pertenece"
                  else -> "Paso 3 de 3 · Tiempo, repetición y fin"
                },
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

          // Progreso
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            repeat(3) { index ->
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(4.dp)
                  .clip(RoundedCornerShape(50))
                  .background(
                    if (index <= step) eqColors.accentPrimary else eqColors.surfaceVariant
                  )
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          AnimatedContent(
            targetState = step,
            transitionSpec = {
              val forward = targetState > initialState
              val enter = slideInHorizontally(animationSpec = tween(280)) { if (forward) it / 3 else -it / 3 } +
                fadeIn(animationSpec = tween(220))
              val exit = slideOutHorizontally(animationSpec = tween(280)) { if (forward) -it / 3 else it / 3 } +
                fadeOut(animationSpec = tween(160))
              enter togetherWith exit
            },
            label = "create_mission_step",
            modifier = Modifier.weight(1f, fill = false)
          ) { currentStep ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              when (currentStep) {
                0 -> StepWhat(
                  title = title,
                  onTitleChange = {
                    title = it
                    if (showTitleError) showTitleError = false
                  },
                  note = note,
                  onNoteChange = { note = it },
                  ideas = remoteIdeas,
                  onIdeaSelected = { idea ->
                    title = idea.title
                    note = idea.description
                    selectedDimIndex = idea.dimensionIndex.coerceIn(0, dimensions.lastIndex)
                    selectedMinutes = idea.durationMinutes
                    missionSteps.clear()
                    missionSteps.addAll(idea.steps.take(8))
                  },
                  steps = missionSteps.toList(),
                  newStepText = newStepText,
                  onNewStepTextChange = { newStepText = it },
                  onAddStep = {
                    val clean = newStepText.trim()
                    if (clean.isNotEmpty() && missionSteps.size < 8) {
                      missionSteps.add(clean)
                      newStepText = ""
                    }
                  },
                  onRemoveStep = { index -> missionSteps.removeAt(index) },
                  isSuggestingSteps = isSuggestingSteps,
                  suggestionError = suggestionError,
                  onSuggestSteps = {
                    if (!isSuggestingSteps && missionSteps.size < 8) {
                      scope.launch {
                        isSuggestingSteps = true
                        suggestionError = null
                        StepSuggestionEngine.suggestSteps(
                          context = context,
                          title = title,
                          dimensionTitle = selectedDimension.title,
                          durationMinutes = selectedMinutes
                        ).fold(
                          onSuccess = { suggested ->
                            suggested.forEach { stepText ->
                              if (missionSteps.size < 8) missionSteps.add(stepText)
                            }
                          },
                          onFailure = {
                            suggestionError = "No pudimos sugerir pasos ahora. Escríbelos a mano."
                          }
                        )
                        isSuggestingSteps = false
                      }
                    }
                  },
                  showTitleError = showTitleError,
                  examples = missionExamples[safeDimIndex].orEmpty(),
                  onExampleSelected = { title = it },
                  onDone = { if (title.isBlank()) showTitleError = true else step = 1 }
                )
                1 -> StepArea(
                  selectedDimIndex = safeDimIndex,
                  onSelect = { selectedDimIndex = it }
                )
                else -> StepWhen(
                  isRoutine = isRoutine,
                  onRoutineChange = { isRoutine = it },
                  selectedMinutes = selectedMinutes,
                  onMinutesChange = { selectedMinutes = it },
                  repeatMode = repeatMode,
                  onRepeatChange = {
                    repeatMode = it
                    if (it != 2) showDaysError = false
                  },
                  habitDays = habitDays,
                  showDaysError = showDaysError,
                  habitEndRule = habitEndRule,
                  onEndRuleChange = { habitEndRule = it },
                  summary = buildSummary(
                    isRoutine = isRoutine,
                    minutes = selectedMinutes,
                    repeatMode = repeatMode,
                    days = habitDays.toList(),
                    endRule = habitEndRule
                  ),
                  expPreview = expFor(isRoutine, selectedMinutes)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Footer
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (step > 0) {
              Surface(
                onClick = { step = (step - 1).coerceAtLeast(0) },
                shape = RoundedCornerShape(50),
                color = eqColors.surfaceVariant,
                modifier = Modifier.height(50.dp)
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 18.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Atrás",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textPrimary
                  )
                }
              }
            }

            val primaryInteraction = rememberBounceInteractionSource()
            Button(
              onClick = {
                if (step < 2) {
                  if (step == 0 && title.isBlank()) {
                    showTitleError = true
                  } else {
                    step += 1
                  }
                } else {
                  if (repeatMode == 2 && habitDays.isEmpty()) {
                    showDaysError = true
                  } else {
                    onMissionCreated(
                      buildMission(
                        title = title,
                        note = note,
                        dimensionIndex = safeDimIndex,
                        dimensionTitle = selectedDimension.title,
                        isRoutine = isRoutine,
                        minutes = selectedMinutes,
                        repeatMode = repeatMode,
                        habitDays = habitDays.toList(),
                        habitEndRule = habitEndRule,
                        steps = missionSteps.toList()
                      )
                    )
                  }
                }
              },
              interactionSource = primaryInteraction,
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.accentPrimary,
                contentColor = eqColors.onAccentPrimary
              ),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .bouncyScale(primaryInteraction, scaleDown = 0.96f)
                .testTag(if (step < 2) "btn_wizard_next" else "btn_submit_create_mission")
            ) {
              if (step < 2) {
                Text(
                  text = "Continuar",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
              } else {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Guardar misión",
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

@Composable
private fun StepWhat(
  title: String,
  onTitleChange: (String) -> Unit,
  note: String,
  onNoteChange: (String) -> Unit,
  ideas: List<com.equilibrio.model.RemoteMissionIdea>,
  onIdeaSelected: (com.equilibrio.model.RemoteMissionIdea) -> Unit,
  steps: List<String>,
  newStepText: String,
  onNewStepTextChange: (String) -> Unit,
  onAddStep: () -> Unit,
  onRemoveStep: (Int) -> Unit,
  isSuggestingSteps: Boolean,
  suggestionError: String?,
  onSuggestSteps: () -> Unit,
  showTitleError: Boolean,
  examples: List<String>,
  onExampleSelected: (String) -> Unit,
  onDone: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Column {
      Text(
        text = "¿Qué quieres hacer?",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = eqColors.textPrimary
      )
      Spacer(modifier = Modifier.height(6.dp))
      OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        placeholder = {
          Text(
            "Ej: Caminar 10 min sin teléfono",
            style = MaterialTheme.typography.bodyMedium,
            color = eqColors.textTertiary
          )
        },
        singleLine = true,
        isError = showTitleError,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = Color.Transparent,
          unfocusedBorderColor = Color.Transparent,
          errorBorderColor = eqColors.alertBorder,
          focusedContainerColor = eqColors.surfaceElevated,
          unfocusedContainerColor = eqColors.surfaceVariant,
          errorContainerColor = eqColors.alertContainer,
          focusedTextColor = eqColors.textPrimary,
          unfocusedTextColor = eqColors.textPrimary,
          cursorColor = eqColors.accentPrimary
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_mission_title")
      )
      if (showTitleError) {
        Text(
          text = "Escribe una acción para continuar",
          style = MaterialTheme.typography.labelSmall,
          color = eqColors.alertText,
          modifier = Modifier.padding(top = 4.dp, start = 4.dp)
        )
      }
    }

    if (ideas.isNotEmpty()) {
      Column {
        Text(
          text = "Ideas de Juan",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textTertiary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          ideas.take(6).forEach { idea ->
            Surface(
              shape = RoundedCornerShape(50),
              color = eqColors.accentPrimary.copy(alpha = 0.12f),
              modifier = Modifier.bouncyClick { onIdeaSelected(idea) }
            ) {
              Text(
                text = idea.title,
                style = MaterialTheme.typography.labelSmall,
                color = eqColors.accentText,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
              )
            }
          }
        }
      }
    }

    if (examples.isNotEmpty()) {
      Column {
        Text(
          text = "Ideas rápidas",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textTertiary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          examples.forEach { example ->
            Surface(
              shape = RoundedCornerShape(50),
              color = eqColors.surfaceVariant,
              modifier = Modifier.bouncyClick { onExampleSelected(example) }
            ) {
              Text(
                text = example,
                style = MaterialTheme.typography.labelSmall,
                color = eqColors.textSecondary,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
              )
            }
          }
        }
      }
    }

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
        value = note,
        onValueChange = onNoteChange,
        placeholder = {
          Text(
            "¿Cuándo o cómo prefieres hacerlo?",
            style = MaterialTheme.typography.bodyMedium,
            color = eqColors.textTertiary
          )
        },
        maxLines = 3,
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

    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Pasos para completarla",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textPrimary
        )
        TextButton(
          onClick = onSuggestSteps,
          enabled = !isSuggestingSteps && steps.size < 8,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
        ) {
          if (isSuggestingSteps) {
            CircularProgressIndicator(
              modifier = Modifier.size(13.dp),
              strokeWidth = 2.dp,
              color = eqColors.accentPrimary
            )
          } else {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(14.dp)
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (isSuggestingSteps) "Sugiriendo…" else "Sugerir IA",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.accentText
          )
        }
      }
      if (suggestionError != null) {
        Text(
          text = suggestionError,
          style = MaterialTheme.typography.labelSmall,
          color = eqColors.alertText
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedTextField(
          value = newStepText,
          onValueChange = onNewStepTextChange,
          placeholder = {
            Text(
              "Ej: Abre el cuaderno y anota el tema",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textTertiary
            )
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onAddStep() }),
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
          modifier = Modifier
            .weight(1f)
            .testTag("input_mission_step")
        )
        IconButton(
          onClick = onAddStep,
          enabled = newStepText.isNotBlank() && steps.size < 8,
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
              if (newStepText.isNotBlank() && steps.size < 8) eqColors.accentPrimary else eqColors.surfaceVariant
            )
            .testTag("btn_add_mission_step")
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Añadir paso",
            tint = if (newStepText.isNotBlank() && steps.size < 8) eqColors.onAccentPrimary else eqColors.textTertiary,
            modifier = Modifier.size(20.dp)
          )
        }
      }
      if (steps.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          steps.forEachIndexed { index, stepText ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(eqColors.surfaceVariant)
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "${index + 1}. $stepText",
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textPrimary,
                modifier = Modifier.weight(1f)
              )
              IconButton(
                onClick = { onRemoveStep(index) },
                modifier = Modifier.size(32.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Quitar paso ${index + 1}",
                  tint = eqColors.textTertiary,
                  modifier = Modifier.size(15.dp)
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
private fun StepArea(
  selectedDimIndex: Int,
  onSelect: (Int) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dimensions = DimensionsProvider.dimensions

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    dimensions.chunked(2).forEach { rowDims ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        rowDims.forEach { dim ->
          val selected = selectedDimIndex == dim.index
          val accent = eqColors.dimensionColor(dim.index)
          val interaction = rememberBounceInteractionSource()
          Surface(
            onClick = { onSelect(dim.index) },
            interactionSource = interaction,
            shape = RoundedCornerShape(20.dp),
            color = if (selected) accent.copy(alpha = 0.18f) else eqColors.surfaceVariant,
            modifier = Modifier
              .weight(1f)
              .height(86.dp)
              .bouncyScale(interaction, scaleDown = 0.97f)
              .testTag("dim_chip_${dim.index}")
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
                )
                if (selected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = eqColors.textPrimary,
                    modifier = Modifier.size(15.dp)
                  )
                }
              }
              Text(
                text = dim.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary,
                maxLines = 1
              )
            }
          }
        }
        if (rowDims.size == 1) Spacer(modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun StepWhen(
  isRoutine: Boolean,
  onRoutineChange: (Boolean) -> Unit,
  selectedMinutes: Int,
  onMinutesChange: (Int) -> Unit,
  repeatMode: Int,
  onRepeatChange: (Int) -> Unit,
  habitDays: MutableList<String>,
  showDaysError: Boolean,
  habitEndRule: String,
  onEndRuleChange: (String) -> Unit,
  summary: String,
  expPreview: Int
) {
  val eqColors = MaterialTheme.equilibrioColors
  val durationOptions = listOf(5, 10, 15, 30, 60)

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Tipo
    Column {
      Text(
        text = "Tipo",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = eqColors.textPrimary
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Acción" to false, "Rutina" to true).forEach { (label, routine) ->
          val selected = isRoutine == routine
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
            modifier = Modifier
              .weight(1f)
              .bouncyClick { onRoutineChange(routine) }
          ) {
            Box(
              modifier = Modifier.padding(vertical = 12.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary
              )
            }
          }
        }
      }
      Text(
        text = if (isRoutine) "Sin tiempo: para cosas que haces como parte de tu día." else "Con tiempo estimado para planificarla mejor.",
        style = MaterialTheme.typography.labelSmall,
        color = eqColors.textTertiary,
        modifier = Modifier.padding(top = 6.dp)
      )
    }

    // Duración
    if (!isRoutine) {
      Column {
        Text(
          text = "Tiempo realista",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          durationOptions.forEach { mins ->
            val selected = selectedMinutes == mins
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
              modifier = Modifier.bouncyClick { onMinutesChange(mins) }
            ) {
              Text(
                text = "$mins min",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
              )
            }
          }
        }
      }
    }

    // Repetición
    Column {
      Text(
        text = "Repetición",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = eqColors.textPrimary
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Solo hoy", "Cada día", "Días").forEachIndexed { index, label ->
          val selected = repeatMode == index
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
            modifier = Modifier
              .weight(1f)
              .bouncyClick { onRepeatChange(index) }
          ) {
            Box(
              modifier = Modifier.padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary
              )
            }
          }
        }
      }
    }

    // Días + fin (inline, sin diálogo anidado)
    if (repeatMode == 2) {
      Column {
        Text(
          text = "Días preferidos",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          missionWeekDays.forEach { (label, letter) ->
            val selected = habitDays.contains(label)
            Surface(
              onClick = {
                if (selected) habitDays.remove(label) else habitDays.add(label)
              },
              shape = CircleShape,
              color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
              modifier = Modifier
                .size(44.dp)
                .testTag("habit_day_$label")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = letter,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary
                )
              }
            }
          }
        }
        if (showDaysError) {
          Text(
            text = "Elige al menos un día",
            style = MaterialTheme.typography.labelSmall,
            color = eqColors.alertText,
            modifier = Modifier.padding(top = 4.dp)
          )
        }
      }
    }

    if (repeatMode > 0) {
      Column {
        Text(
          text = "¿Cuándo termina?",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("Nunca", "En 30 días", "En 90 días").forEach { rule ->
            val selected = habitEndRule == rule
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
              modifier = Modifier
                .bouncyClick { onEndRuleChange(rule) }
                .testTag("habit_end_rule_$rule")
            ) {
              Text(
                text = rule,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
              )
            }
          }
        }
      }
    }

    // Resumen vivo
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = eqColors.surfaceVariant,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "Resumen",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
          ),
          color = eqColors.textTertiary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = summary,
          style = MaterialTheme.typography.bodyMedium,
          color = eqColors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "+$expPreview EXP al completarla",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.accentText
        )
      }
    }
  }
}

private fun buildSummary(
  isRoutine: Boolean,
  minutes: Int,
  repeatMode: Int,
  days: List<String>,
  endRule: String
): String {
  val time = if (isRoutine) "rutina sin tiempo" else "$minutes min"
  val repeat = when (repeatMode) {
    0 -> "solo hoy"
    1 -> "cada día"
    else -> if (days.isEmpty()) "elige tus días" else "los ${days.joinToString(", ")}"
  }
  val end = if (repeatMode > 0 && endRule != "Nunca") " · termina: ${endRule.lowercase()}" else ""
  return "$time · $repeat$end"
}

private fun expFor(isRoutine: Boolean, minutes: Int): Int {
  if (isRoutine) return 20
  return when {
    minutes <= 5 -> 15
    minutes <= 10 -> 30
    minutes <= 15 -> 40
    minutes <= 30 -> 60
    else -> 80
  }
}

private fun buildMission(
  title: String,
  note: String,
  dimensionIndex: Int,
  dimensionTitle: String,
  isRoutine: Boolean,
  minutes: Int,
  repeatMode: Int,
  habitDays: List<String>,
  habitEndRule: String,
  steps: List<String>
): BalanceMission {
  val cleanTitle = title.trim()
  val cleanNote = note.trim()
  val isHabit = repeatMode > 0
  val exp = expFor(isRoutine, minutes)
  return BalanceMission(
    id = "custom_${UUID.randomUUID()}",
    dimensionIndex = dimensionIndex,
    dimensionTitle = dimensionTitle,
    title = cleanTitle,
    summary = cleanNote,
    description = cleanNote.ifBlank { cleanTitle },
    benefit = "Elegida por ti para cuidar tu ${dimensionTitle.lowercase()}.",
    durationLabel = if (isRoutine) "Rutina" else "$minutes min",
    durationMinutes = if (isRoutine) 0 else minutes,
    isCustom = true,
    frequency = when {
      !isHabit -> "Cuando quieras"
      repeatMode == 1 -> "Cada día"
      else -> habitDays.joinToString(", ")
    },
    isHabit = isHabit,
    habitDays = if (isHabit && repeatMode == 2) habitDays else emptyList(),
    habitEndRule = if (isHabit) habitEndRule else "Nunca",
    expReward = exp,
    baseExpReward = exp,
    difficulty = when {
      isRoutine -> "Suave"
      minutes <= 5 -> "Fácil"
      minutes <= 15 -> "Media"
      else -> "Exigente"
    },
    createdAtMillis = System.currentTimeMillis(),
    steps = steps.map { it.trim() }.filter { it.isNotEmpty() }.take(8)
  )
}
