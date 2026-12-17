package com.equilibrio.model

/** Mensaje que el autor de la app escribe para un día concreto. */
data class RemoteDailyMessage(
  val title: String,
  val body: String
)

/** Reto semanal escrito a mano, en lugar del generado por plantillas. */
data class RemoteWeeklyChallenge(
  val dimensionIndex: Int = 0,
  val title: String = "",
  val summary: String = "",
  val description: String = "",
  val steps: List<String> = emptyList(),
  val benefit: String = "",
  val durationMinutes: Int = 10
)

/** Idea de misión que el usuario puede añadir a su biblioteca. */
data class RemoteMissionIdea(
  val id: String,
  val title: String,
  val dimensionIndex: Int = 0,
  val durationMinutes: Int = 10,
  val description: String = "",
  val benefit: String = "",
  val steps: List<String> = emptyList()
)
