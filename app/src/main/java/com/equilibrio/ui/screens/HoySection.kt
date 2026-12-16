package com.equilibrio.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.equilibrio.R
import com.equilibrio.data.db.DailyPlanEntity
import com.equilibrio.domain.HelpfulnessRating
import com.equilibrio.domain.HexagonCalculator
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.CosmeticCatalog
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.GamificationStats
import com.equilibrio.model.MissionsProvider
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.components.DualLayerHexagonRadarChart
import com.equilibrio.ui.components.EquilibrioDailyDeckSkeleton
import com.equilibrio.ui.components.MorphCheckBadge
import com.equilibrio.ui.components.StaggeredEntrance
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class CalmPhrase(
  val quote: String,
  val author: String
)

private data class HoyDailySlotItem(
  val slotIndex: Int,
  val mission: BalanceMission,
  val isCompleted: Boolean
)

/**
 * Pantalla principal "Hoy" (pestaña 0):
 * - Hero colapsable de árbol único animado por scroll (graphicsLayer: scale, translationX/Y, alpha)
 *   que transforma hexágono, % de armonía y racha hacia una barra superior compacta con blur real (Haze)
 *   y rebote spring, respetando Animator Duration Scale.
 * - Jerarquía por contraste: una sola tarjeta activa focal con CTA en píldora clara.
 * - Misiones completadas colapsadas a filas mudas con morph del check.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun HoySection(
  userProfile: UserProfile,
  report: AssessmentReport,
  realScores: Map<Int, Int>,
  realScoresFloat: Map<Int, Float>,
  todayCompletedIds: Set<String>,
  allMissions: List<BalanceMission>,
  selectedDimensionForDetail: Int?,
  onSelectDimension: (Int) -> Unit,
  onToggleCompleteMission: (BalanceMission) -> Unit,
  onViewMissionDetails: (BalanceMission) -> Unit,
  liveHarmonyPercentage: Int,
  onOpenFullReport: () -> Unit,
  onEditGoal: () -> Unit,
  onOpenSettings: () -> Unit = onEditGoal,
  dailyGoalCount: Int = 3,
  dailyPlanEntries: List<DailyPlanEntity> = emptyList(),
  onSwapDailyMission: (Int) -> Unit = {},
  onQuickRateMission: (BalanceMission, HelpfulnessRating) -> Unit = { _, _ -> },
  acceptedWeeklyChallenge: BalanceMission? = null,
  equippedFrameId: String = CosmeticCatalog.DEFAULT_FRAME_ID,
  onSubstituteTwoMinute: (slotIndex: Int, dimensionIndex: Int) -> Unit = { _, _ -> },
  isProfilePanelOpen: Boolean = false,
  sharedTransitionScope: SharedTransitionScope? = null,
  animatedVisibilityScope: AnimatedVisibilityScope? = null,
  onScrolledChanged: (Boolean) -> Unit = {},
  onOpenCreateMission: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val animScale = rememberAnimatorDurationScale()
  val dimensions = DimensionsProvider.dimensions
  val chosenFocus = userProfile.chosenFocusDimensions

  val priorityDimIndex = remember(realScores, report.scores, chosenFocus) {
    HexagonCalculator.findPriorityDimension(realScores, report.scores, chosenFocus)
  }
  val priorityDim = dimensions.getOrNull(priorityDimIndex) ?: dimensions.first()
  val hasRealData = remember(realScoresFloat) { realScoresFloat.values.any { it > 0.05f } }

  val safeHarmony = liveHarmonyPercentage.coerceIn(0, 100)
  val animatedHarmony by animateIntAsState(
    targetValue = safeHarmony,
    animationSpec = equilibrioTween(540, animScale),
    label = "hoy_animated_harmony"
  )

  val missionsById = remember(allMissions) { allMissions.associateBy { it.id } }
  val allDailyCompleted = remember(dailyPlanEntries, todayCompletedIds) {
    dailyPlanEntries.isNotEmpty() && dailyPlanEntries.all { it.missionId in todayCompletedIds }
  }

  val resolvedDailySlots = remember(dailyPlanEntries, missionsById, todayCompletedIds) {
    dailyPlanEntries
      .sortedBy { it.slotIndex }
      .mapNotNull { entry ->
        val mission = missionsById[entry.missionId]
          ?: MissionsProvider.findTwoMinuteMissionById(entry.missionId)?.copy(
            isCompleted = entry.missionId in todayCompletedIds
          )
          ?: return@mapNotNull null
        HoyDailySlotItem(
          slotIndex = entry.slotIndex,
          mission = mission,
          isCompleted = entry.missionId in todayCompletedIds
        )
      }
  }

  val pendingDailySlots = remember(resolvedDailySlots) {
    resolvedDailySlots.filter { !it.isCompleted }
  }
  val completedDailySlots = remember(resolvedDailySlots) {
    resolvedDailySlots.filter { it.isCompleted }
  }

  // Una sola tarjeta activa con CTA principal (el resto pasa a fila en espera o fila muda completada)
  val activeDailySlot = remember(pendingDailySlots) {
    pendingDailySlots.firstOrNull { !it.mission.isHabit || it.mission.isHabitScheduledToday }
      ?: pendingDailySlots.firstOrNull()
  }
  val queuedPendingSlots = remember(pendingDailySlots, activeDailySlot) {
    if (activeDailySlot == null) emptyList() else pendingDailySlots.filter { it.slotIndex != activeDailySlot.slotIndex }
  }

  var phraseIndex by remember { mutableIntStateOf(0) }
  var phraseRefreshCount by remember { mutableIntStateOf(0) }
  val phrases = remember(report.wisdomQuote, report.wisdomAuthor, priorityDim.title) {
    listOf(
      CalmPhrase(
        quote = "Foco sugerido hoy: ${priorityDim.title}. Un paso breve suma a tu hexágono.",
        author = "Tu equilibrio hoy"
      ),
      CalmPhrase(
        quote = report.wisdomQuote,
        author = report.wisdomAuthor
      ),
      CalmPhrase(
        quote = "Un paso corto cada día vale más que hacerlo todo de golpe.",
        author = "Equilibrio"
      )
    )
  }
  val safePhraseIndex = if (phrases.isNotEmpty()) phraseIndex.mod(phrases.size) else 0
  val currentPhrase = phrases.getOrElse(safePhraseIndex) {
    CalmPhrase("Un paso hoy ya cuenta.", "Equilibrio")
  }

  val scrollState = rememberScrollState()
  val heroHazeState = rememberHazeState()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val density = LocalDensity.current

  val expandedHeroHeight = 200.dp
  val compactHeroHeight = 58.dp
  val collapseRangePx = with(density) { 142.dp.toPx() }.coerceAtLeast(1f)

  val rawCollapse by remember(collapseRangePx) {
    derivedStateOf { (scrollState.value / collapseRangePx).coerceIn(0f, 1f) }
  }
  val collapseProgress by animateFloatAsState(
    targetValue = rawCollapse,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.78f, stiffness = 420f),
    label = "hoy_hero_collapse"
  )
  val p = collapseProgress.coerceIn(0f, 1f)
  val chromeAlpha = (1f - p * 2.2f).coerceIn(0f, 1f)

  val isScrolled by remember { derivedStateOf { scrollState.value > 24 } }
  LaunchedEffect(isScrolled) {
    onScrolledChanged(isScrolled)
  }

  val eqColors = MaterialTheme.equilibrioColors

  Box(modifier = modifier.fillMaxSize()) {
    // 1. Cuerpo desplazable (registrado como hazeSource para blur real bajo el Hero compacto)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .verticalScroll(scrollState)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 112.dp)
        .testTag("hoy_scroll_container"),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
      ) {
        // Espacio reservado del hero superior expandido (solo título, reporte/avatar, % armonía y racha)
        Spacer(modifier = Modifier.height(expandedHeroHeight))

        // Hexágono protagonista fijo en el flujo desplazable (sin colapso ni animación hacia la barra superior)
        StaggeredEntrance(index = 0) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("hoy_static_hexagon_card")
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "TU HEXÁGONO",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                  ),
                  color = eqColors.textTertiary
                )

                Row(
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  if (hasRealData) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier = Modifier
                          .width(12.dp)
                          .height(2.5.dp)
                          .clip(CircleShape)
                          .background(eqColors.accentPrimary)
                      )
                      Spacer(modifier = Modifier.width(5.dp))
                      Text(
                        text = "Real",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = eqColors.textPrimary
                      )
                    }
                  }

                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                      repeat(3) {
                        Box(
                          modifier = Modifier
                            .width(4.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(eqColors.radarLegendDashed)
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                      text = "Base",
                      style = MaterialTheme.typography.labelSmall,
                      color = eqColors.textTertiary
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(6.dp))

              DualLayerHexagonRadarChart(
                perceivedScores = report.scores,
                realScores = realScoresFloat,
                selectedDimensionIndex = selectedDimensionForDetail,
                onDimensionSelect = { dimIdx -> onSelectDimension(dimIdx) },
                chartSize = 236.dp,
                showLegend = false,
                showChips = false,
                showVertexLabels = true,
                vertexLabelAlpha = 1f
              )
            }
          }
        }

        // Enfoque del día: UNA sola tarjeta activa focal con CTA en píldora + deslizar para completar; el resto son filas mudas
        if (allMissions.isEmpty()) {
          HoyEmptyMissionsCard(onCreate = onOpenCreateMission)
        } else if (dailyPlanEntries.isEmpty() || resolvedDailySlots.isEmpty()) {
          EquilibrioDailyDeckSkeleton()
        } else {
          StaggeredEntrance(index = 1) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("section_daily_plan_today"),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "HOY · ${dailyPlanEntries.size} ACCIONES",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 1.2.sp
                    ),
                    color = eqColors.textTertiary
                  )
                  Text(
                    text = if (allDailyCompleted) "Jornada cuidada" else "Tu paso siguiente",
                    style = MaterialTheme.typography.titleLarge,
                    color = eqColors.textPrimary
                  )
                }

                Text(
                  text = "${completedDailySlots.size}/${dailyPlanEntries.size}",
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = EditorialSerif,
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum"
                  ),
                  color = if (allDailyCompleted) eqColors.successText else eqColors.textSecondary
                )
              }

              // Banner celebratorio cuando todas las misiones diarias se completan (Lottie 1 sola vez)
              AnimatedVisibility(
                visible = allDailyCompleted,
                enter = fadeIn(equilibrioTween(240, animScale)) + expandVertically(equilibrioTween(240, animScale)),
                exit = fadeOut(equilibrioTween(160, animScale)) + shrinkVertically(equilibrioTween(160, animScale))
              ) {
                val celebrationComposition by rememberLottieComposition(
                  LottieCompositionSpec.RawRes(R.raw.lottie_celebration_sage)
                )
                Surface(
                  shape = RoundedCornerShape(24.dp),
                  color = eqColors.successContainer,
                  border = BorderStroke(0.8.dp, eqColors.successBorder),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_day_completed")
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f)
                    ) {
                      Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                      ) {
                        if (celebrationComposition != null) {
                          LottieAnimation(
                            composition = celebrationComposition,
                            isPlaying = animScale > 0f,
                            iterations = 1,
                            modifier = Modifier.size(44.dp)
                          )
                        }
                        MorphCheckBadge(
                          checked = true,
                          size = 22.dp,
                          checkedContainerColor = eqColors.accentPrimary,
                          checkedMarkColor = eqColors.onAccentPrimary
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(
                          text = "Día completado",
                          style = MaterialTheme.typography.titleMedium,
                          color = eqColors.successStrongText
                        )
                        Text(
                          text = "Tu hexágono de hoy está completo",
                          style = MaterialTheme.typography.labelSmall,
                          color = eqColors.successBodyText
                        )
                      }
                    }
                    Text(
                      text = "${userProfile.activeStreakDays}d",
                      style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = EditorialSerif,
                        fontFeatureSettings = "tnum"
                      ),
                      color = eqColors.successStrongText
                    )
                  }
                }
              }

              // ÚNICA TARJETA ACTIVA FOCAL (háptico único + confeti + deshacer gestionados en MainHomeScreen)
              if (activeDailySlot != null) {
                val canSwitchToTwoMin = !activeDailySlot.mission.isHabit &&
                  !activeDailySlot.mission.isWeeklyChallenge &&
                  !MissionsProvider.isTwoMinuteMissionId(activeDailySlot.mission.id) &&
                  activeDailySlot.mission.durationMinutes > 2
                ActiveDailyMissionHeroCard(
                  slotIndex = activeDailySlot.slotIndex,
                  mission = activeDailySlot.mission,
                  showTwoMinuteAction = canSwitchToTwoMin,
                  onPrimaryComplete = {
                    onToggleCompleteMission(activeDailySlot.mission)
                  },
                  onViewDetails = { onViewMissionDetails(activeDailySlot.mission) },
                  onSwap = { onSwapDailyMission(activeDailySlot.slotIndex) },
                  onSwitchToTwoMinute = {
                    onSubstituteTwoMinute(activeDailySlot.slotIndex, activeDailySlot.mission.dimensionIndex)
                  }
                )
              } else if (acceptedWeeklyChallenge != null && !todayCompletedIds.contains(acceptedWeeklyChallenge.id)) {
                ActiveDailyMissionHeroCard(
                  slotIndex = 99,
                  mission = acceptedWeeklyChallenge,
                  badgeOverride = "RETO DE LA SEMANA",
                  showSwap = false,
                  onPrimaryComplete = {
                    onToggleCompleteMission(acceptedWeeklyChallenge)
                  },
                  onViewDetails = { onViewMissionDetails(acceptedWeeklyChallenge) },
                  onSwap = {}
                )
              }

              // Resto de pendientes en espera como filas mudas discretas
              queuedPendingSlots.forEach { queued ->
                SubduedPendingMissionRow(
                  slotIndex = queued.slotIndex,
                  mission = queued.mission,
                  onClick = { onViewMissionDetails(queued.mission) },
                  onSwap = { onSwapDailyMission(queued.slotIndex) }
                )
              }

              if (activeDailySlot != null && acceptedWeeklyChallenge != null && !todayCompletedIds.contains(acceptedWeeklyChallenge.id)) {
                SubduedPendingMissionRow(
                  slotIndex = 99,
                  mission = acceptedWeeklyChallenge,
                  subtitleOverride = "Reto semanal",
                  showSwap = false,
                  onClick = { onViewMissionDetails(acceptedWeeklyChallenge) },
                  onSwap = {}
                )
              }

              // Completadas colapsan a filas mudas con morph del check
              if (completedDailySlots.isNotEmpty() || (acceptedWeeklyChallenge != null && todayCompletedIds.contains(acceptedWeeklyChallenge.id))) {
                Text(
                  text = "COMPLETADAS",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                  ),
                  color = eqColors.textTertiary,
                  modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
              }

              completedDailySlots.forEach { done ->
                CollapsedCompletedMissionRow(
                  slotIndex = done.slotIndex,
                  mission = done.mission,
                  onClick = { onViewMissionDetails(done.mission) }
                )
              }

              if (acceptedWeeklyChallenge != null && todayCompletedIds.contains(acceptedWeeklyChallenge.id)) {
                CollapsedCompletedMissionRow(
                  slotIndex = 99,
                  mission = acceptedWeeklyChallenge,
                  onClick = { onViewMissionDetails(acceptedWeeklyChallenge) }
                )
              }
            }
          }
        }

        // Frase guía discreta debajo (sin ruido sobre el foco)
        StaggeredEntrance(index = 2) {
          CalmPhraseBanner(
            phrase = currentPhrase,
            accentColor = eqColors.dimensionColor(priorityDim.index),
            refreshSpinCount = phraseRefreshCount,
            animatorScale = animScale,
            onNextPhrase = {
              if (phrases.isNotEmpty()) {
                phraseIndex = (phraseIndex + 1).mod(phrases.size)
                phraseRefreshCount++
              }
            }
          )
        }
      }
    }

    // 2. Hero colapsable de ÁRBOL ÚNICO (sin duplicar composables)
    val animatedHeroHeight = lerp(expandedHeroHeight, compactHeroHeight, p)
    val heroBlurStyle = HazeStyle(
      backgroundColor = eqColors.canvasBackground.copy(alpha = 0.78f * p),
      tint = HazeTint(eqColors.canvasBackground.copy(alpha = 0.64f * p)),
      blurRadius = 22.dp
    )

    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .scrollable(
          state = scrollState,
          orientation = Orientation.Vertical,
          reverseDirection = true
        ),
      contentAlignment = Alignment.TopCenter
    ) {
      // Fondo translúcido con blur real nativo (API 31+) o fallback sólido translúcido (API <= 30)
      if (p > 0.01f) {
        Box(
          modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = p }
            .then(
              if (supportsNativeBlur) {
                Modifier.hazeEffect(state = heroHazeState, style = heroBlurStyle)
              } else {
                Modifier.background(eqColors.canvasBackground.copy(alpha = 0.94f))
              }
            )
        ) {
          HorizontalDivider(
            thickness = 0.8.dp,
            color = eqColors.hairlineBorder.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomCenter)
          )
        }
      }

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .statusBarsPadding()
          .padding(horizontal = 20.dp)
          .height(animatedHeroHeight)
      ) {
        val contentWidthDp = maxWidth
        val halfCardWidth = ((contentWidthDp - 10.dp) / 2f).coerceAtLeast(120.dp)

        val harmonyX = with(density) {
          lerp(0f, 92.dp.toPx() - 16.dp.toPx() * 0.52f, p)
        }
        val harmonyY = with(density) {
          lerp(84.dp.toPx(), 16.dp.toPx() - 32.dp.toPx() * 0.52f, p)
        }
        val harmonyScale = lerp(1f, 0.52f, p)

        val streakX = with(density) {
          lerp((halfCardWidth + 10.dp).toPx(), 154.dp.toPx() - 16.dp.toPx() * 0.90f, p)
        }
        val streakY = with(density) {
          lerp(84.dp.toPx(), 18.dp.toPx() - 16.dp.toPx() * 0.90f, p)
        }
        val streakScale = lerp(1f, 0.90f, p)

        // (a) Título "Hoy" + subtítulo (un solo elemento)
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              val titleScale = lerp(1f, 0.62f, p)
              scaleX = titleScale
              scaleY = titleScale
              translationY = with(density) { lerp(12.dp.toPx(), 14.dp.toPx(), p) }
            }
        ) {
          Text(
            text = "Hoy",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            modifier = Modifier.testTag("hoy_hero_title")
          )
          if (chromeAlpha > 0.01f) {
            Text(
              text = "Foco en ${priorityDim.title}",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              modifier = Modifier
                .graphicsLayer { alpha = chromeAlpha }
                .testTag("hoy_header_subtitle")
            )
          }
        }

        // (b) Botón "Reporte" (se desvanece suavemente al colapsar)
        if (chromeAlpha > 0.01f) {
          val reportInteraction = rememberBounceInteractionSource()
          Surface(
            onClick = { if (chromeAlpha > 0.25f) onOpenFullReport() },
            interactionSource = reportInteraction,
            shape = RoundedCornerShape(50),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .graphicsLayer {
                translationX = with(density) { lerp(-50.dp.toPx(), -42.dp.toPx(), p) }
                translationY = with(density) { lerp(14.dp.toPx(), 10.dp.toPx(), p) }
                alpha = chromeAlpha
              }
              .minimumInteractiveComponentSize()
              .bouncyScale(reportInteraction, scaleDown = 0.96f)
              .testTag("btn_hoy_open_report")
          ) {
            Text(
              text = "Reporte",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            )
          }
        }

        // (c) Avatar / Ajustes (permanece accesible en ambos estados)
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 16.dp)
            .graphicsLayer {
              transformOrigin = TransformOrigin(1f, 0f)
              val avatarScale = lerp(1f, 34f / 40f, p)
              scaleX = avatarScale
              scaleY = avatarScale
              translationY = with(density) { lerp(0f, (-4).dp.toPx(), p) }
            }
        ) {
          if (sharedTransitionScope != null) {
            AnimatedVisibility(
              visible = !isProfilePanelOpen,
              enter = fadeIn(equilibrioTween(300, animScale)),
              exit = fadeOut(equilibrioTween(320, animScale))
            ) {
              val sharedAvatarModifier = with(sharedTransitionScope) {
                Modifier.sharedBounds(
                  sharedContentState = rememberSharedContentState(key = PROFILE_HERO_SHARED_KEY),
                  animatedVisibilityScope = this@AnimatedVisibility,
                  boundsTransform = { _, _ ->
                    equilibrioSpring(animScale, dampingRatio = 0.88f, stiffness = 420f)
                  },
                  resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.35f)
                  ),
                  clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(28.dp))
                )
              }
              UserAvatarButton(
                photoUri = userProfile.photoUri,
                name = userProfile.name,
                onClick = onOpenSettings,
                sizeDp = 40,
                equippedFrameId = equippedFrameId,
                testTag = "btn_hoy_settings",
                modifier = sharedAvatarModifier
              )
            }
          } else {
            UserAvatarButton(
              photoUri = userProfile.photoUri,
              name = userProfile.name,
              onClick = onOpenSettings,
              sizeDp = 40,
              equippedFrameId = equippedFrameId,
              testTag = "btn_hoy_settings"
            )
          }
        }

        // (d) Árbol único: Armonía (%) que migra al tope al hacer scroll
        Box(
          modifier = Modifier
            .align(Alignment.TopStart)
            .width(halfCardWidth)
            .height(104.dp)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              translationX = harmonyX
              translationY = harmonyY
              scaleX = harmonyScale
              scaleY = harmonyScale
            }
        ) {
          if (chromeAlpha > 0.01f) {
            Box(
              modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = chromeAlpha }
                .clip(RoundedCornerShape(24.dp))
                .background(eqColors.surfaceCard)
                .border(0.8.dp, eqColors.hairlineBorder, RoundedCornerShape(24.dp))
                .clickable(enabled = chromeAlpha > 0.25f, onClick = onOpenFullReport)
                .testTag("hoy_harmony_hero_card")
            ) {
              Text(
                text = "ARMONÍA",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.1.sp
                ),
                color = eqColors.textTertiary,
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(start = 16.dp, top = 14.dp)
              )

              Text(
                text = if (hasRealData) "Últimos 14 días" else "Tu primera acción",
                style = MaterialTheme.typography.labelSmall,
                color = eqColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
              )
            }
          }

          Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
              .align(Alignment.TopStart)
              .offset(x = 16.dp, y = 30.dp)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenFullReport
              )
              .testTag("hoy_hero_harmony")
          ) {
            Text(
              text = "$animatedHarmony",
              style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = EditorialSerif,
                fontSize = 38.sp,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.textPrimary
            )
            Text(
              text = "%",
              style = MaterialTheme.typography.titleLarge.copy(fontFamily = EditorialSerif),
              color = eqColors.accentText,
              modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
            )
          }
        }

        // (e) Árbol único: Racha que migra al tope al hacer scroll
        Box(
          modifier = Modifier
            .align(Alignment.TopStart)
            .width(halfCardWidth)
            .height(104.dp)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              translationX = streakX
              translationY = streakY
              scaleX = streakScale
              scaleY = streakScale
            }
        ) {
          if (chromeAlpha > 0.01f) {
            Box(
              modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = chromeAlpha }
                .clip(RoundedCornerShape(24.dp))
                .background(eqColors.surfaceCard)
                .border(0.8.dp, eqColors.hairlineBorder, RoundedCornerShape(24.dp))
                .clickable(enabled = chromeAlpha > 0.25f, onClick = onOpenFullReport)
                .testTag("btn_hoy_streak_exp")
            ) {
              Text(
                text = "RACHA",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.1.sp
                ),
                color = eqColors.textTertiary,
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(start = 16.dp, bottom = 12.dp)
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
              .align(Alignment.TopStart)
              .offset(x = 16.dp, y = 24.dp)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenFullReport
              )
              .testTag("hoy_hero_streak")
          ) {
            Icon(
              imageVector = Icons.Outlined.LocalFireDepartment,
              contentDescription = "Racha",
              tint = if (userProfile.activeStreakDays > 0) eqColors.streakFlame else eqColors.textTertiary,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "${userProfile.activeStreakDays}d",
              style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = EditorialSerif,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.textPrimary
            )
            if (chromeAlpha > 0.01f) {
              Text(
                text = "seguidos",
                style = MaterialTheme.typography.labelMedium,
                color = eqColors.textSecondary,
                modifier = Modifier
                  .padding(top = 2.dp)
                  .graphicsLayer { alpha = chromeAlpha }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ActiveDailyMissionHeroCard(
  slotIndex: Int,
  mission: BalanceMission,
  badgeOverride: String? = null,
  showSwap: Boolean = true,
  showTwoMinuteAction: Boolean = false,
  onPrimaryComplete: () -> Unit,
  onViewDetails: () -> Unit,
  onSwap: () -> Unit,
  onSwitchToTwoMinute: () -> Unit = {}
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val dimColor = eqColors.dimensionColor(mission.dimensionIndex)
  val isOffDayHabit = mission.isHabit && !mission.isHabitScheduledToday
  val cardInteraction = rememberBounceInteractionSource()
  val primaryCtaInteraction = rememberBounceInteractionSource()
  val detailInteraction = rememberBounceInteractionSource()
  val swapInteraction = rememberBounceInteractionSource()
  val twoMinInteraction = rememberBounceInteractionSource()

  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val swipeThresholdPx = with(density) { 88.dp.toPx() }
  val maxSwipePx = with(density) { 132.dp.toPx() }
  val dragOffset = remember(mission.id) { Animatable(0f) }
  var isCompletingLocal by remember(mission.id) { mutableStateOf(false) }

  val swipeFraction = (dragOffset.value / swipeThresholdPx).coerceIn(0f, 1f)
  val cardShape = RoundedCornerShape(26.dp)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(cardShape)
  ) {
    // Carril de confirmación al deslizar hacia la derecha
    if (!isOffDayHabit && dragOffset.value > 2f) {
      Row(
        modifier = Modifier
          .matchParentSize()
          .background(dimColor.copy(alpha = 0.16f + 0.14f * swipeFraction))
          .border(0.8.dp, dimColor.copy(alpha = 0.45f), cardShape)
          .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (swipeFraction >= 1f) dimColor else dimColor.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = if (swipeFraction >= 1f) eqColors.onAccentPrimary else dimColor,
            modifier = Modifier.size(18.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = if (swipeFraction >= 1f) "Suelta para completar" else "Desliza para completar",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = dimColor
        )
      }
    }

    Surface(
      onClick = onViewDetails,
      interactionSource = cardInteraction,
      shape = cardShape,
      color = eqColors.surfaceCard,
      border = BorderStroke(1.dp, dimColor.copy(alpha = 0.48f)),
      modifier = Modifier
        .fillMaxWidth()
        .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
        .then(
          if (!isOffDayHabit) {
            Modifier.pointerInput(mission.id) {
              detectHorizontalDragGestures(
                onHorizontalDrag = { change, dragAmount ->
                  val next = (dragOffset.value + dragAmount).coerceIn(0f, maxSwipePx)
                  if (dragAmount > 0f || dragOffset.value > 0f) {
                    change.consume()
                    scope.launch { dragOffset.snapTo(next) }
                  }
                },
                onDragEnd = {
                  val triggered = dragOffset.value >= swipeThresholdPx
                  if (triggered && !isCompletingLocal) {
                    isCompletingLocal = true
                    onPrimaryComplete()
                  }
                  scope.launch {
                    dragOffset.animateTo(
                      targetValue = 0f,
                      animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
                    )
                  }
                },
                onDragCancel = {
                  scope.launch {
                    dragOffset.animateTo(
                      targetValue = 0f,
                      animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
                    )
                  }
                }
              )
            }
          } else {
            Modifier
          }
        )
        .alpha(if (isOffDayHabit) 0.72f else 1f)
        .bouncyScale(cardInteraction, scaleDown = 0.96f)
        .testTag("daily_action_card_$slotIndex")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = dimColor.copy(alpha = 0.14f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(dimColor)
              )
              Text(
                text = badgeOverride ?: mission.dimensionTitle.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp
                ),
                color = dimColor
              )
            }
          }

          if (showSwap || showTwoMinuteAction) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (showTwoMinuteAction) {
                Surface(
                  onClick = onSwitchToTwoMinute,
                  interactionSource = twoMinInteraction,
                  shape = RoundedCornerShape(50),
                  color = eqColors.surfaceVariant,
                  border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
                  modifier = Modifier
                    .bouncyScale(twoMinInteraction, scaleDown = 0.96f)
                    .testTag("btn_daily_two_min_$slotIndex")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Timer,
                      contentDescription = "Versión de 2 minutos",
                      tint = eqColors.accentText,
                      modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Solo 2 min",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = eqColors.textPrimary
                    )
                  }
                }
              }

              if (showSwap) {
                Surface(
                  onClick = onSwap,
                  interactionSource = swapInteraction,
                  shape = RoundedCornerShape(50),
                  color = eqColors.surfaceVariant,
                  border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
                  modifier = Modifier
                    .bouncyScale(swapInteraction, scaleDown = 0.96f)
                    .testTag("btn_daily_swap_$slotIndex")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.SwapHoriz,
                      contentDescription = "Cambiar misión",
                      tint = eqColors.textSecondary,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Cambiar",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = eqColors.textSecondary
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = mission.title,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = mission.summary.ifEmpty { mission.description },
          style = MaterialTheme.typography.bodyMedium,
          color = eqColors.textSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = if (isOffDayHabit) Icons.Outlined.EventRepeat else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = eqColors.textTertiary,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = if (isOffDayHabit) {
              "Programado · ${mission.nextHabitDayLabel ?: "pronto"}"
            } else {
              mission.durationLabel
            },
            style = MaterialTheme.typography.labelSmall,
            color = eqColors.textTertiary
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // CTA principal en píldora clara con spring(0.75, 400) y morph del check
          Button(
            onClick = {
              if (!isCompletingLocal) {
                isCompletingLocal = true
                onPrimaryComplete()
              }
            },
            enabled = !isOffDayHabit,
            interactionSource = primaryCtaInteraction,
            shape = RoundedCornerShape(50),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = eqColors.ctaPill,
              contentColor = eqColors.onCtaPill,
              disabledContainerColor = eqColors.completedBadge,
              disabledContentColor = eqColors.completedTitle
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .then(
                if (!isOffDayHabit) Modifier.bouncyScale(primaryCtaInteraction, scaleDown = 0.96f) else Modifier
              )
              .testTag("btn_daily_complete_$slotIndex")
          ) {
            MorphCheckBadge(
              checked = isCompletingLocal,
              size = 18.dp,
              uncheckedColor = eqColors.onCtaPill.copy(alpha = 0.8f),
              checkedContainerColor = dimColor,
              checkedMarkColor = eqColors.onAccentPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isOffDayHabit) "Vuelve el ${mission.nextHabitDayLabel ?: "pronto"}" else "Completar",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              ),
              maxLines = 1
            )
          }

          Surface(
            onClick = onViewDetails,
            interactionSource = detailInteraction,
            shape = RoundedCornerShape(50),
            color = eqColors.surfaceVariant,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .height(48.dp)
              .bouncyScale(detailInteraction, scaleDown = 0.96f)
              .testTag("btn_daily_details_$slotIndex")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Detalle",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = eqColors.textPrimary,
                modifier = Modifier.size(14.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SubduedPendingMissionRow(
  slotIndex: Int,
  mission: BalanceMission,
  subtitleOverride: String? = null,
  showSwap: Boolean = true,
  onClick: () -> Unit,
  onSwap: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dimColor = eqColors.dimensionColor(mission.dimensionIndex)
  val rowInteraction = rememberBounceInteractionSource()
  val swapInteraction = rememberBounceInteractionSource()

  Surface(
    onClick = onClick,
    interactionSource = rowInteraction,
    shape = RoundedCornerShape(18.dp),
    color = eqColors.surfaceCard.copy(alpha = 0.55f),
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier
      .fillMaxWidth()
      .bouncyScale(rowInteraction, scaleDown = 0.96f)
      .testTag("daily_action_card_$slotIndex")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 13.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dimColor.copy(alpha = 0.7f))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = mission.title,
            style = MaterialTheme.typography.titleSmall,
            color = eqColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitleOverride ?: mission.dimensionTitle,
            style = MaterialTheme.typography.labelSmall,
            color = eqColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      if (showSwap) {
        Surface(
          onClick = onSwap,
          interactionSource = swapInteraction,
          shape = RoundedCornerShape(50),
          color = eqColors.surfaceVariant,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .bouncyScale(swapInteraction, scaleDown = 0.96f)
            .testTag("btn_daily_swap_$slotIndex")
        ) {
          Icon(
            imageVector = Icons.Outlined.SwapHoriz,
            contentDescription = "Cambiar misión",
            tint = eqColors.textTertiary,
            modifier = Modifier
              .padding(8.dp)
              .size(16.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun CollapsedCompletedMissionRow(
  slotIndex: Int,
  mission: BalanceMission,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dimColor = eqColors.dimensionColor(mission.dimensionIndex)
  val interaction = rememberBounceInteractionSource()

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(16.dp),
    color = eqColors.completedCard,
    border = BorderStroke(0.6.dp, eqColors.completedBorder),
    modifier = Modifier
      .fillMaxWidth()
      .bouncyScale(interaction, scaleDown = 0.96f)
      .testTag("daily_action_card_$slotIndex")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 11.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        MorphCheckBadge(
          checked = true,
          size = 18.dp,
          checkedContainerColor = dimColor.copy(alpha = 0.22f),
          checkedMarkColor = dimColor
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = mission.title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = eqColors.completedTitle,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Text(
        text = mission.dimensionTitle,
        style = MaterialTheme.typography.labelSmall,
        color = eqColors.completedSubtitle
      )
    }
  }
}

@Composable
private fun CalmPhraseBanner(
  phrase: CalmPhrase,
  accentColor: Color,
  refreshSpinCount: Int,
  animatorScale: Float,
  onNextPhrase: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val bannerInteraction = rememberBounceInteractionSource()
  val rotation by animateFloatAsState(
    targetValue = if (animatorScale > 0f) refreshSpinCount * 180f else 0f,
    animationSpec = equilibrioSpring(animatorScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "phrase_refresh_spin"
  )

  Surface(
    onClick = onNextPhrase,
    interactionSource = bannerInteraction,
    shape = RoundedCornerShape(18.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier
      .fillMaxWidth()
      .bouncyScale(bannerInteraction, scaleDown = 0.96f)
      .testTag("btn_hoy_next_phrase")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Outlined.FormatQuote,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(16.dp)
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      AnimatedContent(
        targetState = phrase,
        transitionSpec = {
          (fadeIn(equilibrioTween(220, animatorScale)) +
            slideInVertically(equilibrioTween(220, animatorScale)) { it / 3 }) togetherWith
            (fadeOut(equilibrioTween(150, animatorScale)) +
              slideOutVertically(equilibrioTween(150, animatorScale)) { -it / 3 })
        },
        modifier = Modifier.weight(1f),
        label = "hoy_phrase_cycle"
      ) { item ->
        Column {
          Text(
            text = item.quote,
            style = MaterialTheme.typography.bodyMedium.copy(
              fontWeight = FontWeight.Medium,
              fontStyle = FontStyle.Italic
            ),
            color = eqColors.textPrimary
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${item.author} · Toca para otra",
            style = MaterialTheme.typography.labelSmall,
            color = eqColors.textTertiary
          )
        }
      }

      Box(
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(36.dp),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = "Siguiente frase",
          tint = eqColors.textSecondary,
          modifier = Modifier
            .size(16.dp)
            .graphicsLayer { rotationZ = rotation }
        )
      }
    }
  }
}

@Composable
private fun HoyEmptyMissionsCard(onCreate: () -> Unit) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  Surface(
    shape = RoundedCornerShape(26.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("hoy_empty_missions")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = "Tu hexágono empieza contigo",
        style = MaterialTheme.typography.titleLarge,
        color = eqColors.textPrimary
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Crea tu primera misión, elige qué área cuida y el plan del día se armará con lo que tú elijas.",
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onCreate,
        interactionSource = interaction,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.accentPrimary,
          contentColor = eqColors.onAccentPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier
          .height(48.dp)
          .bouncyScale(interaction, scaleDown = 0.96f)
          .testTag("btn_hoy_create_first_mission")
      ) {
        Text(
          text = "Crear mi primera misión",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
      }
    }
  }
}
