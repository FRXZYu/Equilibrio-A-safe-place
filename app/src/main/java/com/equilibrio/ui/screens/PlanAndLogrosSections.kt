package com.equilibrio.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.equilibrio.data.FirstDayOfWeek
import com.equilibrio.data.NotificationPreferences
import com.equilibrio.domain.CompletionRecord
import com.equilibrio.domain.DayKey
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.components.EmptyReflectionsCard
import com.equilibrio.ui.components.ReflectionDiaryEntryCard
import com.equilibrio.ui.components.StaggeredEntrance
import com.equilibrio.ui.components.WeeklyChallengeCard
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay

data class DayActivitySummary(
  val dateKey: String,
  val dayLetter: String,
  val dayNumber: String,
  val isToday: Boolean,
  val isFuture: Boolean,
  val completedCount: Int
)

object WeeklyCalendarStripBuilder {
  fun buildWeekDays(
    firstDayOfWeek: FirstDayOfWeek,
    completions: List<CompletionRecord>,
    dayKey: DayKey = DayKey.DEFAULT
  ): List<DayActivitySummary> {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayKey = dayKey.today()
    val countByDate = completions.groupingBy { it.date }.eachCount()

    val cal = Calendar.getInstance()
    val todayParsed = runCatching { formatter.parse(todayKey) }.getOrNull()
    if (todayParsed != null) {
      cal.time = todayParsed
    }

    val startCalendarDay = if (firstDayOfWeek == FirstDayOfWeek.SUNDAY) {
      Calendar.SUNDAY
    } else {
      Calendar.MONDAY
    }
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val offsetFromStart = (currentDow - startCalendarDay + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -offsetFromStart)

    return (0..6).map { _ ->
      val key = formatter.format(cal.time)
      val letter = dayLetterForCalendarDow(cal.get(Calendar.DAY_OF_WEEK))
      val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
      val summary = DayActivitySummary(
        dateKey = key,
        dayLetter = letter,
        dayNumber = dayNum,
        isToday = key == todayKey,
        isFuture = key > todayKey,
        completedCount = countByDate[key] ?: 0
      )
      cal.add(Calendar.DAY_OF_YEAR, 1)
      summary
    }
  }

  fun buildDotMatrixWeeks(
    firstDayOfWeek: FirstDayOfWeek,
    completions: List<CompletionRecord>,
    weekCount: Int = 5,
    dayKey: DayKey = DayKey.DEFAULT
  ): List<List<DayActivitySummary>> {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayKey = dayKey.today()
    val countByDate = completions.groupingBy { it.date }.eachCount()

    val cal = Calendar.getInstance()
    val todayParsed = runCatching { formatter.parse(todayKey) }.getOrNull()
    if (todayParsed != null) {
      cal.time = todayParsed
    }

    val startCalendarDay = if (firstDayOfWeek == FirstDayOfWeek.SUNDAY) {
      Calendar.SUNDAY
    } else {
      Calendar.MONDAY
    }
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val offsetFromStart = (currentDow - startCalendarDay + 7) % 7
    val safeWeekCount = weekCount.coerceIn(1, 52)
    cal.add(Calendar.DAY_OF_YEAR, -offsetFromStart - ((safeWeekCount - 1) * 7))

    return (0 until safeWeekCount).map { _ ->
      (0..6).map { _ ->
        val key = formatter.format(cal.time)
        val letter = dayLetterForCalendarDow(cal.get(Calendar.DAY_OF_WEEK))
        val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
        val summary = DayActivitySummary(
          dateKey = key,
          dayLetter = letter,
          dayNumber = dayNum,
          isToday = key == todayKey,
          isFuture = key > todayKey,
          completedCount = countByDate[key] ?: 0
        )
        cal.add(Calendar.DAY_OF_YEAR, 1)
        summary
      }
    }
  }

