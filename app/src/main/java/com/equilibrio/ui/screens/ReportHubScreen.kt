package com.equilibrio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.DimensionDiagnostic
import com.equilibrio.model.ReportFilter
import com.equilibrio.ui.components.AmbientLights
import com.equilibrio.ui.components.ExpandedHexagonRadarChart
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.delay

/**
 * Hub del informe: una sola pantalla con el hexágono como protagonista,
 * resumen por opciones y detalle bajo demanda.
 */
@Composable
fun ReportHubScreen(
  report: AssessmentReport,
  selectedDimensionIndex: Int?,
  filter: ReportFilter,
  onDimensionSelect: (Int) -> Unit,
  onFilterChange: (ReportFilter) -> Unit,
  onContinue: () -> Unit,
  isProfileCompleted: Boolean = false,
  playReveal: Boolean = false,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  val scrollState = rememberScrollState()

  var revealStarted by remember { mutableStateOf(!playReveal) }
  var frontPulse by remember { mutableStateOf(0) }
  LaunchedEffect(playReveal) {
    if (playReveal) {
      delay(700)
      revealStarted = true
    }
  }
  LaunchedEffect(playReveal, revealStarted) {
    while (playReveal && !revealStarted) {
      delay(380)
      frontPulse += 1
    }
  }
  val reveal by animateFloatAsState(
    targetValue = if (revealStarted) 1f else 0f,
    animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessLow),
    label = "report_reveal"
  )

  var areaPagerIndex by remember { mutableIntStateOf(0) }
  var areaSlideDirection by remember { mutableIntStateOf(1) }
  var activeSubTab by remember { mutableStateOf(DiagnosticDetailSubTab.SUMMARY) }
  var patternPagerIndex by remember { mutableIntStateOf(0) }
  var patternSlideDirection by remember { mutableIntStateOf(1) }

  var entered by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { entered = true }

  val filteredDiagnostics = remember(report.diagnostics, filter) {
    when (filter) {
      ReportFilter.ALL -> report.diagnostics
      ReportFilter.WEAKNESSES, ReportFilter.TO_NURTURE -> report.diagnostics.filter { it.score <= 6 }
      ReportFilter.STRENGTHS -> report.diagnostics.filter { it.score >= 7 }
    }
  }

  val activeDimensionIndex = selectedDimensionIndex ?: report.lowestDimension.index
  val activeDiagnostic = filteredDiagnostics.firstOrNull { it.dimension.index == activeDimensionIndex }
    ?: report.diagnostics.firstOrNull { it.dimension.index == activeDimensionIndex }
    ?: filteredDiagnostics.firstOrNull()

  LaunchedEffect(selectedDimensionIndex, filteredDiagnostics) {
    if (selectedDimensionIndex != null && filteredDiagnostics.isNotEmpty()) {
      val idx = filteredDiagnostics.indexOfFirst { it.dimension.index == selectedDimensionIndex }
      if (idx >= 0) {
        areaSlideDirection = if (idx >= areaPagerIndex) 1 else -1
        areaPagerIndex = idx
      } else {
        areaPagerIndex = 0
      }
    } else {
      areaPagerIndex = 0
    }
  }

  fun selectDimension(index: Int) {
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    onDimensionSelect(index)
    if (filteredDiagnostics.none { it.dimension.index == index }) {
      onFilterChange(ReportFilter.ALL)
    }
    val idx = filteredDiagnostics.indexOfFirst { it.dimension.index == index }
    if (idx >= 0) {
      areaSlideDirection = if (idx >= areaPagerIndex) 1 else -1
      areaPagerIndex = idx
    }
  }

  val pagerList = filteredDiagnostics.ifEmpty { report.diagnostics }
  val activePosition = pagerList
    .indexOfFirst { it.dimension.index == activeDiagnostic?.dimension?.index }
    .coerceAtLeast(0)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
  ) {
    AmbientLights(
      palette = (0..5).map { eqColors.dimensionColor((activeDimensionIndex + it) % 6) },
      constellationSeed = activeDimensionIndex,
      converged = !revealStarted,
      modifier = Modifier.fillMaxSize()
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp)
        .padding(bottom = 112.dp)
        .graphicsLayer {
          alpha = reveal
          translationY = (1f - reveal) * 48.dp.toPx()
        },
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        ReportHubHeader(
          report = report,
          onContinue = onContinue
        )

        HexagonHero(
          report = report,
          activeDimensionIndex = activeDimensionIndex,
          onDimensionSelect = ::selectDimension
        )

        // Resumen como opciones, no como cuadrícula de cajas
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          report.diagnostics.forEach { diagnostic ->
            DimensionOptionRow(
              diagnostic = diagnostic,
              delta = report.deltas[diagnostic.dimension.index] ?: 0,
              isActive = diagnostic.dimension.index == activeDimensionIndex,
              onClick = { selectDimension(diagnostic.dimension.index) }
            )
          }
        }

        if (activeDiagnostic != null && pagerList.isNotEmpty()) {
          InPlaceDiagnosticExplorerCard(
            diagnostic = activeDiagnostic,
            positionIndex = activePosition.coerceIn(0, pagerList.lastIndex),
            totalCount = pagerList.size,
            slideDirection = areaSlideDirection,
            activeSubTab = activeSubTab,
            onSelectSubTab = { sub ->
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              activeSubTab = sub
            },
            onPrevious = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              areaSlideDirection = -1
              val prev = if (activePosition - 1 < 0) pagerList.lastIndex else activePosition - 1
              areaPagerIndex = prev
              onDimensionSelect(pagerList[prev].dimension.index)
            },
            onNext = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              areaSlideDirection = 1
              val next = (activePosition + 1) % pagerList.size
              areaPagerIndex = next
              onDimensionSelect(pagerList[next].dimension.index)
            }
          )
        }

        if (report.patternInsights.isNotEmpty()) {
          val safePatternIdx = patternPagerIndex.coerceIn(0, report.patternInsights.lastIndex)
          InPlacePatternPagerCard(
            insight = report.patternInsights[safePatternIdx],
            positionIndex = safePatternIdx,
            totalCount = report.patternInsights.size,
            slideDirection = patternSlideDirection,
            onPrevious = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              patternSlideDirection = -1
              patternPagerIndex = if (safePatternIdx - 1 < 0) report.patternInsights.lastIndex else safePatternIdx - 1
            },
            onNext = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              patternSlideDirection = 1
              patternPagerIndex = (safePatternIdx + 1) % report.patternInsights.size
            }
          )
        }

        // Frase del día, sin caja
        AnimatedVisibility(
          visible = entered,
          enter = fadeIn(tween(500)) + slideInVertically(tween(500, easing = FastOutSlowInEasing)) { it / 8 }
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "“${report.wisdomQuote}”",
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = EditorialSerif,
                fontStyle = FontStyle.Italic,
                lineHeight = 26.sp
              ),
              color = eqColors.textSecondary,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "— ${report.wisdomAuthor}",
              style = MaterialTheme.typography.labelSmall,
              color = eqColors.textTertiary
            )
          }
        }
      }
    }

    // CTA fijo
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .graphicsLayer { alpha = reveal }
        .background(
          Brush.verticalGradient(
            listOf(
              Color.Transparent,
              eqColors.canvasBackground.copy(alpha = 0.94f),
              eqColors.canvasBackground
            )
          )
        )
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
      val continueInteraction = rememberBounceInteractionSource()
      Button(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onContinue()
        },
        interactionSource = continueInteraction,
        shape = RoundedCornerShape(18.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.accentPrimary,
          contentColor = eqColors.onAccentPrimary
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .bouncyScale(continueInteraction, scaleDown = 0.96f)
          .testTag("btn_continue_footer")
      ) {
        Text(
          text = if (isProfileCompleted) "Volver a Hoy" else "Ir a mis misiones",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
          )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
      }
    }

    // Revelado: el hexágono central se asienta en el hub con rebote.
    if (playReveal && reveal < 0.999f) {
      Box(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              alpha = (1f - reveal).coerceIn(0f, 1f)
              translationY = -reveal * 160.dp.toPx()
              val s = 1f - reveal * 0.18f
              scaleX = s
              scaleY = s
            },
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ExpandedHexagonRadarChart(
              scores = report.scores,
              previousScores = null,
              selectedDimensionIndex = null,
              onDimensionSelect = {},
              modifier = Modifier.fillMaxWidth(0.82f)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
              text = "Preparando tu hexágono",
              style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = EditorialSerif,
                fontWeight = FontWeight.Bold
              ),
              color = eqColors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Armando tus misiones de hoy...",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary
            )
          }
        }

        // Luces por delante: velan el hexágono moviéndose y se apagan antes que él.
        AmbientLights(
          palette = (0..5).map { eqColors.dimensionColor((activeDimensionIndex + it) % 6) },
          constellationSeed = activeDimensionIndex,
          pulse = frontPulse,
          converged = true,
          fade = { (1f - reveal * 1.2f).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxSize()
        )
      }
    }
  }
}

