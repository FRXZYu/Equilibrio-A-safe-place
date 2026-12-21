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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import com.equilibrio.R
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.AmbientLights
import com.equilibrio.ui.components.CompactHexagonProgress
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.EquilibrioColors
import com.equilibrio.ui.theme.EquilibrioShapes
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.delay

private enum class AnswerStyle { RECOGNITION, FREQUENCY, SCENARIO }

private data class AnswerOption(
  @StringRes val labelRes: Int,
  val score: Int,
  val icon: ImageVector? = null
)

private data class QuestionSpec(
  val style: AnswerStyle,
  @StringRes val promptRes: Int,
  @StringRes val phraseRes: Int? = null,
  val options: List<AnswerOption>
)

private val recognitionScale = listOf(
  AnswerOption(R.string.q_option_none, 1, Icons.Outlined.SentimentVeryDissatisfied),
  AnswerOption(R.string.q_option_little, 4, Icons.Outlined.SentimentDissatisfied),
  AnswerOption(R.string.q_option_quite, 7, Icons.Outlined.SentimentSatisfied),
  AnswerOption(R.string.q_option_totally, 10, Icons.Outlined.SentimentVerySatisfied)
)

private val frequencyScale = listOf(
  AnswerOption(R.string.q_freq_never, 1, Icons.Outlined.EventBusy),
  AnswerOption(R.string.q_freq_sometimes, 4, Icons.Outlined.EventRepeat),
  AnswerOption(R.string.q_freq_almost_always, 7, Icons.Outlined.EventAvailable),
  AnswerOption(R.string.q_freq_always, 10, Icons.Outlined.CheckCircle)
)

