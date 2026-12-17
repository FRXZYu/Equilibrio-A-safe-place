package com.equilibrio.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.AmbientLights
import com.equilibrio.ui.components.CompactHexagonProgress
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.EquilibrioColors
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.delay

private enum class AnswerStyle { RECOGNITION, FREQUENCY, SCENARIO }

private data class AnswerOption(val label: String, val score: Int)

private data class QuestionSpec(
  val style: AnswerStyle,
  val prompt: String,
  val helper: String,
  val phrase: String? = null,
  val options: List<AnswerOption>
)

private val recognitionScale = listOf(
  AnswerOption("Nada", 1),
  AnswerOption("Poco", 4),
  AnswerOption("Bastante", 7),
  AnswerOption("Totalmente", 10)
)

private val frequencyScale = listOf(
  AnswerOption("Nunca", 1),
  AnswerOption("A veces", 4),
  AnswerOption("Casi siempre", 7),
  AnswerOption("Siempre", 10)
)

private val questionSpecs: Map<Int, QuestionSpec> = mapOf(
  0 to QuestionSpec(
    style = AnswerStyle.RECOGNITION,
    prompt = "¿Qué tanto te suena esta frase?",
    phrase = "Me hablo con la misma paciencia que le daría a alguien que quiero.",
    helper = "Sin pensarlo demasiado: lo primero que sientas al leerla.",
    options = recognitionScale
  ),
  1 to QuestionSpec(
    style = AnswerStyle.FREQUENCY,
    prompt = "Esta semana, ¿cuánto se movió tu cuerpo?",
    helper = "Cuenta caminatas, baile, deporte o cualquier movimiento real.",
    options = frequencyScale
  ),
  2 to QuestionSpec(
    style = AnswerStyle.SCENARIO,
    prompt = "¿Cómo han sido tus últimas noches?",
    helper = "Elige la que más se parezca, no la perfecta.",
    options = listOf(
      AnswerOption("Duermo bien casi todas", 9),
      AnswerOption("Hay noches buenas y malas", 6),
      AnswerOption("Me cuesta apagar la cabeza", 3),
      AnswerOption("Siento que no descanso", 1)
    )
  ),
  3 to QuestionSpec(
    style = AnswerStyle.RECOGNITION,
    prompt = "¿Qué tanto te suena esta frase?",
    phrase = "Tengo a quién contarle mis días cuando algo me pesa.",
    helper = "Piensa en personas reales, no en la idea de tenerlas.",
    options = recognitionScale
  ),
  4 to QuestionSpec(
    style = AnswerStyle.SCENARIO,
    prompt = "Lo que haces por disfrute…",
    helper = "Sin contar lo que haces por obligación o para otros.",
    options = listOf(
      AnswerOption("Es parte fija de mi semana", 9),
      AnswerOption("Aparece cuando queda tiempo", 6),
      AnswerOption("Casi siempre lo dejo para después", 3),
      AnswerOption("No recuerdo cuándo fue la última vez", 1)
    )
  ),
  5 to QuestionSpec(
    style = AnswerStyle.FREQUENCY,
    prompt = "Siento que avanzo hacia la versión de mí que quiero ser.",
    helper = "No hacia la perfección: hacia tu propia dirección.",
    options = frequencyScale
  )
)

/** Paleta de luces derivada del color de la dimensión: misma familia, distintos tonos. */
private fun dimensionPalette(eqColors: EquilibrioColors, index: Int): List<Color> {
  val main = eqColors.dimensionColor(index)
  return listOf(
    main,
    lerp(main, Color.White, 0.32f),
    lerp(main, eqColors.secondaryAccent, 0.22f),
    main,
    lerp(main, Color.Black, 0.18f)
  )
}

