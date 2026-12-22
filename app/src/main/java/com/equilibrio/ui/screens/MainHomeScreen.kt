package com.equilibrio.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.ProfilePhotoStorage
import com.equilibrio.data.StepSuggestionEngine
import com.equilibrio.data.StreakFreezeResult
import com.equilibrio.data.db.MissionEntity
import com.equilibrio.domain.CompletionRecord
import com.equilibrio.domain.DailyMessageContent
import com.equilibrio.domain.DailyMessageEngine
import com.equilibrio.data.RemoteContentRepository
import com.equilibrio.domain.DailyMessageKind
import com.equilibrio.domain.HabitScheduleEvaluator
import com.equilibrio.domain.HexagonCalculator
import com.equilibrio.domain.WeeklyChallengeProvider
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.CosmeticCatalog
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.GamificationStats
import com.equilibrio.model.MissionRewardResult
import com.equilibrio.model.MissionsProvider
import com.equilibrio.model.UserProfile
import com.equilibrio.notifications.NotificationScheduler
import com.equilibrio.ui.HomeTab
import com.equilibrio.ui.components.DimensionConfettiBurst
import com.equilibrio.ui.components.DimensionConfettiTrigger
import com.equilibrio.ui.components.LevelUpCelebrationOverlay
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.formatReadableReflectionDate
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.Manrope
import com.equilibrio.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class UndoableCompletion(
  val mission: BalanceMission,
  val date: String,
  val timestamp: Long
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MainHomeScreen(
  userProfile: UserProfile,
  report: AssessmentReport,
  onOpenReport: () -> Unit,
  onUpdateGoal: (String) -> Unit,
  selectedTab: Int = HomeTab.DEFAULT.index,
  onSelectTab: ((Int) -> Unit)? = null,
  onUpdateGoalWithReason: (String, String) -> Unit = { goal, _ -> onUpdateGoal(goal) },
  onUpdateProfileIdentity: (String, String, String) -> Unit = { _, _, _ -> },
  onUpdateProfilePhoto: (String?) -> Unit = {},
  onSyncNow: (onComplete: (Boolean, String) -> Unit) -> Unit = { cb -> cb(true, "Sincronizado") },
  onConnectCloud: (openEmailDirectly: Boolean) -> Unit = {},
  onSignOut: (() -> Unit)? = null,
  onDeleteAccount: (() -> Unit)? = null,
  pendingMissionId: String? = null,
  onPendingMissionConsumed: (String) -> Unit = {},
  modifier: Modifier = Modifier
) {
  var fallbackTab by remember { mutableIntStateOf(selectedTab.coerceIn(0, 3)) }
  val currentTab = (if (onSelectTab != null) selectedTab else fallbackTab).coerceIn(0, 3)
  val setTab: (Int) -> Unit = { tab ->
    val clamped = tab.coerceIn(0, 3)
    if (onSelectTab != null) onSelectTab(clamped) else fallbackTab = clamped
  }

  var isFabExpanded by remember { mutableStateOf(false) }
  var showCreateMissionDialog by remember { mutableStateOf(false) }
  var showSettingsScreen by remember { mutableStateOf(false) }
  var pendingHabitToConfirm by remember { mutableStateOf<BalanceMission?>(null) }

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val balanceRepository = remember { BalanceRepository(context) }
  val animScale = rememberAnimatorDurationScale()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val hazeState = rememberHazeState()
  val dailyPopupHazeState = rememberHazeState()

  val liveProfile by balanceRepository.userProfileFlow.collectAsStateWithLifecycle(initialValue = userProfile)
  val syncedProfile = remember(liveProfile, userProfile) {
    liveProfile.copy(
      name = userProfile.name.ifBlank { liveProfile.name },
      photoUri = if (liveProfile.name.isNotBlank()) liveProfile.photoUri else userProfile.photoUri,
      zodiacSign = userProfile.zodiacSign.ifBlank { liveProfile.zodiacSign },
      zodiacSymbol = userProfile.zodiacSymbol.ifBlank { liveProfile.zodiacSymbol },
      monthlyGoal = userProfile.monthlyGoal.ifBlank { liveProfile.monthlyGoal }
    )
  }

  val realScoresFloat by balanceRepository.realScoresFloat.collectAsStateWithLifecycle(initialValue = emptyMap())
  val realScores by balanceRepository.realScores.collectAsStateWithLifecycle(initialValue = emptyMap())
  val expByDimension14d by balanceRepository.expByDimension14d.collectAsStateWithLifecycle(initialValue = emptyMap())
  val completionsLast14Days by balanceRepository.completionsLast14Days.collectAsStateWithLifecycle(initialValue = emptyList())
  val allCompletions by balanceRepository.allCompletions.collectAsStateWithLifecycle(initialValue = emptyList())
  val actionsByDimension14d by balanceRepository.actionsByDimension14d.collectAsStateWithLifecycle(initialValue = emptyMap())
  val todayCompletions by balanceRepository.todayCompletions.collectAsStateWithLifecycle(initialValue = emptyList())
  val todayCompletedIds by balanceRepository.todayCompletedMissionIds.collectAsStateWithLifecycle(initialValue = emptySet())
  val savedMissionIds by balanceRepository.savedMissionIds.collectAsStateWithLifecycle(initialValue = emptySet())
  val customMissionsEntities by balanceRepository.customMissions.collectAsStateWithLifecycle(initialValue = emptyList())
  val dailyPlanEntries by balanceRepository.todayDailyPlan.collectAsStateWithLifecycle(initialValue = emptyList())
  val currentDayKey by balanceRepository.currentDayKey.collectAsStateWithLifecycle()
  val isFrozenToday by balanceRepository.isFrozenToday.collectAsStateWithLifecycle(initialValue = false)
  val pausedHabitMissionIdsToday by balanceRepository.pausedHabitMissionIdsToday.collectAsStateWithLifecycle(initialValue = emptySet())
  val weeklyReview by balanceRepository.weeklyReview.collectAsStateWithLifecycle(
    initialValue = com.equilibrio.domain.WeeklyReviewSummary()
  )
  val longTermProgress by balanceRepository.longTermProgress.collectAsStateWithLifecycle(
    initialValue = com.equilibrio.domain.LongTermProgressSummary()
  )
  val acceptedWeeklyChallengeId by balanceRepository.acceptedWeeklyChallengeId.collectAsStateWithLifecycle(initialValue = null)
  val notificationPrefs by balanceRepository.notificationPreferences.collectAsStateWithLifecycle(
    initialValue = balanceRepository.readNotificationPreferences()
  )
  val appPrefs by balanceRepository.appPreferences.collectAsStateWithLifecycle(
    initialValue = balanceRepository.readAppPreferences()
  )
  val unlockedCosmeticIds by balanceRepository.unlockedCosmeticIds.collectAsStateWithLifecycle(
    initialValue = emptySet()
  )

  var freezeFeedbackMessage by remember { mutableStateOf<String?>(null) }
  var transientToastMessage by remember { mutableStateOf<String?>(null) }
  var inFlightMissionIds by remember { mutableStateOf(emptySet<String>()) }
  var inFlightSwapSlots by remember { mutableStateOf(emptySet<Int>()) }
  var isFreezingStreak by remember { mutableStateOf(false) }

  var dismissedDailyMessageKey by remember { mutableStateOf<String?>(null) }
  var initialDailyMessageResolved by remember { mutableStateOf(false) }
  var activeDailyMessage by remember { mutableStateOf<DailyMessageContent?>(null) }

  LaunchedEffect(currentDayKey, todayCompletions, syncedProfile.name, syncedProfile.activeStreakDays) {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val lastMorning = balanceRepository.assessmentRepository.getLastMorningMessageDate()
    val lastEvening = balanceRepository.assessmentRepository.getLastEveningMessageDate()
    if (!initialDailyMessageResolved) {
      val localCandidate = DailyMessageEngine.resolveMessageForOpen(
        userName = syncedProfile.name,
        hourOfDay = hour,
        todayKey = currentDayKey,
        lastMorningDate = lastMorning,
        lastEveningDate = lastEvening,
        todayCompletions = todayCompletions,
        activeStreakDays = syncedProfile.activeStreakDays
      )
      val remoteMorning = RemoteContentRepository.cachedDailyMessage(context, currentDayKey)
      val candidate = localCandidate?.let { msg ->
        if (msg.kind == DailyMessageKind.MORNING_GREETING && remoteMorning != null) {
          msg.copy(
            title = remoteMorning.title.ifBlank { msg.title },
            body = remoteMorning.body.ifBlank { msg.body }
          )
        } else {
          msg
        }
      }
      initialDailyMessageResolved = true
      if (candidate != null) {
        activeDailyMessage = candidate
        withContext(Dispatchers.IO) {
          balanceRepository.assessmentRepository.markDailyMessageSeen(candidate.kind, candidate.dateKey)
        }
      }
    } else if (activeDailyMessage?.kind == DailyMessageKind.EVENING_RECAP) {
      val refreshed = DailyMessageEngine.resolveMessageForOpen(
        userName = syncedProfile.name,
        hourOfDay = hour,
        todayKey = currentDayKey,
        lastMorningDate = "",
        lastEveningDate = "",
        todayCompletions = todayCompletions,
        activeStreakDays = syncedProfile.activeStreakDays
      )
      if (refreshed != null && dismissedDailyMessageKey != "${refreshed.dateKey}_${refreshed.kind}") {
        activeDailyMessage = refreshed
      }
    }
  }
  val visibleDailyMessage = activeDailyMessage?.takeIf {
    dismissedDailyMessageKey != "${it.dateKey}_${it.kind}"
  }
  var lastDisplayedDailyMessage by remember { mutableStateOf<DailyMessageContent?>(null) }
  LaunchedEffect(visibleDailyMessage) {
    if (visibleDailyMessage != null) {
      lastDisplayedDailyMessage = visibleDailyMessage
    }
  }
  val dismissDailyPopup: () -> Unit = {
    (visibleDailyMessage ?: lastDisplayedDailyMessage)?.let { msg ->
      dismissedDailyMessageKey = "${msg.dateKey}_${msg.kind}"
    }
  }

  LaunchedEffect(transientToastMessage) {
    if (transientToastMessage != null) {
      delay(2600L)
      transientToastMessage = null
    }
  }

  LaunchedEffect(currentTab, report.scores, appPrefs.dailyGoalCount) {
    withContext(Dispatchers.IO) {
      runCatching {
        balanceRepository.refreshDayIfNeeded()
        if (currentTab == HomeTab.HOY.index) {
          balanceRepository.ensureDailyPlanForToday(report.scores)
        }
      }
    }
  }

  val liveHarmonyPercentage = remember(realScores, report.scores) {
    HexagonCalculator.calculateLiveHarmonyPercentage(realScores, report.scores)
  }

  var selectedDimensionForDetail by remember { mutableStateOf<Int?>(null) }
  var activeDetailMissionId by remember { mutableStateOf<String?>(null) }
  var editingReflectionRecord by remember { mutableStateOf<CompletionRecord?>(null) }
  var levelUpCelebration by remember { mutableStateOf<MissionRewardResult?>(null) }
  var confettiTrigger by remember { mutableStateOf<DimensionConfettiTrigger?>(null) }
  var undoableCompletion by remember { mutableStateOf<UndoableCompletion?>(null) }

  LaunchedEffect(undoableCompletion) {
    if (undoableCompletion != null) {
      delay(4500L)
      undoableCompletion = null
    }
  }

  val eqColors = MaterialTheme.equilibrioColors

  fun executeMissionCompletion(mission: BalanceMission) {
    if (mission.id.isBlank() || mission.id in inFlightMissionIds) return
    inFlightMissionIds = inFlightMissionIds + mission.id
    val completionDate = balanceRepository.dayKey.today()
    val dimColor = eqColors.dimensionColor(mission.dimensionIndex)
    // Háptico único y sin toast; confeti del color de la dimensión + deshacer
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    scope.launch {
      try {
        val result = withContext(Dispatchers.IO) {
          runCatching {
            balanceRepository.completeMissionWithReward(
              missionId = mission.id,
              dimensionIndex = mission.dimensionIndex.coerceIn(0, 5),
              expAwarded = mission.expReward.coerceAtLeast(0),
              countsTowardDailyCap = mission.countsTowardDailyCap
            )
          }.getOrNull()
        }
        val ts = System.currentTimeMillis()
        confettiTrigger = DimensionConfettiTrigger(id = ts, dimensionColor = dimColor)
        undoableCompletion = UndoableCompletion(
          mission = mission,
          date = completionDate,
          timestamp = ts
        )
        if (result?.leveledUp == true) {
          levelUpCelebration = result
        }
      } finally {
        inFlightMissionIds = inFlightMissionIds - mission.id
      }
    }
  }

  fun attemptCompleteMission(mission: BalanceMission) {
    val isAlreadyCompleted = todayCompletedIds.contains(mission.id)
    if (mission.isHabit && !mission.isHabitScheduledToday && !isAlreadyCompleted) {
      return
    }
    if (mission.isHabit && !isAlreadyCompleted && appPrefs.confirmHabitCompletion) {
      pendingHabitToConfirm = mission
    } else {
      executeMissionCompletion(mission)
    }
  }

  BackHandler(enabled = levelUpCelebration != null) {
    levelUpCelebration = null
  }
  BackHandler(enabled = visibleDailyMessage != null && !showSettingsScreen && levelUpCelebration == null) {
    dismissDailyPopup()
  }
  BackHandler(
    enabled = currentTab != HomeTab.HOY.index &&
      !isFabExpanded &&
      levelUpCelebration == null &&
      visibleDailyMessage == null &&
      !showSettingsScreen &&
      pendingHabitToConfirm == null &&
      !showCreateMissionDialog &&
      selectedDimensionForDetail == null &&
      activeDetailMissionId == null &&
      editingReflectionRecord == null
  ) {
    setTab(HomeTab.HOY.index)
  }
  BackHandler(enabled = isFabExpanded && levelUpCelebration == null && visibleDailyMessage == null && !showSettingsScreen) {
    isFabExpanded = false
  }

  val allMissions = remember(
    report.scores,
    realScores,
    customMissionsEntities,
    todayCompletedIds,
    todayCompletions,
    savedMissionIds,
    currentDayKey
  ) {
    val weakDimensionIndices = DimensionsProvider.dimensions
      .sortedBy { report.scores[it.index] ?: 5 }
      .mapIndexedNotNull { rank, dim ->
        val score = report.scores[dim.index] ?: 5
        val realScore = realScores[dim.index] ?: 0
        if ((score <= 6 || rank < 2) && realScore < 8) dim.index else null
      }
      .toSet()

    val base = MissionsProvider.generateMissionsForUser(report.scores)
    val custom = customMissionsEntities.map { entity ->
      val dim = DimensionsProvider.dimensions.getOrNull(entity.dimensionIndex) ?: DimensionsProvider.dimensions[0]
      val isWeak = weakDimensionIndices.contains(entity.dimensionIndex)
      val boostedExp = if (isWeak) (entity.expReward * 1.5).toInt() else entity.expReward

      BalanceMission(
        id = entity.id,
        dimensionIndex = entity.dimensionIndex,
        dimensionTitle = dim.title,
        title = entity.title,
        summary = entity.description.take(70),
        description = entity.description,
        steps = listOf(
          "Paso 1 (Preparación): Define tu espacio y propósito para ${entity.title}.",
          "Paso 2 (Ejecución): Realiza la actividad con presencia durante ${entity.durationLabel}.",
          "Paso 3 (Reflexión): Agradece tu compromiso con tu bienestar integral."
        ),
        benefit = entity.benefit,
        durationLabel = entity.durationLabel,
        durationMinutes = entity.durationMinutes,
        baseExpReward = entity.expReward,
        isWeaknessFocus = isWeak,
        hasMultiplier = isWeak,
        expReward = boostedExp,
        isCompleted = false,
        isSavedForLater = false,
        isCustom = true,
        difficulty = entity.difficulty,
        frequency = entity.frequency,
        isHabit = entity.isHabit,
        habitDays = HabitScheduleEvaluator.parseHabitDays(entity.habitDays),
        habitRepeatWeeks = entity.habitRepeatWeeks.coerceIn(1, 8),
        habitEndRule = entity.habitEndRule,
        createdAtMillis = entity.createdAtMillis
      ).withHabitSchedule(balanceRepository.dayKey)
    }.filter { !it.isHabitExpired }

    val todayCompletionMap = todayCompletions.associateBy { it.missionId }
    (custom + base).map { m ->
      val todayRecord = todayCompletionMap[m.id]
      m.copy(
        isCompleted = todayCompletedIds.contains(m.id),
        isSavedForLater = savedMissionIds.contains(m.id),
        helpfulRating = todayRecord?.helpfulness,
        reflectionNote = todayRecord?.reflectionNote ?: ""
      )
    }
  }

  val todayCompletionMap = remember(todayCompletions) {
    todayCompletions.associateBy { it.missionId }
  }

  val weeklyChallenge = remember(realScores, report.scores, currentDayKey, todayCompletedIds, todayCompletionMap, savedMissionIds) {
    val weekSeedKey = WeeklyChallengeProvider.currentIsoWeekSeed(balanceRepository.dayKey).seedKey
    val remoteWeekly = RemoteContentRepository.cachedWeeklyChallenge(context, weekSeedKey)
    val baseChallenge = if (remoteWeekly != null) {
      WeeklyChallengeProvider.buildRemoteChallenge(remoteWeekly, balanceRepository.dayKey)
    } else {
      WeeklyChallengeProvider.getChallengeForWeek(
        realScores = realScores,
        perceivedScores = report.scores,
        dayKey = balanceRepository.dayKey
      )
    }
    val todayRecord = todayCompletionMap[baseChallenge.id]
    baseChallenge.copy(
      isCompleted = todayCompletedIds.contains(baseChallenge.id),
      isSavedForLater = savedMissionIds.contains(baseChallenge.id),
      helpfulRating = todayRecord?.helpfulness,
      reflectionNote = todayRecord?.reflectionNote ?: ""
    )
  }

  val isWeeklyChallengeAccepted = remember(acceptedWeeklyChallengeId, weeklyChallenge.id) {
    acceptedWeeklyChallengeId == weeklyChallenge.id
  }

  val acceptedWeeklyChallenge = remember(isWeeklyChallengeAccepted, weeklyChallenge) {
    if (isWeeklyChallengeAccepted) weeklyChallenge else null
  }

  fun resolveMissionById(missionId: String): BalanceMission? {
    if (missionId == weeklyChallenge.id) return weeklyChallenge
    return allMissions.find { it.id == missionId }
      ?: WeeklyChallengeProvider.findById(missionId)
      ?: MissionsProvider.findTwoMinuteMissionById(missionId)?.let { twoMin ->
        val todayRecord = todayCompletionMap[twoMin.id]
        twoMin.copy(
          isCompleted = todayCompletedIds.contains(twoMin.id),
          isSavedForLater = savedMissionIds.contains(twoMin.id),
          helpfulRating = todayRecord?.helpfulness,
          reflectionNote = todayRecord?.reflectionNote ?: ""
        )
      }
  }

  val currentDetailMission = remember(activeDetailMissionId, editingReflectionRecord, allMissions, weeklyChallenge) {
    val record = editingReflectionRecord
    if (record != null) {
      val resolved = resolveMissionById(record.missionId)
        ?: BalanceMission(
          id = record.missionId,
          dimensionIndex = record.dimensionIndex,
          dimensionTitle = DimensionsProvider.dimensions.getOrNull(record.dimensionIndex)?.title ?: "Equilibrio",
          title = "Acción de equilibrio",
          description = "Reflexión guardada de tu jornada.",
          benefit = "Registrar cómo te sientes ayuda a personalizar tu camino.",
          durationLabel = "10 min"
        )
      resolved.copy(
        isCompleted = true,
        helpfulRating = record.helpfulness,
        reflectionNote = record.reflectionNote
      )
    } else {
      activeDetailMissionId?.let { resolveMissionById(it) }
    }
  }

  LaunchedEffect(activeDetailMissionId, editingReflectionRecord, currentDetailMission) {
    if (activeDetailMissionId != null && editingReflectionRecord == null && currentDetailMission == null) {
      activeDetailMissionId = null
    }
  }

  LaunchedEffect(pendingMissionId, allMissions, weeklyChallenge) {
    val missionId = pendingMissionId ?: return@LaunchedEffect
    if (resolveMissionById(missionId) != null) {
      activeDetailMissionId = missionId
      onPendingMissionConsumed(missionId)
    }
  }

  val handleFreezeStreak: () -> Unit = {
    if (!isFreezingStreak) {
      isFreezingStreak = true
      scope.launch {
        try {
          val result = withContext(Dispatchers.IO) {
            runCatching { balanceRepository.freezeStreakToday() }
              .getOrElse { StreakFreezeResult(false, "No se pudo proteger la racha ahora.") }
          }
          freezeFeedbackMessage = result.message
          transientToastMessage = result.message
        } finally {
          isFreezingStreak = false
        }
      }
    }
  }

  val fabPillInteraction = rememberBounceInteractionSource()

  val gamificationStats = remember(
    syncedProfile.exp,
    syncedProfile.expToday,
    syncedProfile.completedMissions,
    syncedProfile.activeStreakDays,
    todayCompletedIds,
    savedMissionIds
  ) {
    GamificationStats(
      totalExp = syncedProfile.exp,
      expToday = syncedProfile.expToday,
      completedMissionsCount = syncedProfile.completedMissions,
      activeStreakDays = syncedProfile.activeStreakDays,
      completedMissionIds = todayCompletedIds,
      savedMissionIds = savedMissionIds
    )
  }
  val customMissionsCount = remember(allMissions) { allMissions.count { it.isCustom } }

  // Lienzo raíz con SharedTransitionLayout (avatar -> tarjeta de perfil) y soporte de blur real nativo en Android 12+
  SharedTransitionLayout {
    val sharedTransitionScope = this
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(eqColors.canvasBackground)
    ) {
    // 0. Contenedor raíz de Home (fuente Haze para el pop-up centrado de mensaje del día)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = dailyPopupHazeState) else Modifier)
    ) {
    // 1. Contenido principal desplazable (registrado como hazeSource para blur real bajo nav pill)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = hazeState) else Modifier)
    ) {
      AnimatedContent(
        targetState = currentTab,
        contentKey = { tab -> tab },
        transitionSpec = {
          // Dirección según la posición del botón en la barra inferior:
          // - destino a la DERECHA (índice mayor): la pantalla nueva entra
          //   desde la derecha y la anterior sale por la izquierda.
          // - destino a la IZQUIERDA (índice menor): entra desde la izquierda
          //   y la anterior sale por la derecha.
          // El recorrido crece con la distancia entre destinos (1..3 pasos).
          val goingRight = targetState > initialState
          val stepDistance = kotlin.math.abs(targetState - initialState).coerceIn(1, 3)
          val travelFraction = (0.22f + 0.09f * stepDistance).coerceAtMost(0.48f)
          val slideSpec = equilibrioSpring<IntOffset>(
            animatorScale = animScale,
            dampingRatio = 0.86f,
            stiffness = 360f
          )
          val enterFadeSpec = equilibrioTween<Float>(
            durationMillis = 190,
            animatorScale = animScale,
            easing = FastOutSlowInEasing
          )
          val exitFadeSpec = equilibrioTween<Float>(
            durationMillis = 160,
            animatorScale = animScale,
            easing = FastOutSlowInEasing
          )
          val enter = slideInHorizontally(animationSpec = slideSpec) { fullWidth ->
            val travel = (fullWidth * travelFraction).toInt().coerceAtLeast(1)
            if (goingRight) travel else -travel
          } + fadeIn(animationSpec = enterFadeSpec)
          val exit = slideOutHorizontally(animationSpec = slideSpec) { fullWidth ->
            val travel = (fullWidth * travelFraction).toInt().coerceAtLeast(1)
            if (goingRight) -travel else travel
          } + fadeOut(animationSpec = exitFadeSpec)
          (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        modifier = Modifier.fillMaxSize(),
        label = "home_tab_transition"
      ) { tab ->
        when (tab) {
          HomeTab.HOY.index -> {
            HoySection(
              onOpenCreateMission = { showCreateMissionDialog = true },
              userProfile = syncedProfile,
              report = report,
              realScores = realScores,
              realScoresFloat = realScoresFloat,
              todayCompletedIds = todayCompletedIds,
              allMissions = allMissions,
              selectedDimensionForDetail = selectedDimensionForDetail,
              onSelectDimension = { selectedDimensionForDetail = it },
              onToggleCompleteMission = { mission ->
                attemptCompleteMission(mission)
              },
              onViewMissionDetails = { mission ->
                editingReflectionRecord = null
                activeDetailMissionId = mission.id
              },
              liveHarmonyPercentage = liveHarmonyPercentage,
              onOpenFullReport = onOpenReport,
              onEditGoal = {
                isFabExpanded = false
                showSettingsScreen = true
              },
              onOpenSettings = {
                isFabExpanded = false
                showSettingsScreen = true
              },
              dailyGoalCount = appPrefs.dailyGoalCount,
              dailyPlanEntries = dailyPlanEntries,
              onSwapDailyMission = { slotIndex ->
                if (slotIndex >= 0 && slotIndex !in inFlightSwapSlots) {
                  inFlightSwapSlots = inFlightSwapSlots + slotIndex
                  scope.launch {
                    try {
                      withContext(Dispatchers.IO) {
                        runCatching { balanceRepository.swapDailyMission(slotIndex, report.scores) }
                      }
                    } finally {
                      inFlightSwapSlots = inFlightSwapSlots - slotIndex
                    }
                  }
                }
              },
              onQuickRateMission = { mission, rating ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching {
                      balanceRepository.saveReflectionFeedback(
                        missionId = mission.id,
                        dimensionIndex = mission.dimensionIndex.coerceIn(0, 5),
                        rating = rating,
                        reflectionNote = mission.reflectionNote,
                        expAwarded = mission.expReward.coerceAtLeast(0),
                        countsTowardDailyCap = mission.countsTowardDailyCap
                      )
                    }
                  }
                }
              },
              acceptedWeeklyChallenge = acceptedWeeklyChallenge,
              equippedFrameId = appPrefs.equippedFrameId,
              onSubstituteTwoMinute = { slotIndex, dimensionIndex ->
                if (slotIndex >= 0 && slotIndex !in inFlightSwapSlots) {
                  inFlightSwapSlots = inFlightSwapSlots + slotIndex
                  scope.launch {
                    try {
                      withContext(Dispatchers.IO) {
                        runCatching {
                          balanceRepository.substituteWithTwoMinuteMission(slotIndex, dimensionIndex)
                        }
                      }
                    } finally {
                      inFlightSwapSlots = inFlightSwapSlots - slotIndex
                    }
                  }
                }
              },
              isProfilePanelOpen = showSettingsScreen,
              sharedTransitionScope = sharedTransitionScope
            )
          }

          HomeTab.EXPLORAR.index -> {
            MissionsSection(
              report = report,
              missions = allMissions,
              gamificationStats = gamificationStats,
              onViewMissionDetails = { mission ->
                editingReflectionRecord = null
                activeDetailMissionId = mission.id
              },
              onOpenReport = onOpenReport,
              onOpenCreateMission = { showCreateMissionDialog = true },
              weeklyChallenge = weeklyChallenge,
              isWeeklyChallengeAccepted = isWeeklyChallengeAccepted,
              onAcceptWeeklyChallenge = { challenge ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching { balanceRepository.acceptWeeklyChallenge(challenge) }
                  }
                  transientToastMessage = "Reto de la semana añadido a Hoy y Plan"
                }
              }
            )
          }

          HomeTab.LOGROS.index -> {
            LogrosSection(
              userProfile = syncedProfile,
              realScores = realScores,
              liveHarmonyPercentage = liveHarmonyPercentage,
              completionsCount = syncedProfile.completedMissions,
              customMissionsCount = customMissionsCount,
              weeklyReview = weeklyReview,
              longTermProgress = longTermProgress
            )
          }

          else -> {
            PlanSection(
              userProfile = syncedProfile,
              report = report,
              realScores = realScores,
              completionsLast14Days = completionsLast14Days,
              allMissions = allMissions,
              onViewMissionDetails = { mission ->
                editingReflectionRecord = null
                activeDetailMissionId = mission.id
              },
              onOpenCreateMission = {
                showCreateMissionDialog = true
              },
              onEditGoal = {},
              allCompletions = allCompletions,
              acceptedWeeklyChallenge = acceptedWeeklyChallenge,
              notificationPrefs = notificationPrefs,
              firstDayOfWeek = appPrefs.firstDayOfWeek,
              isFrozenToday = isFrozenToday,
              isFreezingStreak = isFreezingStreak,
              freezeMessage = freezeFeedbackMessage,
              onUpdateNotificationPrefs = { updatedPrefs ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching {
                      balanceRepository.updateNotificationPreferences(updatedPrefs)
                      NotificationScheduler.syncSchedules(context, updatedPrefs)
                    }
                  }
                }
              },
              onFreezeStreak = handleFreezeStreak,
              onEditReflection = { record ->
                activeDetailMissionId = null
                editingReflectionRecord = record
              },
              onResolveMissionById = { missionId ->
                resolveMissionById(missionId)
              }
            )
          }
        }
      }
    }

    // 2. Barra flotante tipo píldora (4 destinos) con Blur real nativo en Android 12+ y fallback en Android 11 o inferior
    EquilibrioFloatingNavBar(
      currentTab = currentTab,
      animatorScale = animScale,
      supportsNativeBlur = supportsNativeBlur,
      hazeState = hazeState,
      onSelectTab = { targetTab ->
        isFabExpanded = false
        setTab(targetTab)
      },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp)
    )

    // 4. FLOATING ACTION BUTTON (+) CON PÍLDORAS DESPLEGABLES
    // Solo en las pestañas donde tiene sentido crear misiones.
    if (currentTab == HomeTab.HOY.index || currentTab == HomeTab.EXPLORAR.index) {
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(bottom = 92.dp, end = 20.dp),
      horizontalAlignment = Alignment.End
    ) {
      AnimatedVisibility(
        visible = isFabExpanded,
        enter = fadeIn(equilibrioTween(180, animScale)) +
          scaleIn(equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)) +
          slideInVertically(equilibrioTween(200, animScale)) { it / 2 },
        exit = fadeOut(equilibrioTween(140, animScale)) + scaleOut(equilibrioTween(140, animScale)) + slideOutVertically { it / 2 }
      ) {
        // La píldora sigue el tema seleccionado (heroSurface/onHeroSurface) y
        // anima el color suavemente cuando el usuario cambia Claro/Oscuro.
        val fabPillBg by animateColorAsState(
          targetValue = eqColors.heroSurface,
          animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f),
          label = "fab_pill_bg"
        )
        val fabPillContent by animateColorAsState(
          targetValue = eqColors.onHeroSurface,
          animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f),
          label = "fab_pill_content"
        )
        Surface(
          onClick = {
            isFabExpanded = false
            showCreateMissionDialog = true
          },
          interactionSource = fabPillInteraction,
          shape = RoundedCornerShape(26.dp),
          color = fabPillBg,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .padding(bottom = 12.dp)
            .bouncyScale(fabPillInteraction, scaleDown = 0.96f)
            .testTag("fab_mission_pill")
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Checklist,
              contentDescription = null,
              tint = fabPillContent,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Misión",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              ),
              color = fabPillContent
            )
          }
        }
      }

      val fabInteractionSource = remember { MutableInteractionSource() }
      val isFabPressed by fabInteractionSource.collectIsPressedAsState()
      val fabScale by animateFloatAsState(
        targetValue = if (isFabPressed && animScale > 0f) 0.96f else 1f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
        label = "fab_bounce"
      )

      val rotationDegree by animateFloatAsState(
        targetValue = if (isFabExpanded) 45f else 0f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
        label = "fab_rotation"
      )

      FloatingActionButton(
        onClick = {
          isFabExpanded = !isFabExpanded
        },
        interactionSource = fabInteractionSource,
        containerColor = eqColors.heroSurface,
        contentColor = eqColors.onHeroSurface,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        shape = CircleShape,
        modifier = Modifier
          .size(50.dp)
          .graphicsLayer {
            scaleX = fabScale
            scaleY = fabScale
          }
          .border(0.8.dp, eqColors.hairlineBorder, CircleShape)
          .testTag("fab_add_mission")
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = if (isFabExpanded) "Cerrar" else "Añadir misión",
          modifier = Modifier
            .size(22.dp)
            .rotate(rotationDegree)
        )
      }
    }
    }
    }

    // 5. Panel de Perfil y Ajustes con transición compartida avatar <-> tarjeta
    AnimatedVisibility(
      visible = showSettingsScreen,
      enter = fadeIn(equilibrioTween(300, animScale)),
      exit = fadeOut(equilibrioTween(320, animScale))
    ) {
      SettingsScreen(
        userProfile = syncedProfile,
        appPreferences = appPrefs,
        notificationPreferences = notificationPrefs,
        onBack = { showSettingsScreen = false },
        onUpdateAppPreferences = { updatedPrefs ->
          val dailyCountChanged = updatedPrefs.dailyGoalCount != appPrefs.dailyGoalCount
          scope.launch {
            withContext(Dispatchers.IO) {
              runCatching {
                balanceRepository.updateAppPreferences(updatedPrefs)
                if (dailyCountChanged) {
                  balanceRepository.ensureDailyPlanForToday(report.scores)
                }
              }
            }
          }
        },
        onUpdateNotificationPreferences = { updatedPrefs ->
          scope.launch {
            withContext(Dispatchers.IO) {
              runCatching {
                balanceRepository.updateNotificationPreferences(updatedPrefs)
                NotificationScheduler.syncSchedules(context, updatedPrefs)
              }
            }
          }
        },
        onUpdateProfileIdentity = { name, zodiacSign, zodiacSymbol ->
          onUpdateProfileIdentity(name, zodiacSign, zodiacSymbol)
        },
        onUpdateProfilePhoto = { newPhotoUri ->
          onUpdateProfilePhoto(newPhotoUri)
        },
        onUpdateGoal = { newGoal ->
          onUpdateGoal(newGoal)
        },
        onShowFeedback = { message ->
          transientToastMessage = message
        },
        onSyncNow = onSyncNow,
        unlockedCosmeticIds = unlockedCosmeticIds,
        isFrozenToday = isFrozenToday,
        isFreezingStreak = isFreezingStreak,
        onPurchaseOrEquipCosmetic = { itemId ->
          scope.launch {
            val res = withContext(Dispatchers.IO) {
              runCatching { balanceRepository.purchaseOrEquipCosmetic(itemId) }.getOrNull()
            }
            if (res != null) {
              transientToastMessage = res.message
            }
          }
        },
        onFreezeStreak = handleFreezeStreak,
        onConnectCloud = { openEmail ->
          showSettingsScreen = false
          onConnectCloud(openEmail)
        },
        onSignOut = onSignOut,
        onDeleteAccount = onDeleteAccount,
        sharedTransitionScope = sharedTransitionScope,
        settingsAnimatedVisibilityScope = this@AnimatedVisibility
      )
    }

    // Banner sereno de confirmación
    AnimatedVisibility(
      visible = transientToastMessage != null,
      enter = fadeIn(equilibrioTween(200, animScale)) + slideInVertically(equilibrioTween(200, animScale)) { -it },
      exit = fadeOut(equilibrioTween(160, animScale)) + slideOutVertically(equilibrioTween(160, animScale)) { -it },
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = 12.dp, start = 20.dp, end = 20.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = eqColors.heroSurface,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier.testTag("equilibrio_toast_banner")
      ) {
        Text(
          text = transientToastMessage.orEmpty(),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.onHeroSurface,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
      }
    }

    // Confeti no bloqueante del color de la dimensión al completar una misión
    DimensionConfettiBurst(
      trigger = confettiTrigger,
      onFinished = { confettiTrigger = null }
    )

    // Píldora discreta de Deshacer encima de la barra inferior (sin toast)
    AnimatedVisibility(
      visible = undoableCompletion != null && !showSettingsScreen,
      enter = fadeIn(equilibrioTween(180, animScale)) + slideInVertically(equilibrioSpring(animScale, 0.75f, 400f)) { it / 2 },
      exit = fadeOut(equilibrioTween(140, animScale)) + slideOutVertically(equilibrioTween(140, animScale)) { it / 2 },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
    ) {
      val undo = undoableCompletion
      if (undo != null) {
        val undoDimColor = eqColors.dimensionColor(undo.mission.dimensionIndex)
        val undoInteraction = rememberBounceInteractionSource()
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = eqColors.heroSurface,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("undo_completion_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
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
                  .background(undoDimColor)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = undo.mission.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = eqColors.onHeroSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
              onClick = {
                undoableCompletion = null
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching {
                      balanceRepository.deleteCompletion(undo.mission.id, date = undo.date)
                    }
                  }
                }
              },
              interactionSource = undoInteraction,
              shape = RoundedCornerShape(50),
              color = eqColors.ctaPill,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .bouncyScale(undoInteraction, scaleDown = 0.96f)
                .testTag("btn_undo_completion")
            ) {
              Text(
                text = "Deshacer",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = eqColors.onCtaPill,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
              )
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = visibleDailyMessage != null && !showSettingsScreen,
      enter = fadeIn(equilibrioTween(220, animScale)),
      exit = fadeOut(equilibrioTween(170, animScale)),
      modifier = Modifier.fillMaxSize()
    ) {
      val popupMessage = visibleDailyMessage ?: lastDisplayedDailyMessage
      if (popupMessage != null) {
        val popupBlurStyle = remember(eqColors.canvasBackground, eqColors.scrim) {
          HazeStyle(
            backgroundColor = eqColors.canvasBackground.copy(alpha = 0.42f),
            tint = HazeTint(eqColors.scrim.copy(alpha = 0.28f)),
            blurRadius = 22.dp
          )
        }
        val backdropInteraction = remember { MutableInteractionSource() }
        val cardBlockerInteraction = remember { MutableInteractionSource() }
        val closeInteraction = rememberBounceInteractionSource()
        val ctaInteraction = rememberBounceInteractionSource()
        val isEvening = popupMessage.kind == DailyMessageKind.EVENING_RECAP

        Box(
          modifier = Modifier
            .fillMaxSize()
            .then(
              if (supportsNativeBlur) {
                Modifier.hazeEffect(state = dailyPopupHazeState, style = popupBlurStyle)
              } else {
                Modifier.background(eqColors.scrim.copy(alpha = 0.56f))
              }
            )
            .clickable(
              interactionSource = backdropInteraction,
              indication = null,
              onClick = dismissDailyPopup
            ),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            shadowElevation = 18.dp,
            modifier = Modifier
              .animateEnterExit(
                enter = scaleIn(
                  initialScale = 0.90f,
                  animationSpec = equilibrioSpring(animScale, dampingRatio = 0.72f, stiffness = 380f)
                ) + fadeIn(equilibrioTween(200, animScale)),
                exit = scaleOut(
                  targetScale = 0.92f,
                  animationSpec = equilibrioTween(160, animScale)
                ) + fadeOut(equilibrioTween(150, animScale))
              )
              .padding(horizontal = 24.dp)
              .widthIn(max = 390.dp)
              .fillMaxWidth()
              .clickable(
                interactionSource = cardBlockerInteraction,
                indication = null,
                onClick = {}
              )
              .testTag("daily_message_dialog")
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                  modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isEvening) eqColors.secondaryContainer else eqColors.surfaceVariant)
                    .border(0.8.dp, eqColors.hairlineBorder, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = if (isEvening) Icons.Outlined.NightsStay else Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = eqColors.accentText,
                    modifier = Modifier.size(22.dp)
                  )
                }

                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                      interactionSource = closeInteraction,
                      indication = null,
                      onClick = dismissDailyPopup
                    )
                    .bouncyScale(closeInteraction, scaleDown = 0.94f)
                    .testTag("btn_close_daily_message"),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar mensaje del día",
                    tint = eqColors.textTertiary,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = if (isEvening) "RESUMEN DEL DÍA" else "BUENOS DÍAS",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.4.sp
                ),
                color = eqColors.accentText
              )

              Spacer(modifier = Modifier.height(8.dp))

              Text(
                text = popupMessage.title,
                style = MaterialTheme.typography.displayLarge.copy(
                  fontFamily = Manrope,
                  fontSize = 28.sp,
                  lineHeight = 33.sp,
                  fontWeight = FontWeight.Bold
                ),
                color = eqColors.textPrimary,
                textAlign = TextAlign.Center
              )

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = popupMessage.body,
                style = MaterialTheme.typography.bodyLarge,
                color = eqColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
              )

              Spacer(modifier = Modifier.height(20.dp))

              Button(
                onClick = dismissDailyPopup,
                interactionSource = ctaInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.ctaPill,
                  contentColor = eqColors.onCtaPill
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .heightIn(min = 48.dp)
                  .bouncyScale(ctaInteraction, scaleDown = 0.96f)
                  .testTag("btn_dismiss_daily_message")
              ) {
                Text(
                  text = if (isEvening) "Cerrar día" else "Empezar hoy",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
              }
            }
          }
        }
      }
    }

    levelUpCelebration?.let { reward ->
      LevelUpCelebrationOverlay(
        reward = reward,
        onDismiss = { levelUpCelebration = null }
      )
    }
    }
  }

  if (showCreateMissionDialog) {
    CreateMissionDialog(
      onDismiss = { showCreateMissionDialog = false },
      onMissionCreated = { newMission ->
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching {
              val entity = MissionEntity(
                id = newMission.id,
                dimensionIndex = newMission.dimensionIndex.coerceIn(0, 5),
                title = newMission.title,
                description = newMission.description,
                benefit = newMission.benefit,
                durationLabel = newMission.durationLabel,
                durationMinutes = newMission.durationMinutes,
                frequency = newMission.frequency,
                isHabit = newMission.isHabit,
                expReward = newMission.expReward.coerceAtLeast(0),
                difficulty = newMission.difficulty,
                habitDays = HabitScheduleEvaluator.serializeHabitDays(newMission.habitDays),
                habitEndRule = newMission.habitEndRule,
                createdAtMillis = newMission.createdAtMillis,
                habitRepeatWeeks = newMission.habitRepeatWeeks.coerceIn(1, 8)
              )
              balanceRepository.insertCustomMission(entity)
              balanceRepository.ensureDailyPlanForToday(report.scores)

              // Los pasos no se piden al crear: si la IA está disponible, se generan solos.
              if (entity.steps.isBlank()) {
                StepSuggestionEngine.suggestSteps(
                  context = context,
                  title = entity.title,
                  dimensionTitle = DimensionsProvider.dimensions
                    .getOrNull(entity.dimensionIndex)?.title ?: "Equilibrio",
                  durationMinutes = entity.durationMinutes.coerceAtLeast(10)
                ).getOrNull()?.takeIf { it.isNotEmpty() }?.let { suggested ->
                  balanceRepository.insertCustomMission(
                    entity.copy(steps = suggested.joinToString("\n"))
                  )
                }
              }
            }
          }
        }
        showCreateMissionDialog = false
        setTab(if (newMission.isHabit) HomeTab.SEMANA.index else HomeTab.EXPLORAR.index)
      }
    )
  }

  selectedDimensionForDetail?.let { dimIdx ->
    DimensionDetailDialog(
      dimensionIndex = dimIdx,
      report = report,
      realScore = realScores[dimIdx] ?: 0,
      actionsLast14d = actionsByDimension14d[dimIdx] ?: 0,
      isChosenFocus = dimIdx in syncedProfile.chosenFocusDimensions,
      onToggleFocus = {
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching { balanceRepository.toggleFocusDimension(dimIdx) }
          }
        }
      },
      onDismiss = { selectedDimensionForDetail = null }
    )
  }

  if (currentDetailMission != null) {
    val activeRecord = editingReflectionRecord
    val modalDateLabel = remember(activeRecord) {
      if (activeRecord != null) {
        formatReadableReflectionDate(activeRecord.date, balanceRepository.dayKey)
      } else {
        "Hoy"
      }
    }
    MissionDetailModal(
      mission = currentDetailMission,
      stats = GamificationStats(
        totalExp = syncedProfile.exp,
        expToday = syncedProfile.expToday,
        completedMissionsCount = syncedProfile.completedMissions,
        activeStreakDays = syncedProfile.activeStreakDays,
        completedMissionIds = todayCompletedIds,
        savedMissionIds = savedMissionIds
      ),
      initialDateLabel = modalDateLabel,
      onDismiss = {
        activeDetailMissionId = null
        editingReflectionRecord = null
      },
      onMarkCompleted = {
        attemptCompleteMission(currentDetailMission)
      },
      onUnmarkCompleted = {
        val missionId = currentDetailMission.id
        val targetDate = activeRecord?.date ?: balanceRepository.dayKey.today()
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching { balanceRepository.deleteCompletion(missionId, date = targetDate) }
          }
        }
      },
      onSaveReflection = { rating, note ->
        val missionId = currentDetailMission.id
        val dimIndex = currentDetailMission.dimensionIndex.coerceIn(0, 5)
        val exp = currentDetailMission.expReward.coerceAtLeast(0)
        val countsCap = currentDetailMission.countsTowardDailyCap
        val targetDate = activeRecord?.date ?: balanceRepository.dayKey.today()
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching {
              balanceRepository.saveReflectionFeedback(
                missionId = missionId,
                dimensionIndex = dimIndex,
                rating = rating,
                reflectionNote = note,
                date = targetDate,
                expAwarded = exp,
                countsTowardDailyCap = countsCap
              )
            }
          }
        }
      },
      onSaveForLater = {
        val missionId = currentDetailMission.id
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching { balanceRepository.toggleSaveMissionForLater(missionId) }
          }
        }
      },
      isPausedToday = currentDetailMission.id in pausedHabitMissionIdsToday,
      onTogglePauseToday = {
        val missionId = currentDetailMission.id
        val wasPaused = missionId in pausedHabitMissionIdsToday
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching {
              if (wasPaused) {
                balanceRepository.resumeHabitToday(missionId)
              } else {
                balanceRepository.pauseHabitToday(missionId)
              }
              balanceRepository.ensureDailyPlanForToday(report.scores)
            }
          }
        }
      },
      onSwitchToTwoMinute = run {
        val matchingSlot = if (editingReflectionRecord == null &&
          !currentDetailMission.isCompleted &&
          !currentDetailMission.isHabit &&
          !currentDetailMission.isWeeklyChallenge &&
          !MissionsProvider.isTwoMinuteMissionId(currentDetailMission.id) &&
          currentDetailMission.durationMinutes > 2
        ) {
          dailyPlanEntries.firstOrNull { it.missionId == currentDetailMission.id }
        } else {
          null
        }
        if (matchingSlot != null) {
          {
            val dimIdx = currentDetailMission.dimensionIndex.coerceIn(0, 5)
            val twoMinId = MissionsProvider.twoMinuteMissionFor(dimIdx).id
            scope.launch {
              withContext(Dispatchers.IO) {
                runCatching {
                  balanceRepository.substituteWithTwoMinuteMission(matchingSlot.slotIndex, dimIdx)
                }
              }
              activeDetailMissionId = twoMinId
            }
          }
        } else {
          null
        }
      }
    )
  }

  pendingHabitToConfirm?.let { habit ->
    val confirmHabitInteraction = rememberBounceInteractionSource()
    val cancelHabitInteraction = rememberBounceInteractionSource()
    AlertDialog(
      onDismissRequest = { pendingHabitToConfirm = null },
      containerColor = eqColors.surfaceCard,
      shape = RoundedCornerShape(26.dp),
      icon = {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(eqColors.surfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Verified,
            contentDescription = null,
            tint = eqColors.accentPrimary,
            modifier = Modifier.size(24.dp)
          )
        }
      },
      title = {
        Text(
          text = "¿Completaste este hábito?",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Vas a marcar «${habit.title}» como completado hoy.",
            style = MaterialTheme.typography.bodyMedium,
            color = eqColors.textPrimary
          )
          Text(
            text = "Puedes desactivar esta confirmación en Ajustes > Hábitos.",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            pendingHabitToConfirm = null
            executeMissionCompletion(habit)
          },
          interactionSource = confirmHabitInteraction,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = eqColors.ctaPill,
            contentColor = eqColors.onCtaPill
          ),
          modifier = Modifier
            .bouncyScale(confirmHabitInteraction, scaleDown = 0.96f)
            .testTag("btn_confirm_habit_yes")
        ) {
          Text("Confirmar", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingHabitToConfirm = null },
          interactionSource = cancelHabitInteraction,
          modifier = Modifier
            .bouncyScale(cancelHabitInteraction, scaleDown = 0.96f)
            .testTag("btn_confirm_habit_no")
        ) {
          Text("Cancelar", color = eqColors.textSecondary)
        }
      },
      modifier = Modifier.testTag("dialog_confirm_habit")
    )
  }
}

