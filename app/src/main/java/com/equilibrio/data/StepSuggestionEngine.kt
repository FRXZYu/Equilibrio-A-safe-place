package com.equilibrio.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

/**
 * Sugiere pasos concretos para una misión usando Gemini vía Firebase AI Logic.
 * Nunca lanza: el llamador decide si muestra el error y el usuario siempre
 * puede escribir los pasos a mano.
 */
object StepSuggestionEngine {
  private const val MODEL_NAME = "gemini-2.5-flash"

  suspend fun suggestSteps(
    context: Context,
    title: String,
    dimensionTitle: String,
    durationMinutes: Int
  ): Result<List<String>> {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Falta el título"))

    return runCatching {
      if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
        error("Firebase no está inicializado")
      }

      val model = Firebase
        .ai(backend = GenerativeBackend.googleAI())
        .generativeModel(MODEL_NAME)

      val prompt = """
        Eres un asistente que descompone una tarea personal en pasos pequeños y accionables.
        Tarea: "$cleanTitle"
        Área de bienestar: $dimensionTitle
        Duración estimada: $durationMinutes minutos

        Devuelve entre 3 y 5 pasos concretos, imperativos y breves (máximo 70 caracteres cada uno).
        No incluyas introducción, numeración ni explicaciones: un paso por línea.
        Escribe en español.
      """.trimIndent()

      val response = model.generateContent(prompt)
      val text = response.text?.trim().orEmpty()
      val steps = text.lines()
        .map { line ->
          line.trim()
            .removePrefix("-")
            .removePrefix("•")
            .removePrefix("*")
            .replace(Regex("^\\d+[.)]\\s*"), "")
            .trim()
        }
        .filter { it.isNotEmpty() && it.length <= 100 }
        .take(5)

      if (steps.isEmpty()) error("La IA no devolvió pasos")
      steps
    }
  }
}
