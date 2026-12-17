package com.equilibrio.domain

import com.equilibrio.model.BalanceMission
import java.util.Calendar
import java.util.Locale

data class IsoWeekSeed(
  val isoYear: Int,
  val isoWeek: Int
) {
  val seedKey: String
    get() = "${isoYear}_w${isoWeek.toString().padStart(2, '0')}"

  val numericSeed: Int
    get() = isoYear * 53 + isoWeek
}

/**
 * Proveedor determinista del "Reto de la semana".
 * - Apunta a la dimensión real más baja del hexágono del usuario.
 * - Propone una acción profunda de 45-60 minutos dividida en 3-4 pasos.
 * - Otorga +80 EXP que NO cuentan para el cap diario de 150 (solo para nivel y hexágono).
 * - Rota cada lunes de forma determinista según la semana ISO local (compatible con minSdk 24).
 */
object WeeklyChallengeProvider {

  const val WEEKLY_CHALLENGE_EXP = 80
  private const val ID_PREFIX = "weekly_"

  private data class WeeklyTemplate(
    val title: String,
    val summary: String,
    val description: String,
    val steps: List<String>,
    val benefit: String,
    val durationMinutes: Int
  )

  private val dimensionTitles = mapOf(
    0 to "Autoestima",
    1 to "Ejercicio",
    2 to "Descanso",
    3 to "Relaciones",
    4 to "Hobbies",
    5 to "Excelencia"
  )