@Composable
internal fun UserAvatarButton(
  photoUri: String?,
  name: String,
  onClick: () -> Unit,
  sizeDp: Int = 38,
  equippedFrameId: String = CosmeticCatalog.DEFAULT_FRAME_ID,
  testTag: String = "btn_open_settings",
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val interaction = rememberBounceInteractionSource()
  val initial = name.trim().firstOrNull()?.uppercase() ?: "E"
  val resolvedPhotoUri = remember(photoUri) {
    ProfilePhotoStorage.resolveHighResPhotoUrl(photoUri)
  }
  var imageLoadFailed by remember(resolvedPhotoUri) { mutableStateOf(false) }
  val borderStroke = when (equippedFrameId) {
    CosmeticCatalog.FRAME_ARO_OCRE -> BorderStroke(2.2.dp, eqColors.dimRelaciones)
    CosmeticCatalog.FRAME_SALVIA_BOTANICA -> BorderStroke(2.2.dp, eqColors.dimAutoestima)
    else -> BorderStroke(0.8.dp, eqColors.hairlineBorder)
  }

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = CircleShape,
    color = eqColors.surfaceCard,
    border = borderStroke,
    modifier = modifier
      .size(sizeDp.dp)
      .bouncyScale(interaction, scaleDown = 0.96f)
      .testTag(testTag)
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (!resolvedPhotoUri.isNullOrBlank() && !imageLoadFailed) {
        AsyncImage(
          model = remember(context, resolvedPhotoUri) {
            coil.request.ImageRequest.Builder(context)
              .data(resolvedPhotoUri)
              .crossfade(false)
              .build()
          },
          contentDescription = "Ajustes y perfil",
          contentScale = ContentScale.Crop,
          alignment = BiasAlignment(0f, -0.35f),
          onError = { imageLoadFailed = true },
          modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
        )
      } else {
        Text(
          text = initial,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
      }
    }
  }
}

