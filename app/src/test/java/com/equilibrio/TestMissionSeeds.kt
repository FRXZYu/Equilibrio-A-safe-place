package com.equilibrio

import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.db.MissionEntity

fun testMissionEntity(index: Int): MissionEntity = MissionEntity(
  id = "seed_mission_$index",
  dimensionIndex = index % 6,
  title = "Semilla $index",
  description = "Acción de prueba $index",
  benefit = "Probar flujos",
  durationLabel = "10 min",
  durationMinutes = 10,
  frequency = "Diariamente",
  isHabit = false,
  expReward = 30,
  difficulty = "Media",
  habitDays = "",
  habitEndRule = "Nunca",
  createdAtMillis = 0L
)

suspend fun seedTestMissions(repository: BalanceRepository, count: Int = 12) {
  repeat(count) { index -> repository.insertCustomMission(testMissionEntity(index)) }
}
