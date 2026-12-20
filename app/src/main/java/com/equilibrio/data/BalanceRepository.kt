package com.equilibrio.data

import android.content.Context
import com.equilibrio.data.db.AppDatabase
import com.equilibrio.data.db.CompletionEntity
import com.equilibrio.data.db.DailyPlanEntity
import com.equilibrio.data.db.MissionEntity
import com.equilibrio.data.db.StreakFreezeEntity
import com.equilibrio.domain.CompletionRecord
import com.equilibrio.domain.DailyMissionPlanner
import com.equilibrio.domain.DailyPlanHistoryItem
import com.equilibrio.domain.DayKey
import com.equilibrio.domain.HelpfulnessRating
import com.equilibrio.domain.HelpfulnessSummary
import com.equilibrio.domain.HexagonCalculator
import com.equilibrio.domain.WeeklyReviewCalculator
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.GamificationStats
import com.equilibrio.model.MissionRewardResult
import com.equilibrio.model.MissionsProvider
import com.equilibrio.model.UserProfile
import com.equilibrio.widget.EquilibrioWidgetUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class StreakFreezeResult(
  val success: Boolean,
  val message: String,
  val newStreak: Int = 0,
  val remainingExp: Int = 0
)

data class CosmeticPurchaseResult(
  val success: Boolean,
  val message: String,
  val remainingExp: Int = 0,
  val unlockedNow: Boolean = false
)

fun CompletionEntity.toDomain(): CompletionRecord {
  return CompletionRecord(
    id = id,
    missionId = missionId,
    dimensionIndex = dimensionIndex,
    date = date,
    helpfulness = HelpfulnessRating.fromStorage(helpfulRating),
    reflectionNote = reflectionNote,
    completedAtMillis = completedAtMillis,
    expAwarded = expAwarded,
    countsTowardDailyCap = countsTowardDailyCap
  )
}

