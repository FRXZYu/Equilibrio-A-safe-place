package com.equilibrio.data.db

import androidx.room.Entity

/**
 * Pausa puntual de un hábito para un día concreto ("yyyy-MM-dd").
 * Pausar hoy no rompe la racha: la fecha cuenta como día cuidado.
 */
@Entity(
  tableName = "habit_pauses",
  primaryKeys = ["missionId", "date"]
)
data class HabitPauseEntity(
  val missionId: String,
  val date: String,
  val createdAtMillis: Long = System.currentTimeMillis()
)
