package com.equilibrio

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.equilibrio.data.AssessmentRepository
import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.db.AppDatabase
import com.equilibrio.domain.CompletionRecord
import com.equilibrio.domain.DailyMessageEngine
import com.equilibrio.domain.DailyMessageKind
import com.equilibrio.domain.DayKey
import com.equilibrio.model.CosmeticCatalog
import com.equilibrio.model.MissionsProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.concurrent.atomic.AtomicLong

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecondBatchFeaturesTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var assessmentRepo: AssessmentRepository
  private lateinit var clockMillis: AtomicLong
  private lateinit var dayKey: DayKey
  private lateinit var repository: BalanceRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    val startCal = Calendar.getInstance().apply {
      set(Calendar.YEAR, 2026)
      set(Calendar.MONTH, Calendar.DECEMBER)
      set(Calendar.DAY_OF_MONTH, 13)
      set(Calendar.HOUR_OF_DAY, 10)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    clockMillis = AtomicLong(startCal.timeInMillis)
    dayKey = DayKey { clockMillis.get() }
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    assessmentRepo = AssessmentRepository(context)
    assessmentRepo.resetAssessment()
    repository = BalanceRepository(
      context = context,
      database = database,
      assessmentRepository = assessmentRepo,
      dayKey = dayKey
    )
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `daily message shows morning greeting once per day and evening recap once per night`() {
    val today = dayKey.today()

    // 1. Morning greeting shown on first morning open
    val morning = DailyMessageEngine.resolveMessageForOpen(
      userName = "Andrea Morales",
      hourOfDay = 9,
      todayKey = today,
      lastMorningDate = assessmentRepo.getLastMorningMessageDate(),
      lastEveningDate = assessmentRepo.getLastEveningMessageDate(),
      todayCompletions = emptyList(),
      activeStreakDays = 4
    )
    assertNotNull(morning)
    assertEquals(DailyMessageKind.MORNING_GREETING, morning?.kind)
    assertEquals("Buenos días, Andrea", morning?.title)

    // Persisted seen date -> second morning open on same date returns null
    assessmentRepo.markDailyMessageSeen(DailyMessageKind.MORNING_GREETING, today)
    val secondMorning = DailyMessageEngine.resolveMessageForOpen(
      userName = "Andrea Morales",
      hourOfDay = 12,
      todayKey = today,
      lastMorningDate = assessmentRepo.getLastMorningMessageDate(),
      lastEveningDate = assessmentRepo.getLastEveningMessageDate(),
      todayCompletions = emptyList(),
      activeStreakDays = 4
    )
    assertNull(secondMorning)

    // 2. Evening recap (>= 19h) summarizes completed missions, EXP, streak and top dimension
    val completions = listOf(
      CompletionRecord(1, "m1", 2, today, expAwarded = 30),
      CompletionRecord(2, "m2", 2, today, expAwarded = 25),
      CompletionRecord(3, "m3", 1, today, expAwarded = 20)
    )
    val evening = DailyMessageEngine.resolveMessageForOpen(
      userName = "Andrea Morales",
      hourOfDay = 21,
      todayKey = today,
      lastMorningDate = assessmentRepo.getLastMorningMessageDate(),
      lastEveningDate = assessmentRepo.getLastEveningMessageDate(),
      todayCompletions = completions,
      activeStreakDays = 4
    )
    assertNotNull(evening)
    assertEquals(DailyMessageKind.EVENING_RECAP, evening?.kind)
    assertTrue(evening!!.statsSummary.contains("3 hechas"))
    assertTrue(evening.statsSummary.contains("+75 EXP"))
    assertTrue(evening.statsSummary.contains("Racha 4d"))
    assertTrue(evening.statsSummary.contains("Descanso"))

    assessmentRepo.markDailyMessageSeen(DailyMessageKind.EVENING_RECAP, today)
    val secondEvening = DailyMessageEngine.resolveMessageForOpen(
      userName = "Andrea Morales",
      hourOfDay = 23,
      todayKey = today,
      lastMorningDate = assessmentRepo.getLastMorningMessageDate(),
      lastEveningDate = assessmentRepo.getLastEveningMessageDate(),
      todayCompletions = completions,
      activeStreakDays = 4
    )
    assertNull(secondEvening)
  }

  @Test
  fun `spending EXP in cosmetic shop unlocks and equips items without lowering level`() = runBlocking {
    // Accumulate 230 EXP across 3 days so user reaches Level 2 (>= 200 EXP)
    repository.insertCompletion("m_a", 0, dayKey.daysAgo(2), expAwarded = 80)
    repository.insertCompletion("m_b", 1, dayKey.daysAgo(1), expAwarded = 80)
    repository.insertCompletion("m_c", 2, dayKey.today(), expAwarded = 70)

    val before = repository.userProfileFlow.first()
    assertEquals(230, before.exp)
    assertEquals(2, before.level)
    val rankBefore = before.rank

    // Buy "Ocre Sol" theme (60 EXP)
    val buyTheme = repository.purchaseOrEquipCosmetic(CosmeticCatalog.THEME_OCRE_SOL)
    assertTrue(buyTheme.success)
    assertTrue(buyTheme.unlockedNow)
    assertEquals(170, buyTheme.remainingExp)
    assertEquals(CosmeticCatalog.THEME_OCRE_SOL, repository.readAppPreferences().equippedThemeId)

    // Level & rank stay at Level 2 even though spendable EXP dropped below 200
    val afterTheme = repository.userProfileFlow.first()
    assertEquals(170, afterTheme.exp)
    assertEquals(2, afterTheme.level)
    assertEquals(rankBefore, afterTheme.rank)

    // Buy "Aro Ocre" frame (75 EXP)
    val buyFrame = repository.purchaseOrEquipCosmetic(CosmeticCatalog.FRAME_ARO_OCRE)
    assertTrue(buyFrame.success)
    assertEquals(95, buyFrame.remainingExp)
    assertEquals(CosmeticCatalog.FRAME_ARO_OCRE, repository.readAppPreferences().equippedFrameId)

    // Attempting to buy "Marco Salvia" (110 EXP) with 95 EXP fails cleanly without charging
    val failFrame = repository.purchaseOrEquipCosmetic(CosmeticCatalog.FRAME_SALVIA_BOTANICA)
    assertFalse(failFrame.success)
    assertEquals(95, failFrame.remainingExp)
    assertEquals(CosmeticCatalog.FRAME_ARO_OCRE, repository.readAppPreferences().equippedFrameId)

    // Re-equipping default theme doesn't deduct EXP again and stays free
    val equipDefault = repository.purchaseOrEquipCosmetic(CosmeticCatalog.DEFAULT_THEME_ID)
    assertTrue(equipDefault.success)
    assertFalse(equipDefault.unlockedNow)
    assertEquals(95, repository.userProfileFlow.first().exp)
    assertEquals(CosmeticCatalog.DEFAULT_THEME_ID, repository.readAppPreferences().equippedThemeId)
  }

  @Test
  fun `migration 6 to 7 creates cosmetic_unlocks table cleanly`() {
    val dbName = "migration_6_7_test.db"
    context.deleteDatabase(dbName)

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbName)
      .callback(object : SupportSQLiteOpenHelper.Callback(6) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS streak_freezes (date TEXT NOT NULL PRIMARY KEY, expSpent INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)"
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val sqliteDb = helper.writableDatabase
    AppDatabase.MIGRATION_6_7.migrate(sqliteDb)

    sqliteDb.execSQL(
      "INSERT INTO cosmetic_unlocks (id, expSpent, unlockedAtMillis) VALUES ('theme_ocre_sol', 60, 1765000000000)"
    )
    sqliteDb.query("SELECT id, expSpent FROM cosmetic_unlocks WHERE id = 'theme_ocre_sol'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("theme_ocre_sol", cursor.getString(0))
      assertEquals(60, cursor.getInt(1))
    }

    helper.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `substituting a daily slot with a 2 minute mission persists, completes, and undoes cleanly`() = runBlocking {
    val perceivedScores = (0..5).associateWith { 5 }
    seedTestMissions(repository)
    val initialPlan = repository.ensureDailyPlanForToday(perceivedScores)
    assertEquals(3, initialPlan.size)

    val firstSlot = initialPlan.first()
    val twoMinSlot = repository.substituteWithTwoMinuteMission(
      slotIndex = firstSlot.slotIndex,
      dimensionIndex = firstSlot.dimensionIndex
    )
    assertNotNull(twoMinSlot)
    assertTrue(MissionsProvider.isTwoMinuteMissionId(twoMinSlot!!.missionId))

    val resolved = MissionsProvider.findTwoMinuteMissionById(twoMinSlot.missionId)
    assertNotNull(resolved)
    assertEquals(2, resolved?.durationMinutes)

    // Ensure re-running ensureDailyPlanForToday keeps the 2-minute slot in place
    val refreshedPlan = repository.ensureDailyPlanForToday(perceivedScores)
    assertTrue(refreshedPlan.any { it.missionId == twoMinSlot.missionId })

    // Complete 2-minute mission -> increments today completion & EXP
    val reward = repository.completeMissionWithReward(
      missionId = resolved!!.id,
      dimensionIndex = resolved.dimensionIndex,
      expAwarded = resolved.expReward,
      date = dayKey.today()
    )
    assertNotNull(reward)
    assertEquals(15, reward?.expEarned)
    assertTrue(repository.todayCompletedMissionIds.first().contains(resolved.id))

    // Undo deletes cleanly
    val deleted = repository.deleteCompletion(resolved.id, dayKey.today())
    assertEquals(1, deleted)
    assertFalse(repository.todayCompletedMissionIds.first().contains(resolved.id))
  }
}
