package com.equilibrio.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StreakFreezeDao {
  @Query("SELECT * FROM streak_freezes ORDER BY date DESC")
  fun getAllFreezes(): Flow<List<StreakFreezeEntity>>

  @Query("SELECT * FROM streak_freezes ORDER BY date DESC")
  suspend fun getAllFreezesOnce(): List<StreakFreezeEntity>

  @Query("SELECT * FROM streak_freezes WHERE date = :date LIMIT 1")
  suspend fun getFreezeForDate(date: String): StreakFreezeEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertFreeze(freeze: StreakFreezeEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFreezes(freezes: List<StreakFreezeEntity>)

  /** Merge desde la nube: conserva la congelación local si la fecha ya existe. */
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertFreezesIgnoringExisting(freezes: List<StreakFreezeEntity>)

  @Query("DELETE FROM streak_freezes")
  suspend fun deleteAllFreezes()
}