  private val templatesByDimension: Map<Int, List<WeeklyTemplate>> = mapOf(
    // 0: Autoestima
    0 to listOf(
      WeeklyTemplate(
        title = "Carta honesta de logros y límites",
        summary = "Dedica 45 min a reconocer tus avances reales y soltar una autoexigencia.",
        description = "Una sesión tranquila para mirar con objetividad lo que ya superaste este año y definir un límite amable que proteja tu paz.",
        steps = listOf(
          "Busca un lugar cómodo y apaga notificaciones durante 45 minutos.",
          "Escribe 5 momentos recientes donde actuaste con valor o cuidado.",
          "Identifica 1 exigencia poco justa contigo y reescríbela como un acuerdo realista.",
          "Cierra eligiendo una acción pequeña de autocuidado para esta semana."
        ),
        benefit = "Consolida una confianza basada en hechos concretos y compasión, no en perfección.",
        durationMinutes = 45
      ),
      WeeklyTemplate(
        title = "Paseo consciente sin comparación",
        summary = "Sal 50 min sin redes sociales para reconectar con tu propio ritmo.",
        description = "Caminar a solas sin mirar métricas ni vidas ajenas devuelve claridad sobre lo que realmente valoras hoy.",
        steps = listOf(
          "Deja el móvil en modo avión o dentro del bolsillo durante el recorrido.",
          "Camina 20 minutos observando detalles de tu entorno con calma.",
          "Siéntate 15 minutos y anota 3 decisiones recientes que nacieron de tu propio criterio.",
          "Regresa despacio reconociendo cómo cambió tu diálogo interno."
        ),
        benefit = "Reduce el ruido de la comparación externa y fortalece tu seguridad personal.",
        durationMinutes = 50
      ),
      WeeklyTemplate(
        title = "Inventario de fortalezas cotidianas",
        summary = "Dedica 60 min a mapear habilidades que ya usas y merecen reconocimiento.",
        description = "Muchas capacidades pasan desapercibidas por parecer normales; darles nombre reafirma tu valía diaria.",
        steps = listOf(
          "Divide una hoja en tres columnas: Lo que resuelvo, Lo que cuido y Lo que aprendí.",
          "Completa al menos 4 ejemplos reales en cada columna sin minimizar ninguno.",
          "Subraya las dos fortalezas que te gustaría honrar más esta semana.",
          "Guarda la lista en un lugar visible para días de duda."
        ),
        benefit = "Entrena una mirada más equilibrada y justa hacia tus propias capacidades.",
        durationMinutes = 60
      )
    ),
    // 1: Ejercicio
    1 to listOf(
      WeeklyTemplate(
        title = "Caminata larga de exploración urbana o natural",
        summary = "Camina 50 minutos por una ruta nueva o parque a ritmo cómodo.",
        description = "Una sesión continua sin presión de marcas deportivas ayuda a despertar la vitalidad física y despejar la mente.",
        steps = listOf(
          "Prepara calzado cómodo y una botella de agua antes de salir.",
          "Dedica 5 minutos iniciales a movilidad suave de tobillos, caderas y hombros.",
          "Camina 40 minutos continuos manteniendo una respiración cómoda.",
          "Termina con 5 minutos de estiramientos lentos en casa."
        ),
        benefit = "Mejora el ánimo, activa la circulación y libera tensión acumulada.",
        durationMinutes = 50
      ),
      WeeklyTemplate(
        title = "Movilidad y fuerza suave",
        summary = "45 min de calentamiento, circuito suave y estiramientos.",
        description = "Mover el cuerpo de forma progresiva te activa sin dejarte agotado.",
        steps = listOf(
          "Prepara un espacio despejado y pon música tranquila.",
          "Dedica 10 minutos a movilidad de cuello, espalda y cadera.",
          "Completa 20 minutos de ejercicios suaves (sentadillas, planchas apoyadas y remos).",
          "Cierra con 10 minutos de estiramientos y respiración lenta."
        ),
        benefit = "Sube tu energía y quita rigidez de la semana.",
        durationMinutes = 45
      ),
      WeeklyTemplate(
        title = "Ruta activa al aire libre",
        summary = "60 min seguidos en bici, caminata rápida o trote suave.",
        description = "Reservar una hora para moverte afuera despeja la cabeza y activa el cuerpo.",
        steps = listOf(
          "Elige una hora del día con buena luz o clima agradable.",
          "Empieza 10 minutos a ritmo suave para calentar.",
          "Mantén 40 minutos continuos disfrutando el camino.",
          "Dedica 10 minutos al final para hidratarte y estirar."
        ),
        benefit = "Mejora tu resistencia y te ayuda a dormir mejor.",
        durationMinutes = 60
      )
    ),
    // 2: Descanso
    2 to listOf(
      WeeklyTemplate(
        title = "Una hora sin pantallas antes de dormir",
        summary = "60 min antes de acostarte sin teléfono ni pendientes.",
        description = "Dejar las pantallas un rato antes de dormir mejora la profundidad de tu descanso.",
        steps = listOf(
          "Pon la alarma de mañana y deja el teléfono lejos de la cama.",
          "Baja las luces de casa usando una lámpara cálida.",
          "Dedica 30 minutos a leer en papel, escuchar música o tomar un té.",
          "Respira despacio durante 5 minutos ya acostado."
        ),
        benefit = "Te ayuda a conciliar el sueño más rápido y descansar mejor.",
        durationMinutes = 60
      ),
      WeeklyTemplate(
        title = "Pausa o siesta sin prisas",
        summary = "45 min solo para descansar cuerpo y cabeza.",
        description = "Frenar a mitad de semana sin culpa te devuelve claridad para seguir.",
        steps = listOf(
          "Elige un bloque de 45 minutos y silencia notificaciones.",
          "Cierra cortinas o baja la luz del cuarto.",
          "Recuéstate 25-30 minutos con los ojos cerrados o durmiendo.",
          "Levántate despacio, estira los brazos y toma agua."
        ),
        benefit = "Corta el cansancio acumulado y despeja el ánimo.",
        durationMinutes = 45
      ),
      WeeklyTemplate(
        title = "Ordena tu cuarto y vacía pendientes",
        summary = "50 min para despejar tu dormitorio y sacar pendientes de la mente.",
        description = "Dormir en un espacio ordenado y sin asuntos dando vueltas te deja descansar tranquilo.",
        steps = listOf(
          "Ventila el cuarto y acomoda la cama.",
          "Quita cosas de trabajo, cables o pantallas cerca de donde duermes.",
          "Anota en una hoja tus pendientes de la semana para no cargarlos mentalmente.",
          "Cierra con 10 minutos de calma."
        ),
        benefit = "Mejora la sensación de calma al irte a dormir.",
        durationMinutes = 50
      )
    ),
    // 3: Relaciones
    3 to listOf(
      WeeklyTemplate(
        title = "Encuentro sin prisas con alguien importante",
        summary = "Comparte 60 min de café, paseo o llamada profunda con atención plena.",
        description = "Dedicar una hora sin multitarea fortalece los vínculos reales mucho más que decenas de mensajes cortos.",
        steps = listOf(
          "Invita a un amigo, familiar o ser querido a un café, comida o llamada larga.",
          "Guarda el teléfono en silencio durante todo el encuentro.",
          "Escucha con curiosidad genuina haciendo preguntas abiertas sobre su semana.",
          "Al despedirse, agradece el rato compartido."
        ),
        benefit = "Nutre la cercanía emocional y recuerda que no tienes que caminar solo.",
        durationMinutes = 60
      ),
      WeeklyTemplate(
        title = "Tarde de cocina o paseo compartido",
        summary = "50 min haciendo una actividad cotidiana junto a alguien cercano.",
        description = "Compartir una actividad sencilla crea conversación natural sin necesidad de grandes planes.",
        steps = listOf(
          "Propón preparar algo rico juntos o dar una vuelta por el barrio.",
          "Acuerden hacer el plan sin pantallas ni urgencias de reloj.",
          "Comparte algo sincero sobre cómo te has sentido últimamente.",
          "Disfruten el cierre juntos con tranquilidad."
        ),
        benefit = "Refuerza la confianza mutua a través de experiencias simples y cálidas.",
        durationMinutes = 50
      ),
      WeeklyTemplate(
        title = "Reconectar con alguien que extrañas",
        summary = "45 min entre escribir una carta/audio largo y conversar con calma.",
        description = "Retomar un lazo valioso que se enfrió por la rutina aporta alegría y sentido de pertenencia.",
        steps = listOf(
          "Elige a esa persona que recuerdas con cariño pero hace meses no ves.",
          "Tómate 15 minutos para escribirle un mensaje sincero o proponerle una charla.",
          "Dedica 30 minutos a conversar por voz, videollamada o en persona si coincide.",
          "Acuerden tentativamente cuándo volver a coincidir."
        ),
        benefit = "Recupera redes de afecto reales y combate el aislamiento de la rutina.",
        durationMinutes = 45
      )
    ),
    // 4: Hobbies
    4 to listOf(
      WeeklyTemplate(
        title = "Una hora para crear sin presión",
        summary = "60 min para pintar, tocar música, escribir o cocinar solo por gusto.",
        description = "Hacer algo únicamente porque te gusta, sin buscar resultados ni aplausos.",
        steps = listOf(
          "Prepara tus materiales sobre la mesa en 5 minutos.",
          "Silencia notificaciones para tener esta hora para ti.",
          "Dedica 45 minutos a tu hobby sin preocuparte por el resultado.",
          "Guarda todo con calma y quédate con lo que disfrutaste."
        ),
        benefit = "Despierta la curiosidad y te saca de la rutina diaria.",
        durationMinutes = 60
      ),
      WeeklyTemplate(
        title = "45 min de lectura, música o dibujo",
        summary = "45 min seguidos con un libro, álbum, película o cuaderno.",
        description = "Darle continuidad a algo que disfrutas te ayuda a desconectar de verdad.",
        steps = listOf(
          "Prepara algo rico de tomar y busca un lugar cómodo.",
          "Deja el móvil en otro cuarto para no interrumpirte.",
          "Disfruta 40 minutos continuos de lectura, dibujo o música.",
          "Anota en una línea qué fue lo que más te gustó."
        ),
        benefit = "Mejora tu atención y te regala un momento propio.",
        durationMinutes = 45
      ),
      WeeklyTemplate(
        title = "Mini proyecto manual de fin de semana",
        summary = "50 min para reparar, plantar, fotografiar o probar algo nuevo.",
        description = "Usar las manos en algo concreto descansa la mente de las pantallas.",
        steps = listOf(
          "Elige un proyecto pequeño que puedas terminar hoy.",
          "Reúne lo que necesitas antes de empezar.",
          "Avanza 35 minutos a tu ritmo.",
          "Ordena el lugar y mira lo que lograste."
        ),
        benefit = "Te da un respiro práctico y satisfacción inmediata.",
        durationMinutes = 50
      )
    ),
    // 5: Excelencia
    5 to listOf(
      WeeklyTemplate(
        title = "50 min de enfoque sin distracciones",
        summary = "50 min para tu tarea más importante con una sola pestaña abierta.",
        description = "Trabajar con foco en una sola cosa rinde más que horas saltando entre mensajes.",
        steps = listOf(
          "Define en una línea qué vas a terminar en esta sesión.",
          "Cierra redes, correo y alertas durante 50 minutos.",
          "Avanza sin prisa pero sin cambiar de tarea.",
          "Anota en 5 minutos el siguiente paso para mañana."
        ),
        benefit = "Avanzas en lo importante con menos estrés.",
        durationMinutes = 50
      ),
      WeeklyTemplate(
        title = "Ordena tu semana y prioridades",
        summary = "45 min para limpiar pendientes, agenda y archivos.",
        description = "Poner orden ahora evita ir improvisando toda la semana.",
        steps = listOf(
          "Revisa tus pendientes y descarta lo que ya no importa.",
          "Ordena tu escritorio y la carpeta de descargas o notas.",
          "Elige máximo 3 prioridades clave para esta semana.",
          "Reserva también un hueco real para descansar."
        ),
        benefit = "Te da claridad y menos carga mental.",
        durationMinutes = 45
      ),
      WeeklyTemplate(
        title = "Práctica enfocada de una habilidad",
        summary = "60 min para estudiar y probar una mejora en tu trabajo o estudios.",
        description = "Aprender algo aplicable a lo que haces te da soltura y seguridad.",
        steps = listOf(
          "Elige una habilidad puntual que quieras mejorar esta semana.",
          "Dedica 20 minutos a leer o ver un buen recurso tomando notas.",
          "Ponlo en práctica en un ejercicio real durante 30 minutos.",
          "Anota en 3 líneas qué te funcionó."
        ),
        benefit = "Mejora tu dominio técnico paso a paso.",
        durationMinutes = 60
      )
    )
  )