/**
 * Repositorio unificado que combina Room (acciones personalizadas, historial con valoración
 * de utilidad y plan diario a las 00:00) con AssessmentRepository (cuestionario, enfoque y perfil).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BalanceRepository(
  context: Context,
  val database: AppDatabase = AppDatabase.getInstance(context),
  val assessmentRepository: AssessmentRepository = AssessmentRepository(context),
  val dayKey: DayKey = DayKey.DEFAULT
) {

  private val appContext = context.applicationContext
  val missionDao = database.missionDao()
  val completionDao = database.completionDao()
  val dailyPlanDao = database.dailyPlanDao()
  val streakFreezeDao = database.streakFreezeDao()
  val cosmeticDao = database.cosmeticDao()
  val habitPauseDao = database.habitPauseDao()

  companion object {
    const val STREAK_FREEZE_COST_EXP = 100
    const val MIN_STREAK_FOR_FREEZE = 2
  }

  private val planMutex = Mutex()
  private val _currentDayKey = MutableStateFlow(dayKey.today())
  val currentDayKey: StateFlow<String> = _currentDayKey.asStateFlow()

  private fun safeRequestWidgetUpdate() {
    runCatching { EquilibrioWidgetUpdater.requestUpdate(appContext) }
  }

  /**
   * Comprueba si el reloj local cruzó las 00:00 y actualiza el flujo reactivo del día actual.
   * Retorna true si cambió de día.
   */
  fun refreshDayIfNeeded(): Boolean {
    val today = dayKey.today()
    return if (_currentDayKey.value != today) {
      _currentDayKey.value = today
      safeRequestWidgetUpdate()
      true
    } else {
      false
    }
  }

  // ==========================================
  // Misiones y hábitos personalizados (Room)
  // ==========================================
  val customMissions: Flow<List<MissionEntity>> = missionDao.getAllCustomMissions()

  suspend fun insertCustomMission(mission: MissionEntity) {
    missionDao.insertCustomMission(mission)
    CloudSyncHelper.syncCustomMissionInBackground(appContext, mission)
  }

  suspend fun deleteCustomMission(id: String) {
    missionDao.deleteCustomMissionById(id)
    CloudSyncHelper.deleteCustomMissionInBackground(appContext, id)
  }

  // ==========================================
  // Áreas de enfoque elegidas y guardadas
  // ==========================================
  val chosenFocusDimensions: Flow<Set<Int>> = assessmentRepository.chosenFocusDimensionsFlow
  val savedMissionIds: Flow<Set<String>> = assessmentRepository.savedMissionIdsFlow

  fun saveFocusDimensions(dimensions: Set<Int>) {
    assessmentRepository.saveFocusDimensions(dimensions)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }

  fun toggleFocusDimension(dimensionIndex: Int): Set<Int> {
    val safeDim = dimensionIndex.coerceIn(0, 5)
    return assessmentRepository.toggleFocusDimension(safeDim).also {
      CloudSyncHelper.syncUserAccountInBackground(appContext)
    }
  }

  // ==========================================
  // Historial completo, últimos 14 días y hoy
  // ==========================================
  val allCompletions: Flow<List<CompletionRecord>> = completionDao.getAllCompletions().map { list ->
    list.map { it.toDomain() }
  }

  val completionsLast14Days: Flow<List<CompletionRecord>> = combine(allCompletions, currentDayKey) { list, _ ->
    val validDays = dayKey.getRangeLastDays(14).toSet()
    list.filter { it.date in validDays }
  }

  /** Ventana configurable del hexágono (7/14/30 días), leída de las preferencias. */
  private val hexagonWindowDays: Flow<Int> = assessmentRepository.appPrefsFlow
    .map { it.hexagonWindowDays.coerceIn(7, 90) }

  val completionsInHexagonWindow: Flow<List<CompletionRecord>> =
    combine(allCompletions, currentDayKey, hexagonWindowDays) { list, _, days ->
      val validDays = dayKey.getRangeLastDays(days).toSet()
      list.filter { it.date in validDays }
    }

  val realScores: Flow<Map<Int, Int>> = combine(completionsInHexagonWindow, currentDayKey, hexagonWindowDays) { completions, _, days ->
    HexagonCalculator.calculateRealScores(completions, dayKey, days = days)
  }

  val realScoresFloat: Flow<Map<Int, Float>> = combine(completionsInHexagonWindow, currentDayKey, hexagonWindowDays) { completions, _, days ->
    HexagonCalculator.calculateRealScoresFloat(completions, dayKey, days = days)
  }

  val actionsByDimension14d: Flow<Map<Int, Int>> = combine(completionsInHexagonWindow, currentDayKey, hexagonWindowDays) { completions, _, days ->
    HexagonCalculator.calculateActionsByDimension(completions, dayKey, days)
  }

  val expByDimension14d: Flow<Map<Int, Int>> = combine(completionsInHexagonWindow, currentDayKey, hexagonWindowDays) { completions, _, days ->
    HexagonCalculator.calculateExpByDimension(completions, dayKey, days)
  }

  val helpfulnessSummary: Flow<HelpfulnessSummary> = allCompletions.map { completions ->
    HexagonCalculator.calculateHelpfulnessSummary(completions)
  }

  /** Revisión semanal (7 días vs 7 anteriores) para la pestaña Logros. */
  val weeklyReview: Flow<com.equilibrio.domain.WeeklyReviewSummary> =
    combine(allCompletions, currentDayKey) { completions, _ ->
      WeeklyReviewCalculator.calculateWeeklyReview(completions, dayKey)
    }

  /** Progreso a largo plazo (30 días vs 30 anteriores) por dimensión. */
  val longTermProgress: Flow<com.equilibrio.domain.LongTermProgressSummary> =
    combine(allCompletions, currentDayKey) { completions, _ ->
      WeeklyReviewCalculator.calculateLongTermProgress(completions, dayKey)
    }

  val todayCompletions: Flow<List<CompletionRecord>> = currentDayKey.flatMapLatest { date ->
    completionDao.getCompletionsForDate(date).map { list -> list.map { it.toDomain() } }
  }

  val todayCompletedMissionIds: Flow<Set<String>> = todayCompletions.map { list ->
    list.map { it.missionId }.toSet()
  }

  val todayDailyPlan: Flow<List<DailyPlanEntity>> = currentDayKey.flatMapLatest { date ->
    dailyPlanDao.getPlanForDate(date)
  }

  val allFreezes: Flow<List<StreakFreezeEntity>> = streakFreezeDao.getAllFreezes()

  /** Todas las pausas de hábitos (para proteger la racha en días pausados). */
  val allHabitPauses: Flow<List<com.equilibrio.data.db.HabitPauseEntity>> =
    habitPauseDao.getAllPauses()

  /** IDs de hábitos pausados hoy: no entran en el plan del día. */
  val pausedHabitMissionIdsToday: Flow<Set<String>> =
    combine(allHabitPauses, currentDayKey) { pauses, today ->
      pauses.filter { it.date == today }.map { it.missionId }.toSet()
    }

  /** Fechas con al menos un hábito pausado: cuentan como día cuidado para la racha. */
  val pausedHabitDates: Flow<Set<String>> =
    allHabitPauses.map { pauses -> pauses.map { it.date }.toSet() }

  suspend fun pauseHabitToday(missionId: String) {
    val today = dayKey.today()
    habitPauseDao.deletePausesBefore(today)
    habitPauseDao.insertPause(
      com.equilibrio.data.db.HabitPauseEntity(missionId = missionId, date = today)
    )
    safeRequestWidgetUpdate()
  }

  suspend fun resumeHabitToday(missionId: String) {
    habitPauseDao.deletePause(missionId, dayKey.today())
    safeRequestWidgetUpdate()
  }

  suspend fun isHabitPausedToday(missionId: String): Boolean =
    habitPauseDao.getPause(missionId, dayKey.today()) != null

  /** Congelaciones + días con hábito pausado: ambos protegen la racha. */
  val frozenDates: Flow<Set<String>> = combine(allFreezes, pausedHabitDates) { freezes, pausedDates ->
    freezes.map { it.date }.toSet() + pausedDates
  }

  val isFrozenToday: Flow<Boolean> = combine(frozenDates, currentDayKey) { dates, today ->
    today in dates
  }

  val acceptedWeeklyChallengeId: Flow<String?> = assessmentRepository.acceptedWeeklyChallengeIdFlow
  val notificationPreferences: Flow<NotificationPreferences> = assessmentRepository.notificationPrefsFlow
  val appPreferences: Flow<AppPreferences> = assessmentRepository.appPrefsFlow

  val allCosmeticUnlocks = cosmeticDao.getAllUnlockedCosmetics()

  val unlockedCosmeticIds: Flow<Set<String>> = allCosmeticUnlocks.map { list ->
    val defaultIds = com.equilibrio.model.CosmeticCatalog.items.filter { it.isDefault }.map { it.id }.toSet()
    defaultIds + list.map { it.id }.toSet()
  }

  private val freezesAndPausedDates: Flow<Pair<List<StreakFreezeEntity>, Set<String>>> =
    combine(allFreezes, pausedHabitDates) { freezes, pausedDates -> freezes to pausedDates }

  val userProfileFlow: Flow<UserProfile> = combine(
    allCompletions,
    freezesAndPausedDates,
    allCosmeticUnlocks,
    assessmentRepository.baseProfileFlow,
    currentDayKey
  ) { completions, freezesAndPaused, cosmetics, baseProfile, todayDate ->
    val (freezes, pausedDates) = freezesAndPaused
    val activeDays = HexagonCalculator.calculateActiveDaysLast14(completions, dayKey)
    val frozenDateSet = freezes.map { it.date }.toSet() + pausedDates
    val streak = HexagonCalculator.calculateStreak(completions, dayKey, frozenDateSet)
    val earnedExp = HexagonCalculator.calculateEarnedExp(completions)
    val freezeSpent = freezes.sumOf { it.expSpent.coerceAtLeast(0) }
    val cosmeticSpent = cosmetics.sumOf { it.expSpent.coerceAtLeast(0) }
    val availableExp = HexagonCalculator.calculateTotalExp(
      completions = completions,
      freezeExpSpent = freezeSpent,
      cosmeticExpSpent = cosmeticSpent
    )
    val expToday = HexagonCalculator.calculateExpOnDate(completions, todayDate, onlyCapped = true)
    val stats = GamificationStats(
      totalExp = availableExp,
      expToday = expToday,
      earnedExp = earnedExp
    )
    baseProfile.copy(
      level = stats.level,
      rank = stats.rank,
      exp = availableExp,
      expToday = expToday,
      completedMissions = completions.size,
      activeStreakDays = streak,
      completedActionsTotal = completions.size,
      activeDaysRecent = activeDays
    )
  }

  // ==========================================
  // Plan diario automático a las 00:00
  // ==========================================

  private suspend fun buildFullCatalog(perceivedScores: Map<Int, Int>): List<BalanceMission> {
    val focus = assessmentRepository.chosenFocusDimensionsFlow.value
    val base = MissionsProvider.generateMissionsForUser(perceivedScores, focus)
    val pausedToday = habitPauseDao.getPausesForDateOnce(dayKey.today()).map { it.missionId }.toSet()
    val custom = missionDao.getAllCustomMissions().first()
      .map { it.toBalanceMission().withHabitSchedule(dayKey) }
      .filter { !it.isHabitExpired && it.isHabitScheduledToday && it.id !in pausedToday }
    return (custom + base.filter { it.id !in pausedToday }).distinctBy { it.id }
  }

  /**
   * Garantiza que exista un plan personalizado de hasta 3 acciones concretas para la fecha actual.
   * Si cambió de día (00:00 hora local) o aún no hay plan hoy, genera uno evitando repeticiones.
   */
  suspend fun ensureDailyPlanForToday(perceivedScores: Map<Int, Int>): List<DailyPlanEntity> {
    refreshDayIfNeeded()
    val today = dayKey.today()
    return planMutex.withLock {
      val targetCount = assessmentRepository.readAppPreferences().dailyGoalCount.coerceIn(1, 6)
      val existing = dailyPlanDao.getPlanForDateOnce(today)
      val catalog = buildFullCatalog(perceivedScores)
      val catalogIds = catalog.map { it.id }.toSet()
      val validExisting = existing.filter {
        it.missionId in catalogIds || MissionsProvider.isTwoMinuteMissionId(it.missionId)
      }

      val maxPossibleCount = minOf(targetCount, catalog.size)
      if (validExisting.isNotEmpty() &&
        validExisting.size == existing.size &&
        validExisting.size == maxPossibleCount
      ) {
        return@withLock validExisting
      }

      val focusDims = assessmentRepository.chosenFocusDimensionsFlow.value
      val savedIds = assessmentRepository.savedMissionIdsFlow.value
      val recentDays = dayKey.getRangeLastDays(14)
      val recentCompletions = completionDao.getCompletionsForDates(recentDays).first().map { it.toDomain() }
      val real = HexagonCalculator.calculateRealScores(recentCompletions, dayKey)

      val recentPlanDays = dayKey.getRangeLastDays(DailyMissionPlanner.OFFERED_COOLDOWN_DAYS + 1)
      val planHistory = dailyPlanDao.getPlansInDatesOnce(recentPlanDays).map {
        DailyPlanHistoryItem(date = it.date, missionId = it.missionId, slotIndex = it.slotIndex)
      }

      val todayCompleted = completionDao.getCompletionsForDate(today).first().map { it.missionId }.toSet()
      val preserved = validExisting
        .sortedBy { it.missionId !in todayCompleted }
        .take(targetCount)
      val preservedIds = preserved.map { it.missionId }.toSet()
      val needed = (targetCount - preserved.size).coerceAtLeast(0)

      val extra = if (needed > 0) {
        DailyMissionPlanner.planDailyMissions(
          todayKey = today,
          catalog = catalog.filter { it.id !in preservedIds }.map { it.toCandidate() },
          chosenFocusDimensions = focusDims,
          perceivedScores = perceivedScores,
          realScores = real,
          recentCompletions = recentCompletions,
          recentPlanHistory = planHistory,
          savedMissionIds = savedIds,
          dayKey = dayKey,
          targetCount = needed
        )
      } else {
        emptyList()
      }

      val merged = preserved.mapIndexed { idx, old ->
        old.copy(slotIndex = idx)
      } + extra.mapIndexed { idx, candidate ->
        DailyPlanEntity(
          date = today,
          slotIndex = preserved.size + idx,
          missionId = candidate.id,
          dimensionIndex = candidate.dimensionIndex,
          wasSwapped = false
        )
      }
      val entities = merged.take(targetCount)
      val obsoleteSlots = existing.map { it.slotIndex }.toSet() - entities.map { it.slotIndex }.toSet()
      dailyPlanDao.deletePlanForDate(today)
      if (entities.isNotEmpty()) {
        dailyPlanDao.insertPlanEntries(entities)
      }
      if (entities.isNotEmpty() || obsoleteSlots.isNotEmpty()) {
        CloudSyncHelper.syncDailyPlanInBackground(appContext, entities, date = today, obsoleteSlots = obsoleteSlots)
      }
      safeRequestWidgetUpdate()
      entities
    }
  }

  /**
   * Regenera las acciones no completadas de hoy cuando la persona cambia sus áreas de enfoque.
   */
  suspend fun replanTodayForFocusChange(perceivedScores: Map<Int, Int>): List<DailyPlanEntity> {
    refreshDayIfNeeded()
    val today = dayKey.today()
    return planMutex.withLock {
      val existing = dailyPlanDao.getPlanForDateOnce(today)
      val todayCompleted = completionDao.getCompletionsForDate(today).first().map { it.missionId }.toSet()
      val keptCompleted = existing.filter { it.missionId in todayCompleted }

      val catalog = buildFullCatalog(perceivedScores)
      val focusDims = assessmentRepository.chosenFocusDimensionsFlow.value
      val savedIds = assessmentRepository.savedMissionIdsFlow.value
      val recentDays = dayKey.getRangeLastDays(14)
      val recentCompletions = completionDao.getCompletionsForDates(recentDays).first().map { it.toDomain() }
      val real = HexagonCalculator.calculateRealScores(recentCompletions, dayKey)
      val recentPlanDays = dayKey.getRangeLastDays(DailyMissionPlanner.OFFERED_COOLDOWN_DAYS + 1)
      val planHistory = dailyPlanDao.getPlansInDatesOnce(recentPlanDays).map {
        DailyPlanHistoryItem(date = it.date, missionId = it.missionId, slotIndex = it.slotIndex)
      }

      val targetCount = assessmentRepository.readAppPreferences().dailyGoalCount.coerceIn(1, 6)
      val availableCatalog = catalog.filter { it.id !in todayCompleted }.map { it.toCandidate() }
      val fresh = DailyMissionPlanner.planDailyMissions(
        todayKey = today,
        catalog = availableCatalog,
        chosenFocusDimensions = focusDims,
        perceivedScores = perceivedScores,
        realScores = real,
        recentCompletions = recentCompletions,
        recentPlanHistory = planHistory,
        savedMissionIds = savedIds,
        dayKey = dayKey,
        targetCount = targetCount
      )

      val keptTrimmed = keptCompleted.take(targetCount)
      val neededSlots = (0 until targetCount).filter { slot ->
        keptTrimmed.none { it.slotIndex == slot }
      }
      val filled = neededSlots.zip(fresh).map { (slot, candidate) ->
        DailyPlanEntity(
          date = today,
          slotIndex = slot,
          missionId = candidate.id,
          dimensionIndex = candidate.dimensionIndex,
          wasSwapped = false
        )
      }
      val merged = (keptTrimmed + filled).sortedBy { it.slotIndex }
      val obsoleteSlots = existing.map { it.slotIndex }.toSet() - merged.map { it.slotIndex }.toSet()
      dailyPlanDao.deletePlanForDate(today)
      if (merged.isNotEmpty()) {
        dailyPlanDao.insertPlanEntries(merged)
      }
      if (merged.isNotEmpty() || obsoleteSlots.isNotEmpty()) {
        CloudSyncHelper.syncDailyPlanInBackground(appContext, merged, date = today, obsoleteSlots = obsoleteSlots)
      }
      safeRequestWidgetUpdate()
      merged
    }
  }

  /**
   * Permite cambiar suavemente una acción del plan de hoy por otra alternativa realista sin penalización.
   */
  suspend fun swapDailyMission(
    slotIndex: Int,
    perceivedScores: Map<Int, Int>
  ): DailyPlanEntity? {
    if (slotIndex < 0) return null
    refreshDayIfNeeded()
    val today = dayKey.today()
    return planMutex.withLock {
      val currentPlan = dailyPlanDao.getPlanForDateOnce(today)
      val target = currentPlan.firstOrNull { it.slotIndex == slotIndex } ?: return@withLock null
      val catalog = buildFullCatalog(perceivedScores)
      val currentCandidate = catalog.firstOrNull { it.id == target.missionId }?.toCandidate()
        ?: com.equilibrio.domain.MissionCandidate(
          id = target.missionId,
          dimensionIndex = target.dimensionIndex,
          durationMinutes = 10
        )

      val recentDays = dayKey.getRangeLastDays(14)
      val recentCompletions = completionDao.getCompletionsForDates(recentDays).first().map { it.toDomain() }
      val recentPlanDays = dayKey.getRangeLastDays(DailyMissionPlanner.OFFERED_COOLDOWN_DAYS + 1)
      val planHistory = dailyPlanDao.getPlansInDatesOnce(recentPlanDays).map {
        DailyPlanHistoryItem(date = it.date, missionId = it.missionId, slotIndex = it.slotIndex)
      }

      val replacement = DailyMissionPlanner.pickReplacementMission(
        todayKey = today,
        currentDayMissionIds = currentPlan.map { it.missionId }.toSet(),
        replacingMission = currentCandidate,
        catalog = catalog.map { it.toCandidate() },
        chosenFocusDimensions = assessmentRepository.chosenFocusDimensionsFlow.value,
        recentCompletions = recentCompletions,
        recentPlanHistory = planHistory,
        dayKey = dayKey
      ) ?: return@withLock null

      dailyPlanDao.updatePlanSlot(
        date = today,
        slotIndex = slotIndex,
        newMissionId = replacement.id,
        newDimensionIndex = replacement.dimensionIndex
      )
      val replacementEntity = DailyPlanEntity(
        date = today,
        slotIndex = slotIndex,
        missionId = replacement.id,
        dimensionIndex = replacement.dimensionIndex,
        wasSwapped = true
      )
      CloudSyncHelper.syncDailyPlanInBackground(appContext, listOf(replacementEntity))
      safeRequestWidgetUpdate()
      replacementEntity
    }
  }

  /**
   * Sustituye un slot pendiente por su versión mínima de 2 minutos para días con poca energía.
   */
  suspend fun substituteWithTwoMinuteMission(
    slotIndex: Int,
    dimensionIndex: Int
  ): DailyPlanEntity? {
    if (slotIndex < 0) return null
    refreshDayIfNeeded()
    val today = dayKey.today()
    return planMutex.withLock {
      val currentPlan = dailyPlanDao.getPlanForDateOnce(today)
      val target = currentPlan.firstOrNull { it.slotIndex == slotIndex }
      val safeDim = (target?.dimensionIndex ?: dimensionIndex).coerceIn(0, 5)
      val twoMin = MissionsProvider.twoMinuteMissionFor(safeDim)

      if (target != null) {
        dailyPlanDao.updatePlanSlot(
          date = today,
          slotIndex = slotIndex,
          newMissionId = twoMin.id,
          newDimensionIndex = twoMin.dimensionIndex
        )
      }
      val updatedEntity = DailyPlanEntity(
        date = today,
        slotIndex = slotIndex,
        missionId = twoMin.id,
        dimensionIndex = twoMin.dimensionIndex,
        wasSwapped = true
      )
      if (target == null) {
        dailyPlanDao.insertPlanEntries(listOf(updatedEntity))
      }
      CloudSyncHelper.syncDailyPlanInBackground(appContext, listOf(updatedEntity))
      safeRequestWidgetUpdate()
      updatedEntity
    }
  }

  // ==========================================
  // Registro, revisión de utilidad y congelación de racha
  // ==========================================

  suspend fun toggleMissionCompletion(
    missionId: String,
    dimensionIndex: Int,
    expAwarded: Int = 20,
    date: String = dayKey.today(),
    countsTowardDailyCap: Boolean = true
  ): Boolean {
    if (missionId.isBlank()) return false
    return planMutex.withLock {
      toggleMissionCompletionLocked(
        missionId = missionId,
        dimensionIndex = dimensionIndex.coerceIn(0, 5),
        expAwarded = expAwarded.coerceAtLeast(0),
        date = date,
        countsTowardDailyCap = countsTowardDailyCap
      )
    }
  }

  private suspend fun toggleMissionCompletionLocked(
    missionId: String,
    dimensionIndex: Int,
    expAwarded: Int = 20,
    date: String = dayKey.today(),
    countsTowardDailyCap: Boolean = true
  ): Boolean {
    refreshDayIfNeeded()
    val safeDim = dimensionIndex.coerceIn(0, 5)
    val safeExp = expAwarded.coerceAtLeast(0)
    val existing = completionDao.findCompletion(missionId, date)
    return if (existing != null) {
      completionDao.deleteCompletion(missionId, date)
      CloudSyncHelper.deleteCompletionInBackground(appContext, missionId, date)
      safeRequestWidgetUpdate()
      false
    } else {
      val finalExp = if (countsTowardDailyCap) {
        val expTodayCapped = completionDao.getCompletionsForDate(date).first()
          .filter { it.countsTowardDailyCap }
          .sumOf { it.expAwarded }
        val remainingCap = (GamificationStats.DAILY_EXP_CAP - expTodayCapped).coerceAtLeast(0)
        safeExp.coerceIn(0, remainingCap)
      } else {
        safeExp
      }
      val newCompletion = CompletionEntity(
        missionId = missionId,
        dimensionIndex = safeDim,
        date = date,
        helpfulRating = null,
        reflectionNote = "",
        completedAtMillis = dayKey.currentMillis(),
        expAwarded = finalExp,
        countsTowardDailyCap = countsTowardDailyCap
      )
      completionDao.insertCompletion(newCompletion)
      CloudSyncHelper.syncCompletionInBackground(appContext, newCompletion)
      assessmentRepository.removeSavedMission(missionId)
      CloudSyncHelper.syncUserAccountInBackground(appContext)
      safeRequestWidgetUpdate()
      true
    }
  }

  /**
   * Alterna la compleción de una misión devolviendo un [MissionRewardResult] si quedó completada
   * (comparando el nivel antes y después con [HexagonCalculator.calculateLevel]), o null si se desmarcó.
   */
  suspend fun completeMissionWithReward(
    missionId: String,
    dimensionIndex: Int,
    expAwarded: Int = 20,
    date: String = dayKey.today(),
    countsTowardDailyCap: Boolean = true
  ): MissionRewardResult? {
    if (missionId.isBlank()) return null
    val safeDim = dimensionIndex.coerceIn(0, 5)
    val safeExp = expAwarded.coerceAtLeast(0)
    return planMutex.withLock {
      refreshDayIfNeeded()
      val freezesBefore = streakFreezeDao.getAllFreezesOnce()
      val cosmeticsBefore = cosmeticDao.getAllUnlockedCosmeticsOnce()
      val freezeSpent = freezesBefore.sumOf { it.expSpent.coerceAtLeast(0) }
      val cosmeticSpent = cosmeticsBefore.sumOf { it.expSpent.coerceAtLeast(0) }
      val frozenSet = freezesBefore.map { it.date }.toSet()

      val before = completionDao.getAllCompletions().first().map { it.toDomain() }
      val oldEarnedExp = HexagonCalculator.calculateEarnedExp(before)
      val oldTotalExp = HexagonCalculator.calculateTotalExp(
        before,
        freezeExpSpent = freezeSpent,
        cosmeticExpSpent = cosmeticSpent
      )
      val oldLevel = HexagonCalculator.calculateLevel(oldEarnedExp)

      val completedNow = toggleMissionCompletionLocked(
        missionId = missionId,
        dimensionIndex = safeDim,
        expAwarded = safeExp,
        date = date,
        countsTowardDailyCap = countsTowardDailyCap
      )
      if (!completedNow) return@withLock null

      val after = completionDao.getAllCompletions().first().map { it.toDomain() }
      val newEarnedExp = HexagonCalculator.calculateEarnedExp(after)
      val newTotalExp = HexagonCalculator.calculateTotalExp(
        after,
        freezeExpSpent = freezeSpent,
        cosmeticExpSpent = cosmeticSpent
      )
      val newLevel = HexagonCalculator.calculateLevel(newEarnedExp)
      val actualExpEarned = (newTotalExp - oldTotalExp).coerceAtLeast(0)
      val streak = HexagonCalculator.calculateStreak(after, dayKey, frozenSet)
      val capped = countsTowardDailyCap && actualExpEarned < safeExp

      MissionRewardResult(
        missionId = missionId,
        expEarned = actualExpEarned,
        cappedByDailyLimit = capped,
        newTotalExp = newTotalExp,
        newLevel = newLevel,
        leveledUp = newLevel > oldLevel,
        newStreak = streak,
        totalCompleted = after.size,
        message = if (newLevel > oldLevel) {
          "¡Subiste al Nivel $newLevel (${HexagonCalculator.calculateRank(newLevel)})!"
        } else {
          "+$actualExpEarned EXP sumados a tu equilibrio"
        }
      )
    }
  }

  /**
   * Congela la racha de hoy gastando 100 EXP.
   * Máximo 1 congelación por día y solo disponible si activeStreakDays >= 2 y totalExp >= 100.
   */
  suspend fun freezeStreakToday(): StreakFreezeResult {
    refreshDayIfNeeded()
    val today = dayKey.today()
    return planMutex.withLock {
      val existing = streakFreezeDao.getFreezeForDate(today)
      if (existing != null) {
        return@withLock StreakFreezeResult(
          success = false,
          message = "Ya protegiste tu racha hoy. Mañana te esperamos"
        )
      }

      val completions = completionDao.getAllCompletions().first().map { it.toDomain() }
      val freezes = streakFreezeDao.getAllFreezesOnce()
      val cosmetics = cosmeticDao.getAllUnlockedCosmeticsOnce()
      val frozenSet = freezes.map { it.date }.toSet()
      val currentStreak = HexagonCalculator.calculateStreak(completions, dayKey, frozenSet)
      val currentExp = HexagonCalculator.calculateTotalExp(
        completions,
        freezeExpSpent = freezes.sumOf { it.expSpent.coerceAtLeast(0) },
        cosmeticExpSpent = cosmetics.sumOf { it.expSpent.coerceAtLeast(0) }
      )

      if (currentStreak < MIN_STREAK_FOR_FREEZE) {
        return@withLock StreakFreezeResult(
          success = false,
          message = "Necesitas al menos $MIN_STREAK_FOR_FREEZE días de racha para congelarla",
          newStreak = currentStreak,
          remainingExp = currentExp
        )
      }

      if (currentExp < STREAK_FREEZE_COST_EXP) {
        return@withLock StreakFreezeResult(
          success = false,
          message = "Necesitas $STREAK_FREEZE_COST_EXP EXP para proteger tu racha",
          newStreak = currentStreak,
          remainingExp = currentExp
        )
      }

      val freezeEntity = StreakFreezeEntity(
        date = today,
        expSpent = STREAK_FREEZE_COST_EXP,
        createdAtMillis = dayKey.currentMillis()
      )
      val insertedId = streakFreezeDao.insertFreeze(freezeEntity)
      if (insertedId <= 0L) {
        return@withLock StreakFreezeResult(
          success = false,
          message = "Ya protegiste tu racha hoy. Mañana te esperamos"
        )
      }

      CloudSyncHelper.syncStreakFreezeInBackground(appContext, freezeEntity)
      val updatedFrozenSet = frozenSet + today
      val updatedStreak = HexagonCalculator.calculateStreak(completions, dayKey, updatedFrozenSet)
      val remainingExp = (currentExp - STREAK_FREEZE_COST_EXP).coerceAtLeast(0)
      safeRequestWidgetUpdate()
      StreakFreezeResult(
        success = true,
        message = "Racha protegida. Mañana te esperamos",
        newStreak = updatedStreak,
        remainingExp = remainingExp
      )
    }
  }

  /**
   * Compra (si está bloqueado) y equipa un cosmético usando la EXP disponible.
   * Nunca reduce el nivel del usuario porque el nivel se calcula sobre la EXP ganada.
   */
  suspend fun purchaseOrEquipCosmetic(itemId: String): CosmeticPurchaseResult {
    val item = com.equilibrio.model.CosmeticCatalog.findById(itemId)
      ?: return CosmeticPurchaseResult(success = false, message = "Artículo no encontrado")
    return planMutex.withLock {
      val completions = completionDao.getAllCompletions().first().map { it.toDomain() }
      val freezes = streakFreezeDao.getAllFreezesOnce()
      val cosmetics = cosmeticDao.getAllUnlockedCosmeticsOnce()
      val currentExp = HexagonCalculator.calculateTotalExp(
        completions,
        freezeExpSpent = freezes.sumOf { it.expSpent.coerceAtLeast(0) },
        cosmeticExpSpent = cosmetics.sumOf { it.expSpent.coerceAtLeast(0) }
      )

      val alreadyUnlocked = item.isDefault || cosmetics.any { it.id == item.id }
      var unlockedNow = false
      var remainingExp = currentExp

      if (!alreadyUnlocked) {
        if (currentExp < item.expCost) {
          return@withLock CosmeticPurchaseResult(
            success = false,
            message = "Necesitas ${item.expCost - currentExp} EXP más para desbloquear ${item.title}",
            remainingExp = currentExp
          )
        }
        val unlockEntity = com.equilibrio.data.db.CosmeticUnlockEntity(
          id = item.id,
          expSpent = item.expCost,
          unlockedAtMillis = dayKey.currentMillis()
        )
        val rowId = cosmeticDao.insertUnlock(unlockEntity)
        if (rowId > 0L) {
          unlockedNow = true
          remainingExp = (currentExp - item.expCost).coerceAtLeast(0)
          CloudSyncHelper.syncCosmeticUnlockInBackground(appContext, unlockEntity)
        }
      }

      when (item.type) {
        com.equilibrio.model.CosmeticType.THEME_ACCENT -> assessmentRepository.setEquippedThemeId(item.id)
        com.equilibrio.model.CosmeticType.AVATAR_FRAME -> assessmentRepository.setEquippedFrameId(item.id)
      }
      CloudSyncHelper.syncUserAccountInBackground(appContext)
      safeRequestWidgetUpdate()

      CosmeticPurchaseResult(
        success = true,
        message = if (unlockedNow) {
          "${item.title} desbloqueado y activado"
        } else {
          "${item.title} activado"
        },
        remainingExp = remainingExp,
        unlockedNow = unlockedNow
      )
    }
  }

  suspend fun saveReflectionFeedback(
    missionId: String,
    dimensionIndex: Int,
    rating: HelpfulnessRating?,
    reflectionNote: String,
    date: String = dayKey.today(),
    expAwarded: Int = 20,
    countsTowardDailyCap: Boolean = true
  ) {
    if (missionId.isBlank()) return
    val safeDim = dimensionIndex.coerceIn(0, 5)
    val safeExp = expAwarded.coerceAtLeast(0)
    planMutex.withLock {
      refreshDayIfNeeded()
      val cleanNote = reflectionNote.trim()
      val existing = completionDao.findCompletion(missionId, date)
      if (existing != null) {
        completionDao.updateCompletionFeedback(
          missionId = missionId,
          date = date,
          helpfulRating = rating?.name,
          reflectionNote = cleanNote
        )
        completionDao.findCompletion(missionId, date)?.let { updated ->
          CloudSyncHelper.syncCompletionInBackground(appContext, updated)
        }
      } else {
        val finalExp = if (countsTowardDailyCap) {
          val expToday = completionDao.getCompletionsForDate(date).first()
            .filter { it.countsTowardDailyCap }
            .sumOf { it.expAwarded }
          val remainingCap = (GamificationStats.DAILY_EXP_CAP - expToday).coerceAtLeast(0)
          safeExp.coerceIn(0, remainingCap)
        } else {
          safeExp
        }
        val newCompletion = CompletionEntity(
          missionId = missionId,
          dimensionIndex = safeDim,
          date = date,
          helpfulRating = rating?.name,
          reflectionNote = cleanNote,
          completedAtMillis = dayKey.currentMillis(),
          expAwarded = finalExp,
          countsTowardDailyCap = countsTowardDailyCap
        )
        completionDao.insertCompletion(newCompletion)
        CloudSyncHelper.syncCompletionInBackground(appContext, newCompletion)
        assessmentRepository.removeSavedMission(missionId)
        CloudSyncHelper.syncUserAccountInBackground(appContext)
        safeRequestWidgetUpdate()
      }
    }
  }

  suspend fun deleteCompletion(missionId: String, date: String = dayKey.today()): Int {
    if (missionId.isBlank()) return 0
    return planMutex.withLock {
      val rows = completionDao.deleteCompletion(missionId, date)
      if (rows > 0) {
        CloudSyncHelper.deleteCompletionInBackground(appContext, missionId, date)
        safeRequestWidgetUpdate()
      }
      rows
    }
  }

  suspend fun insertCompletion(
    missionId: String,
    dimensionIndex: Int,
    date: String = dayKey.today(),
    rating: HelpfulnessRating? = null,
    reflectionNote: String = "",
    expAwarded: Int = 20,
    countsTowardDailyCap: Boolean = true
  ): Long {
    if (missionId.isBlank()) return 0L
    val newCompletion = CompletionEntity(
      missionId = missionId,
      dimensionIndex = dimensionIndex.coerceIn(0, 5),
      date = date,
      helpfulRating = rating?.name,
      reflectionNote = reflectionNote.trim(),
      completedAtMillis = dayKey.currentMillis(),
      expAwarded = expAwarded.coerceAtLeast(0),
      countsTowardDailyCap = countsTowardDailyCap
    )
    val id = completionDao.insertCompletion(newCompletion)
    CloudSyncHelper.syncCompletionInBackground(appContext, newCompletion)
    safeRequestWidgetUpdate()
    return id
  }

  fun acceptWeeklyChallenge(mission: BalanceMission) {
    assessmentRepository.acceptWeeklyChallenge(mission.id)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }

  fun updateNotificationPreferences(prefs: NotificationPreferences) {
    assessmentRepository.updateNotificationPreferences(prefs)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }

  fun readNotificationPreferences(): NotificationPreferences =
    assessmentRepository.readNotificationPreferences()

  fun readAppPreferences(): AppPreferences =
    assessmentRepository.readAppPreferences()

  fun updateAppPreferences(prefs: AppPreferences) {
    assessmentRepository.updateAppPreferences(prefs)
    safeRequestWidgetUpdate()
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }

  fun updateProfileIdentity(name: String, zodiacSign: String, zodiacSymbol: String) {
    assessmentRepository.updateProfileIdentity(name, zodiacSign, zodiacSymbol)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }

  fun updateProfilePhoto(photoUri: String?): String? {
    return assessmentRepository.updateProfilePhoto(photoUri).also {
      CloudSyncHelper.syncUserAccountInBackground(appContext)
    }
  }

  fun updateMonthlyGoal(goal: String, reason: String = "") {
    assessmentRepository.updateMonthlyGoal(goal, reason)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }

  // ==========================================
  // Métodos heredados de AssessmentRepository
  // ==========================================
  fun hasCompletedAssessment(): Boolean = assessmentRepository.hasCompletedAssessment()
  fun hasPreviousAssessment(): Boolean = assessmentRepository.hasPreviousAssessment()
  fun saveScores(newScores: Map<Int, Int>) {
    assessmentRepository.saveScores(newScores)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }
  fun loadCurrentScores(): Map<Int, Int>? = assessmentRepository.loadCurrentScores()
  fun loadPreviousScores(): Map<Int, Int>? = assessmentRepository.loadPreviousScores()
  fun getSavedReport(): AssessmentReport? = assessmentRepository.getSavedReport()
  fun resetAssessment() = assessmentRepository.resetAssessment()

  fun isProfileCompleted(): Boolean = assessmentRepository.isProfileCompleted()
  fun saveProfile(profile: UserProfile) {
    assessmentRepository.saveProfile(profile)
    CloudSyncHelper.syncUserAccountInBackground(appContext)
  }
  fun loadProfile(): UserProfile = assessmentRepository.loadProfile()

  fun toggleSaveMissionForLater(missionId: String): Boolean =
    assessmentRepository.toggleSaveMissionForLater(missionId).also {
      CloudSyncHelper.syncUserAccountInBackground(appContext)
    }
}
