package com.equilibrio

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.equilibrio.data.AppThemeMode
import com.equilibrio.data.AssessmentRepository
import com.equilibrio.data.CloudSyncGateway
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.data.CloudUserBackup
import com.equilibrio.data.FirstDayOfWeek
import com.equilibrio.data.db.AppDatabase
import com.equilibrio.data.db.CompletionEntity
import com.equilibrio.data.db.DailyPlanEntity
import com.equilibrio.data.db.MissionEntity
import com.equilibrio.data.db.StreakFreezeEntity
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.AppScreenState
import com.equilibrio.ui.HomeTab
import com.equilibrio.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationFlowTest {

  private lateinit var app: Application
  private lateinit var repository: AssessmentRepository
  private val testDispatcher = UnconfinedTestDispatcher()

  private class FakeCloudSyncGateway(
    var uid: String? = null,
    var displayName: String? = null,
    var email: String? = null,
    var photoUrl: String? = null,
    var backupResult: Result<CloudUserBackup?> = Result.success(null)
  ) : CloudSyncGateway {
    var syncCalls = 0

    override fun currentUserUid(context: Context): String? = uid
    override fun currentUserDisplayName(context: Context): String? = displayName
    override fun currentUserEmail(context: Context): String? = email
    override fun currentUserPhotoUrl(context: Context): String? = photoUrl

    override suspend fun fetchFullUserBackup(context: Context, uid: String): Result<CloudUserBackup?> =
      backupResult

    override suspend fun restoreFullBackupToLocal(context: Context, backup: CloudUserBackup) {
      CloudSyncHelper.restoreFullBackupToLocal(context, backup)
    }

    override suspend fun syncFullLocalStateToCloud(context: Context): Result<Unit> {
      syncCalls += 1
      return Result.success(Unit)
    }
  }

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
    app = ApplicationProvider.getApplicationContext()
    repository = AssessmentRepository(app)
    runBlocking {
      CloudSyncHelper.clearLocalUserData(app)
    }
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `fresh app starts directly on Login, requires authentication, then flows into Questionnaire, Report, and Home`() {
    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    assertTrue(viewModel.uiState.value is AppScreenState.Login)

    // Cannot cancel or skip login without account
    assertEquals(false, viewModel.canCancelLogin())
    viewModel.cancelCloudSignIn()
    assertTrue(viewModel.uiState.value is AppScreenState.Login)

    // Authenticate with Google
    viewModel.onContinueWithGoogle()
    assertTrue(viewModel.uiState.value is AppScreenState.Questionnaire)

    // 1. Complete 6-question assessment
    for (dim in 0..5) {
      viewModel.onScoreChanged(dim, 7)
      viewModel.nextQuestion()
    }
    val transitioning = viewModel.uiState.value as AppScreenState.TransitioningToReport
    viewModel.onTransitionComplete(transitioning.scores)

    // 2. Hexagon report -> Home directly
    val report = viewModel.uiState.value as AppScreenState.Report
    assertEquals(6, report.report.scores.size)

    viewModel.continueFromReport()
    val home = viewModel.uiState.value as AppScreenState.Home
    assertEquals("", home.userProfile.name)
    assertEquals("", home.userProfile.zodiacSign)
    assertEquals("", home.userProfile.zodiacSymbol)
    assertTrue(repository.isProfileCompleted())
  }

  @Test
  fun `continueFromReport blocks Home until an account exists when onboarding started with Empezar`() {
    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    assertTrue(viewModel.uiState.value is AppScreenState.Login)

    // «Empezar» entra sin cuenta directamente al cuestionario
    viewModel.onContinueWithoutAccount()
    assertTrue(viewModel.uiState.value is AppScreenState.Questionnaire)
    assertTrue(repository.enteredWithoutAccount())

    for (dim in 0..5) {
      viewModel.onScoreChanged(dim, 7)
      viewModel.nextQuestion()
    }
    val transitioning = viewModel.uiState.value as AppScreenState.TransitioningToReport
    viewModel.onTransitionComplete(transitioning.scores)
    assertTrue(viewModel.uiState.value is AppScreenState.Report)

    // Tras el informe, la pantalla principal exige crear cuenta
    viewModel.continueFromReport()
    val gate = viewModel.uiState.value as AppScreenState.Login
    assertEquals(true, gate.requiredAccount)
    assertEquals(false, viewModel.canCancelLogin())

    // Autenticarse libera la puerta y llega a la pantalla principal
    viewModel.onContinueWithGoogle()
    val afterAuth = viewModel.uiState.value
    assertTrue(afterAuth is AppScreenState.Home)
    assertEquals(false, repository.enteredWithoutAccount())
  }

  @Test
  fun `connecting new cloud account from local Home preserves local progress and syncs to cloud`() = runBlocking {
    // 1. User completes short onboarding offline
    val localScores = mapOf(0 to 4, 1 to 6, 2 to 5, 3 to 7, 4 to 8, 5 to 6)
    repository.saveScores(localScores)
    repository.saveProfile(UserProfile(name = "Alex"))

    val fakeCloud = FakeCloudSyncGateway(
      uid = "new_cloud_uid",
      displayName = "Alex Cloud",
      email = "alex@ejemplo.com",
      backupResult = Result.success(null)
    )

    val viewModel = MainViewModel(app, fakeCloud)
    assertTrue(viewModel.uiState.value is AppScreenState.Home)

    // 2. Open optional cloud save from Settings and cancel cleanly
    viewModel.openCloudSignInFromHome()
    assertTrue(viewModel.uiState.value is AppScreenState.Login)
    viewModel.cancelCloudSignIn()
    assertTrue(viewModel.uiState.value is AppScreenState.Home)

    // 3. Connect new Google account -> keeps local scores & name and triggers cloud sync
    viewModel.openCloudSignInFromHome()
    viewModel.onContinueWithGoogle()
    val settled = withTimeout(5000) {
      viewModel.uiState.first { it !is AppScreenState.Login || !it.isRestoring }
    }
    assertTrue(settled is AppScreenState.Home)
    val home = settled as AppScreenState.Home
    assertEquals("Alex", home.userProfile.name)
    assertEquals(localScores, repository.loadCurrentScores())
    assertEquals("alex@ejemplo.com", repository.readAppPreferences().accountEmail)
    assertTrue(fakeCloud.syncCalls >= 1)
  }

  @Test
  fun `returning user after reinstall restores full cloud backup into Room and prefs and navigates directly to Home`() = runBlocking {
    val cloudBackup = CloudUserBackup(
      userData = mapOf(
        "uid" to "google_uid_andrea",
        "email" to "andrea@ejemplo.com",
        "name" to "Andrea Morales",
        "zodiacSign" to "",
        "zodiacSymbol" to "",
        "monthlyGoal" to "Dormir 8 horas y entrenar 4 días",
        "chosenFocusDimensions" to listOf(0, 2, 4),
        "currentScores" to mapOf("0" to 7, "1" to 8, "2" to 6, "3" to 7, "4" to 8, "5" to 9),
        "previousScores" to mapOf("0" to 5, "1" to 6, "2" to 5, "3" to 6, "4" to 7, "5" to 8),
        "profileCompleted" to true,
        "assessmentCompleted" to true,
        "savedMissionIds" to listOf("saved_1", "custom_habit_1"),
        "acceptedWeeklyChallengeId" to "weekly_2026_49",
        "themeMode" to "DARK",
        "firstDayOfWeek" to "SUNDAY",
        "dailyGoalCount" to 4,
        "confirmHabitCompletion" to false,
        "lastGoalChangeReason" to "Mejorar descanso",
        "equippedThemeId" to "theme_ocre_sol",
        "equippedFrameId" to "frame_aro_ocre",
        "dailyReminderEnabled" to true,
        "dailyReminderHour" to 21,
        "dailyReminderMinute" to 15,
        "streakGuardianEnabled" to false
      ),
      customMissions = listOf(
        MissionEntity(
          id = "custom_habit_1",
          dimensionIndex = 0,
          title = "Caminar 20 minutos",
          description = "Salir a caminar sin celular",
          benefit = "Más energía",
          durationLabel = "20 min",
          durationMinutes = 20,
          frequency = "Diariamente",
          isHabit = true,
          expReward = 35,
          difficulty = "Media",
          habitDays = "1,2,3,4,5",
          habitEndRule = "Nunca",
          createdAtMillis = 1700000000000L
        )
      ),
      completions = listOf(
        CompletionEntity(
          missionId = "custom_habit_1",
          dimensionIndex = 0,
          date = "2026-12-08",
          helpfulRating = "HELPFUL",
          reflectionNote = "Me sentí mucho mejor",
          completedAtMillis = 1700000500000L,
          expAwarded = 35,
          countsTowardDailyCap = true
        )
      ),
      streakFreezes = listOf(
        StreakFreezeEntity(
          date = "2026-12-07",
          expSpent = 100,
          createdAtMillis = 1700000100000L
        )
      ),
      dailyPlans = listOf(
        DailyPlanEntity(
          date = "2026-12-08",
          slotIndex = 0,
          missionId = "custom_habit_1",
          dimensionIndex = 0,
          wasSwapped = false
        )
      )
    )

    val fakeCloud = FakeCloudSyncGateway(
      uid = "google_uid_andrea",
      displayName = "Andrea",
      email = "andrea@ejemplo.com",
      backupResult = Result.success(cloudBackup)
    )

    val viewModel = MainViewModel(app, fakeCloud)
    viewModel.openCloudSignInFromHome()
    assertTrue(viewModel.uiState.value is AppScreenState.Login)

    viewModel.onContinueWithGoogle()

    val state = withTimeout(5000) {
      viewModel.uiState.first { it !is AppScreenState.Login || !it.isRestoring }
    }
    assertTrue("Expected direct Home navigation on cloud restore, got $state", state is AppScreenState.Home)
    val home = state as AppScreenState.Home
    assertEquals("Andrea Morales", home.userProfile.name)
    assertEquals(setOf(0, 2, 4), home.userProfile.chosenFocusDimensions)

    val restoredPrefs = repository.readAppPreferences()
    assertEquals(AppThemeMode.DARK, restoredPrefs.themeMode)
    assertEquals(FirstDayOfWeek.SUNDAY, restoredPrefs.firstDayOfWeek)
    assertEquals(4, restoredPrefs.dailyGoalCount)
    assertEquals(false, restoredPrefs.confirmHabitCompletion)
    assertEquals("andrea@ejemplo.com", restoredPrefs.accountEmail)
    assertEquals("theme_ocre_sol", restoredPrefs.equippedThemeId)
    assertEquals("frame_aro_ocre", restoredPrefs.equippedFrameId)

    val notifPrefs = repository.readNotificationPreferences()
    assertEquals(true, notifPrefs.dailyReminderEnabled)
    assertEquals(21, notifPrefs.dailyReminderHour)
    assertEquals(15, notifPrefs.dailyReminderMinute)
    assertEquals(false, notifPrefs.streakGuardianEnabled)

    assertEquals(setOf("saved_1", "custom_habit_1"), repository.savedMissionIdsFlow.value)
    assertEquals("weekly_2026_49", repository.getAcceptedWeeklyChallengeId())

    val roomDb = AppDatabase.getInstance(app)
    assertEquals(1, roomDb.missionDao().getAllCustomMissionsOnce().size)
    assertEquals("Caminar 20 minutos", roomDb.missionDao().getAllCustomMissionsOnce().first().title)
    assertEquals(1, roomDb.completionDao().getAllCompletionsOnce().size)
    assertEquals("Me sentí mucho mejor", roomDb.completionDao().getAllCompletionsOnce().first().reflectionNote)
    assertEquals(1, roomDb.streakFreezeDao().getAllFreezesOnce().size)
    assertEquals(1, roomDb.dailyPlanDao().getAllPlansOnce().size)
  }

  @Test
  fun `new authenticated user without cloud backup or local assessment goes to Questionnaire`() = runBlocking {
    val fakeCloud = FakeCloudSyncGateway(
      uid = "new_user_uid",
      displayName = "Andrea Morales",
      email = "nueva@ejemplo.com",
      backupResult = Result.success(null)
    )

    val viewModel = MainViewModel(app, fakeCloud)
    viewModel.openCloudSignInFromHome()
    viewModel.onContinueWithGoogle()

    val state = withTimeout(5000) {
      viewModel.uiState.first { it !is AppScreenState.Login || !it.isRestoring }
    }
    assertTrue("Expected Questionnaire for fresh cloud account, got $state", state is AppScreenState.Questionnaire)
    assertEquals("Andrea Morales", repository.loadProfile().name)
  }

  @Test
  fun `cloud fetch error keeps user on Login with error banner instead of resetting to onboarding`() = runBlocking {
    val fakeCloud = FakeCloudSyncGateway(
      uid = "uid_err",
      displayName = "Andrea",
      email = "andrea@ejemplo.com",
      backupResult = Result.failure(IllegalStateException("Sin conexión a internet"))
    )

    val viewModel = MainViewModel(app, fakeCloud)
    viewModel.openCloudSignInFromHome()
    viewModel.onContinueWithGoogle()

    val state = withTimeout(5000) {
      viewModel.uiState.first { it !is AppScreenState.Login || !it.isRestoring }
    }
    assertTrue(state is AppScreenState.Login)
    val login = state as AppScreenState.Login
    assertEquals(false, login.isRestoring)
    assertEquals("Sin conexión a internet", login.errorMessage)
  }

  @Test
  fun `email auth navigation opens from Login and returns cleanly`() {
    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    viewModel.openCloudSignInFromHome()
    assertTrue(viewModel.uiState.value is AppScreenState.Login)

    viewModel.openEmailAuth()
    assertTrue(viewModel.uiState.value is AppScreenState.EmailAuth)

    viewModel.backFromEmailAuth()
    assertTrue(viewModel.uiState.value is AppScreenState.Login)
  }

  @Test
  fun `returning email user restores cloud backup and goes directly to Home`() = runBlocking {
    val cloudBackup = CloudUserBackup(
      userData = mapOf(
        "uid" to "email_uid_123",
        "email" to "andrea.correo@ejemplo.com",
        "name" to "Andrea",
        "zodiacSign" to "",
        "zodiacSymbol" to "",
        "monthlyGoal" to "Meditación diaria",
        "chosenFocusDimensions" to listOf(1, 3),
        "currentScores" to mapOf("0" to 8, "1" to 7, "2" to 8, "3" to 7, "4" to 8, "5" to 8),
        "profileCompleted" to true,
        "assessmentCompleted" to true,
        "savedMissionIds" to emptyList<String>(),
        "themeMode" to "LIGHT",
        "firstDayOfWeek" to "MONDAY",
        "dailyGoalCount" to 3,
        "confirmHabitCompletion" to true,
        "lastGoalChangeReason" to "",
        "dailyReminderEnabled" to false,
        "dailyReminderHour" to 20,
        "dailyReminderMinute" to 0,
        "streakGuardianEnabled" to true
      ),
      customMissions = emptyList(),
      completions = emptyList(),
      streakFreezes = emptyList(),
      dailyPlans = emptyList()
    )

    val fakeCloud = FakeCloudSyncGateway(
      uid = "email_uid_123",
      displayName = null,
      email = "andrea.correo@ejemplo.com",
      backupResult = Result.success(cloudBackup)
    )

    val viewModel = MainViewModel(app, fakeCloud)
    viewModel.openCloudSignInFromHome(openEmailDirectly = true)
    viewModel.onContinueWithEmail()

    val state = withTimeout(5000) {
      viewModel.uiState.first { it !is AppScreenState.EmailAuth || !it.isRestoring }
    }
    assertTrue("Expected direct Home navigation for email restore, got $state", state is AppScreenState.Home)
    val home = state as AppScreenState.Home
    assertEquals("Andrea", home.userProfile.name)
    assertEquals("andrea.correo@ejemplo.com", repository.readAppPreferences().accountEmail)
  }

  @Test
  fun `new email user without displayName pre-fills name from email and cloud error stays on EmailAuth`() = runBlocking {
    val errCloud = FakeCloudSyncGateway(
      uid = "email_uid_err",
      displayName = null,
      email = "carlos@ejemplo.com",
      backupResult = Result.failure(IllegalStateException("Error de red"))
    )
    val errViewModel = MainViewModel(app, errCloud)
    errViewModel.openCloudSignInFromHome(openEmailDirectly = true)
    errViewModel.onContinueWithEmail()

    val errState = withTimeout(5000) {
      errViewModel.uiState.first { it !is AppScreenState.EmailAuth || !it.isRestoring }
    }
    assertTrue(errState is AppScreenState.EmailAuth)
    assertEquals("Error de red", (errState as AppScreenState.EmailAuth).errorMessage)

    val newCloud = FakeCloudSyncGateway(
      uid = "email_uid_new",
      displayName = null,
      email = "carlos@ejemplo.com",
      backupResult = Result.success(null)
    )
    val newViewModel = MainViewModel(app, newCloud)
    newViewModel.openCloudSignInFromHome(openEmailDirectly = true)
    newViewModel.onContinueWithEmail()

    val nextState = withTimeout(5000) {
      newViewModel.uiState.first { it !is AppScreenState.EmailAuth || !it.isRestoring }
    }
    assertTrue(nextState is AppScreenState.Questionnaire)
    assertEquals("Carlos", repository.loadProfile().name)
  }

  @Test
  fun `continueFromReport completes onboarding into Home even when profile was incomplete`() {
    repository.saveScores(mapOf(0 to 6, 1 to 7, 2 to 5, 3 to 8, 4 to 6, 5 to 7))
    repository.markSignedIn()

    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    val initialState = viewModel.uiState.value
    assertTrue(initialState is AppScreenState.Report)
    assertEquals(false, (initialState as AppScreenState.Report).isProfileCompleted)

    viewModel.continueFromReport()
    val afterContinue = viewModel.uiState.value
    assertTrue(afterContinue is AppScreenState.Home)
    assertTrue(repository.isProfileCompleted())
  }

  @Test
  fun `continueFromReport returns directly to Home and preserves active tab when profile is completed`() {
    repository.saveScores(mapOf(0 to 6, 1 to 7, 2 to 5, 3 to 8, 4 to 6, 5 to 7))
    repository.saveProfile(
      UserProfile(
        name = "Alex",
        monthlyGoal = "Dormir 8 horas"
      )
    )
    repository.markSignedIn()

    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    assertTrue(viewModel.uiState.value is AppScreenState.Home)

    // User switches to Logros (tab 2) and opens Tu hexágono
    viewModel.selectHomeTab(HomeTab.LOGROS.index)
    assertEquals(2, viewModel.selectedHomeTab.value)

    viewModel.openDetailedReportFromHome()
    val reportState = viewModel.uiState.value
    assertTrue(reportState is AppScreenState.Report)
    assertEquals(true, (reportState as AppScreenState.Report).isProfileCompleted)

    // Returning from Report goes back to Home on tab 2 without forcing profile setup
    viewModel.continueFromReport()
    assertTrue(viewModel.uiState.value is AppScreenState.Home)
    assertEquals(2, viewModel.selectedHomeTab.value)
  }

  @Test
  fun `four tabs navigation defaults to Hoy (0) and clamps between 0 and 3`() {
    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    assertEquals(HomeTab.HOY.index, viewModel.selectedHomeTab.value)
    assertEquals(0, viewModel.selectedHomeTab.value)
    assertTrue(HomeTab.entries.none { it.name == "AREAS" })

    viewModel.selectHomeTab(3)
    assertEquals(HomeTab.SEMANA.index, viewModel.selectedHomeTab.value)

    viewModel.selectHomeTab(4)
    assertEquals(3, viewModel.selectedHomeTab.value)

    viewModel.selectHomeTab(-2)
    assertEquals(0, viewModel.selectedHomeTab.value)
  }

  @Test
  fun `legacy tab indices translate accurately to 4 new destinations`() {
    // 0 (Misiones) -> 1 (Explorar)
    assertEquals(HomeTab.EXPLORAR, HomeTab.fromLegacyIndex(0))
    // 1 (Habilidades) -> 2 (Logros)
    assertEquals(HomeTab.LOGROS, HomeTab.fromLegacyIndex(1))
    // 2 (Hoy) -> 0 (Hoy)
    assertEquals(HomeTab.HOY, HomeTab.fromLegacyIndex(2))
    // 3 (Plan) -> 3 (Semana)
    assertEquals(HomeTab.SEMANA, HomeTab.fromLegacyIndex(3))
    // 4 (Logros) -> 2 (Logros)
    assertEquals(HomeTab.LOGROS, HomeTab.fromLegacyIndex(4))

    val viewModel = MainViewModel(app, FakeCloudSyncGateway())
    val legacyToExpected = mapOf(
      0 to 1,
      1 to 2,
      2 to 0,
      3 to 3,
      4 to 2
    )
    legacyToExpected.forEach { (legacyIndex, expectedNewIndex) ->
      val legacyIntent = Intent(app, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_TARGET_TAB, legacyIndex)
      }
      val resolved = MainActivity.resolveTargetTabFromIntent(legacyIntent)
      assertEquals(expectedNewIndex, resolved?.index)

      viewModel.selectLegacyHomeTab(legacyIndex)
      assertEquals(expectedNewIndex, viewModel.selectedHomeTab.value)
    }

    // Nuevo deep-link explícito a Hoy (index 0) no debe confundirse con legacy 0 (Explorar)
    val explicitHoyIntent = Intent(app, MainActivity::class.java).apply {
      putExtra(MainActivity.EXTRA_TARGET_TAB, HomeTab.HOY.index)
      putExtra(MainActivity.EXTRA_TARGET_DESTINATION, HomeTab.HOY.name)
    }
    assertEquals(HomeTab.HOY, MainActivity.resolveTargetTabFromIntent(explicitHoyIntent))
  }

  @Test
  fun `out of range legacy intents and questionnaire or report indices clamp cleanly without throwing`() {
    assertEquals(HomeTab.DEFAULT, HomeTab.fromLegacyIndex(99))
    assertEquals(HomeTab.DEFAULT, HomeTab.fromLegacyIndex(-5))

    val invalidIntent = Intent(app, MainActivity::class.java).apply {
      putExtra(MainActivity.EXTRA_TARGET_TAB, 99)
      putExtra(MainActivity.EXTRA_TARGET_DESTINATION, "AREAS_UNKNOWN")
    }
    assertEquals(null, MainActivity.resolveTargetTabFromIntent(invalidIntent))

    repository.saveScores(mapOf(0 to 6, 1 to 7, 2 to 5, 3 to 8, 4 to 6, 5 to 7))
    repository.markSignedIn()
    val viewModel = MainViewModel(app, FakeCloudSyncGateway())

    viewModel.selectDimensionInReport(-99)
    val afterNegativeDim = viewModel.uiState.value as AppScreenState.Report
    assertEquals(0, afterNegativeDim.selectedDimensionIndex)

    viewModel.selectDimensionInReport(99)
    val afterLargeDim = viewModel.uiState.value as AppScreenState.Report
    assertEquals(5, afterLargeDim.selectedDimensionIndex)

    viewModel.retakeAssessment()
    viewModel.onScoreChanged(-1, 999)
    viewModel.onScoreChanged(99, -50)
    viewModel.previousQuestion()
    val qState = viewModel.uiState.value as AppScreenState.Questionnaire
    assertEquals(0, qState.currentStep)
  }

  @Test
  fun `double tapping google login while cloud restore is active ignores duplicate restore`() = runBlocking {
    var fetchCount = 0
    val pendingFetch = kotlinx.coroutines.CompletableDeferred<Result<CloudUserBackup?>>()
    val slowCloud = object : CloudSyncGateway {
      override fun currentUserUid(context: Context): String? = "uid_double_tap"
      override fun currentUserDisplayName(context: Context): String? = "Alex"
      override fun currentUserEmail(context: Context): String? = "alex@ejemplo.com"
      override fun currentUserPhotoUrl(context: Context): String? = null
      override suspend fun fetchFullUserBackup(context: Context, uid: String): Result<CloudUserBackup?> {
        fetchCount += 1
        return pendingFetch.await()
      }
      override suspend fun restoreFullBackupToLocal(context: Context, backup: CloudUserBackup) {}
      override suspend fun syncFullLocalStateToCloud(context: Context): Result<Unit> = Result.success(Unit)
    }

    val viewModel = MainViewModel(app, slowCloud)
    viewModel.openCloudSignInFromHome()
    viewModel.onContinueWithGoogle()
    viewModel.onContinueWithGoogle()
    assertEquals(1, fetchCount)
    assertTrue((viewModel.uiState.value as AppScreenState.Login).isRestoring)

    pendingFetch.complete(Result.failure(IllegalStateException("offline")))

    val settled = withTimeout(5000) {
      viewModel.uiState.first { it !is AppScreenState.Login || !it.isRestoring }
    }
    assertTrue(settled is AppScreenState.Login)
    assertEquals(1, fetchCount)
  }
}