  /**
   * Calcula la semana ISO local (Lunes como inicio de semana) compatible con minSdk 24.
   */
  fun currentIsoWeekSeed(dayKey: DayKey = DayKey.DEFAULT): IsoWeekSeed {
    val cal = Calendar.getInstance(Locale.getDefault()).apply {
      timeInMillis = dayKey.currentMillis()
      firstDayOfWeek = Calendar.MONDAY
      minimalDaysInFirstWeek = 4
    }
    val week = cal.get(Calendar.WEEK_OF_YEAR)
    var isoYear = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    if (month == Calendar.DECEMBER && week == 1) {
      isoYear += 1
    } else if (month == Calendar.JANUARY && week >= 52) {
      isoYear -= 1
    }
    return IsoWeekSeed(isoYear = isoYear, isoWeek = week)
  }

  /**
   * Devuelve el reto semanal determinista para la dimensión real más baja y la semana ISO actual.
   * Rota automáticamente cada lunes cuando cambia el seed ISO.
   */
  fun getChallengeForWeek(
    realScores: Map<Int, Int>,
    perceivedScores: Map<Int, Int>,
    dayKey: DayKey = DayKey.DEFAULT
  ): BalanceMission {
    val lowestDim = HexagonCalculator.findLowestRealDimension(realScores, perceivedScores)
    val seed = currentIsoWeekSeed(dayKey)
    return buildChallenge(dimIndex = lowestDim, seed = seed)
  }

