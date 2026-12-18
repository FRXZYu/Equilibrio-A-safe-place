package com.equilibrio.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.DimensionDiagnostic
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.PatternInsight
import com.equilibrio.model.ReportFilter
import com.equilibrio.ui.components.ExpandedHexagonRadarChart
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors

private enum class ReportDeckTab(val label: String) {
  PROFILE("Perfil"),
  AREAS("Áreas"),
  PATTERNS("Patrones")
}

internal enum class DiagnosticDetailSubTab(val label: String) {
  SUMMARY("Diagnóstico"),
  BLIND_SPOTS("Puntos ciegos"),
  ACTIONS("Mejora")
}

@Composable
fun ReportScreen(
  report: AssessmentReport,
  selectedDimensionIndex: Int?,
  filter: ReportFilter,
  onDimensionSelect: (Int) -> Unit,
  onFilterChange: (ReportFilter) -> Unit,
  onRetake: () -> Unit,
  onContinue: () -> Unit,
  isProfileCompleted: Boolean = false,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  val scrollState = rememberScrollState()

  var activeDeckTab by remember { mutableStateOf(ReportDeckTab.PROFILE) }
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

  // Sincroniza el paginador cuando cambia la dimensión seleccionada en el hexágono o el filtro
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

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // ==========================================
        // 1. ENCABEZADO MINIMALISTA
        // ==========================================
        ReportCompactHeader(
          report = report,
          isProfileCompleted = isProfileCompleted,
          onRetake = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onRetake()
          },
          onContinue = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onContinue()
          }
        )

        // ==========================================
        // 2. CUADRO GRANDE DEL HEXÁGONO (CON SUPERPONER)
        // ==========================================
        AnimatedVisibility(
          visible = entered,
          enter = fadeIn(tween(320)) + slideInVertically(
            tween(340, easing = FastOutSlowInEasing)
          ) { it / 12 }
        ) {
          Surface(
            shape = RoundedCornerShape(26.dp),
            color = eqColors.surfaceCard,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "TU HEXÁGONO",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                ),
                color = eqColors.textSecondary
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (report.previousScores != null) {
                  "Comparativa con tu evaluación anterior"
                } else {
                  "Toca un área para ver su detalle"
                },
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textTertiary
              )

              Spacer(modifier = Modifier.height(10.dp))

              ExpandedHexagonRadarChart(
                scores = report.scores,
                previousScores = report.previousScores,
                selectedDimensionIndex = selectedDimensionIndex,
                onDimensionSelect = { dimIndex ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onDimensionSelect(dimIndex)
                  // Si la dimensión elegida queda oculta por el filtro, vuelve a Todas
                  if (filteredDiagnostics.none { it.dimension.index == dimIndex }) {
                    onFilterChange(ReportFilter.ALL)
                  }
                  activeDeckTab = ReportDeckTab.AREAS
                }
              )
            }
          }
        }

        // ==========================================
        // 3. RESUMEN INTERACTIVO POR DIMENSIÓN
        // ==========================================
        AnimatedVisibility(
          visible = entered,
          enter = fadeIn(tween(340, delayMillis = 30)) + slideInVertically(
            tween(360, delayMillis = 30, easing = FastOutSlowInEasing)
          ) { it / 14 }
        ) {
          ReportBalanceSnapshot(
            report = report,
            entered = entered,
            selectedDimensionIndex = selectedDimensionIndex,
            onDimensionSelect = { dimIndex ->
              onDimensionSelect(dimIndex)
              if (filteredDiagnostics.none { it.dimension.index == dimIndex }) {
                onFilterChange(ReportFilter.ALL)
              }
              activeDeckTab = ReportDeckTab.AREAS
            }
          )
        }

        // ==========================================
        // 4. PENSAMIENTO GUÍA (CONSERVADO Y PULIDO)
        // ==========================================
        AnimatedVisibility(
          visible = entered,
          enter = fadeIn(tween(360, delayMillis = 60)) + slideInVertically(
            tween(360, delayMillis = 60, easing = FastOutSlowInEasing)
          ) { it / 10 }
        ) {
          WisdomQuoteCard(
            quote = report.wisdomQuote,
            author = report.wisdomAuthor
          )
        }

        // ==========================================
        // 4. PANEL INTERACTIVO POR PESTAÑAS (SIN SCROLL LARGO)
        // ==========================================
        ReportDeckSwitcher(
          activeTab = activeDeckTab,
          areasCount = report.diagnostics.size,
          patternsCount = report.patternInsights.size,
          onSelectTab = { tab ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            activeDeckTab = tab
          }
        )

        AnimatedContent(
          targetState = activeDeckTab,
          transitionSpec = {
            (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
              slideInVertically(tween(240)) { it / 14 }) togetherWith
              (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(160)) { -it / 16 })
          },
          label = "report_deck_tab_content"
        ) { tab ->
          when (tab) {
            ReportDeckTab.PROFILE -> {
              MinimalArchetypeCard(
                report = report,
                onInspectDimension = { dimIndex ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onFilterChange(ReportFilter.ALL)
                  onDimensionSelect(dimIndex)
                  activeDeckTab = ReportDeckTab.AREAS
                }
              )
            }

            ReportDeckTab.AREAS -> {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportAreaFilterRow(
                  filter = filter,
                  weaknessesCount = report.weaknessesCount,
                  strengthsCount = report.strengthsCount,
                  onFilterChange = { newFilter ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    areaPagerIndex = 0
                    onFilterChange(newFilter)
                  }
                )

                if (filteredDiagnostics.isNotEmpty()) {
                  val safeIdx = areaPagerIndex.coerceIn(0, filteredDiagnostics.lastIndex)
                  val currentDiagnostic = filteredDiagnostics[safeIdx]

                  InPlaceDiagnosticExplorerCard(
                    diagnostic = currentDiagnostic,
                    positionIndex = safeIdx,
                    totalCount = filteredDiagnostics.size,
                    slideDirection = areaSlideDirection,
                    activeSubTab = activeSubTab,
                    onSelectSubTab = { sub ->
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      activeSubTab = sub
                    },
                    onPrevious = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      areaSlideDirection = -1
                      val prevIdx = if (safeIdx - 1 < 0) filteredDiagnostics.lastIndex else safeIdx - 1
                      areaPagerIndex = prevIdx
                      onDimensionSelect(filteredDiagnostics[prevIdx].dimension.index)
                    },
                    onNext = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      areaSlideDirection = 1
                      val nextIdx = (safeIdx + 1) % filteredDiagnostics.size
                      areaPagerIndex = nextIdx
                      onDimensionSelect(filteredDiagnostics[nextIdx].dimension.index)
                    }
                  )
                } else {
                  EmptyFilterCard(
                    onResetFilter = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onFilterChange(ReportFilter.ALL)
                    }
                  )
                }
              }
            }

            ReportDeckTab.PATTERNS -> {
              if (report.patternInsights.isNotEmpty()) {
                val safePatternIdx = patternPagerIndex.coerceIn(0, report.patternInsights.lastIndex)
                val insight = report.patternInsights[safePatternIdx]

                InPlacePatternPagerCard(
                  insight = insight,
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
              } else {
                EmptyPatternsMinimalCard()
              }
            }
          }
        }

        // ==========================================
        // 5. ACCIÓN FINAL COMPACTA
        // ==========================================
        val continueFooterInteraction = rememberBounceInteractionSource()
        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onContinue()
          },
          interactionSource = continueFooterInteraction,
          shape = RoundedCornerShape(18.dp),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = eqColors.accentPrimary,
            contentColor = eqColors.onAccentPrimary
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .bouncyScale(continueFooterInteraction, scaleDown = 0.96f)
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

        Text(
          text = "Equilibrio · 6 áreas",
          style = MaterialTheme.typography.labelSmall,
          color = eqColors.textTertiary,
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(bottom = 8.dp)
        )
      }
    }
  }
}