@Composable
fun QuestionnaireScreen(
  currentStep: Int,
  scores: Map<Int, Int>,
  onScoreSelected: (Int, Int) -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onJumpToStep: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dimensions = DimensionsProvider.dimensions
  val safeStep = currentStep.coerceIn(0, dimensions.lastIndex)
  val dimension = dimensions.getOrElse(safeStep) { dimensions.first() }
  val spec = questionSpecs[safeStep] ?: questionSpecs.getValue(0)
  val selectedScore = scores[safeStep]
  val hasAnswer = selectedScore != null
  val totalSteps = dimensions.size
  val isLastStep = safeStep == totalSteps - 1
  val haptic = LocalHapticFeedback.current
  val animScale = rememberAnimatorDurationScale()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  var isFinishing by remember { mutableStateOf(false) }

  LaunchedEffect(isFinishing) {
    if (isFinishing) {
      delay(660)
      onNext()
    }
  }

  val dimensionAccent by animateColorAsState(
    targetValue = eqColors.dimensionColor(safeStep),
    animationSpec = tween(420),
    label = "dimension_accent"
  )

  val scrollState = rememberScrollState()

  fun select(score: Int) {
    if (isFinishing) return
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    onScoreSelected(safeStep, score)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
  ) {
    // Capa estable: las luces nunca salen de composición, solo cambian de constelación.
    AmbientLights(
      palette = dimensionPalette(eqColors, safeStep),
      constellationSeed = safeStep,
      converged = isFinishing,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.blur(28.dp) else Modifier)
    )

    // Velo para legibilidad del texto sobre las luces
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0f to eqColors.canvasBackground.copy(alpha = 0.10f),
            0.45f to eqColors.canvasBackground.copy(alpha = 0.55f),
            1f to eqColors.canvasBackground
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
    ) {
      // Barra superior: marca + hexágono vivo arriba a la derecha
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Equilibrio",
            style = MaterialTheme.typography.headlineSmall.copy(
              fontFamily = EditorialSerif,
              fontWeight = FontWeight.Bold
            ),
            color = eqColors.textPrimary
          )
          AnimatedContent(
            targetState = safeStep,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
            label = "question_subtitle"
          ) { step ->
            Text(
              text = "Pregunta ${step + 1} de $totalSteps",
              style = MaterialTheme.typography.titleMedium,
              color = eqColors.textSecondary
            )
          }
        }

        CompactHexagonProgress(
          scores = scores,
          currentQuestionIndex = safeStep,
          sizeDp = 68.dp,
          modifier = Modifier.testTag("compact_hexagon_preview")
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Capítulo: número y nombre de la dimensión
      AnimatedContent(
        targetState = safeStep,
        transitionSpec = {
          val direction = if (targetState > initialState) 1 else -1
          (slideInHorizontally(tween(300)) { it / 4 * direction } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally(tween(220)) { -it / 4 * direction } + fadeOut(tween(140)))
        },
        label = "chapter_header"
      ) { step ->
        val dim = dimensions.getOrElse(step.coerceIn(0, dimensions.lastIndex)) { dimensions.first() }
        Column {
          Text(
            text = "CAPÍTULO %02d".format(step + 1),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.6.sp
            ),
            color = eqColors.dimensionColor(step)
          )
          Text(
            text = dim.title,
            style = MaterialTheme.typography.headlineMedium.copy(
              fontFamily = EditorialSerif,
              fontWeight = FontWeight.Bold
            ),
            color = eqColors.textPrimary
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Hoja inferior: pregunta, respuestas y acciones
      Surface(
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = eqColors.surfaceCard,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
      ) {
        Column(modifier = Modifier.fillMaxSize()) {
          // Progreso segmentado navegable
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            repeat(totalSteps) { idx ->
              val fraction by animateFloatAsState(
                targetValue = if (idx <= safeStep) 1f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "progress_segment_$idx"
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(5.dp)
                  .clip(CircleShape)
                  .background(eqColors.surfaceVariant)
                  .bouncyClick(scaleDown = 0.9f) { onJumpToStep(idx) }
                  .testTag("progress_segment_$idx")
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                      if (idx == safeStep) dimensionAccent else eqColors.dimensionColor(idx)
                    )
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(scrollState)
              .padding(horizontal = 24.dp)
          ) {
            AnimatedContent(
              targetState = safeStep,
              transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (slideInVertically(tween(300)) { it / 5 * direction } + fadeIn(tween(240))) togetherWith
                  (slideOutHorizontally(tween(220)) { -it / 6 * direction } + fadeOut(tween(150)))
              },
              label = "question_content"
            ) { stepIndex ->
              val curSpec = questionSpecs[stepIndex] ?: questionSpecs.getValue(0)
              val curSelected = scores[stepIndex]
              val curDim = dimensions.getOrElse(stepIndex.coerceIn(0, dimensions.lastIndex)) { dimensions.first() }
              val curAccent = eqColors.dimensionColor(stepIndex)

              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = curSpec.prompt,
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 32.sp
                  ),
                  color = eqColors.textPrimary,
                  modifier = Modifier.testTag("question_text")
                )

                if (curSpec.phrase != null) {
                  Spacer(modifier = Modifier.height(12.dp))
                  Text(
                    text = "“${curSpec.phrase}”",
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontFamily = EditorialSerif,
                      fontWeight = FontWeight.Medium,
                      lineHeight = 26.sp
                    ),
                    color = curAccent
                  )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                  text = curSpec.helper,
                  style = MaterialTheme.typography.bodyMedium,
                  color = eqColors.textSecondary
                )

                Spacer(modifier = Modifier.height(22.dp))

                when (curSpec.style) {
                  AnswerStyle.RECOGNITION -> RecognitionOptions(
                    options = curSpec.options,
                    selectedScore = curSelected,
                    accent = curAccent,
                    enabled = !isFinishing,
                    onSelect = ::select
                  )
                  AnswerStyle.FREQUENCY -> FrequencyOptions(
                    options = curSpec.options,
                    selectedScore = curSelected,
                    accent = curAccent,
                    enabled = !isFinishing,
                    onSelect = ::select
                  )
                  AnswerStyle.SCENARIO -> ScenarioOptions(
                    options = curSpec.options,
                    selectedScore = curSelected,
                    accent = curAccent,
                    enabled = !isFinishing,
                    onSelect = ::select
                  )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                  text = "Tu respuesta mueve el hexágono de arriba.",
                  style = MaterialTheme.typography.labelSmall,
                  color = eqColors.textTertiary,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
              }
            }
          }

          // Acciones fijas al pie de la hoja
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (safeStep > 0) {
              val prevInteraction = rememberBounceInteractionSource()
              Button(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onPrevious()
                },
                enabled = !isFinishing,
                interactionSource = prevInteraction,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.surfaceVariant,
                  contentColor = eqColors.textPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                modifier = Modifier
                  .weight(0.35f)
                  .height(54.dp)
                  .bouncyScale(prevInteraction)
                  .testTag("btn_previous_question")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Anterior",
                  modifier = Modifier.size(20.dp)
                )
              }
            }

            val nextInteraction = rememberBounceInteractionSource()
            val nextEnabled = hasAnswer && !isFinishing
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (isLastStep) {
                  if (animScale <= 0f) onNext() else isFinishing = true
                } else {
                  onNext()
                }
              },
              enabled = nextEnabled,
              interactionSource = nextInteraction,
              shape = RoundedCornerShape(18.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = dimensionAccent,
                contentColor = eqColors.onAccentPrimary,
                disabledContainerColor = eqColors.surfaceVariant,
                disabledContentColor = eqColors.textTertiary
              ),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              modifier = Modifier
                .weight(if (safeStep > 0) 0.65f else 1f)
                .height(54.dp)
                .bouncyScale(nextInteraction)
                .testTag("btn_next_question")
            ) {
              AnimatedContent(
                targetState = when {
                  isLastStep && hasAnswer -> 2
                  hasAnswer -> 1
                  else -> 0
                },
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "next_button_label"
              ) { state ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                  when (state) {
                    2 -> {
                      Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = "Ver mi hexágono",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                      )
                    }
                    1 -> {
                      Text(
                        text = "Siguiente",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Siguiente",
                        modifier = Modifier.size(20.dp)
                      )
                    }
                    else -> {
                      Text(
                        text = "Elige una respuesta",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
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
  }
}

// ---------------------------------------------------------------------------
// Estilos de respuesta
// ---------------------------------------------------------------------------

@Composable
private fun RecognitionOptions(
  options: List<AnswerOption>,
  selectedScore: Int?,
  accent: Color,
  enabled: Boolean,
  onSelect: (Int) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    options.forEach { option ->
      val selected = option.score == selectedScore
      val shape = RoundedCornerShape(16.dp)
      val background by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.13f) else eqColors.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "recognition_bg_${option.score}"
      )
      val borderColor by animateColorAsState(
        targetValue = if (selected) accent else eqColors.hairlineBorder,
        animationSpec = tween(220),
        label = "recognition_border_${option.score}"
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(shape)
          .background(background)
          .border(1.dp, borderColor, shape)
          .bouncyClick(scaleDown = 0.98f) { if (enabled) onSelect(option.score) }
          .padding(horizontal = 16.dp, vertical = 15.dp)
          .testTag("answer_option_${option.score}"),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = option.label,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
          ),
          color = if (selected) accent else eqColors.textPrimary,
          modifier = Modifier.weight(1f)
        )
        SelectionMark(selected = selected, accent = accent)
      }
    }
  }
}

