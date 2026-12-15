package com.equilibrio.domain

import com.equilibrio.model.DimensionsProvider

enum class DailyMessageKind {
  MORNING_GREETING,
  EVENING_RECAP
}

data class DailyMessageContent(
  val kind: DailyMessageKind,
  val dateKey: String,
  val title: String,
  val body: String,
  val statsSummary: String = ""
)

object DailyMessageEngine {
  const val EVENING_START_HOUR = 19

  fun resolveMessageForOpen(
    userName: String,
    hourOfDay: Int,
    todayKey: String,
    lastMorningDate: String,
    lastEveningDate: String,
    todayCompletions: List<CompletionRecord>,
    activeStreakDays: Int
  ): DailyMessageContent? {
    val safeHour = hourOfDay.coerceIn(0, 23)
    val firstName = userName.trim()
      .takeIf { it.isNotBlank() && !it.equals("Equilibrio", ignoreCase = true) }
      ?.substringBefore(" ")
      .orEmpty()

    return if (safeHour < EVENING_START_HOUR) {
      if (lastMorningDate == todayKey) return null
      val greeting = if (firstName.isNotEmpty()) "Buenos días, $firstName" else "Buenos días"
      DailyMessageContent(
        kind = DailyMessageKind.MORNING_GREETING,
        dateKey = todayKey,
        title = greeting,
        body = "Empieza con un paso pequeño hoy."
      )
    } else {
      if (lastEveningDate == todayKey) return null
      val todayUnique = todayCompletions.distinctBy { it.missionId }
      val completedCount = todayUnique.size
      val expToday = todayUnique.sumOf { it.expAwarded.coerceAtLeast(0) }
      val safeStreak = activeStreakDays.coerceAtLeast(0)

      val topDimTitle = todayUnique
        .filter { it.dimensionIndex in 0..5 }
        .groupingBy { it.dimensionIndex }
        .eachCount()
        .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenByDescending { -it.key })
        ?.key
        ?.let { idx -> DimensionsProvider.dimensions.getOrNull(idx)?.title }

      if (completedCount > 0) {
        val misionWord = if (completedCount == 1) "misión" else "misiones"
        val dimText = topDimTitle ?: "tu equilibrio"
        DailyMessageContent(
          kind = DailyMessageKind.EVENING_RECAP,
          dateKey = todayKey,
          title = "Resumen de tu día",
          body = "Hoy hiciste $completedCount $misionWord y cuidaste más $dimText.",
          statsSummary = "$completedCount hechas · +$expToday EXP · Racha ${safeStreak}d · $dimText"
        )
      } else {
        DailyMessageContent(
          kind = DailyMessageKind.EVENING_RECAP,
          dateKey = todayKey,
          title = "Cierre del día",
          body = "Aún puedes sumar una misión corta de 2 minutos.",
          statsSummary = "0 hechas · +0 EXP · Racha ${safeStreak}d"
        )
      }
    }
  }
}
