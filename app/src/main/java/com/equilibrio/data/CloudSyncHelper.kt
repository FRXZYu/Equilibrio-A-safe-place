package com.equilibrio.data

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.equilibrio.R
import com.equilibrio.data.db.AppDatabase
import com.equilibrio.data.db.CompletionEntity
import com.equilibrio.data.db.DailyPlanEntity
import com.equilibrio.data.db.MissionEntity
import com.equilibrio.data.db.StreakFreezeEntity
import com.equilibrio.model.UserProfile
import com.equilibrio.notifications.NotificationScheduler
import com.equilibrio.widget.EquilibrioWidgetUpdater
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write")
}

data class CloudUserBackup(
  val userData: Map<String, Any>,
  val customMissions: List<MissionEntity>,
  val completions: List<CompletionEntity>,
  val streakFreezes: List<StreakFreezeEntity>,
  val dailyPlans: List<DailyPlanEntity>,
  val cosmetics: List<com.equilibrio.data.db.CosmeticUnlockEntity> = emptyList()
) {
  val profileCompleted: Boolean
    get() = (userData["profileCompleted"] as? Boolean)
      ?: (userData["isProfileCompleted"] as? Boolean)
      ?: ((userData["name"] as? String)?.isNotBlank() == true)

  val hasCompletedScores: Boolean
    get() {
      val currentMap = userData["currentScores"] as? Map<*, *>
      return currentMap != null && currentMap.size == 6
    }
}

interface CloudSyncGateway {
  fun currentUserUid(context: Context): String?
  fun currentUserDisplayName(context: Context): String?
  fun currentUserEmail(context: Context): String?
  fun currentUserPhotoUrl(context: Context): String?
  suspend fun fetchFullUserBackup(context: Context, uid: String): Result<CloudUserBackup?>
  suspend fun restoreFullBackupToLocal(context: Context, backup: CloudUserBackup)
  suspend fun syncFullLocalStateToCloud(context: Context): Result<Unit>
}

object CloudSyncHelper : CloudSyncGateway {
  private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val accountSyncMutex = Mutex()

