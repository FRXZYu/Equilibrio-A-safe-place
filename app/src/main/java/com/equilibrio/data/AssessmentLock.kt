package com.equilibrio.data

import android.content.Context

/**
 * Marca durable de que el cuestionario inicial ya se completó.
 *
 * Vive en su propio archivo de preferencias para sobrevivir al cierre de
 * sesión (que borra `equilibrio_prefs`). Así no se puede repetir el
 * cuestionario sin iniciar sesión antes.
 */
object AssessmentLock {
  private const val PREFS = "equilibrio_identity"
  private const val KEY_LOCKED = "assessment_locked"

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun isLocked(context: Context): Boolean = prefs(context).getBoolean(KEY_LOCKED, false)

  fun lock(context: Context) {
    prefs(context).edit().putBoolean(KEY_LOCKED, true).apply()
  }
}
