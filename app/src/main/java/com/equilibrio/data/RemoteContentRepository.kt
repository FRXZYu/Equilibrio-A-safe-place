package com.equilibrio.data

import android.content.Context
import com.equilibrio.R
import com.equilibrio.model.RemoteBadge
import com.equilibrio.model.RemoteDailyMessage
import com.equilibrio.model.RemoteMissionIdea
import com.equilibrio.model.RemoteWeeklyChallenge
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Contenido "vivo" editado desde la consola de Firestore para que la app cambie
 * sin publicar un APK: mensajes del día, reto semanal, ideas de misión e insignias.
 *
 * Fuente compartida (la ve todo el mundo, la escribe el autor desde la consola):
 *  - contentMessages/{yyyy-MM-dd}: { title, body }
 *  - contentWeekly/{seedKey}:      { dimensionIndex, title, summary, description, steps[], benefit, durationMinutes }
 *  - contentIdeas/{id}:            { title, dimensionIndex, durationMinutes, description, benefit, steps[] }
 *  - contentBadges/{id}:           { title, description, iconKey, metric, threshold, dimensionIndex }
 *
 * Compatibilidad: si el documento compartido no existe se lee la copia antigua
 * bajo users/{uid}/content*, y si tampoco hay nada se usa el contenido local.
 * Todo se cachea en SharedPreferences.
 */
object RemoteContentRepository {
  private const val PREFS = "remote_content_cache"
  private const val KEY_MESSAGE_PREFIX = "daily_message_"
  private const val KEY_WEEKLY_PREFIX = "weekly_challenge_"
  private const val KEY_IDEAS = "mission_ideas"
  private const val KEY_BADGES = "badges"

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun cachedDailyMessage(context: Context, dateKey: String): RemoteDailyMessage? {
    val raw = prefs(context).getString(KEY_MESSAGE_PREFIX + dateKey, null) ?: return null
    return runCatching {
      val json = JSONObject(raw)
      RemoteDailyMessage(
        title = json.optString("title"),
        body = json.optString("body")
      )
    }.getOrNull()?.takeIf { it.body.isNotBlank() || it.title.isNotBlank() }
  }

  fun cachedWeeklyChallenge(context: Context, seedKey: String): RemoteWeeklyChallenge? {
    val raw = prefs(context).getString(KEY_WEEKLY_PREFIX + seedKey, null) ?: return null
    return runCatching {
      val json = JSONObject(raw)
      RemoteWeeklyChallenge(
        dimensionIndex = json.optInt("dimensionIndex", 0).coerceIn(0, 5),
        title = json.optString("title"),
        summary = json.optString("summary"),
        description = json.optString("description"),
        steps = json.optJSONArray("steps").toStringList(),
        benefit = json.optString("benefit"),
        durationMinutes = json.optInt("durationMinutes", 10).coerceIn(1, 120)
      )
    }.getOrNull()?.takeIf { it.title.isNotBlank() }
  }

