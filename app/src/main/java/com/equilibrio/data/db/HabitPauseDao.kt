package com.equilibrio.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitPauseDao {
  @Query("SELECT * FROM habit_pauses ORDER BY date DESC, missionId ASC")
  fun getAllPauses(): Flow<List<HabitPauseEntity>>

  @Query("SELECT * FROM habit_pauses WHERE date = :date")
  fun getPausesForDate(date: String): Flow<List<HabitPauseEntity>>

  @Query("SELECT * FROM habit_pauses WHERE date = :date")
  suspend fun getPausesForDateOnce(date: String): List<HabitPauseEntity>

  @Query("SELECT * FROM habit_pauses WHERE missionId = :missionId AND date = :date LIMIT 1")
  suspend fun getPause(missionId: String, date: String): HabitPauseEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertPause(pause: HabitPauseEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPauses(pauses: List<HabitPauseEntity>)

  @Query("DELETE FROM habit_pauses WHERE missionId = :missionId AND date = :date")
  suspend fun deletePause(missionId: String, date: String): Int

  @Query("DELETE FROM habit_pauses WHERE date < :today")
  suspend fun deletePausesBefore(today: String): Int

  @Query("DELETE FROM habit_pauses")
  suspend fun deleteAllPauses()
}
