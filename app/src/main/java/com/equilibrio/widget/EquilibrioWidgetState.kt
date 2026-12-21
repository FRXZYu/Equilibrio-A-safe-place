package com.equilibrio.widget

import java.util.Calendar

enum class WidgetLayoutMode {
  COMPACT_4X1,
  EXPANDED_4X2
}

/** Estado del calendario mensual: puntitos del mes y día de hoy. */
data class WidgetCalendarState(
  val monthLabel: String = "",
  val firstDayOffset: Int = 0,
  val daysInMonth: Int = 30,
  val activeDays: Set<Int> = emptySet(),
  val todayDay: Int = 0,
  val hasCompletedToday: Boolean = false
)

data class EquilibrioWidgetSnapshot(
  val realScoresFloat: Map<Int, Float>,
  val completedTodayOfThree: Int,
  val missionsLabel: String,
  val streakDays: Int,
  val streakLabel: String,
  val nextMissionId: String? = null,
  val calendar: WidgetCalendarState = WidgetCalendarState(),
  val hasCompletedToday: Boolean = false
)

object EquilibrioWidgetCalculator {
  const val DAILY_GOAL_COUNT = 3
  const val COMPACT_HEIGHT_THRESHOLD_DP = 100

  fun resolveLayoutMode(minWidthDp: Int = 0, minHeightDp: Int = 0): WidgetLayoutMode {
    return if (minHeightDp in 1 until COMPACT_HEIGHT_THRESHOLD_DP) {
      WidgetLayoutMode.COMPACT_4X1
    } else {
      WidgetLayoutMode.EXPANDED_4X2
    }
  }

  fun calculateSnapshot(
    todayPlanMissionIds: List<String>,
    todayCompletedMissionIds: Set<String>,
    realScoresFloat: Map<Int, Float>,
    activeStreakDays: Int,
    dailyGoalCount: Int = DAILY_GOAL_COUNT,
    nextMissionId: String? = null,
    activeDates: Set<String> = emptySet(),
    todayKey: String = "",
    monthLabel: String = "",
    hasCompletedToday: Boolean = false
  ): EquilibrioWidgetSnapshot {
    val safeDailyGoal = dailyGoalCount.coerceIn(1, 6)
    val rawCompletedCount = if (todayPlanMissionIds.isNotEmpty()) {
      val planCompleted = todayPlanMissionIds.distinct().count { it in todayCompletedMissionIds }
      maxOf(planCompleted, todayCompletedMissionIds.size)
    } else {
      todayCompletedMissionIds.size
    }
    val completedTodayOfTarget = rawCompletedCount.coerceIn(0, safeDailyGoal)
    val streakDays = activeStreakDays.coerceAtLeast(0)

    val normalizedScores = (0..5).associateWith { idx ->
      (realScoresFloat[idx] ?: 0f).coerceIn(0f, 10f)
    }

    return EquilibrioWidgetSnapshot(
      realScoresFloat = normalizedScores,
      completedTodayOfThree = completedTodayOfTarget,
      missionsLabel = "$completedTodayOfTarget de $safeDailyGoal misiones hoy",
      streakDays = streakDays,
      streakLabel = if (streakDays == 1) "1 día" else "$streakDays días",
      nextMissionId = nextMissionId?.takeIf { it.isNotBlank() },
      calendar = calendarState(activeDates, todayKey, monthLabel, hasCompletedToday),
      hasCompletedToday = hasCompletedToday
    )
  }

  /** Calendario del mes actual a partir de las fechas activas (acciones + congelaciones/pausas). */
  fun calendarState(
    activeDates: Set<String>,
    todayKey: String,
    monthLabel: String = "",
    completedToday: Boolean = false
  ): WidgetCalendarState {
    val parts = todayKey.split("-").mapNotNull { it.toIntOrNull() }
    if (parts.size != 3) {
      return WidgetCalendarState(monthLabel = monthLabel, hasCompletedToday = completedToday)
    }
    val year = parts[0]
    val month = parts[1].coerceIn(1, 12)
    val todayDay = parts[2].coerceIn(1, 31)
    val prefix = "%04d-%02d-".format(year, month)
    val activeDays = activeDates
      .filter { it.startsWith(prefix) }
      .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
      .filter { it in 1..31 }
      .toSet()

    val firstDow = Calendar.getInstance().apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
    }.get(Calendar.DAY_OF_WEEK)
    val firstOffset = (firstDow + 5) % 7 // Lunes = 0 ... Domingo = 6

    return WidgetCalendarState(
      monthLabel = monthLabel,
      firstDayOffset = firstOffset,
      daysInMonth = daysInMonth(year, month),
      activeDays = activeDays,
      todayDay = todayDay,
      hasCompletedToday = completedToday
    )
  }

  private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    else -> if (isLeapYear(year)) 29 else 28
  }

  private fun isLeapYear(year: Int): Boolean =
    year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
}
