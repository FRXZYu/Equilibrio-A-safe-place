package com.equilibrio.domain

/**
 * Resumen amable de los últimos 7 días frente a los 7 anteriores.
 * Sirve para la revisión semanal: qué funcionó, sin culpa por lo que no.
 */
data class WeeklyReviewSummary(
  val currentActions: Int = 0,
  val previousActions: Int = 0,
  val currentActiveDays: Int = 0,
  val previousActiveDays: Int = 0,
  val bestDimensionIndex: Int? = null,
  val mostImprovedDimensionIndex: Int? = null,
  val helpfulCount: Int = 0,
  val heavyCount: Int = 0
) {
  val deltaActions: Int get() = currentActions - previousActions
}

/** Progreso por dimensión comparando los últimos 30 días con los 30 anteriores. */
data class DimensionProgress(
  val dimensionIndex: Int,
  val currentActions: Int = 0,
  val previousActions: Int = 0
) {
  val delta: Int get() = currentActions - previousActions
}

data class LongTermProgressSummary(
  val dimensions: List<DimensionProgress> = (0..5).map { DimensionProgress(it) },
  val currentTotal: Int = 0,
  val previousTotal: Int = 0
) {
  val deltaTotal: Int get() = currentTotal - previousTotal
}

/** Calculador puro (JVM) de revisión semanal y progreso a largo plazo. */
object WeeklyReviewCalculator {

  fun calculateWeeklyReview(
    completions: List<CompletionRecord>,
    dayKey: DayKey = DayKey.DEFAULT
  ): WeeklyReviewSummary {
    val currentWindow = dayKey.getRangeLastDays(7).toSet()
    val previousWindow = (7..13).map { dayKey.daysAgo(it) }.toSet()

    val current = distinctActions(completions.filter { it.date in currentWindow })
    val previous = distinctActions(completions.filter { it.date in previousWindow })

    val currentByDim = countByDimension(current)
    val previousByDim = countByDimension(previous)

    val bestDim = currentByDim.entries
      .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { -it.key })
      ?.takeIf { it.value > 0 }
      ?.key

    val deltas = (0..5).associateWith { dim ->
      (currentByDim[dim] ?: 0) - (previousByDim[dim] ?: 0)
    }
    val mostImproved = deltas.entries
      .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { -it.key })
      ?.takeIf { it.value > 0 }
      ?.key

    return WeeklyReviewSummary(
      currentActions = current.size,
      previousActions = previous.size,
      currentActiveDays = current.map { it.date }.distinct().size,
      previousActiveDays = previous.map { it.date }.distinct().size,
      bestDimensionIndex = bestDim,
      mostImprovedDimensionIndex = mostImproved,
      helpfulCount = current.count { it.helpfulness == HelpfulnessRating.HELPFUL },
      heavyCount = current.count { it.helpfulness == HelpfulnessRating.HEAVY }
    )
  }

  fun calculateLongTermProgress(
    completions: List<CompletionRecord>,
    dayKey: DayKey = DayKey.DEFAULT
  ): LongTermProgressSummary {
    val currentWindow = dayKey.getRangeLastDays(30).toSet()
    val previousWindow = (30..59).map { dayKey.daysAgo(it) }.toSet()

    val current = distinctActions(completions.filter { it.date in currentWindow })
    val previous = distinctActions(completions.filter { it.date in previousWindow })
    val currentByDim = countByDimension(current)
    val previousByDim = countByDimension(previous)

    return LongTermProgressSummary(
      dimensions = (0..5).map { dim ->
        DimensionProgress(
          dimensionIndex = dim,
          currentActions = currentByDim[dim] ?: 0,
          previousActions = previousByDim[dim] ?: 0
        )
      },
      currentTotal = current.size,
      previousTotal = previous.size
    )
  }

  private fun distinctActions(completions: List<CompletionRecord>): List<CompletionRecord> =
    completions
      .filter { it.dimensionIndex in 0..5 }
      .distinctBy { "${it.missionId}_${it.date}" }

  private fun countByDimension(completions: List<CompletionRecord>): Map<Int, Int> =
    completions.groupingBy { it.dimensionIndex }.eachCount()
}
