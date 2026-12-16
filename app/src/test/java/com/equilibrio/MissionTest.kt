package com.equilibrio

import com.equilibrio.model.BalanceMission
import com.equilibrio.model.MissionsProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionTest {

  @Test
  fun testCatalogIsEmptyBecauseMissionsAreUserCreated() {
    val missions = MissionsProvider.generateMissionsForUser(mapOf(0 to 5, 1 to 6, 2 to 4))
    assertTrue("Todas las misiones las crea la persona", missions.isEmpty())
  }

  @Test
  fun testTwoMinuteFallbackMissionStillWorks() {
    val mission = MissionsProvider.twoMinuteMissionFor(2)
    assertEquals(2, mission.dimensionIndex)
    assertTrue(MissionsProvider.isTwoMinuteMissionId(mission.id))
    assertEquals(mission.id, MissionsProvider.findTwoMinuteMissionById(mission.id)?.id)
  }

  @Test
  fun testCustomHabitAndCandidateConversion() {
    val customMission = BalanceMission(
      id = "custom_1",
      dimensionIndex = 2,
      dimensionTitle = "Descanso",
      title = "Lectura breve sin móvil",
      summary = "Leer 10 minutos antes de apagar la luz.",
      description = "Cerrar la jornada con calma lejos de pantallas.",
      steps = listOf("Dejar el móvil fuera", "Leer 10 min", "Apagar la luz"),
      benefit = "Facilita bajar revoluciones al final del día.",
      durationLabel = "10 min",
      durationMinutes = 10,
      isCustom = true,
      frequency = "Diariamente",
      isHabit = true,
      habitRepeatWeeks = 2,
      habitDays = listOf("L", "M", "V"),
      habitEndRule = "Después de 4 semanas"
    )

    val candidate = customMission.toCandidate()
    assertEquals("custom_1", candidate.id)
    assertEquals(2, candidate.dimensionIndex)
    assertEquals(10, candidate.durationMinutes)
    assertTrue(candidate.isCustom)
    assertTrue(candidate.isHabit)
  }

}