  fun buildChallenge(dimIndex: Int, seed: IsoWeekSeed): BalanceMission {    val safeDim = dimIndex.coerceIn(0, 5)
    val templates = templatesByDimension[safeDim].orEmpty().ifEmpty {
      templatesByDimension.getValue(0)
    }
    val templateIndex = seed.numericSeed.mod(templates.size)
    val template = templates[templateIndex]
    val dimTitle = dimensionTitles[safeDim] ?: "Equilibrio"

    return BalanceMission(
      id = "${ID_PREFIX}${seed.seedKey}_d${safeDim}_t${templateIndex}",
      dimensionIndex = safeDim,
      dimensionTitle = dimTitle,
      title = template.title,
      summary = template.summary,
      description = template.description,
      steps = template.steps,
      benefit = template.benefit,
      durationLabel = "${template.durationMinutes} min",
      durationMinutes = template.durationMinutes,
      isPriorityFocus = true,
      isCompleted = false,
      isSavedForLater = false,
      isCustom = false,
      frequency = "Reto semanal",
      isHabit = false,
      expReward = WEEKLY_CHALLENGE_EXP,
      baseExpReward = WEEKLY_CHALLENGE_EXP,
      isWeaknessFocus = true,
      hasMultiplier = false,
      difficulty = "Reto semanal",
      countsTowardDailyCap = false,
      isWeeklyChallenge = true
    )
  }

