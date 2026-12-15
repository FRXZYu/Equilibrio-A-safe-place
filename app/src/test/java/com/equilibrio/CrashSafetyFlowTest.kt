package com.equilibrio

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.equilibrio.analysis.LifeAnalysisEngine
import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.data.FirstDayOfWeek
import com.equilibrio.data.db.CompletionEntity
import com.equilibrio.domain.HabitScheduleEvaluator
import com.equilibrio.domain.WeeklyChallengeProvider
import com.equilibrio.ui.screens.WeeklyCalendarStripBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashSafetyFlowTest {

  private lateinit var app: Application
  private lateinit var repo: BalanceRepository

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    runBlocking {
      CloudSyncHelper.clearLocalUserData(app)
    }
    repo = BalanceRepository(app)
  }

  @Test
  fun `repository guards reject blank missionId and out-of-range swap slotIndex without crashing`() = runBlocking {
    val blankResult = repo.completeMissionWithReward(
      missionId = "   ",
      dimensionIndex = 0,
      expAwarded = 40,
      countsTowardDailyCap = true
    )
    assertNull(blankResult)
    assertTrue(repo.allCompletions.first().isEmpty())

    val negativeSwap = repo.swapDailyMission(
      slotIndex = -1,
      perceivedScores = mapOf(0 to 5, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 5 to 5)
    )
    assertNull(negativeSwap)
  }

  @Test
  fun `double tapping freezeStreakToday only charges 100 EXP once`() = runBlocking {
    val today = repo.dayKey.today()
    val yesterday = repo.dayKey.daysAgo(1)
    repo.completionDao.insertCompletion(
      CompletionEntity(
        missionId = "seed_1",
        dimensionIndex = 0,
        date = yesterday,
        completedAtMillis = System.currentTimeMillis() - 86_400_000L,
        expAwarded = 80,
        countsTowardDailyCap = true
      )
    )
    repo.completionDao.insertCompletion(
      CompletionEntity(
        missionId = "seed_2",
        dimensionIndex = 1,
        date = yesterday,
        completedAtMillis = System.currentTimeMillis() - 86_300_000L,
        expAwarded = 80,
        countsTowardDailyCap = true
      )
    )
    repo.completionDao.insertCompletion(
      CompletionEntity(
        missionId = "seed_today",
        dimensionIndex = 2,
        date = today,
        completedAtMillis = System.currentTimeMillis(),
        expAwarded = 40,
        countsTowardDailyCap = true
      )
    )

    val firstFreeze = repo.freezeStreakToday()
    val secondFreeze = repo.freezeStreakToday()

    assertTrue(firstFreeze.success)
    assertFalse(secondFreeze.success)
    assertEquals(1, repo.streakFreezeDao.getAllFreezesOnce().size)
  }

  @Test
  fun `LifeAnalysisEngine handles empty and extreme scores safely`() {
    val emptyReport = LifeAnalysisEngine.generateReport(emptyMap())
    assertEquals(6, emptyReport.diagnostics.size)
    assertTrue(emptyReport.harmonyPercentage in 0..100)

    val extremeReport = LifeAnalysisEngine.generateReport(
      scores = mapOf(0 to -10, 1 to 999, 2 to 0, 3 to 15),
      previousScores = mapOf(0 to 100, 1 to -5)
    )
    assertEquals(6, extremeReport.diagnostics.size)
    assertTrue(extremeReport.harmonyPercentage in 0..100)
    assertTrue(extremeReport.diagnostics.all { it.score in 1..10 })
  }

  @Test
  fun `WeeklyChallengeProvider findById safely ignores malformed ids and parses valid ones`() {
    assertNull(WeeklyChallengeProvider.findById(""))
    assertNull(WeeklyChallengeProvider.findById("weekly_"))
    assertNull(WeeklyChallengeProvider.findById("weekly_abc_w99_d9_t-1"))
    assertNull(WeeklyChallengeProvider.findById("not_weekly_id"))

    val challenge = WeeklyChallengeProvider.getChallengeForWeek(
      realScores = emptyMap(),
      perceivedScores = mapOf(0 to 5, 1 to 5, 2 to 5, 3 to 5, 4 to 5, 5 to 5)
    )
    val resolved = WeeklyChallengeProvider.findById(challenge.id)
    assertNotNull(resolved)
    assertEquals(challenge.id, resolved?.id)
  }

  @Test
  fun `HabitScheduleEvaluator and WeeklyCalendarStripBuilder tolerate garbage and zero bounds`() {
    assertTrue(HabitScheduleEvaluator.parseHabitDays("").isEmpty())
    assertTrue(HabitScheduleEvaluator.parseHabitDays("invalid,,foo,123").isEmpty())

    val status = HabitScheduleEvaluator.evaluate(
      isHabit = true,
      habitDays = emptyList(),
      habitEndRule = "Nunca",
      createdAtMillis = 0L
    )
    assertTrue(status.isScheduledToday)
    assertFalse(status.isExpired)

    val weeks = WeeklyCalendarStripBuilder.buildDotMatrixWeeks(
      firstDayOfWeek = FirstDayOfWeek.MONDAY,
      completions = emptyList(),
      weekCount = 0
    )
    assertEquals(1, weeks.size)
    assertEquals(7, weeks.first().size)
  }
}