@Composable
private fun ReportCompactHeader(
  report: AssessmentReport,
  isProfileCompleted: Boolean,
  onRetake: () -> Unit,
  onContinue: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val retakeInteraction = rememberBounceInteractionSource()
  val continueInteraction = rememberBounceInteractionSource()

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Tu hexágono",
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.SemiBold,
          fontSize = 20.sp
        ),
        color = eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = if (report.previousScores != null) {
          "Comparativa · ${report.harmonyPercentage}% armonía"
        } else {
          "${report.harmonyPercentage}% armonía · Promedio ${String.format("%.1f", report.averageScore)}/10"
        },
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = eqColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        onClick = onRetake,
        interactionSource = retakeInteraction,
        shape = RoundedCornerShape(12.dp),
        color = eqColors.surfaceCard,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(42.dp)
          .bouncyScale(retakeInteraction, scaleDown = 0.96f)
          .testTag("btn_retake_header")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Repetir evaluación",
            tint = eqColors.textPrimary,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Button(
        onClick = onContinue,
        interactionSource = continueInteraction,
        shape = RoundedCornerShape(12.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.accentPrimary,
          contentColor = eqColors.onAccentPrimary
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
          .height(42.dp)
          .bouncyScale(continueInteraction, scaleDown = 0.96f)
          .testTag("btn_continue_header")
      ) {
        Text(
          text = if (isProfileCompleted) "Panel" else "Continuar",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
      }
    }
  }
}