private val questionSpecs: Map<Int, QuestionSpec> = mapOf(
  0 to QuestionSpec(
    style = AnswerStyle.RECOGNITION,
    promptRes = R.string.q_prompt_phrase,
    phraseRes = R.string.q_phrase_self,
    options = recognitionScale
  ),
  1 to QuestionSpec(
    style = AnswerStyle.FREQUENCY,
    promptRes = R.string.q_prompt_exercise,
    options = frequencyScale
  ),
  2 to QuestionSpec(
    style = AnswerStyle.SCENARIO,
    promptRes = R.string.q_prompt_sleep,
    options = listOf(
      AnswerOption(R.string.q_sleep_1, 9, Icons.Outlined.DarkMode),
      AnswerOption(R.string.q_sleep_2, 6, Icons.Outlined.NightsStay),
      AnswerOption(R.string.q_sleep_3, 3, Icons.Outlined.Psychology),
      AnswerOption(R.string.q_sleep_4, 1, Icons.Outlined.CloudOff)
    )
  ),
  3 to QuestionSpec(
    style = AnswerStyle.RECOGNITION,
    promptRes = R.string.q_prompt_phrase,
    phraseRes = R.string.q_phrase_others,
    options = recognitionScale
  ),
  4 to QuestionSpec(
    style = AnswerStyle.SCENARIO,
    promptRes = R.string.q_prompt_hobbies,
    options = listOf(
      AnswerOption(R.string.q_hobby_1, 9, Icons.Outlined.Celebration),
      AnswerOption(R.string.q_hobby_2, 6, Icons.Outlined.Schedule),
      AnswerOption(R.string.q_hobby_3, 3, Icons.Outlined.HourglassEmpty),
      AnswerOption(R.string.q_hobby_4, 1, Icons.Outlined.Block)
    )
  ),
  5 to QuestionSpec(
    style = AnswerStyle.FREQUENCY,
    promptRes = R.string.q_prompt_excellence,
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
  var lightPulse by remember { mutableStateOf(0) }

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

  fun select(score: Int) {
    if (isFinishing) return
    lightPulse += 1
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    onScoreSelected(safeStep, score)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
  ) {
    // Luces a pantalla completa, sin recorte, siempre en composición.
    AmbientLights(
      palette = dimensionPalette(eqColors, safeStep),
      constellationSeed = safeStep,
      pulse = lightPulse,
      converged = isFinishing,
      modifier = Modifier
        .fillMaxSize()
        .then(
          if (supportsNativeBlur) {
            Modifier.blur(30.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
          } else {
            Modifier
          }
        )
    )

    // Velo mínimo: solo oscurece el pie para que la barra de acciones se lea.
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0f to Color.Transparent,
            0.62f to Color.Transparent,
            1f to eqColors.canvasBackground.copy(alpha = 0.88f)
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
    ) {
      QuestionnaireTopBar(
        canGoBack = safeStep > 0,
        onBack = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onPrevious()
        }
      )

      Spacer(modifier = Modifier.height(8.dp))

      // Contenido de la pregunta: una sola pantalla, transición con caída y rebote.
      Box(modifier = Modifier.weight(1f)) {
        AnimatedContent(
          targetState = safeStep,
          transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (
              slideInHorizontally(
                animationSpec = spring(
                  dampingRatio = 0.62f,
                  stiffness = Spring.StiffnessMediumLow
                )
              ) { fullWidth -> fullWidth * direction } +
                slideInVertically(
                  animationSpec = spring(
                    dampingRatio = 0.6f,
                    stiffness = Spring.StiffnessMediumLow
                  )
                ) { height -> -height / 8 } +
                fadeIn(tween(220))
              ) togetherWith (
              slideOutHorizontally(tween(200)) { fullWidth -> -fullWidth / 4 * direction } +
                fadeOut(tween(140))
              )
          },
          label = "question_content"
        ) { stepIndex ->
          val curSpec = questionSpecs[stepIndex] ?: questionSpecs.getValue(0)
          val curSelected = scores[stepIndex]
          val curAccent = eqColors.dimensionColor(stepIndex)

          Column(
            modifier = Modifier
              .fillMaxSize()
          ) {
            Spacer(modifier = Modifier.height(4.dp))

            if (curSpec.phraseRes != null) {
              QuoteBlock(
                phrase = stringResource(curSpec.phraseRes),
                accent = curAccent,
                title = stringResource(curSpec.promptRes)
              )
            } else {
              Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                  text = stringResource(curSpec.promptRes),
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 38.sp
                  ),
                  color = eqColors.textPrimary,
                  modifier = Modifier.testTag("question_text")
                )
                Spacer(modifier = Modifier.height(8.dp))
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
            }

            Spacer(modifier = Modifier.height(8.dp))
          }
        }
      }

      // Barra de acciones
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp),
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
            shape = EquilibrioShapes.pill,
            colors = ButtonDefaults.buttonColors(
              containerColor = eqColors.surfaceCard.copy(alpha = 0.7f),
              contentColor = eqColors.textPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            modifier = Modifier
              .weight(0.36f)
              .height(52.dp)
              .bouncyScale(prevInteraction)
              .testTag("btn_previous_question")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Anterior",
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.q_back), style = MaterialTheme.typography.labelLarge)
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
          shape = EquilibrioShapes.pill,
          colors = ButtonDefaults.buttonColors(
            containerColor = dimensionAccent,
            contentColor = eqColors.onAccentPrimary,
            disabledContainerColor = eqColors.surfaceVariant,
            disabledContentColor = eqColors.textTertiary
          ),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          modifier = Modifier
            .weight(if (safeStep > 0) 0.64f else 1f)
            .height(52.dp)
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
                  Text(
                    text = stringResource(R.string.q_see_hexagon),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                }
                1 -> {
                  Text(
                    text = stringResource(R.string.q_next),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.q_next),
                    modifier = Modifier.size(18.dp)
                  )
                }
                else -> {
                  Text(
                    text = stringResource(R.string.q_choose_answer),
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

// ---------------------------------------------------------------------------
// Cabecera
// ---------------------------------------------------------------------------

@Composable
private fun QuestionnaireTopBar(
  canGoBack: Boolean,
  onBack: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(44.dp),
    contentAlignment = Alignment.Center
  ) {
    if (canGoBack) {
      Surface(
        onClick = onBack,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = Modifier
          .align(Alignment.CenterStart)
          .size(38.dp)
          .testTag("btn_questionnaire_back")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.q_back),
            tint = eqColors.textTertiary,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Tarjeta de cita
// ---------------------------------------------------------------------------

@Composable
private fun QuoteBlock(
  title: String,
  phrase: String,
  accent: Color
) {
  val eqColors = MaterialTheme.equilibrioColors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
      ),
      color = eqColors.textSecondary
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text(
      text = "“$phrase”",
      style = MaterialTheme.typography.headlineSmall.copy(
        fontFamily = EditorialSerif,
        fontWeight = FontWeight.Medium,
        fontStyle = FontStyle.Italic,
        lineHeight = 34.sp
      ),
      color = eqColors.textPrimary,
      textAlign = TextAlign.Center,
      modifier = Modifier.testTag("question_text")
    )

    Spacer(modifier = Modifier.height(18.dp))

    Box(
      modifier = Modifier
        .width(72.dp)
        .height(1.dp)
        .background(accent.copy(alpha = 0.5f))
    )
  }
}

// ---------------------------------------------------------------------------
// Entrada escalonada de respuestas
// ---------------------------------------------------------------------------

@Composable
private fun StaggeredAnswer(
  index: Int,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  var appeared by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    delay((index * 45).toLong())
    appeared = true
  }
  val progress by animateFloatAsState(
    targetValue = if (appeared) 1f else 0f,
    animationSpec = spring(
      dampingRatio = 0.62f,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "answer_entrance_$index"
  )

  Box(
    modifier = modifier.graphicsLayer {
      translationX = (1f - progress) * 90.dp.toPx()
      alpha = progress.coerceIn(0f, 1f)
    }
  ) {
    content()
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
  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    options.forEachIndexed { index, option ->
      StaggeredAnswer(index, modifier = Modifier.weight(1f).fillMaxWidth()) {
        val selected = option.score == selectedScore
        val shape = EquilibrioShapes.option
        val background by animateColorAsState(
          targetValue = if (selected) accent.copy(alpha = 0.14f) else eqColors.surfaceCard.copy(alpha = 0.5f),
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
            .fillMaxSize()
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .bouncyClick(scaleDown = 0.98f) { if (enabled) onSelect(option.score) }
            .padding(horizontal = 16.dp, vertical = 19.dp)
            .testTag("answer_option_${option.score}"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val iconScale by animateFloatAsState(
              targetValue = if (selected) 1.14f else 1f,
              animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
              ),
              label = "option_icon_scale_${option.score}"
            )
            Icon(
              imageVector = option.icon ?: Icons.Outlined.RadioButtonUnchecked,
              contentDescription = null,
              tint = if (selected) accent else eqColors.textSecondary,
              modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                  scaleX = iconScale
                  scaleY = iconScale
                }
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = stringResource(option.labelRes),
            style = MaterialTheme.typography.titleLarge.copy(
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
  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    options.chunked(2).forEachIndexed { rowIndex, rowOptions ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        rowOptions.forEachIndexed { colIndex, option ->
          StaggeredAnswer(rowIndex * 2 + colIndex, modifier = Modifier.weight(1f).fillMaxHeight()) {
            val selected = option.score == selectedScore
            val shape = EquilibrioShapes.optionLarge
            val background by animateColorAsState(
              targetValue = if (selected) accent else eqColors.surfaceCard.copy(alpha = 0.5f),
              animationSpec = tween(220),
              label = "frequency_bg_${option.score}"
            )

            Column(
              modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(background)
                .border(1.dp, if (selected) accent else eqColors.hairlineBorder, shape)
                .bouncyClick(scaleDown = 0.96f) { if (enabled) onSelect(option.score) }
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .testTag("answer_option_${option.score}"),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = option.icon ?: Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) eqColors.onAccentPrimary else accent,
                modifier = Modifier.size(26.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = stringResource(option.labelRes),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  textAlign = TextAlign.Center
                ),
                color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary,
                maxLines = 2
              )
            }
          }
        }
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
  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    options.chunked(2).forEachIndexed { rowIndex, rowOptions ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        rowOptions.forEachIndexed { colIndex, option ->
          StaggeredAnswer(rowIndex * 2 + colIndex, modifier = Modifier.weight(1f).fillMaxHeight()) {
            ScenarioCard(
              option = option,
              selected = option.score == selectedScore,
              accent = accent,
              enabled = enabled,
              onSelect = onSelect,
              modifier = Modifier.fillMaxSize()
            )
          }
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
  val shape = EquilibrioShapes.optionLarge
  val background by animateColorAsState(
    targetValue = if (selected) accent.copy(alpha = 0.14f) else eqColors.surfaceCard.copy(alpha = 0.5f),
    animationSpec = tween(220),
    label = "scenario_bg_${option.score}"
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) accent else eqColors.hairlineBorder,
    animationSpec = tween(220),
    label = "scenario_border_${option.score}"
  )

  Box(
    modifier = modifier
      .heightIn(min = 150.dp)
      .clip(shape)
      .background(background)
      .border(1.dp, borderColor, shape)
      .bouncyClick(scaleDown = 0.97f) { if (enabled) onSelect(option.score) }
      .padding(16.dp)
      .testTag("answer_option_${option.score}")
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (option.icon != null) {
        Icon(
          imageVector = option.icon,
          contentDescription = null,
          tint = if (selected) accent else eqColors.textSecondary,
          modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
      }
      Text(
        text = stringResource(option.labelRes),
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
          lineHeight = 21.sp
        ),
        color = if (selected) accent else eqColors.textPrimary,
        textAlign = TextAlign.Center
      )
    }
    Box(modifier = Modifier.align(Alignment.TopEnd)) {
      SelectionMark(selected = selected, accent = accent)
    }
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