private data class NavDestinationSpec(
  val tab: HomeTab,
  val icon: ImageVector,
  val label: String
)

private val NAV_DESTINATIONS = listOf(
  NavDestinationSpec(HomeTab.HOY, Icons.Outlined.Home, "Hoy"),
  NavDestinationSpec(HomeTab.EXPLORAR, Icons.Outlined.Explore, "Explorar"),
  NavDestinationSpec(HomeTab.LOGROS, Icons.Outlined.EmojiEvents, "Logros"),
  NavDestinationSpec(HomeTab.SEMANA, Icons.Outlined.CalendarMonth, "Semana")
)

@Composable
private fun EquilibrioFloatingNavBar(
  currentTab: Int,
  animatorScale: Float,
  supportsNativeBlur: Boolean,
  hazeState: HazeState,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val navShape = RoundedCornerShape(32.dp)
  val pillShape = RoundedCornerShape(24.dp)
  val navBlurStyle = remember(eqColors.heroSurface) {
    HazeStyle(
      backgroundColor = eqColors.heroSurface.copy(alpha = 0.72f),
      tint = HazeTint(eqColors.heroSurface.copy(alpha = 0.62f)),
      blurRadius = 24.dp
    )
  }

  // Una sola animación para la píldora activa: se desplaza y hace morph horizontal con spring(0.75, 400)
  val animatedPillIndexState = animateFloatAsState(
    targetValue = currentTab.coerceIn(0, NAV_DESTINATIONS.lastIndex).toFloat(),
    animationSpec = equilibrioSpring(
      animatorScale = animatorScale,
      dampingRatio = 0.75f,
      stiffness = 400f
    ),
    label = "nav_active_pill"
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(navShape)
        .then(
          if (supportsNativeBlur) {
            Modifier.hazeEffect(state = hazeState, style = navBlurStyle)
          } else {
            Modifier.background(eqColors.heroSurface.copy(alpha = 0.95f))
          }
        )
        .border(0.8.dp, eqColors.hairlineBorder, navShape)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 6.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(1f / NAV_DESTINATIONS.size)
            .height(50.dp)
            .graphicsLayer {
              val idx = animatedPillIndexState.value
              val travelDelta = abs(idx - currentTab).coerceIn(0f, 1f)
              translationX = idx * size.width
              scaleX = 1f + travelDelta * 0.08f
              scaleY = 1f - travelDelta * 0.04f
            }
            .clip(pillShape)
            .background(eqColors.surfaceElevated.copy(alpha = 0.92f))
            .border(0.6.dp, eqColors.hairlineBorder.copy(alpha = 0.7f), pillShape)
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          NAV_DESTINATIONS.forEach { dest ->
            NavBottomItem(
              icon = dest.icon,
              label = dest.label,
              isSelected = currentTab == dest.tab.index,
              animatorScale = animatorScale,
              modifier = Modifier.weight(1f),
              onClick = { onSelectTab(dest.tab.index) }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NavBottomItem(
  icon: ImageVector,
  label: String,
  isSelected: Boolean,
  animatorScale: Float,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interactionSource = remember { MutableInteractionSource() }
  val contentColor = if (isSelected) eqColors.onHeroSurface else eqColors.textSecondary
  val iconRestOffsetPx = with(LocalDensity.current) { 6.dp.toPx() }

  // Una sola animación para el icono: spring(0.75, 400)
  val iconScaleState = animateFloatAsState(
    targetValue = if (isSelected) 1.08f else 0.96f,
    animationSpec = equilibrioSpring(
      animatorScale = animatorScale,
      dampingRatio = 0.75f,
      stiffness = 400f
    ),
    label = "nav_icon_scale_$label"
  )

  // Una sola animación para la etiqueta: fade + scale
  val labelProgressState = animateFloatAsState(
    targetValue = if (isSelected) 1f else 0f,
    animationSpec = equilibrioTween(
      durationMillis = 200,
      animatorScale = animatorScale,
      easing = FastOutSlowInEasing
    ),
    label = "nav_label_progress_$label"
  )

  Box(
    modifier = modifier
      .height(50.dp)
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(24.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .semantics {
        role = Role.Tab
        selected = isSelected
      }
      .bouncyScale(interactionSource, scaleDown = 0.94f)
      .padding(horizontal = 4.dp, vertical = 4.dp)
      .testTag("nav_tab_${label.lowercase()}"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier
          .size(20.dp)
          .graphicsLayer {
            val scale = iconScaleState.value
            scaleX = scale
            scaleY = scale
            translationY = (1f - labelProgressState.value) * iconRestOffsetPx
          }
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 11.sp,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        ),
        color = contentColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.graphicsLayer {
          val progress = labelProgressState.value.coerceIn(0f, 1f)
          alpha = progress
          val labelScale = 0.78f + 0.22f * progress
          scaleX = labelScale
          scaleY = labelScale
        }
      )
    }
  }
}