  private fun dayLetterForCalendarDow(dow: Int): String = when (dow) {
    Calendar.MONDAY -> "L"
    Calendar.TUESDAY -> "M"
    Calendar.WEDNESDAY -> "X"
    Calendar.THURSDAY -> "J"
    Calendar.FRIDAY -> "V"
    Calendar.SATURDAY -> "S"
    Calendar.SUNDAY -> "D"
    else -> ""
  }
}

/**
 * Pestaña Semana (v2):
 * - Conserva el CALENDARIO GRANDE de 5 semanas con pop escalonado de 20ms en los puntos.
 * - Fila de racha y congelación compacta.
 * - Segmented animado con spring(0.75, 400): Hábitos / Reflexiones / Reto.
 * - Panel inferior animado con fade + 8dp.
 * - Notificaciones y Meta del mes movidas a Ajustes.
 * - Plan recomendado eliminado (presupuesto <= 1.3 pantallas).
 * - Hero colapsable con blur Haze: título "Tu semana" y botón "Nuevo".
 */
@Composable
fun PlanSection(
  userProfile: UserProfile,
  report: AssessmentReport,
  realScores: Map<Int, Int>,
  completionsLast14Days: List<CompletionRecord>,
  allMissions: List<BalanceMission>,
  onViewMissionDetails: (BalanceMission) -> Unit,
  onOpenCreateMission: () -> Unit,
  onEditGoal: () -> Unit = {},
  allCompletions: List<CompletionRecord> = completionsLast14Days,
  acceptedWeeklyChallenge: BalanceMission? = null,
  notificationPrefs: NotificationPreferences = NotificationPreferences(),
  firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.MONDAY,
  isFrozenToday: Boolean = false,
  freezeMessage: String? = null,
  isFreezingStreak: Boolean = false,
  onUpdateNotificationPrefs: (NotificationPreferences) -> Unit = {},
  onFreezeStreak: () -> Unit = {},
  onEditReflection: (CompletionRecord) -> Unit = {},
  onResolveMissionById: (String) -> BalanceMission? = { id -> allMissions.find { it.id == id } },
  onScrolledChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val animScale = rememberAnimatorDurationScale()
  val eqColors = MaterialTheme.equilibrioColors
  val density = LocalDensity.current
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  // Segmented inferior: 0 = Hábitos, 1 = Reflexiones, 2 = Reto
  var selectedSegmentIndex by remember { mutableIntStateOf(0) }

  val dotMatrixWeeks = remember(allCompletions, firstDayOfWeek) {
    WeeklyCalendarStripBuilder.buildDotMatrixWeeks(
      firstDayOfWeek = firstDayOfWeek,
      completions = allCompletions,
      weekCount = 5,
      dayKey = DayKey.DEFAULT
    )
  }

  val currentWeekDays = remember(dotMatrixWeeks) {
    dotMatrixWeeks.lastOrNull().orEmpty()
  }

  val activeDaysInWeek = remember(currentWeekDays) {
    currentWeekDays.count { it.completedCount > 0 }
  }

  val totalActionsLast14Days = completionsLast14Days.size

  val customAndHabitMissions = remember(allMissions) {
    allMissions.filter { it.isCustom || it.isHabit }
  }

  val reflectionEntries = remember(allCompletions) {
    allCompletions
      .filter { it.reflectionNote.isNotBlank() || it.helpfulness != null }
      .sortedByDescending { it.completedAtMillis }
  }

  val listState = rememberLazyListState()
  val heroHazeState = rememberHazeState()

  val expandedHeroHeight = 84.dp
  val compactHeroHeight = 56.dp
  val collapseRangePx = with(density) { 88.dp.toPx() }.coerceAtLeast(1f)

  val rawCollapse by remember(collapseRangePx) {
    derivedStateOf {
      if (listState.firstVisibleItemIndex > 0) {
        1f
      } else {
        (listState.firstVisibleItemScrollOffset / collapseRangePx).coerceIn(0f, 1f)
      }
    }
  }
  val collapseProgress by animateFloatAsState(
    targetValue = rawCollapse,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.78f, stiffness = 420f),
    label = "semana_hero_collapse"
  )
  val p = collapseProgress.coerceIn(0f, 1f)
  val subtitleAlpha = (1f - p * 2.4f).coerceIn(0f, 1f)

  val isScrolled by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
  }
  LaunchedEffect(isScrolled) {
    onScrolledChanged(isScrolled)
  }

  val createInteraction = rememberBounceInteractionSource()

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .padding(horizontal = 20.dp)
        .testTag("plan_lazy_list"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 124.dp)
    ) {
      // 1. Espacio para el hero colapsable
      item(key = "plan_header") {
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(expandedHeroHeight)
        )
      }

      // 2. EL CALENDARIO GRANDE (5 semanas de puntos con pop escalonado de 20ms)
      item(key = "plan_weekly_strip") {
        StaggeredEntrance(index = 0) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("card_plan_dot_matrix")
          ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (firstDayOfWeek == FirstDayOfWeek.SUNDAY) "Ritmo · Dom – Sáb" else "Ritmo · Lun – Dom",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textSecondary
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                  Text(
                    text = "$activeDaysInWeek",
                    style = MaterialTheme.typography.displayMedium.copy(
                      fontFeatureSettings = "tnum"
                    ),
                    color = eqColors.textPrimary
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = "/ 7 días activos",
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontFeatureSettings = "tnum"
                    ),
                    color = eqColors.textSecondary,
                    modifier = Modifier.padding(bottom = 5.dp)
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(50),
                color = eqColors.surfaceVariant,
                border = BorderStroke(0.8.dp, eqColors.hairlineBorder)
              ) {
                Text(
                  text = "$totalActionsLast14Days acciones · 14d",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = if (totalActionsLast14Days > 0) eqColors.accentText else eqColors.textSecondary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Días de la semana
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              currentWeekDays.forEach { day ->
                Text(
                  text = day.dayLetter,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                  ),
                  color = if (day.isToday) eqColors.accentPrimary else eqColors.textTertiary,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.weight(1f)
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Matriz de puntos (5 semanas = 35 días) con pop escalonado de 20ms
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              dotMatrixWeeks.forEachIndexed { weekIdx, week ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  week.forEachIndexed { dayIdx, day ->
                    val dotStaggerIndex = weekIdx * 7 + dayIdx
                    Box(
                      modifier = Modifier.weight(1f),
                      contentAlignment = Alignment.Center
                    ) {
                      DotMatrixDayCell(
                        day = day,
                        staggerIndex = dotStaggerIndex,
                        animScale = animScale
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Leyenda discreta
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Últimas 5 semanas",
                style = MaterialTheme.typography.labelSmall,
                color = eqColors.textTertiary
              )

              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                DotLegendItem(dotColor = eqColors.surfaceVariant, label = "0")
                DotLegendItem(dotColor = eqColors.accentPrimary, label = "1")
                DotLegendItem(dotColor = eqColors.textPrimary, label = "2+")
              }
            }
          }
        }
        }
      }

      // 3. Fila de racha compacta y congelación
      item(key = "plan_streak_compact_row") {
        StaggeredEntrance(index = 1) {
          val safeStreak = userProfile.activeStreakDays.coerceAtLeast(0)
          val safeExp = userProfile.exp.coerceAtLeast(0)
          val canFreezeStreak = safeStreak >= 2 && safeExp >= 100
          val freezeInteraction = rememberBounceInteractionSource()

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("card_semana_streak_freeze")
          ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(eqColors.surfaceVariant),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Outlined.LocalFireDepartment,
                  contentDescription = "Racha",
                  tint = if (safeStreak > 0) eqColors.streakFlame else eqColors.textTertiary,
                  modifier = Modifier.size(18.dp)
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Racha de $safeStreak ${if (safeStreak == 1) "día" else "días"}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.textPrimary
                )
                Text(
                  text = when {
                    isFrozenToday -> freezeMessage ?: "Protegida hoy. Mañana te esperamos"
                    !freezeMessage.isNullOrBlank() -> freezeMessage
                    canFreezeStreak -> "Puedes protegerla hoy por 100 EXP"
                    else -> "Disponible desde 2 días de racha y 100 EXP"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = eqColors.textSecondary
                )
              }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (isFrozenToday) {
              Surface(
                shape = RoundedCornerShape(50),
                color = eqColors.infoContainer,
                border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
                modifier = Modifier.testTag("semana_frozen_banner")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AcUnit,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = "Protegida",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textPrimary
                  )
                }
              }
            } else {
              OutlinedButton(
                onClick = onFreezeStreak,
                enabled = canFreezeStreak && !isFreezingStreak,
                interactionSource = freezeInteraction,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = eqColors.surfaceVariant,
                  contentColor = eqColors.textPrimary,
                  disabledContainerColor = eqColors.surfaceVariant.copy(alpha = 0.45f),
                  disabledContentColor = eqColors.textTertiary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .then(
                    if (canFreezeStreak && !isFreezingStreak) {
                      Modifier.bouncyScale(freezeInteraction, scaleDown = 0.96f)
                    } else {
                      Modifier
                    }
                  )
                  .testTag("btn_freeze_streak_semana")
              ) {
                Icon(
                  imageVector = Icons.Outlined.AcUnit,
                  contentDescription = null,
                  tint = if (canFreezeStreak) eqColors.accentPrimary else eqColors.textTertiary,
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "Congelar",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
              }
            }
          }
        }
        }
      }

      // 4. Segmented Control: Hábitos / Reflexiones / Reto
      item(key = "semana_segmented_row") {
        StaggeredEntrance(index = 2) {
          val segmentOptions = listOf("Hábitos", "Reflexiones", "Reto")
          val segmentTags = listOf("semana_tab_habitos", "semana_tab_reflexiones", "semana_tab_reto")

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            segmentOptions.forEachIndexed { idx, title ->
              val isSelected = selectedSegmentIndex == idx
              val chipInteraction = rememberBounceInteractionSource()
              val chipBg by animateColorAsState(
                targetValue = if (isSelected) eqColors.ctaPill else Color.Transparent,
                animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
                label = "seg_bg_$idx"
              )
              val chipTextColor by animateColorAsState(
                targetValue = if (isSelected) eqColors.onCtaPill else eqColors.textSecondary,
                animationSpec = equilibrioTween(160, animScale),
                label = "seg_text_$idx"
              )

              Surface(
                onClick = { selectedSegmentIndex = idx },
                interactionSource = chipInteraction,
                shape = RoundedCornerShape(16.dp),
                color = chipBg,
                modifier = Modifier
                  .weight(1f)
                  .height(40.dp)
                  .bouncyScale(chipInteraction, scaleDown = 0.96f)
                  .testTag(segmentTags[idx])
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = chipTextColor
                  )
                }
              }
            }
          }
        }
        }
      }

      // 5. Panel inferior animado con fade + 8dp que cambia según el segmented
      item(key = "semana_panel_content") {
        StaggeredEntrance(index = 3) {
        AnimatedContent(
          targetState = selectedSegmentIndex,
          transitionSpec = {
            val slidePx = with(density) { 8.dp.roundToPx() }
            val enterFade = if (animScale <= 0f) snap<Float>() else tween<Float>((220 * animScale).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)
            val enterSlide = if (animScale <= 0f) snap<IntOffset>() else tween<IntOffset>((220 * animScale).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)
            val exitFade = if (animScale <= 0f) snap<Float>() else tween<Float>((150 * animScale).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)
            (fadeIn(enterFade) + slideInVertically(enterSlide) { slidePx }) togetherWith fadeOut(exitFade)
          },
          label = "semana_panel_switch"
        ) { segment ->
          when (segment) {
            0 -> {
              // Panel: Hábitos
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Tus hábitos programados",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = "${customAndHabitMissions.size} activos",
                    style = MaterialTheme.typography.labelSmall,
                    color = eqColors.textTertiary
                  )
                }

                if (customAndHabitMissions.isEmpty()) {
                  val emptyCreateInteraction = rememberBounceInteractionSource()
                  Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = eqColors.surfaceCard,
                    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("plan_custom_empty_card")
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                      horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                      val emptyHabitsLottie by rememberLottieComposition(
                        LottieCompositionSpec.RawRes(R.raw.lottie_empty_serenity)
                      )
                      Box(
                        modifier = Modifier
                          .size(56.dp)
                          .clip(CircleShape)
                          .background(eqColors.surfaceVariant),
                        contentAlignment = Alignment.Center
                      ) {
                        if (emptyHabitsLottie != null) {
                          LottieAnimation(
                            composition = emptyHabitsLottie,
                            isPlaying = animScale > 0f,
                            iterations = 1,
                            modifier = Modifier.size(46.dp)
                          )
                        } else {
                          Icon(
                            imageVector = Icons.Outlined.EventRepeat,
                            contentDescription = null,
                            tint = eqColors.accentPrimary,
                            modifier = Modifier.size(22.dp)
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(10.dp))
                      Text(
                        text = "Tu ritmo semanal empieza aquí",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = eqColors.textPrimary,
                        textAlign = TextAlign.Center
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "Diseña hábitos diarios o para días específicos para llenar tu calendario de puntos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = eqColors.textSecondary,
                        textAlign = TextAlign.Center
                      )
                      Spacer(modifier = Modifier.height(14.dp))
                      Button(
                        onClick = onOpenCreateMission,
                        interactionSource = emptyCreateInteraction,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = eqColors.ctaPill,
                          contentColor = eqColors.onCtaPill
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        modifier = Modifier
                          .height(44.dp)
                          .bouncyScale(emptyCreateInteraction, scaleDown = 0.96f)
                          .testTag("btn_plan_empty_create")
                      ) {
                        Icon(
                          imageVector = Icons.Default.Add,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = "Crear hábito",
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                      }
                    }
                  }
                } else {
                  customAndHabitMissions.forEachIndexed { idx, mission ->
                    CompactMissionCard(
                      mission = mission,
                      onContinue = { onViewMissionDetails(mission) }
                    )
                  }
                }
              }
            }

            1 -> {
              // Panel: Reflexiones
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Diario de reflexiones",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = "${reflectionEntries.size} registradas",
                    style = MaterialTheme.typography.labelSmall,
                    color = eqColors.textTertiary
                  )
                }

                if (reflectionEntries.isEmpty()) {
                  EmptyReflectionsCard()
                } else {
                  reflectionEntries.forEachIndexed { idx, record ->
                    ReflectionDiaryEntryCard(
                      record = record,
                      mission = onResolveMissionById(record.missionId),
                      onEditReflection = onEditReflection
                    )
                  }
                }
              }
            }

            else -> {
              // Panel: Reto de la semana
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  text = "Reto semanal en curso",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )

                if (acceptedWeeklyChallenge != null) {
                  WeeklyChallengeCard(
                    challenge = acceptedWeeklyChallenge,
                    isAccepted = true,
                    isCompleted = acceptedWeeklyChallenge.isCompleted,
                    onAcceptChallenge = {},
                    onViewDetails = { onViewMissionDetails(acceptedWeeklyChallenge) }
                  )
                } else {
                  Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = eqColors.surfaceCard,
                    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                      horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                      val emptyChallengeLottie by rememberLottieComposition(
                        LottieCompositionSpec.RawRes(R.raw.lottie_calm_orbit)
                      )
                      Box(
                        modifier = Modifier
                          .size(56.dp)
                          .clip(CircleShape)
                          .background(eqColors.surfaceVariant),
                        contentAlignment = Alignment.Center
                      ) {
                        if (emptyChallengeLottie != null) {
                          LottieAnimation(
                            composition = emptyChallengeLottie,
                            isPlaying = animScale > 0f,
                            iterations = 1,
                            modifier = Modifier.size(46.dp)
                          )
                        } else {
                          Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = null,
                            tint = eqColors.accentPrimary,
                            modifier = Modifier.size(22.dp)
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(10.dp))
                      Text(
                        text = "No has aceptado el reto semanal",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = eqColors.textPrimary
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "El reto semanal otorga +80 EXP fuera del tope diario para acelerar tu equilibrio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = eqColors.textSecondary,
                        textAlign = TextAlign.Center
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

      item(key = "plan_bottom_space") {
        Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
      }
    }

    // Hero colapsable de árbol único (SOLO título "Tu semana" y botón "Nuevo") con blur Haze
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
          state = listState,
          orientation = Orientation.Vertical,
          reverseDirection = true
        ),
      contentAlignment = Alignment.TopCenter
    ) {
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
        val maxTitleWidth = (maxWidth - 104.dp).coerceAtLeast(160.dp)
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .widthIn(max = maxTitleWidth)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              val titleScale = lerp(1f, 0.66f, p)
              scaleX = titleScale
              scaleY = titleScale
              translationY = with(density) { lerp(10.dp.toPx(), 15.dp.toPx(), p) }
            }
        ) {
          Text(
            text = "Tu semana",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("semana_hero_title")
          )
          if (subtitleAlpha > 0.01f) {
            Text(
              text = "Consistencia diaria para transformar tu hexágono",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )
          }
        }

        Surface(
          onClick = onOpenCreateMission,
          interactionSource = createInteraction,
          shape = RoundedCornerShape(50),
          color = eqColors.ctaPill,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .graphicsLayer {
              transformOrigin = TransformOrigin(1f, 0f)
              val btnScale = lerp(1f, 0.90f, p)
              scaleX = btnScale
              scaleY = btnScale
              translationY = with(density) { lerp(12.dp.toPx(), 8.dp.toPx(), p) }
            }
            .minimumInteractiveComponentSize()
            .bouncyScale(createInteraction, scaleDown = 0.96f)
            .testTag("btn_plan_create_mission")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              tint = eqColors.onCtaPill,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Nuevo",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = eqColors.onCtaPill
            )
          }
        }
      }
    }
  }
}