@Composable
private fun ReportBalanceSnapshot(
  report: AssessmentReport,
  entered: Boolean,
  selectedDimensionIndex: Int?,
  onDimensionSelect: (Int) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current

  Surface(
    shape = RoundedCornerShape(26.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "TU BALANCE EN DETALLE",
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          ),
          color = eqColors.textSecondary,
          modifier = Modifier.weight(1f)
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = eqColors.accentPrimary.copy(alpha = 0.12f)
        ) {
          Text(
            text = "${report.harmonyPercentage}% armonía",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = eqColors.accentText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "Más fuerte: ${report.highestDimension.title} · A cuidar: ${report.lowestDimension.title}",
        style = MaterialTheme.typography.bodySmall,
        color = eqColors.textTertiary
      )

      Spacer(modifier = Modifier.height(12.dp))

      report.diagnostics.forEach { diag ->
        val selected = selectedDimensionIndex == diag.dimension.index
        val accent = eqColors.dimensionColor(diag.dimension.index)
        val progress by animateFloatAsState(
          targetValue = if (entered) (diag.score / 10f).coerceIn(0f, 1f) else 0f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow,
            visibilityThreshold = 0.001f
          ),
          label = "snapshot_bar_${diag.dimension.index}"
        )

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.10f) else Color.Transparent)
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onDimensionSelect(diag.dimension.index)
            }
            .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = diag.dimension.title,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "${diag.score}/10",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = accent
            )
          }
          Spacer(modifier = Modifier.height(5.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(CircleShape)
              .background(eqColors.surfaceVariant)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(accent)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WisdomQuoteCard(quote: String, author: String) {
  val eqColors = MaterialTheme.equilibrioColors
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = eqColors.surfaceCard,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.FormatQuote,
          contentDescription = null,
          tint = eqColors.accentPrimary,
          modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "PARA HOY",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          ),
          color = eqColors.textSecondary
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "“$quote”",
        style = MaterialTheme.typography.bodyMedium.copy(
          fontStyle = FontStyle.Italic,
          fontWeight = FontWeight.Medium,
          lineHeight = 20.sp
        ),
        color = eqColors.textPrimary
      )

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "— $author",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = eqColors.textSecondary,
        modifier = Modifier.align(Alignment.End)
      )
    }
  }
}