  /** Reto semanal escrito a mano desde la nube, con el mismo formato que el local. */
  fun buildRemoteChallenge(
    remote: com.equilibrio.model.RemoteWeeklyChallenge,
    dayKey: DayKey = DayKey.DEFAULT
  ): BalanceMission {
    val seed = currentIsoWeekSeed(dayKey)
    val safeDim = remote.dimensionIndex.coerceIn(0, 5)
    val dimTitle = dimensionTitles[safeDim] ?: "Equilibrio"
    val minutes = remote.durationMinutes.coerceIn(1, 120)
    val safeSteps = remote.steps.map { it.trim() }.filter { it.isNotEmpty() }.take(8)

    return BalanceMission(
      id = "${ID_PREFIX}${seed.seedKey}_d${safeDim}_t0",
      dimensionIndex = safeDim,
      dimensionTitle = dimTitle,
      title = remote.title.ifBlank { "Reto de la semana" },
      summary = remote.summary.ifBlank { remote.description },
      description = remote.description.ifBlank { remote.summary },
      steps = if (safeSteps.isNotEmpty()) {
        safeSteps
      } else {
        listOf("Dedica unos minutos a este reto con calma.")
      },
      benefit = remote.benefit,
      durationLabel = "$minutes min",
      durationMinutes = minutes,
      isPriorityFocus = true,
      isCompleted = false,
      isSavedForLater = false,
      isCustom = false,
      frequency = "Reto semanal",
      isHabit = false,
      expReward = WEEKLY_CHALLENGE_EXP,
      baseExpReward = WEEKLY_CHALLENGE_EXP,
      isWeaknessFocus = true,
      hasMultiplier = false,
      difficulty = "Reto semanal",
      countsTowardDailyCap = false,
      isWeeklyChallenge = true
    )
  }

  /**
   * Reconstruye un reto semanal guardado a partir de su ID determinista ("weekly_YYYY_wWW_dD_tT")
   * para poder mostrar su título y editar reflexiones en el diario histórico o en Hoy/Plan.
   */
  fun findById(missionId: String): BalanceMission? {
    if (!missionId.startsWith(ID_PREFIX)) return null
    val parts = missionId.removePrefix(ID_PREFIX).split("_")
    // Formato esperado: [YYYY, wWW, dD, tT]
    if (parts.size < 4) return null
    val year = parts[0].toIntOrNull()?.takeIf { it in 1970..9999 } ?: return null
    val week = parts[1].removePrefix("w").toIntOrNull()?.takeIf { it in 1..53 } ?: return null
    val dim = parts[2].removePrefix("d").toIntOrNull()?.coerceIn(0, 5) ?: return null
    val templateIdx = parts[3].removePrefix("t").toIntOrNull()
    val templates = templatesByDimension[dim]?.takeIf { it.isNotEmpty() } ?: return null
    val safeTemplateIdx = (templateIdx ?: (year * 53 + week)).mod(templates.size)
    val template = templates[safeTemplateIdx]
    val dimTitle = dimensionTitles[dim] ?: "Equilibrio"

    return BalanceMission(
      id = missionId,
      dimensionIndex = dim,
      dimensionTitle = dimTitle,
      title = template.title,
      summary = template.summary,
      description = template.description,
      steps = template.steps,
      benefit = template.benefit,
      durationLabel = "${template.durationMinutes} min",
      durationMinutes = template.durationMinutes,
      isPriorityFocus = true,
      frequency = "Reto semanal",
      expReward = WEEKLY_CHALLENGE_EXP,
      baseExpReward = WEEKLY_CHALLENGE_EXP,
      isWeaknessFocus = true,
      hasMultiplier = false,
      difficulty = "Reto semanal",
      countsTowardDailyCap = false,
      isWeeklyChallenge = true
    )
  }
}