@Composable
private fun ReportHubHeader(
  report: AssessmentReport,
  onContinue: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Equilibrio",
        style = MaterialTheme.typography.headlineMedium.copy(
          fontFamily = EditorialSerif,
          fontWeight = FontWeight.Bold
        ),
        color = eqColors.textPrimary
      )
      Text(
        text = "${report.harmonyPercentage}% armonía · ${report.archetypeTitle}",
        style = MaterialTheme.typography.bodySmall,
        color = eqColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun HexagonHero(
  report: AssessmentReport,
  activeDimensionIndex: Int,
  onDimensionSelect: (Int) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val aura by animateColorAsState(
    targetValue = eqColors.dimensionColor(activeDimensionIndex),
    animationSpec = tween(500),
    label = "hexagon_aura"
  )

  Box(
    modifier = Modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .matchParentSize()
        .background(
          Brush.radialGradient(
            colors = listOf(aura.copy(alpha = 0.20f), Color.Transparent)
          )
        )
    )
    ExpandedHexagonRadarChart(
      scores = report.scores,
      previousScores = null,
      selectedDimensionIndex = activeDimensionIndex,
      onDimensionSelect = onDimensionSelect,
      showDimensionChips = false,
      modifier = Modifier.fillMaxWidth(0.95f)
    )
  }
}

