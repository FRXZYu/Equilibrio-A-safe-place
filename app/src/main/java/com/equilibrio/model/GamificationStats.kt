package com.equilibrio.model

/**
 * Modelo de estado para el sistema de Gamificación, EXP, Racha y Misiones.
 */
data class GamificationStats(
  val totalExp: Int = 0,
  val expToday: Int = 0,
  val completedMissionsCount: Int = 0,
  val activeStreakDays: Int = 0,
  val lastActiveDate: String = "",
  val completedMissionIds: Set<String> = emptySet(),
  val savedMissionIds: Set<String> = emptySet(),
  val earnedExp: Int = totalExp
) {
  companion object {
    const val DAILY_EXP_CAP = 150
    const val EXP_PER_LEVEL = 200
  }

  val level: Int get() = com.equilibrio.domain.HexagonCalculator.calculateLevel(earnedExp)

  val rank: String get() = com.equilibrio.domain.HexagonCalculator.calculateRank(level)

  val expInCurrentLevel: Int get() = earnedExp.coerceAtLeast(0) % EXP_PER_LEVEL
  val levelProgress: Float get() = (expInCurrentLevel.toFloat() / EXP_PER_LEVEL.toFloat()).coerceIn(0f, 1f)
  val isDailyCapReached: Boolean get() = expToday >= DAILY_EXP_CAP
  val remainingDailyExp: Int get() = (DAILY_EXP_CAP - expToday).coerceAtLeast(0)
}

data class MissionRewardResult(
  val missionId: String,
  val expEarned: Int,
  val cappedByDailyLimit: Boolean,
  val newTotalExp: Int,
  val newLevel: Int,
  val leveledUp: Boolean,
  val newStreak: Int,
  val totalCompleted: Int,
  val message: String
)