@Composable
private fun FrequencyOptions(
  options: List<AnswerOption>,
  selectedScore: Int?,
  accent: Color,
  enabled: Boolean,
  onSelect: (Int) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    options.forEach { option ->
      val selected = option.score == selectedScore
      val shape = RoundedCornerShape(16.dp)
      val background by animateColorAsState(
        targetValue = if (selected) accent else eqColors.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "frequency_bg_${option.score}"
      )

      Column(
        modifier = Modifier
          .weight(1f)
          .height(78.dp)
          .clip(shape)
          .background(background)
          .border(1.dp, if (selected) accent else eqColors.hairlineBorder, shape)
          .bouncyClick(scaleDown = 0.96f) { if (enabled) onSelect(option.score) }
          .padding(horizontal = 4.dp, vertical = 10.dp)
          .testTag("answer_option_${option.score}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Text(
          text = option.label,
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp
          ),
          color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary,
          maxLines = 2
        )
      }
    }
  }
}

@Composable
private fun ScenarioOptions(
  options: List<AnswerOption>,
  selectedScore: Int?,
  accent: Color,
  enabled: Boolean,
  onSelect: (Int) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    options.chunked(2).forEach { rowOptions ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        rowOptions.forEach { option ->
          ScenarioCard(
            option = option,
            selected = option.score == selectedScore,
            accent = accent,
            enabled = enabled,
            onSelect = onSelect,
            modifier = Modifier.weight(1f)
          )
        }
        if (rowOptions.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun ScenarioCard(
  option: AnswerOption,
  selected: Boolean,
  accent: Color,
  enabled: Boolean,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val shape = RoundedCornerShape(18.dp)
  val background by animateColorAsState(
    targetValue = if (selected) accent.copy(alpha = 0.13f) else eqColors.surfaceVariant.copy(alpha = 0.55f),
    animationSpec = tween(220),
    label = "scenario_bg_${option.score}"
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) accent else eqColors.hairlineBorder,
    animationSpec = tween(220),
    label = "scenario_border_${option.score}"
  )

  Column(
    modifier = modifier
      .heightIn(min = 106.dp)
      .clip(shape)
      .background(background)
      .border(1.dp, borderColor, shape)
      .bouncyClick(scaleDown = 0.97f) { if (enabled) onSelect(option.score) }
      .padding(14.dp)
      .testTag("answer_option_${option.score}"),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    SelectionMark(selected = selected, accent = accent)
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = option.label,
      style = MaterialTheme.typography.bodyMedium.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        lineHeight = 19.sp
      ),
      color = if (selected) accent else eqColors.textPrimary
    )
  }
}

@Composable
private fun SelectionMark(selected: Boolean, accent: Color) {
  val eqColors = MaterialTheme.equilibrioColors
  val scale by animateFloatAsState(
    targetValue = if (selected) 1f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "selection_mark_scale"
  )

  Box(
    modifier = Modifier
      .size(24.dp)
      .clip(CircleShape)
      .background(if (selected) accent else Color.Transparent)
      .border(1.5.dp, if (selected) accent else eqColors.border, CircleShape),
    contentAlignment = Alignment.Center
  ) {
    if (scale > 0.05f) {
      Icon(
        imageVector = Icons.Default.Check,
        contentDescription = null,
        tint = eqColors.onAccentPrimary,
        modifier = Modifier
          .size(14.dp)
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
          }
      )
    }
  }
}