  private fun isFirebaseReady(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }
      .getOrDefault(false)
  }

  private fun getAuthOrNull(context: Context): FirebaseAuth? {
    if (!isFirebaseReady(context)) return null
    return runCatching { FirebaseAuth.getInstance() }.getOrNull()
  }

  private fun getDbOrNull(context: Context): FirebaseFirestore? {
    if (!isFirebaseReady(context)) return null
    return runCatching {
      val dbId = context.applicationContext.getString(R.string.firestore_database_id)
      FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
  }

  fun safeDocId(raw: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifEmpty { "doc" }
  }

  fun safeCompletionDocId(missionId: String, date: String): String {
    val cleanId = missionId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifEmpty { "m" }.take(108)
    val cleanDate = date.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(10)
    return "${cleanId}_$cleanDate".take(120)
  }

  fun handleFirestoreError(
    context: Context,
    exception: Throwable,
    operationType: OperationType,
    path: String?
  ): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

    val currentUser = getAuthOrNull(context)?.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
  }

  override fun currentUserUid(context: Context): String? =
    getAuthOrNull(context)?.currentUser?.uid?.takeIf { it.isNotBlank() }

  override fun currentUserDisplayName(context: Context): String? =
    getAuthOrNull(context)?.currentUser?.displayName?.takeIf { it.isNotBlank() }

  override fun currentUserEmail(context: Context): String? =
    getAuthOrNull(context)?.currentUser?.email?.takeIf { it.isNotBlank() }

  override fun currentUserPhotoUrl(context: Context): String? =
    ProfilePhotoStorage.resolveHighResPhotoUrl(
      getAuthOrNull(context)?.currentUser?.photoUrl?.toString()
    )

  override suspend fun fetchFullUserBackup(context: Context, uid: String): Result<CloudUserBackup?> {
    val db = getDbOrNull(context)
      ?: return Result.failure(IllegalStateException("Firestore no está inicializado"))
    val userPath = "users/$uid"
    return try {
      val userRef = db.collection("users").document(uid)
      val userDoc = userRef.get().await()
      if (!userDoc.exists() || userDoc.data == null) {
        return Result.success(null)
      }

      val (missions, completions, freezes, plans, cosmetics) = coroutineScope {
        val missionsDeferred = async {
          runCatching {
            userRef.collection("customMissions").get().await().documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              MissionEntity(
                id = (d["missionId"] as? String)?.ifBlank { doc.id } ?: doc.id,
                dimensionIndex = ((d["dimensionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                title = (d["title"] as? String).orEmpty().ifBlank { "Acción" },
                description = (d["description"] as? String).orEmpty(),
                benefit = (d["benefit"] as? String).orEmpty(),
                durationLabel = (d["durationLabel"] as? String).orEmpty().ifBlank { "10 min" },
                durationMinutes = ((d["durationMinutes"] as? Number)?.toInt() ?: 10).coerceIn(1, 600),
                frequency = (d["frequency"] as? String).orEmpty().ifBlank { "Diariamente" },
                isHabit = (d["habit"] as? Boolean) ?: (d["isHabit"] as? Boolean) ?: false,
                expReward = ((d["expReward"] as? Number)?.toInt() ?: 30).coerceIn(0, 500),
                difficulty = (d["difficulty"] as? String).orEmpty().ifBlank { "Media" },
                habitDays = (d["habitDays"] as? String).orEmpty(),
                habitEndRule = (d["habitEndRule"] as? String).orEmpty().ifBlank { "Nunca" },
                createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: 0L,
                habitRepeatWeeks = ((d["habitRepeatWeeks"] as? Number)?.toInt() ?: 1).coerceIn(1, 8),
                steps = (d["steps"] as? List<*>)?.mapNotNull { it as? String }?.joinToString("\n").orEmpty()
              )
            }
          }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(context, err, OperationType.LIST, "$userPath/customMissions")
          }.getOrDefault(emptyList())
        }

        val completionsDeferred = async {
          runCatching {
            userRef.collection("completions").get().await().documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              val missionId = (d["missionId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              val date = (d["date"] as? String)?.takeIf { it.length == 10 } ?: return@mapNotNull null
              CompletionEntity(
                missionId = missionId,
                dimensionIndex = ((d["dimensionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                date = date,
                helpfulRating = d["helpfulRating"] as? String,
                reflectionNote = (d["reflectionNote"] as? String).orEmpty(),
                completedAtMillis = (d["completedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                expAwarded = ((d["expAwarded"] as? Number)?.toInt() ?: 20).coerceIn(0, 500),
                countsTowardDailyCap = d["countsTowardDailyCap"] as? Boolean ?: true
              )
            }
          }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(context, err, OperationType.LIST, "$userPath/completions")
          }.getOrDefault(emptyList())
        }

        val freezesDeferred = async {
          runCatching {
            userRef.collection("streakFreezes").get().await().documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              val date = (d["date"] as? String)?.takeIf { it.length == 10 } ?: doc.id
              StreakFreezeEntity(
                date = date,
                expSpent = ((d["expSpent"] as? Number)?.toInt() ?: 100).coerceIn(0, 1000),
                createdAtMillis = (d["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
              )
            }
          }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(context, err, OperationType.LIST, "$userPath/streakFreezes")
          }.getOrDefault(emptyList())
        }

        val plansDeferred = async {
          runCatching {
            userRef.collection("dailyPlans").get().await().documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              val date = (d["date"] as? String)?.takeIf { it.length == 10 } ?: return@mapNotNull null
              val missionId = (d["missionId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              DailyPlanEntity(
                date = date,
                slotIndex = ((d["slotIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 10),
                missionId = missionId,
                dimensionIndex = ((d["dimensionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                wasSwapped = d["wasSwapped"] as? Boolean ?: false
              )
            }
          }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(context, err, OperationType.LIST, "$userPath/dailyPlans")
          }.getOrDefault(emptyList())
        }

        val cosmeticsDeferred = async {
          runCatching {
            userRef.collection("cosmetics").get().await().documents.mapNotNull { doc ->
              val d = doc.data ?: return@mapNotNull null
              val id = (d["cosmeticId"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id
              com.equilibrio.data.db.CosmeticUnlockEntity(
                id = id,
                expSpent = ((d["expSpent"] as? Number)?.toInt() ?: 0).coerceIn(0, 5000),
                unlockedAtMillis = (d["unlockedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
              )
            }
          }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(context, err, OperationType.LIST, "$userPath/cosmetics")
          }.getOrDefault(emptyList())
        }

        BackupSubcollections(
          missions = missionsDeferred.await(),
          completions = completionsDeferred.await(),
          freezes = freezesDeferred.await(),
          plans = plansDeferred.await(),
          cosmetics = cosmeticsDeferred.await()
        )
      }

      Result.success(
        CloudUserBackup(
          userData = userDoc.data ?: emptyMap(),
          customMissions = missions,
          completions = completions,
          streakFreezes = freezes,
          dailyPlans = plans,
          cosmetics = cosmetics
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(context, e, OperationType.GET, userPath)
      Result.failure(e)
    }
  }

  override suspend fun restoreFullBackupToLocal(context: Context, backup: CloudUserBackup) {
    val appContext = context.applicationContext
    val assessmentRepo = AssessmentRepository(appContext)
    val db = AppDatabase.getInstance(appContext)

    // Nunca borra datos locales: el perfil solo se restaura si la nube es más
    // reciente, y las tablas se fusionan por clave conservando lo que ya hay.
    assessmentRepo.mergeUserDataFromCloud(backup.userData)

    db.withTransaction {
      if (backup.customMissions.isNotEmpty()) {
        db.missionDao().insertCustomMissionsIgnoringExisting(backup.customMissions)
      }
      if (backup.streakFreezes.isNotEmpty()) {
        db.streakFreezeDao().insertFreezesIgnoringExisting(backup.streakFreezes)
      }
      if (backup.dailyPlans.isNotEmpty()) {
        db.dailyPlanDao().insertPlanEntriesIgnoringExisting(backup.dailyPlans)
      }
      if (backup.cosmetics.isNotEmpty()) {
        // insertUnlocks ya usa OnConflictStrategy.IGNORE
        db.cosmeticDao().insertUnlocks(backup.cosmetics)
      }
      if (backup.completions.isNotEmpty()) {
        // completions tiene id autogenerado: deduplicar por (missionId, date)
        val existing = db.completionDao().getAllCompletionsOnce()
          .map { it.missionId to it.date }
          .toSet()
        val missing = backup.completions
          .filter { (it.missionId to it.date) !in existing }
          .map { it.copy(id = 0) }
        if (missing.isNotEmpty()) {
          db.completionDao().insertCompletions(missing)
        }
      }
    }

    runCatching {
      NotificationScheduler.syncSchedules(appContext, assessmentRepo.readNotificationPreferences())
      EquilibrioWidgetUpdater.requestUpdate(appContext)
    }
  }

  /** Borra el documento del usuario y todas sus subcolecciones de Firestore. */
  suspend fun deleteAllCloudUserData(context: Context): Result<Unit> {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext)
      ?: return Result.success(Unit)
    val db = getDbOrNull(appContext)
      ?: return Result.failure(IllegalStateException("Firestore no está inicializado"))

    return runCatching {
      val userRef = db.collection("users").document(uid)
      val subcollections = listOf(
        "customMissions", "completions", "streakFreezes", "dailyPlans", "cosmetics"
      )
      for (collection in subcollections) {
        val docs = userRef.collection(collection).get().await().documents
        docs.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { doc -> batch.delete(doc.reference) }
          batch.commit().await()
        }
      }
      userRef.delete().await()
      // Foto completa en Storage, si existe.
      runCatching {
        FirebaseStorage.getInstance().reference.child("users/$uid/profile/avatar.jpg").delete().await()
      }
    }
  }

  suspend fun clearLocalUserData(context: Context) {
    val appContext = context.applicationContext
    AssessmentRepository(appContext).resetAssessment()
    ProfilePhotoStorage.clearLocalProfilePhotos(appContext)
    val db = AppDatabase.getInstance(appContext)
    db.withTransaction {
      db.missionDao().deleteAllCustomMissions()
      db.completionDao().deleteAllCompletions()
      db.streakFreezeDao().deleteAllFreezes()
      db.dailyPlanDao().deleteAllPlans()
      db.cosmeticDao().deleteAllUnlocks()
      db.habitPauseDao().deleteAllPauses()
    }
    runCatching { EquilibrioWidgetUpdater.requestUpdate(appContext) }
  }

  fun syncUserAccountInBackground(context: Context) {
    val appContext = context.applicationContext
    if (currentUserUid(appContext) == null) return
    backgroundScope.launch {
      syncUserAccountDocument(appContext)
    }
  }

  override suspend fun syncFullLocalStateToCloud(context: Context): Result<Unit> {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext)
      ?: return Result.failure(IllegalStateException("Usuario no autenticado"))
    val db = getDbOrNull(appContext)
      ?: return Result.failure(IllegalStateException("Firestore no está inicializado"))

    val accountResult = syncUserAccountDocument(appContext)
    if (accountResult.isFailure) return accountResult

    val roomDb = AppDatabase.getInstance(appContext)
    return try {
      val missions = roomDb.missionDao().getAllCustomMissionsOnce()
      val completions = roomDb.completionDao().getAllCompletionsOnce()
      val freezes = roomDb.streakFreezeDao().getAllFreezesOnce()
      val plans = roomDb.dailyPlanDao().getAllPlansOnce()
      val cosmetics = roomDb.cosmeticDao().getAllUnlockedCosmeticsOnce()

      coroutineScope {
        missions.chunked(20).forEach { chunk ->
          chunk.map { mission ->
            async { upsertCustomMission(appContext, uid, db, mission) }
          }.awaitAll()
        }
        completions.chunked(20).forEach { chunk ->
          chunk.map { completion ->
            async { upsertCompletion(appContext, uid, db, completion) }
          }.awaitAll()
        }
        freezes.chunked(20).forEach { chunk ->
          chunk.map { freeze ->
            async { upsertStreakFreeze(appContext, uid, db, freeze) }
          }.awaitAll()
        }
        plans.chunked(20).forEach { chunk ->
          chunk.map { plan ->
            async { upsertDailyPlanEntry(appContext, uid, db, plan) }
          }.awaitAll()
        }
        cosmetics.chunked(20).forEach { chunk ->
          chunk.map { unlock ->
            async { upsertCosmeticUnlock(appContext, uid, db, unlock) }
          }.awaitAll()
        }
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(appContext, e, OperationType.WRITE, "users/$uid")
      Result.failure(e)
    }
  }

  suspend fun syncUserAccountDocument(context: Context): Result<Unit> {
    val appContext = context.applicationContext
    val auth = getAuthOrNull(appContext)
    val user = auth?.currentUser
      ?: return Result.failure(IllegalStateException("Usuario no autenticado"))
    val db = getDbOrNull(appContext)
      ?: return Result.failure(IllegalStateException("Firestore no está inicializado"))

    val uid = user.uid
    val docPath = "users/$uid"
    return accountSyncMutex.withLock {
      try {
        val repo = AssessmentRepository(appContext)
        val durablePhoto = repo.ensureStoredProfilePhotoDurable()
        val profile = repo.loadProfile()
        val appPrefs = repo.readAppPreferences()
        val notifPrefs = repo.readNotificationPreferences()
        val currentScores = repo.loadCurrentScores()
        val previousScores = repo.loadPreviousScores()
        val savedIds = repo.savedMissionIdsFlow.value.toList().take(200)
        val weeklyId = repo.getAcceptedWeeklyChallengeId()?.takeIf { it.isNotBlank() }?.take(128)
        val email = appPrefs.accountEmail.ifBlank { user.email.orEmpty() }.take(200)
        val safeName = profile.name.trim().ifBlank { user.displayName?.trim() ?: "Equilibrio" }.take(100)
        val safePhoto = (durablePhoto ?: profile.photoUri)?.takeIf { it.isNotBlank() }?.take(1000)
        val docRef = db.collection("users").document(uid)
        val existingSnapshot = docRef.get().await()
        // Foto completa en Storage (misma calidad); si falla, Base64 adaptativo.
        val storagePhotoUrl = uploadProfilePhotoToStorage(
          context = appContext,
          uid = uid,
          photoUri = safePhoto,
          existingCloudPhotoUri = existingSnapshot.getString("photoUri")
        )
        val cloudPhotoUri = storagePhotoUrl ?: safePhoto
        val photoBase64 = if (storagePhotoUrl != null) {
          null
        } else {
          ProfilePhotoStorage.encodePhotoThumbnailBase64(appContext, safePhoto)
            ?.takeIf { it.length <= ProfilePhotoStorage.MAX_CLOUD_BASE64_CHARS }
        }
        val assessmentLastUpdated = repo.readAssessmentLastUpdatedMillis().coerceAtLeast(0L)

        val baseFields = mutableMapOf<String, Any?>(
          "email" to email,
          "name" to safeName,
          "photoUri" to cloudPhotoUri,
          "photoBase64" to photoBase64,
          "birthDate" to profile.birthDate.trim().take(20),
          "zodiacSign" to profile.zodiacSign.trim().take(40),
          "zodiacSymbol" to profile.zodiacSymbol.trim().take(10),
          "monthlyGoal" to profile.monthlyGoal.ifBlank { "Cuidarme con pasos pequeños y realistas" }.take(400),
          "chosenFocusDimensions" to profile.chosenFocusDimensions.filter { it in 0..5 }.sorted().take(6),
          "currentScores" to currentScores?.mapKeys { it.key.toString() },
          "previousScores" to previousScores?.mapKeys { it.key.toString() },
          "profileCompleted" to repo.isProfileCompleted(),
          "assessmentCompleted" to repo.hasCompletedAssessment(),
          "assessmentLastUpdatedMillis" to assessmentLastUpdated,
          "savedMissionIds" to savedIds,
          "acceptedWeeklyChallengeId" to weeklyId,
          "themeMode" to appPrefs.themeMode.name,
          "firstDayOfWeek" to appPrefs.firstDayOfWeek.name,
          "dailyGoalCount" to appPrefs.dailyGoalCount.coerceIn(1, 6),
          "confirmHabitCompletion" to appPrefs.confirmHabitCompletion,
          "lastGoalChangeReason" to appPrefs.lastGoalChangeReason.take(400),
          "equippedThemeId" to appPrefs.equippedThemeId.ifBlank { com.equilibrio.model.CosmeticCatalog.DEFAULT_THEME_ID }.take(60),
          "equippedFrameId" to appPrefs.equippedFrameId.ifBlank { com.equilibrio.model.CosmeticCatalog.DEFAULT_FRAME_ID }.take(60),
          "hexagonWindowDays" to appPrefs.hexagonWindowDays.coerceIn(7, 30),
          "dailyReminderEnabled" to notifPrefs.dailyReminderEnabled,
          "dailyReminderHour" to notifPrefs.dailyReminderHour.coerceIn(0, 23),
          "dailyReminderMinute" to notifPrefs.dailyReminderMinute.coerceIn(0, 59),
          "streakGuardianEnabled" to notifPrefs.streakGuardianEnabled,
          "updatedAt" to FieldValue.serverTimestamp()
        )
        val createCleanFields = baseFields.mapNotNull { (key, value) -> value?.let { key to it } }.toMap()

        if (!existingSnapshot.exists() || existingSnapshot.getTimestamp("createdAt") == null) {
          val createPayload = createCleanFields.toMutableMap()
          createPayload["uid"] = uid
          createPayload["createdAt"] = FieldValue.serverTimestamp()
          docRef.set(createPayload).await()
        } else {
          val updatePayload = createCleanFields.toMutableMap()
          if (safePhoto == null) {
            updatePayload["photoUri"] = FieldValue.delete()
            updatePayload["photoBase64"] = FieldValue.delete()
          } else if (photoBase64 == null) {
            updatePayload["photoBase64"] = FieldValue.delete()
          }
          if (weeklyId == null) {
            updatePayload["acceptedWeeklyChallengeId"] = FieldValue.delete()
          }
          docRef.update(updatePayload).await()
        }
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(appContext, e, OperationType.WRITE, docPath)
        Result.failure(e)
      }
    }
  }

  /**
   * Sube la foto local completa a Storage y devuelve su URL de descarga.
   * Si el archivo no cambió desde la última subida satisfactoria, reutiliza la URL.
   * Cualquier fallo devuelve null y la sincronización usa el respaldo Base64.
   */
  private suspend fun uploadProfilePhotoToStorage(
    context: Context,
    uid: String,
    photoUri: String?,
    existingCloudPhotoUri: String?
  ): String? {
    val appContext = context.applicationContext
    if (photoUri.isNullOrBlank() || !photoUri.startsWith("file://", ignoreCase = true)) return null
    val hash = ProfilePhotoStorage.localFileHash(appContext, photoUri) ?: return null
    val lastUploaded = ProfilePhotoStorage.lastUploadedPhoto(appContext)
    if (
      lastUploaded != null &&
      lastUploaded.first == hash &&
      existingCloudPhotoUri == lastUploaded.second
    ) {
      return lastUploaded.second
    }
    return runCatching {
      val ref = FirebaseStorage.getInstance().reference.child("users/$uid/profile/avatar.jpg")
      val metadata = StorageMetadata.Builder().setContentType("image/jpeg").build()
      ref.putFile(android.net.Uri.parse(photoUri), metadata).await()
      val url = ref.downloadUrl.await().toString()
      ProfilePhotoStorage.rememberUploadedPhoto(appContext, hash, url)
      url
    }.getOrNull()
  }

  fun syncCustomMissionInBackground(context: Context, mission: MissionEntity) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      upsertCustomMission(appContext, uid, db, mission)
    }
  }

  fun deleteCustomMissionInBackground(context: Context, missionId: String) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      val docId = safeDocId(missionId)
      val path = "users/$uid/customMissions/$docId"
      try {
        db.collection("users").document(uid).collection("customMissions").document(docId).delete().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(appContext, e, OperationType.DELETE, path)
      }
    }
  }

  fun syncCompletionInBackground(context: Context, completion: CompletionEntity) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      upsertCompletion(appContext, uid, db, completion)
    }
  }

  fun deleteCompletionInBackground(context: Context, missionId: String, date: String) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      val docIds = setOf(
        safeCompletionDocId(missionId, date),
        safeDocId("${missionId}_$date")
      )
      docIds.forEach { docId ->
        val path = "users/$uid/completions/$docId"
        try {
          db.collection("users").document(uid).collection("completions").document(docId).delete().await()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          handleFirestoreError(appContext, e, OperationType.DELETE, path)
        }
      }
    }
  }

  fun syncStreakFreezeInBackground(context: Context, freeze: StreakFreezeEntity) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      upsertStreakFreeze(appContext, uid, db, freeze)
    }
  }

  fun syncDailyPlanInBackground(
    context: Context,
    entries: List<DailyPlanEntity>,
    date: String? = null,
    obsoleteSlots: Set<Int> = emptySet()
  ) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      entries.forEach { upsertDailyPlanEntry(appContext, uid, db, it) }
      val targetDate = date ?: entries.firstOrNull()?.date
      if (targetDate != null && obsoleteSlots.isNotEmpty()) {
        obsoleteSlots.forEach { slot ->
          val docId = safeDocId("${targetDate}_$slot")
          val path = "users/$uid/dailyPlans/$docId"
          try {
            db.collection("users").document(uid).collection("dailyPlans").document(docId).delete().await()
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            handleFirestoreError(appContext, e, OperationType.DELETE, path)
          }
        }
      }
    }
  }

  private suspend fun upsertCustomMission(
    context: Context,
    uid: String,
    db: FirebaseFirestore,
    mission: MissionEntity
  ) {
    val docId = safeDocId(mission.id)
    val path = "users/$uid/customMissions/$docId"
    try {
      val payload = mapOf(
        "userId" to uid,
        "missionId" to mission.id.take(128),
        "dimensionIndex" to mission.dimensionIndex.coerceIn(0, 5),
        "title" to mission.title.ifBlank { "Acción" }.take(120),
        "description" to mission.description.take(600),
        "benefit" to mission.benefit.take(300),
        "durationLabel" to mission.durationLabel.ifBlank { "10 min" }.take(40),
        "durationMinutes" to mission.durationMinutes.coerceIn(1, 600),
        "frequency" to mission.frequency.ifBlank { "Diariamente" }.take(40),
        "habit" to mission.isHabit,
        "expReward" to mission.expReward.coerceIn(0, 500),
        "difficulty" to mission.difficulty.ifBlank { "Media" }.take(40),
        "habitDays" to mission.habitDays.take(100),
        "habitEndRule" to mission.habitEndRule.take(80),
        "habitRepeatWeeks" to mission.habitRepeatWeeks.coerceIn(1, 8),
        "createdAtMillis" to mission.createdAtMillis.coerceAtLeast(0L),
        "steps" to mission.steps.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.take(8),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      db.collection("users").document(uid).collection("customMissions").document(docId).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(context, e, OperationType.WRITE, path)
    }
  }

  private suspend fun upsertCompletion(
    context: Context,
    uid: String,
    db: FirebaseFirestore,
    completion: CompletionEntity
  ) {
    val docId = safeCompletionDocId(completion.missionId, completion.date)
    val path = "users/$uid/completions/$docId"
    try {
      val payload = mutableMapOf<String, Any?>(
        "userId" to uid,
        "missionId" to completion.missionId.take(128),
        "dimensionIndex" to completion.dimensionIndex.coerceIn(0, 5),
        "date" to completion.date.take(10),
        "helpfulRating" to completion.helpfulRating?.take(30),
        "reflectionNote" to completion.reflectionNote.take(1000),
        "completedAtMillis" to completion.completedAtMillis.coerceAtLeast(0L),
        "expAwarded" to completion.expAwarded.coerceIn(0, 500),
        "countsTowardDailyCap" to completion.countsTowardDailyCap,
        "updatedAt" to FieldValue.serverTimestamp()
      ).mapNotNull { (key, value) -> value?.let { key to it } }.toMap()
      db.collection("users").document(uid).collection("completions").document(docId).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(context, e, OperationType.WRITE, path)
    }
  }

  private suspend fun upsertStreakFreeze(
    context: Context,
    uid: String,
    db: FirebaseFirestore,
    freeze: StreakFreezeEntity
  ) {
    val docId = safeDocId(freeze.date)
    val path = "users/$uid/streakFreezes/$docId"
    try {
      val payload = mapOf(
        "userId" to uid,
        "date" to freeze.date.take(10),
        "expSpent" to freeze.expSpent.coerceIn(0, 1000),
        "createdAtMillis" to freeze.createdAtMillis.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      db.collection("users").document(uid).collection("streakFreezes").document(docId).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(context, e, OperationType.WRITE, path)
    }
  }

  private suspend fun upsertDailyPlanEntry(
    context: Context,
    uid: String,
    db: FirebaseFirestore,
    entry: DailyPlanEntity
  ) {
    val docId = safeDocId("${entry.date}_${entry.slotIndex}")
    val path = "users/$uid/dailyPlans/$docId"
    try {
      val payload = mapOf(
        "userId" to uid,
        "date" to entry.date.take(10),
        "slotIndex" to entry.slotIndex.coerceIn(0, 10),
        "missionId" to entry.missionId.take(128),
        "dimensionIndex" to entry.dimensionIndex.coerceIn(0, 5),
        "wasSwapped" to entry.wasSwapped,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      db.collection("users").document(uid).collection("dailyPlans").document(docId).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(context, e, OperationType.WRITE, path)
    }
  }

  fun syncCosmeticUnlockInBackground(context: Context, unlock: com.equilibrio.data.db.CosmeticUnlockEntity) {
    val appContext = context.applicationContext
    val uid = currentUserUid(appContext) ?: return
    val db = getDbOrNull(appContext) ?: return
    backgroundScope.launch {
      upsertCosmeticUnlock(appContext, uid, db, unlock)
    }
  }

  private suspend fun upsertCosmeticUnlock(
    context: Context,
    uid: String,
    db: FirebaseFirestore,
    unlock: com.equilibrio.data.db.CosmeticUnlockEntity
  ) {
    val docId = safeDocId(unlock.id)
    val path = "users/$uid/cosmetics/$docId"
    try {
      val payload = mapOf(
        "userId" to uid,
        "cosmeticId" to unlock.id.take(80),
        "expSpent" to unlock.expSpent.coerceIn(0, 5000),
        "unlockedAtMillis" to unlock.unlockedAtMillis.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      db.collection("users").document(uid).collection("cosmetics").document(docId).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(context, e, OperationType.WRITE, path)
    }
  }

  private data class BackupSubcollections(
    val missions: List<MissionEntity>,
    val completions: List<CompletionEntity>,
    val freezes: List<StreakFreezeEntity>,
    val plans: List<DailyPlanEntity>,
    val cosmetics: List<com.equilibrio.data.db.CosmeticUnlockEntity>
  )
}