@Composable
private fun DimensionOptionRow(
  diagnostic: DimensionDiagnostic,
  delta: Int,
  isActive: Boolean,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val accent = eqColors.dimensionColor(diagnostic.dimension.index)
  val background by animateColorAsState(
    targetValue = if (isActive) accent.copy(alpha = 0.12f) else Color.Transparent,
    animationSpec = tween(240),
    label = "dimension_row_bg_${diagnostic.dimension.index}"
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(background)
      .bouncyClick(scaleDown = 0.98f) { onClick() }
      .padding(horizontal = 10.dp, vertical = 10.dp)
      .testTag("report_dimension_row_${diagnostic.dimension.index}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(accent)
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = diagnostic.dimension.title,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      color = eqColors.textPrimary,
      modifier = Modifier.weight(1f)
    )
    Text(
      text = "${diagnostic.score}",
      style = MaterialTheme.typography.titleMedium.copy(
        fontFamily = EditorialSerif,
        fontWeight = FontWeight.Bold
      ),
      color = accent
    )
    if (delta != 0) {
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (delta > 0) "+$delta" else "$delta",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (delta > 0) eqColors.successText else eqColors.alertText
      )
    } else {
      Spacer(modifier = Modifier.width(18.dp))
    }
    Icon(
      imageVector = Icons.AutoMirrored.Filled.ArrowForward,
      contentDescription = null,
      tint = eqColors.textTertiary,
      modifier = Modifier
        .padding(start = 4.dp)
        .size(15.dp)
    )
  }
}
