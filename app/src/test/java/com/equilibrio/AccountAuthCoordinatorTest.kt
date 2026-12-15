package com.equilibrio

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.equilibrio.data.AccountAuthCoordinator
import com.equilibrio.data.AssessmentRepository
import com.equilibrio.data.CloudSyncGateway
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.data.CloudUserBackup
import com.equilibrio.data.EmailSignUpCollisionDecision
import com.equilibrio.data.GooglePrecheckDecision
import com.equilibrio.data.ProfilePhotoStorage
import com.equilibrio.ui.AppScreenState
import com.equilibrio.ui.MainViewModel
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountAuthCoordinatorTest {

  private lateinit var app: Application
  private lateinit var repository: AssessmentRepository
  private val testDispatcher = UnconfinedTestDispatcher()

  private class FakeCloudSyncGateway : CloudSyncGateway {
    var syncCount = 0
    override fun currentUserUid(context: Context): String? = null
    override fun currentUserDisplayName(context: Context): String? = null
    override fun currentUserEmail(context: Context): String? = null
    override fun currentUserPhotoUrl(context: Context): String? = null
    override suspend fun fetchFullUserBackup(context: Context, uid: String): Result<CloudUserBackup?> =
      Result.success(null)
    override suspend fun restoreFullBackupToLocal(context: Context, backup: CloudUserBackup) = Unit
    override suspend fun syncFullLocalStateToCloud(context: Context): Result<Unit> {
      syncCount += 1
      return Result.success(Unit)
    }
  }

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
    app = ApplicationProvider.getApplicationContext()
    repository = AssessmentRepository(app)
    runBlocking { CloudSyncHelper.clearLocalUserData(app) }
  }

  @After
  fun tearDown() {
    ProfilePhotoStorage.clearLocalProfilePhotos(app)
    Dispatchers.resetMain()
  }

  @Test
  fun emailNormalizationAndComparison_matchesCaseAndWhitespaceAndRejectsBlanks() {
    assertEquals("usuario@equilibrio.app", AccountAuthCoordinator.normalizeEmail("  Usuario@Equilibrio.APP "))
    assertTrue(AccountAuthCoordinator.areSameAccountEmail("  Test@Gmail.com", "test@gmail.com "))
    assertFalse(AccountAuthCoordinator.areSameAccountEmail("", ""))
    assertFalse(AccountAuthCoordinator.areSameAccountEmail("a@b.com", "c@b.com"))
  }

  @Test
  fun googleSignInPrecheck_requiresPasswordLinkOnlyWhenPasswordExistsWithoutGoogle() {
    assertEquals(
      GooglePrecheckDecision.REQUIRE_PASSWORD_LINK,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(listOf(EmailAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      GooglePrecheckDecision.SIGN_IN_DIRECTLY,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(
        listOf(EmailAuthProvider.PROVIDER_ID, GoogleAuthProvider.PROVIDER_ID)
      )
    )
    assertEquals(
      GooglePrecheckDecision.SIGN_IN_DIRECTLY,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(listOf(GoogleAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      GooglePrecheckDecision.SIGN_IN_DIRECTLY,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(emptyList())
    )
  }

  @Test
  fun emailSignUpCollision_suggestsGoogleLinkWhenAccountUsesGoogleOnly() {
    assertEquals(
      EmailSignUpCollisionDecision.SUGGEST_LINK_WITH_GOOGLE,
      AccountAuthCoordinator.decideEmailSignUpCollision(listOf(GoogleAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      EmailSignUpCollisionDecision.SUGGEST_SIGN_IN_WITH_PASSWORD,
      AccountAuthCoordinator.decideEmailSignUpCollision(listOf(EmailAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      EmailSignUpCollisionDecision.SUGGEST_SIGN_IN_WITH_PASSWORD,
      AccountAuthCoordinator.decideEmailSignUpCollision(
        listOf(GoogleAuthProvider.PROVIDER_ID, EmailAuthProvider.PROVIDER_ID)
      )
    )
    assertEquals(
      EmailSignUpCollisionDecision.PROCEED_CREATE,
      AccountAuthCoordinator.decideEmailSignUpCollision(emptyList())
    )
  }

  @Test
  fun viewModel_persistsNameAndUpdatesProfilePhotoFromHome() = runBlocking {
    val vm = MainViewModel(app, FakeCloudSyncGateway())
    assertTrue(vm.uiState.value is AppScreenState.Login)
    vm.onContinueWithGoogle()
    assertTrue(vm.uiState.value is AppScreenState.Questionnaire)

    for (step in 0 until 6) {
      vm.onScoreChanged(step, 8)
      vm.nextQuestion()
    }
    val transitioning = vm.uiState.value as AppScreenState.TransitioningToReport
    vm.onTransitionComplete(transitioning.scores)
    vm.continueFromReport()

    val initialHome = vm.uiState.value as AppScreenState.Home
    assertEquals("", initialHome.userProfile.name)
    assertEquals("", initialHome.userProfile.zodiacSign)
    assertEquals("", initialHome.userProfile.zodiacSymbol)
    assertEquals("", repository.readAppPreferences().accountEmail)

    vm.onUpdateProfileIdentity("Elena", "", "")
    val renamedHome = vm.uiState.value as AppScreenState.Home
    assertEquals("Elena", renamedHome.userProfile.name)
    assertEquals("", renamedHome.userProfile.zodiacSign)
    assertEquals("", renamedHome.userProfile.zodiacSymbol)

    val tempPhoto = File(app.cacheDir, "vm_photo_test.jpg")
    val bmp = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
    FileOutputStream(tempPhoto).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 85, out) }
    bmp.recycle()

    try {
      vm.onUpdateProfilePhoto(Uri.fromFile(tempPhoto).toString())
      val updatedHome = withTimeout(5000) {
        vm.uiState.first { (it as? AppScreenState.Home)?.userProfile?.photoUri != null }
      } as AppScreenState.Home
      assertNotNull(updatedHome.userProfile.photoUri)
      assertTrue(File(Uri.parse(updatedHome.userProfile.photoUri).path!!).exists())

      // Conectar Google opcional desde Home mantiene nombre y foto locales
      vm.openCloudSignInFromHome()
      assertTrue(vm.uiState.value is AppScreenState.Login)
      vm.onContinueWithGoogle()
      val connectedHome = vm.uiState.value as AppScreenState.Home
      assertEquals("Elena", connectedHome.userProfile.name)
      assertNotNull(connectedHome.userProfile.photoUri)
    } finally {
      tempPhoto.delete()
    }
  }

  @Test
  fun webClientIdValidation_acceptsValidGoogleClientIdsAndRejectsBlanksOrPlaceholders() {
    assertTrue(
      AccountAuthCoordinator.isValidWebClientId(
        "774613179311-gcrt9j6ra6jgg147r4lvagaq47rs1j24.apps.googleusercontent.com"
      )
    )
    assertFalse(AccountAuthCoordinator.isValidWebClientId(""))
    assertFalse(AccountAuthCoordinator.isValidWebClientId("   "))
    assertFalse(AccountAuthCoordinator.isValidWebClientId("remixed-client.apps.googleusercontent.com"))
    assertFalse(AccountAuthCoordinator.isValidWebClientId("invalid-id"))
  }

  @Test
  fun mapCredentialExceptionMessage_returnsSpecificDiagnosticsForEachErrorType() {
    val noCredMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(NoCredentialException())
    assertTrue(noCredMsg.contains("Google", ignoreCase = true))

    val configMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(
      GetCredentialProviderConfigurationException()
    )
    assertTrue(configMsg.contains("SHA-1", ignoreCase = true))

    val unsupportedMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(
      GetCredentialUnsupportedException()
    )
    assertTrue(unsupportedMsg.contains("compatible", ignoreCase = true))

    val interruptedMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(
      GetCredentialInterruptedException()
    )
    assertTrue(interruptedMsg.contains("interrumpió", ignoreCase = true))
  }
}
