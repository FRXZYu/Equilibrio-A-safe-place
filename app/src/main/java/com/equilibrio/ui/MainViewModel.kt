package com.equilibrio.ui

import android.app.Application
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.equilibrio.analysis.LifeAnalysisEngine
import com.equilibrio.data.AppPreferences
import com.equilibrio.data.AssessmentLock
import com.equilibrio.data.AssessmentRepository
import com.equilibrio.data.CloudSyncGateway
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.data.PendingGoogleLink
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.ReportFilter
import com.equilibrio.model.UserProfile
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HomeTab(val index: Int) {
  HOY(0),
  EXPLORAR(1),
  LOGROS(2),
  SEMANA(3);

  companion object {
    val DEFAULT: HomeTab = HOY

    fun fromIndex(index: Int): HomeTab =
      entries.firstOrNull { it.index == index } ?: DEFAULT

    /**
     * Traduce índices legacy de 5 pestañas al nuevo mapa de 4 destinos:
     * 0 (Misiones) -> 1 (Explorar)
     * 1 (Habilidades) -> 2 (Logros)
     * 2 (Hoy) -> 0 (Hoy)
     * 3 (Plan) -> 3 (Semana)
     * 4 (Logros) -> 2 (Logros)
     */
    fun fromLegacyIndex(legacyIndex: Int): HomeTab = when (legacyIndex) {
      0 -> EXPLORAR
      1 -> LOGROS
      2 -> HOY
      3 -> SEMANA
      4 -> LOGROS
      else -> DEFAULT
    }

    fun fromLegacyIndexOrNull(legacyIndex: Int): HomeTab? = when (legacyIndex) {
      0 -> EXPLORAR
      1 -> LOGROS
      2 -> HOY
      3 -> SEMANA
      4 -> LOGROS
      else -> null
    }
  }
}

sealed interface AppScreenState {
  data class Login(
    val isRestoring: Boolean = false,
    val errorMessage: String? = null,
    /** Puerta obligatoria: el informe se completó y falta crear la cuenta. */
    val requiredAccount: Boolean = false
  ) : AppScreenState

  data class EmailAuth(
    val isRestoring: Boolean = false,
    val errorMessage: String? = null,
    val prefilledEmail: String = "",
    val pendingGoogleLink: PendingGoogleLink? = null,
    val infoMessage: String? = null
  ) : AppScreenState

  data class NameInput(
    val currentName: String = ""
  ) : AppScreenState

  data class ProfilePhoto(
    val name: String,
    val photoUri: String? = null
  ) : AppScreenState

  data class Questionnaire(
    val currentStep: Int = 0,
    val scores: Map<Int, Int> = emptyMap()
  ) : AppScreenState

  data class TransitioningToReport(
    val scores: Map<Int, Int>,
    val previousScores: Map<Int, Int>? = null
  ) : AppScreenState

  data class Report(
    val report: AssessmentReport,
    val selectedDimensionIndex: Int? = null,
    val filter: ReportFilter = ReportFilter.ALL,
    val isProfileCompleted: Boolean = false,
    val playReveal: Boolean = false
  ) : AppScreenState

  data class Loading(
    val quote: String,
    val nextScreen: AppScreenState
  ) : AppScreenState

  data class Home(
    val userProfile: UserProfile,
    val report: AssessmentReport
  ) : AppScreenState
}