/**
 * Celda de punto del calendario de 5 semanas con pop escalonado de 20ms.
 */
@Composable
private fun DotMatrixDayCell(
  day: DayActivitySummary,
  staggerIndex: Int,
  animScale: Float
) {
  val eqColors = MaterialTheme.equilibrioColors
  val dotSize = if (day.isToday) 14.dp else 12.dp
  val dotColor = when {
    day.isFuture -> eqColors.surfaceCard
    day.completedCount >= 2 -> eqColors.textPrimary
    day.completedCount == 1 -> eqColors.accentPrimary
    else -> eqColors.surfaceVariant
  }

  var isPopped by remember { mutableStateOf(animScale <= 0f) }
  LaunchedEffect(staggerIndex, animScale) {
    if (animScale > 0f) {
      delay((staggerIndex * 20 * animScale).toLong().coerceAtLeast(0L))
      isPopped = true
    }
  }

  val popScale by animateFloatAsState(
    targetValue = if (isPopped) 1f else 0f,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "dot_pop_$staggerIndex"
  )

  Box(
    modifier = Modifier
      .size(22.dp)
      .graphicsLayer {
        scaleX = popScale
        scaleY = popScale
      },
    contentAlignment = Alignment.Center
  ) {
    if (day.isToday) {
      Box(
        modifier = Modifier
          .size(20.dp)
          .clip(CircleShape)
          .border(1.1.dp, eqColors.accentPrimary, CircleShape)
      )
    }
    Box(
      modifier = Modifier
        .size(dotSize)
        .clip(CircleShape)
        .background(dotColor)
        .then(
          if (day.isFuture) {
            Modifier.border(0.8.dp, eqColors.hairlineBorder, CircleShape)
          } else {
            Modifier
          }
        )
    )
  }
}

@Composable
private fun DotLegendItem(
  dotColor: Color,
  label: String
) {
  val eqColors = MaterialTheme.equilibrioColors
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(dotColor)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      color = eqColors.textTertiary
    )
  }
}
