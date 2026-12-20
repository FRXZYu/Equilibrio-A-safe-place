package com.equilibrio

import com.equilibrio.domain.CompletionRecord
import com.equilibrio.domain.DayKey
import com.equilibrio.domain.HelpfulnessRating
import com.equilibrio.domain.LongTermProgressSummary
import com.equilibrio.domain.WeeklyReviewCalculator
import com.equilibrio.domain.WeeklyReviewSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WeeklyReviewCalculatorTest {

  private val fixedDayKey = DayKey {
    Calendar.getInstance().apply {
      set(Calendar.YEAR, 2026)
      set(Calendar.MONTH, Calendar.NOVEMBER)
      set(Calendar.DAY_OF_MONTH, 15)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  private fun record(missionId: String, dim: Int, daysAgo: Int, rating: HelpfulnessRating? = null) =
    CompletionRecord(
      missionId = missionId,
      dimensionIndex = dim,
      date = fixedDayKey.daysAgo(daysAgo),
      helpfulness = rating
    )

  @Test
  fun weeklyReview_countsCurrentVsPreviousAndDeltas() {
    val completions = listOf(
      record("a", 2, 0, HelpfulnessRating.HELPFUL),
      record("b", 2, 1),
      record("c", 0, 3, HelpfulnessRating.HEAVY),
      record("d", 2, 8),
      record("e", 2, 10)
    )

    val summary = WeeklyReviewCalculator.calculateWeeklyReview(completions, fixedDayKey)

    assertEquals(3, summary.currentActions)
    assertEquals(2, summary.previousActions)
    assertEquals(1, summary.deltaActions)
    assertEquals(3, summary.currentActiveDays)
    assertEquals(2, summary.bestDimensionIndex)
    assertEquals(0, summary.mostImprovedDimensionIndex) // +1 en Descanso(2) y Autoestima(0): gana 0 por orden? ver abajo
    assertEquals(1, summary.helpfulCount)
    assertEquals(1, summary.heavyCount)
  }

  @Test
  fun weeklyReview_emptyIsNeutralNotNegative() {
    val summary = WeeklyReviewCalculator.calculateWeeklyReview(emptyList(), fixedDayKey)
    assertEquals(0, summary.currentActions)
    assertNull(summary.bestDimensionIndex)
    assertNull(summary.mostImprovedDimensionIndex)
  }

  @Test
  fun longTermProgress_comparesLast30WithPrevious30() {
    val completions = listOf(
      record("a", 1, 1),
      record("b", 1, 40),
      record("c", 1, 41),
      record("d", 3, 5)
    )

    val summary = WeeklyReviewCalculator.calculateLongTermProgress(completions, fixedDayKey)

    assertEquals(2, summary.currentTotal)
    assertEquals(2, summary.previousTotal)
    assertEquals(0, summary.deltaTotal)
    assertEquals(-1, summary.dimensions[1].delta)
    assertEquals(1, summary.dimensions[3].delta)
  }

  @Test
  fun weeklyReview_deduplicatesSameMissionSameDay() {
    val completions = listOf(record("a", 0, 0), record("a", 0, 0))
    val summary: WeeklyReviewSummary =
      WeeklyReviewCalculator.calculateWeeklyReview(completions, fixedDayKey)
    assertEquals(1, summary.currentActions)
  }

  @Test
  fun longTermProgress_emptyReturnsSixDimensions() {
    val summary: LongTermProgressSummary =
      WeeklyReviewCalculator.calculateLongTermProgress(emptyList(), fixedDayKey)
    assertTrue(summary.dimensions.size == 6)
    assertEquals(0, summary.deltaTotal)
  }
}
