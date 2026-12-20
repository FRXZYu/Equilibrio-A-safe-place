package com.equilibrio.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    MissionEntity::class,
    CompletionEntity::class,
    DailyPlanEntity::class,
    StreakFreezeEntity::class,
    CosmeticUnlockEntity::class,
    HabitPauseEntity::class
  ],
  version = 9,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun missionDao(): MissionDao
  abstract fun completionDao(): CompletionDao
  abstract fun dailyPlanDao(): DailyPlanDao
  abstract fun streakFreezeDao(): StreakFreezeDao
  abstract fun cosmeticDao(): CosmeticDao
  abstract fun habitPauseDao(): HabitPauseDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE completions ADD COLUMN expAwarded INTEGER NOT NULL DEFAULT 0")
      }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE custom_missions ADD COLUMN habitDays TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE custom_missions ADD COLUMN habitEndRule TEXT NOT NULL DEFAULT 'Nunca'")
        db.execSQL("ALTER TABLE custom_missions ADD COLUMN createdAtMillis INTEGER NOT NULL DEFAULT 0")
      }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE completions ADD COLUMN countsTowardDailyCap INTEGER NOT NULL DEFAULT 1")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS streak_freezes (
            date TEXT NOT NULL PRIMARY KEY,
            expSpent INTEGER NOT NULL,
            createdAtMillis INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE custom_missions ADD COLUMN habitRepeatWeeks INTEGER NOT NULL DEFAULT 1")
      }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS cosmetic_unlocks (
            id TEXT NOT NULL PRIMARY KEY,
            expSpent INTEGER NOT NULL,
            unlockedAtMillis INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE custom_missions ADD COLUMN steps TEXT NOT NULL DEFAULT ''")
      }
    }

    val MIGRATION_8_9 = object : Migration(8, 9) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS habit_pauses (
            missionId TEXT NOT NULL,
            date TEXT NOT NULL,
            createdAtMillis INTEGER NOT NULL,
            PRIMARY KEY(missionId, date)
          )
          """.trimIndent()
        )
      }
    }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "equilibrio_database"
        )
          .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
