package com.equilibrio.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cosmetic_unlocks")
data class CosmeticUnlockEntity(
  @PrimaryKey
  val id: String,
  val expSpent: Int,
  val unlockedAtMillis: Long
)