@Composable
private fun ReportDeckSwitcher(
  activeTab: ReportDeckTab,
  areasCount: Int,
  patternsCount: Int,
  onSelectTab: (ReportDeckTab) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = eqColors.surfaceVariant,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      ReportDeckTab.entries.forEach { tab ->
        val selected = tab == activeTab
        val interaction = rememberBounceInteractionSource()
        val bg by animateColorAsState(
          targetValue = if (selected) eqColors.surfaceCard else Color.Transparent,
          animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
          label = "report_tab_bg_${tab.name}"
        )
        val label = when (tab) {
          ReportDeckTab.PROFILE -> "Perfil"
          ReportDeckTab.AREAS -> "Áreas ($areasCount)"
          ReportDeckTab.PATTERNS -> if (patternsCount > 0) "Patrones ($patternsCount)" else "Patrones"
        }

        Surface(
          onClick = { onSelectTab(tab) },
          interactionSource = interaction,
          shape = RoundedCornerShape(12.dp),
          color = bg,
          modifier = Modifier
            .weight(1f)
            .height(38.dp)
            .bouncyScale(interaction, scaleDown = 0.96f)
            .testTag("report_tab_${tab.name.lowercase()}")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
              ),
              color = if (selected) eqColors.textPrimary else eqColors.textSecondary,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MinimalArchetypeCard(
  report: AssessmentReport,
  onInspectDimension: (Int) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  Surface(
    shape = RoundedCornerShape(26.dp),
    color = eqColors.surfaceCard,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.TipsAndUpdates,
            contentDescription = null,
            tint = eqColors.accentPrimary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "PERFIL GENERAL",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp
            ),
            color = eqColors.textSecondary
          )
        }

        Surface(
          color = eqColors.surfaceVariant,
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(
            text = "${report.harmonyPercentage}% Armonía",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
          )
        }
      }

      Text(
        text = report.archetypeTitle,
        style = MaterialTheme.typography.titleLarge,
        color = eqColors.textPrimary
      )

      Text(
        text = report.archetypeSummary,
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary,
        lineHeight = 20.sp
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant)
          .padding(12.dp)
      ) {
        Row(verticalAlignment = Alignment.Top) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = eqColors.accentPrimary,
            modifier = Modifier
              .size(16.dp)
              .padding(top = 2.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = report.coreTakeaway,
            style = MaterialTheme.typography.bodySmall.copy(
              fontWeight = FontWeight.Medium,
              lineHeight = 18.sp
            ),
            color = eqColors.textPrimary
          )
        }
      }

      // 3 KPIs táctiles: tocar Pilar Fuerte o Foco Débil abre directamente su detalle en Áreas
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val prevAvg = report.previousAverageScore
        val avgSub = if (prevAvg != null) {
          val diff = report.averageScore - prevAvg
          if (diff > 0) "+${String.format("%.1f", diff)} vs ant." else if (diff < 0) "${String.format("%.1f", diff)} vs ant." else "Sin variación"
        } else {
          "de 10"
        }

        KpiMiniCard(
          title = "Promedio",
          value = String.format("%.1f", report.averageScore),
          sub = avgSub,
          subColor = if (prevAvg != null && (report.averageScore - prevAvg) > 0) eqColors.successText else eqColors.textSecondary,
          modifier = Modifier.weight(1f)
        )

        KpiMiniCard(
          title = "Pilar Fuerte",
          value = report.highestDimension.title,
          sub = "${report.scores[report.highestDimension.index]}/10 · Ver",
          accentColor = eqColors.dimensionColor(report.highestDimension.index),
          onClick = { onInspectDimension(report.highestDimension.index) },
          modifier = Modifier.weight(1f)
        )

        KpiMiniCard(
          title = "Foco Débil",
          value = report.lowestDimension.title,
          sub = "${report.scores[report.lowestDimension.index]}/10 · Ver",
          accentColor = eqColors.alertText,
          onClick = { onInspectDimension(report.lowestDimension.index) },
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun KpiMiniCard(
  title: String,
  value: String,
  sub: String,
  accentColor: Color? = null,
  subColor: Color = MaterialTheme.equilibrioColors.textSecondary,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  Surface(
    onClick = { onClick?.invoke() },
    enabled = onClick != null,
    interactionSource = interaction,
    shape = RoundedCornerShape(12.dp),
    color = eqColors.surfaceVariant,
    modifier = modifier.then(
      if (onClick != null) Modifier.bouncyScale(interaction, scaleDown = 0.96f) else Modifier
    )
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = eqColors.textTertiary,
        maxLines = 1
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        color = accentColor ?: eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = sub,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = subColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun ReportAreaFilterRow(
  filter: ReportFilter,
  weaknessesCount: Int,
  strengthsCount: Int,
  onFilterChange: (ReportFilter) -> Unit
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    ReportFilterPill(
      label = "Todas (6)",
      selected = filter == ReportFilter.ALL,
      onClick = { onFilterChange(ReportFilter.ALL) },
      modifier = Modifier.weight(1f)
    )
    ReportFilterPill(
      label = "Debilidades ($weaknessesCount)",
      selected = filter == ReportFilter.WEAKNESSES,
      onClick = { onFilterChange(ReportFilter.WEAKNESSES) },
      modifier = Modifier.weight(1f)
    )
    ReportFilterPill(
      label = "Fortalezas ($strengthsCount)",
      selected = filter == ReportFilter.STRENGTHS,
      onClick = { onFilterChange(ReportFilter.STRENGTHS) },
      modifier = Modifier.weight(1f)
    )
  }
}

@Composable
private fun ReportFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val interaction = rememberBounceInteractionSource()
  val bg by animateColorAsState(
    targetValue = if (selected) eqColors.accentPrimary else eqColors.surfaceCard,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "report_filter_bg_$label"
  )

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = modifier
      .height(36.dp)
      .bouncyScale(interaction, scaleDown = 0.96f)
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        ),
        color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
internal fun InPlaceDiagnosticExplorerCard(
  diagnostic: DimensionDiagnostic,
  positionIndex: Int,
  totalCount: Int,
  slideDirection: Int,
  activeSubTab: DiagnosticDetailSubTab,
  onSelectSubTab: (DiagnosticDetailSubTab) -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val prevInteraction = rememberBounceInteractionSource()
  val nextInteraction = rememberBounceInteractionSource()

  Surface(
    shape = RoundedCornerShape(26.dp),
    color = eqColors.surfaceCard,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("diagnostic_card_${diagnostic.dimension.index}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Cabecera con navegación in-place (< 1 / 6 >)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        AnimatedContent(
          targetState = diagnostic,
          transitionSpec = {
            val offset = if (slideDirection >= 0) 40 else -40
            (fadeIn(equilibrioTween(220, animScale)) + slideInHorizontally(equilibrioTween(220, animScale)) { offset }) togetherWith
              (fadeOut(equilibrioTween(150, animScale)) + slideOutHorizontally(equilibrioTween(150, animScale)) { -offset / 2 })
          },
          modifier = Modifier.weight(1f),
          label = "diag_header_slide"
        ) { diag ->
          val itemAccent = eqColors.dimensionColor(diag.dimension.index)
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(itemAccent.copy(alpha = 0.12f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = diag.dimension.icon,
                contentDescription = null,
                tint = itemAccent,
                modifier = Modifier.size(20.dp)
              )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = diag.dimension.title,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )

                if (diag.previousScore != null) {
                  val delta = diag.score - diag.previousScore
                  if (delta != 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                      color = if (delta > 0) eqColors.successBadge else eqColors.alertBadge,
                      shape = RoundedCornerShape(12.dp)
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Icon(
                          imageVector = if (delta > 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                          contentDescription = null,
                          tint = if (delta > 0) eqColors.successStrongText else eqColors.alertStrongText,
                          modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                          text = if (delta > 0) "+$delta" else "$delta",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = if (delta > 0) eqColors.successStrongText else eqColors.alertStrongText
                        )
                      }
                    }
                  }
                }
              }

              Text(
                text = "${diag.score}/10 · ${diag.tier.label}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.scoreTierColor(diag.tier),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        if (totalCount > 1) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              onClick = onPrevious,
              interactionSource = prevInteraction,
              shape = CircleShape,
              color = eqColors.surfaceVariant,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .bouncyScale(prevInteraction, scaleDown = 0.96f)
                .testTag("btn_diag_prev")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = "Área anterior",
                  tint = eqColors.textPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            Text(
              text = "${positionIndex + 1}/$totalCount",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.textSecondary,
              modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
              onClick = onNext,
              interactionSource = nextInteraction,
              shape = CircleShape,
              color = eqColors.surfaceVariant,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .bouncyScale(nextInteraction, scaleDown = 0.96f)
                .testTag("btn_diag_next")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Siguiente área",
                  tint = eqColors.textPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }

      // Selector interno compacto para evitar apilar bloques largos
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant.copy(alpha = 0.7f))
          .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        DiagnosticDetailSubTab.entries.forEach { subTab ->
          val selected = subTab == activeSubTab
          val subInteraction = rememberBounceInteractionSource()
          val subBg by animateColorAsState(
            targetValue = if (selected) eqColors.surfaceCard else Color.Transparent,
            animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
            label = "diag_subtab_bg_${subTab.name}"
          )
          Surface(
            onClick = { onSelectSubTab(subTab) },
            interactionSource = subInteraction,
            shape = RoundedCornerShape(12.dp),
            color = subBg,
            modifier = Modifier
              .weight(1f)
              .height(32.dp)
              .bouncyScale(subInteraction, scaleDown = 0.96f)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = subTab.label,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) eqColors.textPrimary else eqColors.textSecondary,
                maxLines = 1
              )
            }
          }
        }
      }

      // Contenido animado del sub-apartado seleccionado
      AnimatedContent(
        targetState = Pair(diagnostic, activeSubTab),
        transitionSpec = {
          (fadeIn(equilibrioTween(220, animScale, FastOutSlowInEasing)) +
            slideInVertically(equilibrioTween(220, animScale)) { it / 12 }) togetherWith
            (fadeOut(equilibrioTween(150, animScale)) + slideOutVertically(equilibrioTween(150, animScale)) { -it / 12 })
        },
        label = "diag_sub_content"
      ) { (diag, sub) ->
        when (sub) {
          DiagnosticDetailSubTab.SUMMARY -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = diag.diagnosisSummary,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = eqColors.textPrimary,
                lineHeight = 20.sp
              )

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(eqColors.surfaceVariant)
                  .padding(12.dp)
              ) {
                Column {
                  Text(
                    text = "PRINCIPIO FUNDAMENTAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.5.sp
                    ),
                    color = eqColors.textSecondary
                  )
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = diag.corePhilosophy,
                    style = MaterialTheme.typography.bodySmall.copy(
                      fontStyle = FontStyle.Italic,
                      fontWeight = FontWeight.Medium,
                      lineHeight = 18.sp
                    ),
                    color = eqColors.textPrimary
                  )
                }
              }

              Text(
                text = "Impacto diario: ${diag.currentImpact}",
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textSecondary,
                lineHeight = 18.sp
              )
            }
          }

          DiagnosticDetailSubTab.BLIND_SPOTS -> {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(eqColors.surfaceVariant)
                .padding(14.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "PUNTOS CIEGOS DETECTADOS",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                  ),
                  color = if (diag.score <= 5) eqColors.alertText else eqColors.textSecondary
                )
                diag.blindSpots.forEach { spot ->
                  val spotAccent = eqColors.dimensionColor(diag.dimension.index)
                  Row(verticalAlignment = Alignment.Top) {
                    Box(
                      modifier = Modifier
                        .padding(top = 6.dp, end = 8.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(spotAccent)
                    )
                    Text(
                      text = spot,
                      style = MaterialTheme.typography.bodySmall,
                      color = eqColors.textPrimary,
                      lineHeight = 18.sp
                    )
                  }
                }
              }
            }
          }

          DiagnosticDetailSubTab.ACTIONS -> {
            val actionAccent = eqColors.dimensionColor(diag.dimension.index)
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(eqColors.secondaryContainer)
                .padding(14.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "PASOS PRÁCTICOS DE MEJORA",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                  ),
                  color = actionAccent
                )
                diag.actionableImprovements.forEach { action ->
                  Row(verticalAlignment = Alignment.Top) {
                    Icon(
                      imageVector = Icons.Outlined.Check,
                      contentDescription = null,
                      tint = actionAccent,
                      modifier = Modifier
                        .padding(top = 2.dp, end = 6.dp)
                        .size(15.dp)
                    )
                    Text(
                      text = action,
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                      color = eqColors.textPrimary,
                      lineHeight = 18.sp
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

@Composable
internal fun InPlacePatternPagerCard(
  insight: PatternInsight,
  positionIndex: Int,
  totalCount: Int,
  slideDirection: Int,
  onPrevious: () -> Unit,
  onNext: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val prevInteraction = rememberBounceInteractionSource()
  val nextInteraction = rememberBounceInteractionSource()

  val bgTint = if (insight.isAlert) eqColors.alertContainer else eqColors.surfaceCard

  Surface(
    shape = RoundedCornerShape(26.dp),
    color = bgTint,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (insight.isAlert) Icons.Default.WarningAmber else Icons.Outlined.Lightbulb,
            contentDescription = null,
            tint = if (insight.isAlert) eqColors.alertText else eqColors.accentPrimary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = insight.tag.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp
            ),
            color = if (insight.isAlert) eqColors.alertText else eqColors.textSecondary
          )
        }

        if (totalCount > 1) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              onClick = onPrevious,
              interactionSource = prevInteraction,
              shape = CircleShape,
              color = if (insight.isAlert) eqColors.surfaceCard else eqColors.surfaceVariant,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .bouncyScale(prevInteraction, scaleDown = 0.96f)
                .testTag("btn_pattern_prev")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = "Patrón anterior",
                  tint = eqColors.textPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            Text(
              text = "${positionIndex + 1}/$totalCount",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.textSecondary,
              modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
              onClick = onNext,
              interactionSource = nextInteraction,
              shape = CircleShape,
              color = if (insight.isAlert) eqColors.surfaceCard else eqColors.surfaceVariant,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .bouncyScale(nextInteraction, scaleDown = 0.96f)
                .testTag("btn_pattern_next")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Siguiente patrón",
                  tint = eqColors.textPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }

      val patternAnimScale = rememberAnimatorDurationScale()
      AnimatedContent(
        targetState = insight,
        transitionSpec = {
          val offset = if (slideDirection >= 0) 50 else -50
          (fadeIn(equilibrioTween(220, patternAnimScale)) + slideInHorizontally(equilibrioTween(220, patternAnimScale)) { offset }) togetherWith
            (fadeOut(equilibrioTween(150, patternAnimScale)) + slideOutHorizontally(equilibrioTween(150, patternAnimScale)) { -offset / 2 })
        },
        label = "report_pattern_slide"
      ) { item ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
          Text(
            text = item.subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = if (item.isAlert) eqColors.alertSubtitle else eqColors.textSecondary
          )
          Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textPrimary,
            lineHeight = 19.sp
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (item.isAlert) eqColors.surfaceCard else eqColors.surfaceVariant)
              .padding(12.dp)
          ) {
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (item.isAlert) eqColors.alertText else eqColors.accentPrimary,
                modifier = Modifier
                  .size(16.dp)
                  .padding(top = 2.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = item.recommendation,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = eqColors.textPrimary,
                lineHeight = 18.sp
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyFilterCard(onResetFilter: () -> Unit) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  Surface(
    shape = RoundedCornerShape(26.dp),
    color = eqColors.surfaceCard,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = eqColors.accentPrimary,
          modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "No hay áreas en este filtro.",
          style = MaterialTheme.typography.bodyMedium,
          color = eqColors.textSecondary
        )
      }
      Surface(
        onClick = onResetFilter,
        interactionSource = interaction,
        shape = RoundedCornerShape(12.dp),
        color = eqColors.surfaceVariant,
        modifier = Modifier.bouncyScale(interaction)
      ) {
        Text(
          text = "Ver todas",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.accentPrimary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
      }
    }
  }
}

@Composable
private fun EmptyPatternsMinimalCard() {
  val eqColors = MaterialTheme.equilibrioColors
  Surface(
    shape = RoundedCornerShape(26.dp),
    color = eqColors.surfaceCard,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Outlined.AutoAwesome,
        contentDescription = null,
        tint = eqColors.accentPrimary,
        modifier = Modifier.size(22.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = "Tus seis áreas mantienen un balance estable sin fricciones críticas cruzadas.",
        style = MaterialTheme.typography.bodySmall,
        color = eqColors.textSecondary,
        lineHeight = 18.sp
      )
    }
  }
}
