package com.equilibrio.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.ui.components.CompactHexagonProgress
import com.equilibrio.ui.components.RatingSelector
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors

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
  val dimensionAccent = eqColors.dimensionColor(safeStep)
  val currentScore = scores[safeStep] ?: 7
  val totalSteps = dimensions.size
  val isLastStep = safeStep == totalSteps - 1

  val progress = (currentStep + 1f) / totalSteps
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "progress_bar"
  )

  val scrollState = rememberScrollState()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp, vertical = 12.dp)
  ) {
    // Top Bar: Title & Compact Hexagon on Top Right
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Equilibrio",
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Pregunta ${currentStep + 1} de $totalSteps · ${dimension.title}",
          style = MaterialTheme.typography.titleMedium,
          color = eqColors.textSecondary
        )
      }

      // Live Compact Hexagon in Top-Right Corner
      CompactHexagonProgress(
        scores = scores,
        currentQuestionIndex = currentStep,
        sizeDp = 68.dp,
        modifier = Modifier.testTag("compact_hexagon_preview")
      )
    }

    // Smooth Progress Bar
    LinearProgressIndicator(
      progress = { animatedProgress },
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(CircleShape),
      color = eqColors.accentPrimary,
      trackColor = eqColors.surfaceVariant,
      strokeCap = StrokeCap.Round
    )

    Spacer(modifier = Modifier.height(16.dp))

    // Main Question Card (Surface is stable, content transitions smoothly without flickering)
    Surface(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(scrollState),
      shape = RoundedCornerShape(26.dp),
      color = eqColors.surfaceCard
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          // Dimension Category Pill
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(dimensionAccent.copy(alpha = 0.12f))
              .padding(horizontal = 12.dp, vertical = 6.dp)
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

          Spacer(modifier = Modifier.height(16.dp))

          // Animated Question Text without layout blinking
          AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
              fadeIn(androidx.compose.animation.core.tween(220)) togetherWith
                  fadeOut(androidx.compose.animation.core.tween(180))
            },
            label = "question_text_fade"
          ) { stepIndex ->
            val curDim = dimensions.getOrElse(stepIndex.coerceIn(0, dimensions.lastIndex)) { dimensions.first() }
            Column {
              Text(
                text = curDim.question,
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  lineHeight = 28.sp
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

          Spacer(modifier = Modifier.height(24.dp))

          // Rating Selector (1 to 10)
          RatingSelector(
            currentScore = currentScore,
            accentColor = dimensionAccent,
            onScoreSelected = { newScore ->
              onScoreSelected(currentStep, newScore)
            }
          )

          Spacer(modifier = Modifier.height(20.dp))

              // Extreme Reference Labels (1 vs 10)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(eqColors.surfaceVariant)
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "1 · Nivel Bajo",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.textSecondary
                  )
                  Text(
                    text = dimension.minLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = eqColors.textTertiary
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.End
                ) {
                  Text(
                    text = "10 · Nivel Pleno",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = dimensionAccent
                  )
                  Text(
                    text = dimension.maxLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = eqColors.textTertiary
                  )
                }
              }
            }
          }
        }

    Spacer(modifier = Modifier.height(14.dp))

    // Step dots indicator
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically
    ) {
      dimensions.forEachIndexed { idx, _ ->
        val isCompleted = scores.containsKey(idx)
        val isCurrent = idx == currentStep

        Box(
          modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(if (isCurrent) 10.dp else 7.dp)
            .clip(CircleShape)
            .background(
              when {
                isCurrent -> eqColors.accentPrimary
                isCompleted -> eqColors.dimensionColor(idx)
                else -> eqColors.border
              }
            )
            .bouncyClick { onJumpToStep(idx) }
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Navigation Action Buttons
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (currentStep > 0) {
        val prevInteraction = rememberBounceInteractionSource()
        Button(
          onClick = onPrevious,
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
        onClick = onNext,
        interactionSource = nextInteraction,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.accentPrimary,
          contentColor = eqColors.onAccentPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier
          .weight(if (currentStep > 0) 0.65f else 1f)
          .height(54.dp)
          .bouncyScale(nextInteraction)
          .testTag("btn_next_question")
      ) {
        if (isLastStep) {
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
