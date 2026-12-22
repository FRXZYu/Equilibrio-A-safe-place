package com.equilibrio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.equilibrio.data.AssessmentRepository
import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.data.ProfilePhotoStorage
import com.equilibrio.data.db.AppDatabase
import com.equilibrio.data.db.MissionEntity
import com.equilibrio.domain.DayKey
import com.equilibrio.model.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfilePhotoAndBackupTest {

  private lateinit var context: Context
  private lateinit var assessmentRepo: AssessmentRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    assessmentRepo = AssessmentRepository(context)
    assessmentRepo.resetAssessment()
    ProfilePhotoStorage.clearLocalProfilePhotos(context)
  }

  @After
  fun tearDown() {
    ProfilePhotoStorage.clearLocalProfilePhotos(context)
  }

  private fun createSampleJpg(fileName: String): File {
    val file = File(context.cacheDir, fileName)
    val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(android.graphics.Color.rgb(80, 120, 100))
    FileOutputStream(file).use { out ->
      bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    bmp.recycle()
    return file
  }

  @Test
  fun profilePhotoStorage_persistsInternallyEncodesBase64AndRestoresAfterReinstall() {
    val sourceFile = createSampleJpg("picked_source.jpg")
    try {
      val durableUri = ProfilePhotoStorage.persistPickedPhotoToInternalStorage(context, Uri.fromFile(sourceFile))
      assertNotNull(durableUri)
      assertTrue(durableUri!!.startsWith("file://"))
      val internalFile = File(Uri.parse(durableUri).path!!)
      assertTrue(internalFile.exists())
      assertTrue(internalFile.absolutePath.contains("profile_photos"))

      // Codifica miniatura Base64 dentro del límite permitido para Firestore
      val base64 = ProfilePhotoStorage.encodePhotoThumbnailBase64(context, durableUri)
      assertNotNull(base64)
      assertTrue(base64!!.length in 50..ProfilePhotoStorage.MAX_CLOUD_BASE64_CHARS)

      // Simula reinstalación borrando la carpeta interna y restaurando desde cloud backup
      ProfilePhotoStorage.clearLocalProfilePhotos(context)
      assertFalse(internalFile.exists())

      val restoredUri = ProfilePhotoStorage.restorePhotoFromCloudBackup(
        context = context,
        cloudPhotoUri = durableUri, // ruta local vieja ya no existe
        photoBase64 = base64
      )
      assertNotNull(restoredUri)
      val restoredFile = File(Uri.parse(restoredUri).path!!)
      assertTrue(restoredFile.exists())
      assertTrue(restoredFile.length() > 0L)
    } finally {
      sourceFile.delete()
    }
  }

  @Test
  fun assessmentRepository_persistsAndRestoresFullProfileIncludingPhotoBase64AndBirthDate() {
    val sourceFile = createSampleJpg("avatar_backup.jpg")
    try {
      val durableUri = ProfilePhotoStorage.persistPickedPhotoToInternalStorage(context, Uri.fromFile(sourceFile))
      assertNotNull(durableUri)
      val base64 = ProfilePhotoStorage.encodePhotoThumbnailBase64(context, durableUri)!!

      assessmentRepo.saveProfile(
        UserProfile(
          name = "Sofía",
          photoUri = durableUri,
          zodiacSign = "Tauro",
          zodiacSymbol = "♉",
          monthlyGoal = "Dormir 8 horas",
          chosenFocusDimensions = setOf(0, 2, 5),
          birthDate = "14/05/1998"
        )
      )
      assertEquals("14/05/1998", assessmentRepo.loadProfile().birthDate)
      assertEquals(durableUri, assessmentRepo.loadProfile().photoUri)

      // Quitar foto limpia el archivo y SharedPreferences
      assertNull(assessmentRepo.updateProfilePhoto(null))
      assertNull(assessmentRepo.loadProfile().photoUri)

      // Simula reinstalación y restauración desde Firestore
      assessmentRepo.resetAssessment()
      assertEquals("", assessmentRepo.loadProfile().name)

      assessmentRepo.restoreUserDataFromCloud(
        mapOf(
          "name" to "Sofía",
          "photoUri" to "file:///old/path/missing.jpg",
          "photoBase64" to base64,
          "zodiacSign" to "Tauro",
          "zodiacSymbol" to "♉",
          "monthlyGoal" to "Dormir 8 horas",
          "birthDate" to "14/05/1998",
          "email" to "sofia@example.com",
          "profileCompleted" to true,
          "chosenFocusDimensions" to listOf(0, 2, 5),
          "savedMissionIds" to listOf("desc_1"),
          "acceptedWeeklyChallengeId" to "mente_2",
          "assessmentLastUpdatedMillis" to 1762900000000L,
          "currentScores" to mapOf("0" to 7, "1" to 8, "2" to 6, "3" to 9, "4" to 7, "5" to 8),
          "previousScores" to mapOf("0" to 5, "1" to 6, "2" to 5, "3" to 7, "4" to 6, "5" to 7)
        )
      )

      val restored = assessmentRepo.loadProfile()
      assertEquals("Sofía", restored.name)
      assertEquals("14/05/1998", restored.birthDate)
      assertEquals(setOf(0, 2, 5), restored.chosenFocusDimensions)
      assertNotNull(restored.photoUri)
      assertTrue(File(Uri.parse(restored.photoUri).path!!).exists())
      assertEquals(1762900000000L, assessmentRepo.readAssessmentLastUpdatedMillis())
      assertEquals("mente_2", assessmentRepo.getAcceptedWeeklyChallengeId())
    } finally {
      sourceFile.delete()
    }
  }

  @Test
  fun safeCompletionDocId_neverTruncatesDateSuffixEvenForVeryLongMissionIds() {
    val longMissionId = "custom_" + "x".repeat(150)
    val docId = CloudSyncHelper.safeCompletionDocId(longMissionId, "2026-12-12")
    assertTrue(docId.endsWith("_2026-12-12"))
    assertTrue(docId.length <= 120)
  }

  @Test
  fun roomMigration5To6_addsHabitRepeatWeeksColumnAndPreservesCustomMissions() = runBlocking {
    val dbName = "migration_5_6_test.db"
    context.deleteDatabase(dbName)

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbName)
      .callback(object : SupportSQLiteOpenHelper.Callback(5) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS custom_missions (
              id TEXT NOT NULL PRIMARY KEY,
              dimensionIndex INTEGER NOT NULL,
              title TEXT NOT NULL,
              description TEXT NOT NULL,
              benefit TEXT NOT NULL,
              durationLabel TEXT NOT NULL,
              durationMinutes INTEGER NOT NULL,
              frequency TEXT NOT NULL,
              isHabit INTEGER NOT NULL,
              expReward INTEGER NOT NULL,
              difficulty TEXT NOT NULL,
              habitDays TEXT NOT NULL,
              habitEndRule TEXT NOT NULL,
              createdAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT INTO custom_missions (
              id, dimensionIndex, title, description, benefit, durationLabel,
              durationMinutes, frequency, isHabit, expReward, difficulty,
              habitDays, habitEndRule, createdAtMillis
            ) VALUES (
              'habit_1', 1, 'Caminar', 'Salir 20 min', 'Energía', '20 min',
              20, 'Personalizado', 1, 35, 'Media',
              '1,3,5', '4 semanas', 1762850000000
            )
            """.trimIndent()
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val sqliteDb = helper.writableDatabase
    AppDatabase.MIGRATION_5_6.migrate(sqliteDb)

    sqliteDb.query("SELECT id, habitRepeatWeeks FROM custom_missions WHERE id = 'habit_1'").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals("habit_1", cursor.getString(0))
      assertEquals(1, cursor.getInt(1))
    }
    helper.close()
    context.deleteDatabase(dbName)

    // También verifica inserción y lectura completa en Room v6 + BalanceRepository.updateProfilePhoto
    val inMemoryDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = BalanceRepository(
        context = context,
        database = inMemoryDb,
        assessmentRepository = assessmentRepo,
        dayKey = DayKey()
      )
      repo.insertCustomMission(
        MissionEntity(
          id = "habit_repeat_3",
          dimensionIndex = 0,
          title = "Meditar",
          description = "Respiración guiada",
          benefit = "Calma",
          durationLabel = "10 min",
          isHabit = true,
          habitDays = "1,2,3",
          habitRepeatWeeks = 3,
          habitEndRule = "Nunca"
        )
      )
      val saved = repo.customMissions.first().firstOrNull { it.id == "habit_repeat_3" }
      assertNotNull(saved)
      assertEquals(3, saved?.habitRepeatWeeks)
      assertEquals(3, saved?.toBalanceMission()?.habitRepeatWeeks)

      val photoFile = createSampleJpg("repo_photo.jpg")
      try {
        val savedUri = repo.updateProfilePhoto(Uri.fromFile(photoFile).toString())
        assertNotNull(savedUri)
        assertEquals(savedUri, assessmentRepo.loadProfile().photoUri)
      } finally {
        photoFile.delete()
      }
    } finally {
      inMemoryDb.close()
    }
  }

  @Test
  fun resolveHighResPhotoUrl_upgradesGoogleAvatarSizeAndPreservesOtherUrls() {
    assertEquals(
      "https://lh3.googleusercontent.com/a/ACg8ocK123=s2048-c",
      ProfilePhotoStorage.resolveHighResPhotoUrl("https://lh3.googleusercontent.com/a/ACg8ocK123=s96-c")
    )
    assertEquals(
      "https://lh3.googleusercontent.com/a-/AOh14Gj/s2048-c/photo.jpg",
      ProfilePhotoStorage.resolveHighResPhotoUrl("https://lh3.googleusercontent.com/a-/AOh14Gj/s96-c/photo.jpg")
    )
    assertEquals(
      "file:///data/user/0/com.equilibrio/files/profile_photos/avatar.jpg",
      ProfilePhotoStorage.resolveHighResPhotoUrl("file:///data/user/0/com.equilibrio/files/profile_photos/avatar.jpg")
    )
    assertEquals(
      "https://example.com/avatar=s96-c",
      ProfilePhotoStorage.resolveHighResPhotoUrl("https://example.com/avatar=s96-c")
    )
    assertNull(ProfilePhotoStorage.resolveHighResPhotoUrl("   "))
  }

  @Test
  fun persistPickedPhotoToInternalStorage_preservesHighResolutionUpTo1600Px() {
    val largeFile = File(context.cacheDir, "large_1800x1200.jpg")
    val bmp = Bitmap.createBitmap(1800, 1200, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(android.graphics.Color.rgb(40, 90, 140))
    FileOutputStream(largeFile).use { out ->
      bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
    }
    bmp.recycle()

    try {
      val durableUri = ProfilePhotoStorage.persistPickedPhotoToInternalStorage(context, Uri.fromFile(largeFile))
      assertNotNull(durableUri)
      val savedFile = File(Uri.parse(durableUri).path!!)
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(savedFile.absolutePath, bounds)
      assertEquals(1600, maxOf(bounds.outWidth, bounds.outHeight))
      assertTrue(minOf(bounds.outWidth, bounds.outHeight) > 900)
    } finally {
      largeFile.delete()
    }
  }
}
