package com.equilibrio.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CosmeticDao {
  @Query("SELECT * FROM cosmetic_unlocks ORDER BY unlockedAtMillis ASC")
  fun getAllUnlockedCosmetics(): Flow<List<CosmeticUnlockEntity>>

  @Query("SELECT * FROM cosmetic_unlocks ORDER BY unlockedAtMillis ASC")
  suspend fun getAllUnlockedCosmeticsOnce(): List<CosmeticUnlockEntity>

  @Query("SELECT * FROM cosmetic_unlocks WHERE id = :id LIMIT 1")
  suspend fun getUnlockById(id: String): CosmeticUnlockEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertUnlock(entity: CosmeticUnlockEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertUnlocks(entities: List<CosmeticUnlockEntity>)

  @Query("DELETE FROM cosmetic_unlocks")
  suspend fun deleteAllUnlocks()
}