  fun cachedMissionIdeas(context: Context): List<RemoteMissionIdea> {
    val raw = prefs(context).getString(KEY_IDEAS, null) ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      (0 until array.length()).mapNotNull { index ->
        val json = array.optJSONObject(index) ?: return@mapNotNull null
        val title = json.optString("title").trim()
        if (title.isBlank()) return@mapNotNull null
        RemoteMissionIdea(
          id = json.optString("id").ifBlank { title },
          title = title,
          dimensionIndex = json.optInt("dimensionIndex", 0).coerceIn(0, 5),
          durationMinutes = json.optInt("durationMinutes", 10).coerceIn(1, 120),
          description = json.optString("description"),
          benefit = json.optString("benefit"),
          steps = json.optJSONArray("steps").toStringList()
        )
      }
    }.getOrDefault(emptyList())
  }

  fun cachedBadges(context: Context): List<RemoteBadge> {
    val raw = prefs(context).getString(KEY_BADGES, null) ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      (0 until array.length()).mapNotNull { index ->
        val json = array.optJSONObject(index) ?: return@mapNotNull null
        val id = json.optString("id").trim()
        val title = json.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return@mapNotNull null
        RemoteBadge(
          id = id,
          title = title,
          description = json.optString("description"),
          iconKey = json.optString("iconKey"),
          metric = json.optString("metric").ifBlank { "completions" },
          threshold = json.optInt("threshold", 1).coerceIn(1, 10000),
          dimensionIndex = json.optInt("dimensionIndex", -1)
        )
      }
    }.getOrDefault(emptyList())
  }

  /** Descarga el contenido del día/semana y las insignias. Nunca lanza: si falla, se usa la caché. */
  suspend fun refresh(context: Context, todayKey: String, weekSeedKey: String) {
    val appContext = context.applicationContext
    if (runCatching { FirebaseApp.getApps(appContext).isEmpty() }.getOrDefault(true)) return
    val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
    val db = runCatching {
      FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }.getOrNull() ?: return
    val editor = prefs(appContext).edit()

    runCatching {
      val doc = firstExistingDoc(db, uid, "contentMessages", todayKey) ?: return@runCatching
      val payload = JSONObject()
        .put("title", doc.getString("title").orEmpty())
        .put("body", doc.getString("body").orEmpty())
      editor.putString(KEY_MESSAGE_PREFIX + todayKey, payload.toString())
    }

    runCatching {
      val doc = firstExistingDoc(db, uid, "contentWeekly", weekSeedKey) ?: return@runCatching
      val payload = JSONObject()
        .put("dimensionIndex", (doc.getLong("dimensionIndex") ?: 0L).toInt())
        .put("title", doc.getString("title").orEmpty())
        .put("summary", doc.getString("summary").orEmpty())
        .put("description", doc.getString("description").orEmpty())
        .put("steps", JSONArray(doc.get("steps") as? List<*> ?: emptyList<Any>()))
        .put("benefit", doc.getString("benefit").orEmpty())
        .put("durationMinutes", (doc.getLong("durationMinutes") ?: 10L).toInt())
      editor.putString(KEY_WEEKLY_PREFIX + weekSeedKey, payload.toString())
    }

    runCatching {
      val docs = readCollection(db, uid, "contentIdeas", limit = 20)
      if (docs.isNotEmpty()) {
        val array = JSONArray()
        docs.forEach { doc ->
          val json = JSONObject()
            .put("id", doc.id)
            .put("title", doc.getString("title").orEmpty())
            .put("dimensionIndex", (doc.getLong("dimensionIndex") ?: 0L).toInt())
            .put("durationMinutes", (doc.getLong("durationMinutes") ?: 10L).toInt())
            .put("description", doc.getString("description").orEmpty())
            .put("benefit", doc.getString("benefit").orEmpty())
            .put("steps", JSONArray(doc.get("steps") as? List<*> ?: emptyList<Any>()))
          array.put(json)
        }
        editor.putString(KEY_IDEAS, array.toString())
      }
    }

    runCatching {
      val docs = readCollection(db, uid, "contentBadges", limit = 50)
      if (docs.isNotEmpty()) {
        val array = JSONArray()
        docs.forEach { doc ->
          val title = doc.getString("title").orEmpty().trim()
          if (title.isBlank()) return@forEach
          val json = JSONObject()
            .put("id", doc.id)
            .put("title", title)
            .put("description", doc.getString("description").orEmpty())
            .put("iconKey", doc.getString("iconKey").orEmpty())
            .put("metric", doc.getString("metric").orEmpty())
            .put("threshold", (doc.getLong("threshold") ?: 1L).toInt())
            .put("dimensionIndex", (doc.getLong("dimensionIndex") ?: -1L).toInt())
          array.put(json)
        }
        editor.putString(KEY_BADGES, array.toString())
      }
    }

    editor.apply()
  }

  private suspend fun firstExistingDoc(
    db: FirebaseFirestore,
    uid: String,
    collection: String,
    documentId: String
  ): DocumentSnapshot? {
    val shared = runCatching {
      db.collection(collection).document(documentId).get().await()
    }.getOrNull()
    if (shared != null && shared.exists()) return shared
    return runCatching {
      db.collection("users").document(uid).collection(collection).document(documentId).get().await()
    }.getOrNull()?.takeIf { it.exists() }
  }

  private suspend fun readCollection(
    db: FirebaseFirestore,
    uid: String,
    collection: String,
    limit: Int
  ): List<DocumentSnapshot> {
    val shared = runCatching {
      db.collection(collection).limit(limit.toLong()).get().await().documents
    }.getOrNull().orEmpty()
    if (shared.isNotEmpty()) return shared
    return runCatching {
      db.collection("users").document(uid).collection(collection)
        .limit(limit.toLong()).get().await().documents
    }.getOrNull().orEmpty()
  }

  private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
      (opt(index) as? String)?.trim()?.takeIf { it.isNotEmpty() }
    }
  }
}
