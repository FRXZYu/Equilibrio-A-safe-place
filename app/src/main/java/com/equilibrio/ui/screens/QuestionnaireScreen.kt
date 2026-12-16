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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.CompactHexagonProgress
import com.equilibrio.ui.components.RatingSelector
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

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
  val currentScore = scores[safeStep] ?: 7
  val totalSteps = dimensions.size
  val isLastStep = safeStep == totalSteps - 1
  val haptic = LocalHapticFeedback.current
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val hazeState = rememberHazeState()

  val dimensionAccent by animateColorAsState(
    targetValue = eqColors.dimensionColor(safeStep),
    animationSpec = tween(420),
    label = "dimension_accent"
  )

  val progress by animateFloatAsState(
    targetValue = (safeStep + 1f) / totalSteps,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "progress_bar"
  )

  val scrollState = rememberScrollState()

  val blurStyle = HazeStyle(
    backgroundColor = eqColors.surfaceCard.copy(alpha = 0.62f),
    tint = HazeTint(dimensionAccent.copy(alpha = 0.05f)),
    blurRadius = 26.dp
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
  ) {
    // Fondo decorativo: orbes suaves del color de la dimensión (fuente del blur nativo)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = hazeState) else Modifier)
    ) {
      Box(
        modifier = Modifier
          .size(340.dp)
          .offset(x = 190.dp, y = (-110).dp)
          .background(
            Brush.radialGradient(
              colors = listOf(dimensionAccent.copy(alpha = 0.30f), Color.Transparent)
            ),
            CircleShape
          )
      )
      Box(
        modifier = Modifier
          .size(300.dp)
          .offset(x = (-120).dp, y = 420.dp)
          .background(
            Brush.radialGradient(
              colors = listOf(eqColors.secondaryAccent.copy(alpha = 0.16f), Color.Transparent)
            ),
            CircleShape
          )
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
      // Barra superior: título + hexágono en vivo arriba a la derecha
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 14.dp),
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
          Spacer(modifier = Modifier.height(4.dp))
          AnimatedContent(
            targetState = safeStep,
            transitionSpec = {
              (fadeIn(tween(220)) togetherWith fadeOut(tween(140)))
            },
            label = "question_subtitle"
          ) { step ->
            val dim = dimensions.getOrElse(step.coerceIn(0, dimensions.lastIndex)) { dimensions.first() }
            Text(
              text = "Pregunta ${step + 1} de $totalSteps · ${dim.title}",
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

      // Progreso segmentado animado y navegable
      Row(
        modifier = Modifier.fillMaxWidth(),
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
              .height(6.dp)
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

      Spacer(modifier = Modifier.height(16.dp))

      // Tarjeta principal con blur nativo (haze) en Android 12+
      val cardShape = RoundedCornerShape(28.dp)
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .clip(cardShape)
          .then(
            if (supportsNativeBlur) {
              Modifier.hazeEffect(state = hazeState, style = blurStyle)
            } else {
              Modifier.background(eqColors.surfaceCard)
            }
          )
          .border(0.8.dp, eqColors.hairlineBorder, cardShape)
          .verticalScroll(scrollState)
          .padding(24.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Píldora de dimensión
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(dimensionAccent.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
              Icon(
                imageVector = dimension.icon,
                contentDescription = null,
                tint = dimensionAccent,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = dimension.title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                ),
                color = dimensionAccent
              )
            }

            Text(
              text = "%02d".format(safeStep + 1) + " / %02d".format(totalSteps),
              style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = EditorialSerif,
                fontWeight = FontWeight.SemiBold
              ),
              color = eqColors.textTertiary
            )
          }

          Spacer(modifier = Modifier.height(20.dp))

          // Pregunta con transición direccional según el paso
          AnimatedContent(
            targetState = safeStep,
            transitionSpec = {
              val direction = if (targetState > initialState) 1 else -1
              (slideInHorizontally(tween(280)) { it / 3 * direction } + fadeIn(tween(220))) togetherWith
                (slideOutHorizontally(tween(220)) { -it / 4 * direction } + fadeOut(tween(160)))
            },
            label = "question_content"
          ) { stepIndex ->
            val curDim = dimensions.getOrElse(stepIndex.coerceIn(0, dimensions.lastIndex)) { dimensions.first() }
            Column {
              Text(
                text = curDim.question,
                style = MaterialTheme.typography.headlineSmall.copy(
                  fontFamily = EditorialSerif,
                  fontWeight = FontWeight.SemiBold,
                  lineHeight = 32.sp
                ),
                color = eqColors.textPrimary,
                modifier = Modifier.testTag("question_text")
              )

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = curDim.description,
                style = MaterialTheme.typography.bodyLarge,
                color = eqColors.textSecondary
              )
            }
          }

          Spacer(modifier = Modifier.height(26.dp))

          RatingSelector(
            currentScore = currentScore,
            accentColor = dimensionAccent,
            onScoreSelected = { newScore ->
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onScoreSelected(safeStep, newScore)
            }
          )

          Spacer(modifier = Modifier.height(20.dp))

          // Referencias extremas 1 vs 10
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(eqColors.surfaceVariant.copy(alpha = 0.7f))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "01 · Nivel bajo",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textSecondary
              )
              Text(
                text = dimension.minLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = eqColors.textTertiary
              )
            }
            Box(
              modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(eqColors.border)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.End
            ) {
              Text(
                text = "10 · Nivel pleno",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = dimensionAccent
              )
              Text(
                text = dimension.maxLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = eqColors.textTertiary,
                textAlign = TextAlign.End
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Acciones
      Row(
        modifier = Modifier.fillMaxWidth(),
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
            interactionSource = prevInteraction,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = eqColors.surfaceCard,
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
            Spacer(modifier = Modifier.width(4.dp))
            Text("Atrás", style = MaterialTheme.typography.labelLarge)
          }
        }

        val nextInteraction = rememberBounceInteractionSource()
        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onNext()
          },
          interactionSource = nextInteraction,
          shape = RoundedCornerShape(18.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = dimensionAccent,
            contentColor = eqColors.onAccentPrimary
          ),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          modifier = Modifier
            .weight(if (safeStep > 0) 0.65f else 1f)
            .height(54.dp)
            .bouncyScale(nextInteraction)
            .testTag("btn_next_question")
        ) {
          AnimatedContent(
            targetState = isLastStep,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "next_button_label"
          ) { last ->
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (last) {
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
              } else {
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
            }
          }
        }
      }
    }
  }
}