class MainViewModel @JvmOverloads constructor(
  application: Application,
  private val cloudSync: CloudSyncGateway = CloudSyncHelper
) : AndroidViewModel(application) {
  private val repository = AssessmentRepository(application)

  private val _uiState = MutableStateFlow<AppScreenState>(AppScreenState.Login())
  val uiState: StateFlow<AppScreenState> = _uiState.asStateFlow()

  private val _selectedHomeTab = MutableStateFlow(HomeTab.DEFAULT.index)
  val selectedHomeTab: StateFlow<Int> = _selectedHomeTab.asStateFlow()

  val appPreferences: StateFlow<AppPreferences> = repository.appPrefsFlow

  // Track onboarding state in progress
  private var pendingName: String = ""
  private var pendingPhotoUri: String? = null
  private var pendingEmail: String = ""
  private var isSigningOut = false
  private var returnHomeAfterAuth = false
  private var openedEmailDirectlyFromHome = false

  init {
    loadInitialState()
  }

  private fun loadInitialState() {
    runCatching {
      val app = getApplication<Application>()
      val isCloudUser = cloudSync.currentUserUid(app) != null
      val hasSignedIn = repository.hasSignedIn() || isCloudUser

      if (!hasSignedIn) {
        _uiState.value = AppScreenState.Login()
        return
      }

      val isProfileCompleted = repository.isProfileCompleted()
      val currentScores = repository.loadCurrentScores()
      val previousScores = repository.loadPreviousScores()

      if (currentScores == null || currentScores.size < 6) {
        _uiState.value = AppScreenState.Questionnaire(
          currentStep = 0,
          scores = emptyMap()
        )
        return
      }

      if (!isProfileCompleted) {
        val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
        _uiState.value = AppScreenState.Report(
          report = report,
          selectedDimensionIndex = report.lowestDimension.index,
          isProfileCompleted = false
        )
        return
      }

      val durablePhoto = repository.ensureStoredProfilePhotoDurable()
      val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
      val profile = repository.loadProfile().let { loaded ->
        if (durablePhoto != loaded.photoUri) loaded.copy(photoUri = durablePhoto) else loaded
      }
      _uiState.value = AppScreenState.Home(userProfile = profile, report = report)

      if (isCloudUser) {
        viewModelScope.launch {
          runCatching { cloudSync.syncFullLocalStateToCloud(app) }
        }
      }
    }.onFailure {
      _uiState.value = AppScreenState.Login()
    }
  }

  @JvmOverloads
  fun openEmailAuth(
    prefilledEmail: String = "",
    pendingGoogleLink: PendingGoogleLink? = null,
    infoMessage: String? = null
  ) {
    val current = _uiState.value
    if (current is AppScreenState.Login && current.isRestoring) return
    _uiState.value = AppScreenState.EmailAuth(
      prefilledEmail = prefilledEmail.trim(),
      pendingGoogleLink = pendingGoogleLink,
      infoMessage = infoMessage
    )
  }

  fun onGoogleRequiresPasswordLink(email: String, credential: AuthCredential) {
    openEmailAuth(
      prefilledEmail = email,
      pendingGoogleLink = PendingGoogleLink(email = email, credential = credential),
      infoMessage = "Este correo ya tiene una cuenta con contraseña. Ingrésala una vez para vincular tu acceso con Google a la misma cuenta y datos."
    )
  }

  fun openCloudSignInFromHome(openEmailDirectly: Boolean = false) {
    returnHomeAfterAuth = true
    openedEmailDirectlyFromHome = openEmailDirectly
    if (openEmailDirectly) {
      openEmailAuth()
    } else {
      _uiState.value = AppScreenState.Login()
    }
  }

  fun canCancelLogin(): Boolean {
    val hadLocalHome = runCatching {
      repository.isProfileCompleted() && (repository.loadCurrentScores()?.size == 6)
    }.getOrDefault(false)
    return returnHomeAfterAuth && hadLocalHome
  }

  fun cancelCloudSignIn() {
    val current = _uiState.value
    if ((current is AppScreenState.Login && current.isRestoring) ||
      (current is AppScreenState.EmailAuth && current.isRestoring)
    ) {
      return
    }
    val hadLocalHome = runCatching {
      repository.isProfileCompleted() && (repository.loadCurrentScores()?.size == 6)
    }.getOrDefault(false)
    val shouldReturnHome = returnHomeAfterAuth && hadLocalHome
    returnHomeAfterAuth = false
    openedEmailDirectlyFromHome = false
    if (shouldReturnHome) {
      backToHomeFromReport()
    } else {
      _uiState.value = AppScreenState.Login()
    }
  }

  fun backFromEmailAuth() {
    val current = _uiState.value
    if (current is AppScreenState.EmailAuth && current.isRestoring) return
    if (openedEmailDirectlyFromHome && repository.isProfileCompleted()) {
      cancelCloudSignIn()
    } else {
      _uiState.value = AppScreenState.Login()
    }
  }

  /**
   * Entra sin cuenta: el valor primero, la nube después.
   * El progreso se guarda local y la cuenta se puede vincular luego desde Ajustes.
   */
  fun onContinueWithoutAccount() {
    val existingScores = runCatching { repository.loadCurrentScores() }.getOrNull()
    if (existingScores == null && AssessmentLock.isLocked(getApplication())) {
      _uiState.value = AppScreenState.Login(
        errorMessage = "Ya completaste tu equilibrio en este dispositivo. Inicia sesión para recuperarlo."
      )
      return
    }

    runCatching {
      repository.markSignedIn()
      repository.setEnteredWithoutAccount(true)
      // Ojo: no guardamos el perfil aquí. saveProfile marca el perfil como
      // completo y la cuenta se exige justo antes de llegar a la pantalla
      // principal (ver continueFromReport).
    }

    val currentScores = runCatching { repository.loadCurrentScores() }.getOrNull()
    _uiState.value = if (currentScores != null && currentScores.size == 6) {
      val previousScores = runCatching { repository.loadPreviousScores() }.getOrNull()
      AppScreenState.Home(
        userProfile = runCatching { repository.loadProfile() }
          .getOrDefault(UserProfile(name = "Equilibrio")),
        report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
      )
    } else {
      AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
    }
  }

  fun onContinueWithGoogle() {
    onAuthenticated(fromEmailAuth = false)
  }

  fun onContinueWithEmail() {
    onAuthenticated(fromEmailAuth = true)
  }

  private fun onAuthenticated(fromEmailAuth: Boolean) {
    val currentState = _uiState.value
    if ((currentState is AppScreenState.Login && currentState.isRestoring) ||
      (currentState is AppScreenState.EmailAuth && currentState.isRestoring)
    ) {
      return
    }

    // El usuario ya tiene cuenta: la puerta tras el informe queda satisfecha.
    runCatching { repository.setEnteredWithoutAccount(false) }

    val app = getApplication<Application>()
    val uid = cloudSync.currentUserUid(app)
    val email = cloudSync.currentUserEmail(app).orEmpty()
    val emailFallbackName = if (email.isNotBlank()) {
      email.substringBefore("@")
        .takeIf { it.isNotBlank() }
        ?.replaceFirstChar { it.uppercase() }
        ?: ""
    } else {
      ""
    }
    val displayName = cloudSync.currentUserDisplayName(app) ?: emailFallbackName
    val photoUrl = cloudSync.currentUserPhotoUrl(app)
    val hadLocalAssessment = runCatching { repository.hasCompletedAssessment() }.getOrDefault(false)
    val localProfile = runCatching { repository.loadProfile() }.getOrNull()

    if (uid == null) {
      pendingEmail = email
      pendingName = displayName
      pendingPhotoUri = photoUrl
      runCatching {
        if (email.isNotBlank()) {
          repository.saveAccountEmail(email)
        }
        repository.markSignedIn()
        val base = localProfile ?: UserProfile()
        val mergedName = if (base.name.isBlank()) displayName else base.name
        repository.saveProfile(base.copy(name = mergedName, photoUri = base.photoUri ?: photoUrl))
      }
      returnHomeAfterAuth = false
      openedEmailDirectlyFromHome = false

      val currentScores = runCatching { repository.loadCurrentScores() }.getOrNull()
      if (hadLocalAssessment && currentScores != null && currentScores.size == 6) {
        val prevScores = runCatching { repository.loadPreviousScores() }.getOrNull()
        val report = LifeAnalysisEngine.generateReport(currentScores, prevScores)
        _uiState.value = AppScreenState.Home(
          userProfile = runCatching { repository.loadProfile() }.getOrDefault(UserProfile(name = displayName)),
          report = report
        )
      } else {
        _uiState.value = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
      }
      return
    }

    _uiState.value = if (fromEmailAuth) {
      AppScreenState.EmailAuth(isRestoring = true, errorMessage = null)
    } else {
      AppScreenState.Login(isRestoring = true, errorMessage = null)
    }

    viewModelScope.launch {
      val backupResult = runCatching {
        cloudSync.fetchFullUserBackup(app, uid)
      }.getOrElse { Result.failure(it) }
      backupResult.fold(
        onSuccess = { backup ->
          returnHomeAfterAuth = false
          openedEmailDirectlyFromHome = false
          if (backup != null) {
            cloudSync.restoreFullBackupToLocal(app, backup)
            // Sube el estado fusionado para que la nube también reciba lo local.
            viewModelScope.launch {
              runCatching { cloudSync.syncFullLocalStateToCloud(app) }
            }
            if (email.isNotBlank() && repository.readAppPreferences().accountEmail.isBlank()) {
              repository.saveAccountEmail(email)
            }
            repository.markSignedIn()

            val restoredProfile = repository.loadProfile()
            val restoredScores = repository.loadCurrentScores()
            val restoredPrevScores = repository.loadPreviousScores()

            pendingName = restoredProfile.name
            pendingPhotoUri = restoredProfile.photoUri
            pendingEmail = repository.readAppPreferences().accountEmail.ifBlank { email }

            if (restoredScores != null && restoredScores.size == 6) {
              val finalProfile = if (!backup.profileCompleted) {
                val updated = restoredProfile.copy(
                  name = restoredProfile.name.ifBlank { displayName },
                  photoUri = restoredProfile.photoUri ?: photoUrl
                )
                repository.saveProfile(updated)
                repository.loadProfile()
              } else {
                restoredProfile
              }
              val report = LifeAnalysisEngine.generateReport(restoredScores, restoredPrevScores)
              _uiState.value = AppScreenState.Home(
                userProfile = finalProfile,
                report = report
              )
            } else {
              _uiState.value = AppScreenState.Questionnaire(
                currentStep = 0,
                scores = emptyMap()
              )
            }
          } else if (hadLocalAssessment) {
            // Preserve all local offline progress when linking a brand-new cloud account from Settings
            val existing = localProfile ?: repository.loadProfile()
            val mergedName = if (existing.name.isBlank() || existing.name == "Equilibrio") {
              displayName
            } else {
              existing.name
            }
            val mergedPhoto = existing.photoUri ?: photoUrl
            pendingEmail = email
            pendingName = mergedName
            pendingPhotoUri = mergedPhoto
            if (email.isNotBlank()) {
              repository.saveAccountEmail(email)
            }
            repository.markSignedIn()
            repository.saveProfile(existing.copy(name = mergedName, photoUri = mergedPhoto))
            runCatching { cloudSync.syncFullLocalStateToCloud(app) }

            val currentScores = repository.loadCurrentScores()
            if (currentScores != null && currentScores.size == 6) {
              val previousScores = repository.loadPreviousScores()
              val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
              _uiState.value = AppScreenState.Home(
                userProfile = repository.loadProfile(),
                report = report
              )
            } else {
              _uiState.value = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
            }
          } else {
            CloudSyncHelper.clearLocalUserData(app)
            pendingEmail = email
            pendingName = displayName
            pendingPhotoUri = photoUrl
            if (email.isNotBlank()) {
              repository.saveAccountEmail(email)
            }
            repository.markSignedIn()
            repository.saveProfile(UserProfile(name = displayName, photoUri = photoUrl))
            _uiState.value = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
          }
        },
        onFailure = { err ->
          val readable = err.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "No pudimos verificar tu respaldo en la nube. Intenta de nuevo."
          _uiState.value = if (fromEmailAuth) {
            AppScreenState.EmailAuth(
              isRestoring = false,
              errorMessage = readable
            )
          } else {
            AppScreenState.Login(
              isRestoring = false,
              errorMessage = readable
            )
          }
        }
      )
    }
  }

  fun onNameSubmitted(name: String) {
    pendingName = name.trim()
    val nextScreen = AppScreenState.ProfilePhoto(name = pendingName, photoUri = pendingPhotoUri)
    showLoadingTransition(
      quote = "Reconocer tu identidad es el primer paso hacia una autoestima inquebrantable.",
      nextScreen = nextScreen
    )
  }

  fun onPhotoSelected(photoUri: String?) {
    pendingPhotoUri = photoUri
  }

  fun onPhotoConfirmed(photoUri: String?) {
    pendingPhotoUri = photoUri
    val existing = runCatching { repository.loadProfile() }.getOrNull() ?: UserProfile()
    val updatedProfile = existing.copy(
      name = pendingName.trim().ifEmpty { existing.name.trim() },
      photoUri = pendingPhotoUri
    )
    repository.saveProfile(updatedProfile)
    val savedProfile = repository.loadProfile()
    syncUserDataToCloud()

    val currentScores = repository.loadCurrentScores()
    if (currentScores != null && currentScores.size == 6) {
      val previousScores = repository.loadPreviousScores()
      val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
      val homeScreen = AppScreenState.Home(userProfile = savedProfile, report = report)
      showLoadingTransition(
        quote = "Tus cimientos están listos. Es hora de conquistar tu mejor versión.",
        nextScreen = homeScreen
      )
    } else {
      showLoadingTransition(
        quote = "Ahora evaluaremos tus 6 dimensiones para trazar tu hexágono inicial.",
        nextScreen = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
      )
    }
  }

  private fun syncUserDataToCloud() {
    val app = getApplication<Application>()
    if (cloudSync.currentUserUid(app) == null) return
    viewModelScope.launch {
      cloudSync.syncFullLocalStateToCloud(app)
    }
  }

  fun syncNow(onComplete: (Boolean, String) -> Unit) {
    val app = getApplication<Application>()
    if (cloudSync.currentUserUid(app) == null) {
      onComplete(false, "Inicia sesión con Google para sincronizar con la nube")
      return
    }
    viewModelScope.launch {
      val result = cloudSync.syncFullLocalStateToCloud(app)
      result.fold(
        onSuccess = {
          onComplete(true, "Copia de seguridad en la nube actualizada")
        },
        onFailure = { err ->
          onComplete(false, err.localizedMessage ?: "No pudimos sincronizar ahora")
        }
      )
    }
  }

  fun signOut(credentialManager: CredentialManager) {
    if (isSigningOut) return
    isSigningOut = true
    val app = getApplication<Application>()
    viewModelScope.launch {
      try {
        withContext(NonCancellable) {
          runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
          if (runCatching { FirebaseApp.getApps(app).isNotEmpty() }.getOrDefault(false)) {
            runCatching { FirebaseAuth.getInstance().signOut() }
          }
          runCatching { CloudSyncHelper.clearLocalUserData(app) }
        }
        pendingName = ""
        pendingPhotoUri = null
        pendingEmail = ""
        returnHomeAfterAuth = false
        openedEmailDirectlyFromHome = false
        _selectedHomeTab.value = HomeTab.DEFAULT.index
        _uiState.value = AppScreenState.Login()
      } finally {
        isSigningOut = false
      }
    }
  }

  /**
   * Elimina el respaldo en la nube, la cuenta de Firebase y todo lo local.
   * Si Firebase exige un inicio de sesión reciente, la cuenta queda abierta
   * pero los datos locales sí se limpian.
   */
  fun deleteAccountAndData() {
    val app = getApplication<Application>()
    viewModelScope.launch {
      withContext(NonCancellable) {
        runCatching { CloudSyncHelper.deleteAllCloudUserData(app) }
        runCatching { FirebaseAuth.getInstance().currentUser?.delete() }
        runCatching { FirebaseAuth.getInstance().signOut() }
        runCatching { CloudSyncHelper.clearLocalUserData(app) }
      }
      pendingName = ""
      pendingPhotoUri = null
      pendingEmail = ""
      returnHomeAfterAuth = false
      openedEmailDirectlyFromHome = false
      _selectedHomeTab.value = HomeTab.DEFAULT.index
      _uiState.value = AppScreenState.Login()
    }
  }

  fun onScoreChanged(dimensionIndex: Int, score: Int) {
    if (dimensionIndex !in 0 until DimensionsProvider.dimensions.size) return
    val safeScore = score.coerceIn(1, 10)
    val current = _uiState.value
    if (current is AppScreenState.Questionnaire) {
      val updated = current.scores.toMutableMap()
      updated[dimensionIndex] = safeScore
      _uiState.update { current.copy(scores = updated) }
    }
  }

  fun nextQuestion() {
    val current = _uiState.value
    if (current is AppScreenState.Questionnaire) {
      val maxSteps = DimensionsProvider.dimensions.size
      val safeStep = current.currentStep.coerceIn(0, (maxSteps - 1).coerceAtLeast(0))
      val currentScores = current.scores.toMutableMap()
      if (!currentScores.containsKey(safeStep)) {
        currentScores[safeStep] = 7
      }

      if (safeStep < maxSteps - 1) {
        _uiState.update {
          current.copy(
            currentStep = safeStep + 1,
            scores = currentScores
          )
        }
      } else {
        finishAssessment(currentScores)
      }
    }
  }

  fun previousQuestion() {
    val current = _uiState.value
    if (current is AppScreenState.Questionnaire && current.currentStep > 0) {
      _uiState.update { current.copy(currentStep = (current.currentStep - 1).coerceAtLeast(0)) }
    }
  }

  fun jumpToQuestion(step: Int) {
    val current = _uiState.value
    if (current is AppScreenState.Questionnaire && step in 0 until DimensionsProvider.dimensions.size) {
      _uiState.update { current.copy(currentStep = step) }
    }
  }

  private fun finishAssessment(scores: Map<Int, Int>) {
    val sanitized = (0 until DimensionsProvider.dimensions.size).associateWith { idx ->
      (scores[idx] ?: 7).coerceIn(1, 10)
    }
    runCatching { repository.saveScores(sanitized) }
    AssessmentLock.lock(getApplication())
    syncUserDataToCloud()
    val previousScores = runCatching { repository.loadPreviousScores() }.getOrNull()
    _uiState.value = AppScreenState.TransitioningToReport(
      scores = sanitized,
      previousScores = previousScores
    )
  }

  fun onTransitionComplete(scores: Map<Int, Int>) {
    val previousScores = runCatching { repository.loadPreviousScores() }.getOrNull()
    val report = LifeAnalysisEngine.generateReport(scores, previousScores)
    _uiState.value = AppScreenState.Report(
      report = report,
      selectedDimensionIndex = report.lowestDimension.index,
      isProfileCompleted = repository.isProfileCompleted(),
      playReveal = true
    )
  }

  fun selectDimensionInReport(index: Int) {
    val safeIndex = index.coerceIn(0, (DimensionsProvider.dimensions.size - 1).coerceAtLeast(0))
    val current = _uiState.value
    if (current is AppScreenState.Report) {
      _uiState.update { current.copy(selectedDimensionIndex = safeIndex) }
    }
  }

  fun setReportFilter(filter: ReportFilter) {
    val current = _uiState.value
    if (current is AppScreenState.Report) {
      _uiState.update { current.copy(filter = filter) }
    }
  }

  fun continueFromReport() {
    if (repository.isProfileCompleted()) {
      backToHomeFromReport()
      return
    }
    // Onboarding empezado con «Empezar» sin cuenta: para llegar a la pantalla
    // principal hay que crear la cuenta (o iniciar sesión) primero.
    val app = getApplication<Application>()
    val hasCloudUser = cloudSync.currentUserUid(app) != null
    if (!hasCloudUser && repository.enteredWithoutAccount()) {
      returnHomeAfterAuth = true
      openedEmailDirectlyFromHome = false
      _uiState.value = AppScreenState.Login(requiredAccount = true)
      return
    }
    val existing = runCatching { repository.loadProfile() }.getOrNull() ?: UserProfile()
    val completedProfile = existing.copy(name = existing.name.trim())
    runCatching { repository.saveProfile(completedProfile) }
    val savedProfile = runCatching { repository.loadProfile() }.getOrDefault(completedProfile)
    syncUserDataToCloud()

    val currentScores = runCatching { repository.loadCurrentScores() }.getOrNull()
    if (currentScores != null && currentScores.size == 6) {
      val previousScores = runCatching { repository.loadPreviousScores() }.getOrNull()
      val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
      _uiState.value = AppScreenState.Home(userProfile = savedProfile, report = report)
    } else {
      _uiState.value = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
    }
  }

  fun selectHomeTab(tabIndex: Int) {
    _selectedHomeTab.value = tabIndex.coerceIn(0, 3)
  }

  private val _pendingMissionId = MutableStateFlow<String?>(null)
  val pendingMissionId: StateFlow<String?> = _pendingMissionId.asStateFlow()

  fun requestOpenMission(missionId: String) {
    _pendingMissionId.value = missionId.takeIf { it.isNotBlank() }
  }

  fun consumePendingMission(missionId: String) {
    if (_pendingMissionId.value == missionId) _pendingMissionId.value = null
  }

  fun selectHomeTab(tab: HomeTab) {
    _selectedHomeTab.value = tab.index
  }

  fun selectLegacyHomeTab(legacyTabIndex: Int) {
    _selectedHomeTab.value = HomeTab.fromLegacyIndex(legacyTabIndex).index
  }

  fun startProfileSetup() {
    val existingProfile = repository.loadProfile()
    pendingName = existingProfile.name
    pendingPhotoUri = existingProfile.photoUri

    val nextScreen = AppScreenState.NameInput(currentName = existingProfile.name)
    showLoadingTransition(
      quote = "Cada gran transformación comienza con un nombre y una decisión clara.",
      nextScreen = nextScreen
    )
  }

  fun onUpdateGoal(newGoal: String, reason: String = "") {
    val cleanGoal = newGoal.trim()
    if (cleanGoal.isBlank()) return
    runCatching { repository.updateMonthlyGoal(cleanGoal, reason.trim()) }
    syncUserDataToCloud()
    val current = _uiState.value
    if (current is AppScreenState.Home) {
      val updatedProfile = current.userProfile.copy(monthlyGoal = cleanGoal)
      _uiState.value = current.copy(userProfile = updatedProfile)
    }
  }

  fun onUpdateProfileIdentity(name: String, zodiacSign: String, zodiacSymbol: String) {
    val cleanName = name.trim().ifBlank { pendingName.trim() }
    val cleanZodiac = zodiacSign.trim()
    val cleanSymbol = zodiacSymbol.trim()
    runCatching { repository.updateProfileIdentity(cleanName, cleanZodiac, cleanSymbol) }
    syncUserDataToCloud()
    val current = _uiState.value
    if (current is AppScreenState.Home) {
      val updatedProfile = current.userProfile.copy(
        name = cleanName,
        zodiacSign = cleanZodiac,
        zodiacSymbol = cleanSymbol
      )
      _uiState.value = current.copy(userProfile = updatedProfile)
    }
  }

  fun onUpdateProfilePhoto(photoUri: String?) {
    viewModelScope.launch {
      val durable = withContext(Dispatchers.IO) {
        runCatching { repository.updateProfilePhoto(photoUri) }.getOrNull()
      }
      pendingPhotoUri = durable
      val current = _uiState.value
      if (current is AppScreenState.Home) {
        _uiState.value = current.copy(
          userProfile = current.userProfile.copy(photoUri = durable)
        )
      }
      val app = getApplication<Application>()
      if (cloudSync.currentUserUid(app) != null) {
        withContext(Dispatchers.IO) {
          runCatching { cloudSync.syncFullLocalStateToCloud(app) }
        }
      }
    }
  }

  fun openDetailedReportFromHome() {
    val current = _uiState.value
    if (current is AppScreenState.Home) {
      _uiState.value = AppScreenState.Report(
        report = current.report,
        selectedDimensionIndex = current.report.lowestDimension.index,
        isProfileCompleted = repository.isProfileCompleted()
      )
    }
  }

  fun openSavedReport() {
    val currentScores = repository.loadCurrentScores() ?: return
    val previousScores = repository.loadPreviousScores()
    val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
    _uiState.value = AppScreenState.Report(
      report = report,
      selectedDimensionIndex = report.lowestDimension.index,
      isProfileCompleted = repository.isProfileCompleted()
    )
  }

  fun backFromNameInput() {
    if (repository.hasCompletedAssessment()) {
      openSavedReport()
    } else {
      _uiState.value = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
    }
  }

  fun backToNameInput() {
    _uiState.value = AppScreenState.NameInput(currentName = pendingName)
  }

  fun backToHomeFromReport() {
    if (repository.isProfileCompleted()) {
      val profile = repository.loadProfile()
      val currentScores = repository.loadCurrentScores()
      if (currentScores == null || currentScores.size < 6) {
        _uiState.value = AppScreenState.Questionnaire(currentStep = 0, scores = emptyMap())
        return
      }
      val previousScores = repository.loadPreviousScores()
      val report = LifeAnalysisEngine.generateReport(currentScores, previousScores)
      _uiState.value = AppScreenState.Home(userProfile = profile, report = report)
    }
  }

  private fun showLoadingTransition(quote: String, nextScreen: AppScreenState) {
    _uiState.value = AppScreenState.Loading(
      quote = quote,
      nextScreen = nextScreen
    )
  }

  fun onLoadingFinished() {
    val current = _uiState.value
    if (current is AppScreenState.Loading) {
      _uiState.value = current.nextScreen
    }
  }

  fun retakeAssessment() {
    _uiState.value = AppScreenState.Questionnaire(
      currentStep = 0,
      scores = emptyMap()
    )
  }
}
