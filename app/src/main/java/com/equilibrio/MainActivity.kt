package com.equilibrio

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.equilibrio.data.AppThemeMode
import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.RemoteContentRepository
import com.equilibrio.domain.DayKey
import com.equilibrio.domain.WeeklyChallengeProvider
import com.equilibrio.ui.AppScreenState
import com.equilibrio.ui.HomeTab
import com.equilibrio.ui.MainViewModel
import com.equilibrio.ui.screens.LoadingScreen
import com.equilibrio.ui.screens.LoginFlowMode
import com.equilibrio.ui.screens.LoginScreen
import com.equilibrio.ui.screens.MainHomeScreen
import com.equilibrio.ui.screens.NameInputScreen
import com.equilibrio.ui.screens.ProfilePhotoScreen
import com.equilibrio.ui.screens.QuestionnaireScreen
import com.equilibrio.ui.screens.ReportHubScreen
import com.equilibrio.ui.screens.TransitionScreen
import com.equilibrio.ui.theme.MyApplicationTheme
import com.equilibrio.widget.EquilibrioWidgetUpdater
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  companion object {
    const val EXTRA_TARGET_TAB = "extra_target_tab"
    const val EXTRA_TARGET_DESTINATION = "extra_target_destination"
    const val EXTRA_TARGET_MISSION_ID = "extra_target_mission_id"

    internal fun resolveTargetMissionIdFromIntent(intent: Intent?): String? =
      intent?.getStringExtra(EXTRA_TARGET_MISSION_ID)?.takeIf { it.isNotBlank() }

    internal fun resolveTargetTabFromIntent(intent: Intent?): HomeTab? {
      val destinationName = intent?.getStringExtra(EXTRA_TARGET_DESTINATION)
      val explicitTab = destinationName?.let { raw ->
        HomeTab.entries.firstOrNull { it.name == raw }
      }
      if (explicitTab != null) return explicitTab

      val legacyTab = intent?.getIntExtra(EXTRA_TARGET_TAB, -1) ?: -1
      return HomeTab.fromLegacyIndexOrNull(legacyTab)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    lifecycleScope.launch {
      RemoteContentRepository.refresh(
        context = this@MainActivity,
        todayKey = DayKey.DEFAULT.today(),
        weekSeedKey = WeeklyChallengeProvider.currentIsoWeekSeed().seedKey
      )
    }
    applyTargetTabFromIntent(intent)

    setContent {
      val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
      val useDarkTheme = when (appPrefs.themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
      }
      DisposableEffect(useDarkTheme) {
        val barStyle = if (useDarkTheme) {
          SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
          SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(
          statusBarStyle = barStyle,
          navigationBarStyle = barStyle
        )
        onDispose {}
      }
      MyApplicationTheme(
        darkTheme = useDarkTheme,
        accentThemeId = appPrefs.equippedThemeId
      ) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          EquilibrioApp(
            viewModel = viewModel,
            isCloudSignedIn = appPrefs.accountEmail.isNotBlank()
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    applyTargetTabFromIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    val appCtx = applicationContext
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching { BalanceRepository(appCtx).refreshDayIfNeeded() }
      runCatching { EquilibrioWidgetUpdater.requestUpdate(appCtx) }
    }
  }

  private fun applyTargetTabFromIntent(intent: Intent?) {
    resolveTargetMissionIdFromIntent(intent)?.let { viewModel.requestOpenMission(it) }
    val targetTab = resolveTargetTabFromIntent(intent) ?: return
    viewModel.selectHomeTab(targetTab)
    if (viewModel.uiState.value !is AppScreenState.Home) {
      viewModel.backToHomeFromReport()
    }
  }
}

@Composable
fun EquilibrioApp(
  viewModel: MainViewModel,
  isCloudSignedIn: Boolean = false
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val pendingMissionId by viewModel.pendingMissionId.collectAsStateWithLifecycle()
  val selectedHomeTab by viewModel.selectedHomeTab.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }

  AnimatedContent(
    targetState = uiState,
    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(350)) },
    label = "screen_crossfade",
    contentKey = { it::class }
  ) { state ->
    when (state) {
      is AppScreenState.Login -> {
        BackHandler(enabled = !state.isRestoring && viewModel.canCancelLogin()) {
          viewModel.cancelCloudSignIn()
        }
        LoginScreen(
          onContinueWithGoogle = {
            viewModel.onContinueWithGoogle()
          },
          onOpenEmailSignIn = {
            viewModel.openEmailAuth()
          },
          onRequiresPasswordLink = { email, credential ->
            viewModel.onGoogleRequiresPasswordLink(email, credential)
          },
          onBack = if (viewModel.canCancelLogin()) { { viewModel.cancelCloudSignIn() } } else null,
          onContinueWithoutAccount = if (state.requiredAccount) null else {
            { viewModel.onContinueWithoutAccount() }
          },
          isExternalLoading = state.isRestoring,
          externalError = state.errorMessage,
          initialMode = if (state.requiredAccount) {
            LoginFlowMode.RequiredAccount
          } else {
            LoginFlowMode.Welcome
          }
        )
      }

      is AppScreenState.EmailAuth -> {
        BackHandler(enabled = !state.isRestoring) {
          viewModel.backFromEmailAuth()
        }
        // Pantalla única de acceso: el modo correo es la misma superficie visual
        // (ola + transiciones), entrando directo en iniciar sesión.
        LoginScreen(
          onContinueWithGoogle = { viewModel.onContinueWithEmail() },
          onEmailAuthSuccess = { viewModel.onContinueWithEmail() },
          onBack = { viewModel.backFromEmailAuth() },
          isExternalLoading = state.isRestoring,
          externalError = state.errorMessage,
          initialMode = LoginFlowMode.SignIn,
          initialEmail = state.prefilledEmail,
          initialPendingGoogleLink = state.pendingGoogleLink,
          initialInfoMessage = state.infoMessage
        )
      }

      is AppScreenState.Questionnaire -> {
        BackHandler(enabled = state.currentStep > 0) {
          viewModel.previousQuestion()
        }

        QuestionnaireScreen(
          currentStep = state.currentStep,
          scores = state.scores,
          onScoreSelected = { dimIndex, score ->
            viewModel.onScoreChanged(dimIndex, score)
          },
          onNext = {
            viewModel.nextQuestion()
          },
          onPrevious = {
            viewModel.previousQuestion()
          },
          onJumpToStep = { step ->
            viewModel.jumpToQuestion(step)
          }
        )
      }

      is AppScreenState.TransitioningToReport -> {
        TransitionScreen(
          scores = state.scores,
          onComplete = {
            viewModel.onTransitionComplete(state.scores)
          }
        )
      }

      is AppScreenState.Report -> {
        BackHandler {
          if (state.isProfileCompleted) {
            viewModel.backToHomeFromReport()
          }
        }

        ReportHubScreen(
          report = state.report,
          selectedDimensionIndex = state.selectedDimensionIndex,
          filter = state.filter,
          playReveal = state.playReveal,
          onDimensionSelect = { dimIndex ->
            viewModel.selectDimensionInReport(dimIndex)
          },
          onFilterChange = { filter ->
            viewModel.setReportFilter(filter)
          },
          onContinue = {
            viewModel.continueFromReport()
          },
          isProfileCompleted = state.isProfileCompleted
        )
      }

      is AppScreenState.Loading -> {
        LoadingScreen(
          message = state.quote,
          onFinished = {
            viewModel.onLoadingFinished()
          }
        )
      }

      is AppScreenState.NameInput -> {
        BackHandler {
          viewModel.backFromNameInput()
        }

        NameInputScreen(
          initialName = state.currentName,
          onNameSubmitted = { name ->
            viewModel.onNameSubmitted(name)
          }
        )
      }

      is AppScreenState.ProfilePhoto -> {
        BackHandler {
          viewModel.backToNameInput()
        }

        ProfilePhotoScreen(
          currentPhotoUri = state.photoUri,
          onPhotoSelected = { uri ->
            viewModel.onPhotoSelected(uri)
          },
          onContinue = { uri ->
            viewModel.onPhotoConfirmed(uri)
          }
        )
      }

      is AppScreenState.Home -> {
        MainHomeScreen(
          userProfile = state.userProfile,
          report = state.report,
          pendingMissionId = pendingMissionId,
          onPendingMissionConsumed = { missionId ->
            viewModel.consumePendingMission(missionId)
          },
          selectedTab = selectedHomeTab,
          onSelectTab = { tab ->
            viewModel.selectHomeTab(tab)
          },
          onOpenReport = {
            viewModel.openDetailedReportFromHome()
          },
          onUpdateGoal = { newGoal ->
            viewModel.onUpdateGoal(newGoal)
          },
          onUpdateGoalWithReason = { newGoal, reason ->
            viewModel.onUpdateGoal(newGoal, reason)
          },
          onUpdateProfileIdentity = { name, zodiacSign, zodiacSymbol ->
            viewModel.onUpdateProfileIdentity(name, zodiacSign, zodiacSymbol)
          },
          onUpdateProfilePhoto = { photoUri ->
            viewModel.onUpdateProfilePhoto(photoUri)
          },
          onSyncNow = { onComplete ->
            viewModel.syncNow(onComplete)
          },
          onConnectCloud = { openEmail ->
            viewModel.openCloudSignInFromHome(openEmailDirectly = openEmail)
          },
          onSignOut = if (isCloudSignedIn) {
            { viewModel.signOut(credentialManager) }
          } else {
            null
          },
          onDeleteAccount = if (isCloudSignedIn) {
            { viewModel.deleteAccountAndData() }
          } else {
            null
          }
        )
      }
    }
  }
}
