package com.equilibrio.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.equilibrio.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

enum class GooglePrecheckDecision {
  SIGN_IN_DIRECTLY,
  REQUIRE_PASSWORD_LINK
}

enum class EmailSignUpCollisionDecision {
  PROCEED_CREATE,
  SUGGEST_LINK_WITH_GOOGLE,
  SUGGEST_SIGN_IN_WITH_PASSWORD
}

data class PendingGoogleLink(
  val email: String,
  val credential: AuthCredential
)

data class LinkedProvidersSummary(
  val email: String = "",
  val hasGoogle: Boolean = false,
  val hasPassword: Boolean = false
)

sealed interface GoogleSignInOutcome {
  data class Authenticated(
    val email: String,
    val linkedExistingAccount: Boolean = false
  ) : GoogleSignInOutcome

  data class NeedsPasswordToLinkGoogle(
    val email: String,
    val credential: AuthCredential
  ) : GoogleSignInOutcome

  data class Cancelled(val reason: String? = null) : GoogleSignInOutcome
  data class Error(val message: String) : GoogleSignInOutcome
}

sealed interface EmailAuthOutcome {
  data class Authenticated(
    val email: String,
    val linkedGoogleCredential: Boolean = false
  ) : EmailAuthOutcome

  data class SuggestLinkWithGoogle(
    val email: String,
    val message: String
  ) : EmailAuthOutcome

  data class Error(val message: String) : EmailAuthOutcome
}

object AccountAuthCoordinator {
  private const val TAG = "AccountAuthCoordinator"

  fun normalizeEmail(email: String?): String =
    email.orEmpty().trim().lowercase(Locale.US)

  fun areSameAccountEmail(first: String?, second: String?): Boolean {
    val a = normalizeEmail(first)
    val b = normalizeEmail(second)
    return a.isNotEmpty() && a == b
  }

  fun decideGoogleSignInPrecheck(signInMethods: List<String>): GooglePrecheckDecision {
    val normalized = signInMethods.map { it.lowercase(Locale.US) }
    val hasPassword = EmailAuthProvider.PROVIDER_ID in normalized
    val hasGoogle = GoogleAuthProvider.PROVIDER_ID in normalized
    return if (hasPassword && !hasGoogle) {
      GooglePrecheckDecision.REQUIRE_PASSWORD_LINK
    } else {
      GooglePrecheckDecision.SIGN_IN_DIRECTLY
    }
  }

  fun decideEmailSignUpCollision(signInMethods: List<String>): EmailSignUpCollisionDecision {
    val normalized = signInMethods.map { it.lowercase(Locale.US) }
    val hasGoogle = GoogleAuthProvider.PROVIDER_ID in normalized
    val hasPassword = EmailAuthProvider.PROVIDER_ID in normalized
    return when {
      hasGoogle && !hasPassword -> EmailSignUpCollisionDecision.SUGGEST_LINK_WITH_GOOGLE
      hasPassword -> EmailSignUpCollisionDecision.SUGGEST_SIGN_IN_WITH_PASSWORD
      else -> EmailSignUpCollisionDecision.PROCEED_CREATE
    }
  }

  fun summarizeLinkedProviders(context: Context): LinkedProvidersSummary {
    if (!isFirebaseReady(context)) return LinkedProvidersSummary()
    val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
      ?: return LinkedProvidersSummary()
    val providers = user.providerData.map { it.providerId.lowercase(Locale.US) }.toSet()
    return LinkedProvidersSummary(
      email = user.email.orEmpty(),
      hasGoogle = GoogleAuthProvider.PROVIDER_ID in providers,
      hasPassword = EmailAuthProvider.PROVIDER_ID in providers
    )
  }

  private fun isFirebaseReady(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }
      .getOrDefault(false)
  }

  @Suppress("DEPRECATION")
  private suspend fun fetchSignInMethodsSafe(auth: FirebaseAuth, email: String): List<String> {
    return runCatching {
      auth.fetchSignInMethodsForEmail(email).await().signInMethods.orEmpty()
    }.getOrDefault(emptyList())
  }

  internal fun isValidWebClientId(clientId: String?): Boolean {
    val trimmed = clientId?.trim().orEmpty()
    return trimmed.isNotEmpty() &&
      trimmed.endsWith(".apps.googleusercontent.com", ignoreCase = true) &&
      !trimmed.contains("remixed", ignoreCase = true)
  }

  internal fun parseGoogleIdTokenCredential(credential: Credential): GoogleIdTokenCredential? {
    return if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      GoogleIdTokenCredential.createFrom(credential.data)
    } else {
      null
    }
  }

  internal fun mapCredentialExceptionMessage(exception: GetCredentialException): String {
    return when (exception) {
      is NoCredentialException ->
        "No se encontró ninguna cuenta de Google disponible o la firma de esta APK no coincide con Firebase. Verifica que tengas una sesión de Google en el dispositivo."
      is GetCredentialProviderConfigurationException ->
        "Falta configurar el proveedor de credenciales de Google en este dispositivo o en Firebase (SHA-1 / Play Services)."
      is GetCredentialUnsupportedException ->
        "Este dispositivo no es compatible con el selector de cuentas de Google (Credential Manager)."
      is GetCredentialInterruptedException ->
        "La verificación con Google se interrumpió. Inténtalo de nuevo."
      else ->
        exception.localizedMessage?.takeIf { it.isNotBlank() }
          ?: "No se pudo abrir el selector de cuentas de Google."
    }
  }

  private suspend fun requestGoogleIdCredential(
    activity: Activity,
    credentialManager: CredentialManager
  ): GoogleIdTokenCredential? {
    val clientId = activity.getString(R.string.default_web_client_id).trim()
    if (!isValidWebClientId(clientId)) {
      throw IllegalStateException(
        "Falta configurar el ID de cliente web OAuth (default_web_client_id) para Google Sign-In."
      )
    }
    val result = try {
      val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
      credentialManager.getCredential(activity, request)
    } catch (e: NoCredentialException) {
      Log.w(TAG, "GetSignInWithGoogleOption returned NoCredentialException; trying GetGoogleIdOption", e)
      val googleIdOption = GetGoogleIdOption.Builder()
        .setServerClientId(clientId)
        .setFilterByAuthorizedAccounts(false)
        .setAutoSelectEnabled(false)
        .build()
      val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
      credentialManager.getCredential(activity, fallbackRequest)
    }
    return parseGoogleIdTokenCredential(result.credential)
  }

  private suspend fun linkCredentialSafely(
    user: FirebaseUser,
    credential: AuthCredential
  ): Boolean {
    return try {
      user.linkWithCredential(credential).await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseAuthException) {
      when (e.errorCode) {
        "ERROR_PROVIDER_ALREADY_LINKED" -> false
        "ERROR_CREDENTIAL_ALREADY_IN_USE" -> false
        else -> throw e
      }
    }
  }

  suspend fun signInWithGoogle(
    activity: Activity,
    credentialManager: CredentialManager
  ): GoogleSignInOutcome {
    if (!isFirebaseReady(activity)) {
      return GoogleSignInOutcome.Error("Firebase no está inicializado en este dispositivo.")
    }
    return try {
      val idCred = requestGoogleIdCredential(activity, credentialManager)
        ?: return GoogleSignInOutcome.Error("Tipo de credencial de Google inesperado.")
      val email = idCred.id.trim()
      val googleCredential = GoogleAuthProvider.getCredential(idCred.idToken, null)
      val auth = FirebaseAuth.getInstance()

      val existingMethods = if (email.isNotBlank()) {
        fetchSignInMethodsSafe(auth, email)
      } else {
        emptyList()
      }
      if (decideGoogleSignInPrecheck(existingMethods) == GooglePrecheckDecision.REQUIRE_PASSWORD_LINK) {
        return GoogleSignInOutcome.NeedsPasswordToLinkGoogle(
          email = email,
          credential = googleCredential
        )
      }

      val authResult = auth.signInWithCredential(googleCredential).await()
      val signedEmail = authResult.user?.email?.takeIf { it.isNotBlank() } ?: email
      GoogleSignInOutcome.Authenticated(email = signedEmail)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled", e)
      GoogleSignInOutcome.Cancelled()
    } catch (e: GoogleIdTokenParsingException) {
      Log.e(TAG, "Google ID token parsing failed", e)
      GoogleSignInOutcome.Error("La respuesta de Google no contenía un token válido.")
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager error (${e::class.java.simpleName}): ${e.message}", e)
      GoogleSignInOutcome.Error(mapCredentialExceptionMessage(e))
    } catch (e: FirebaseAuthUserCollisionException) {
      val email = e.email.orEmpty()
      val cred = e.updatedCredential
      if (cred != null && email.isNotBlank()) {
        GoogleSignInOutcome.NeedsPasswordToLinkGoogle(email = email, credential = cred)
      } else {
        GoogleSignInOutcome.Error(
          "Ya existe una cuenta registrada con este correo. Inicia sesión con correo y contraseña para vincular Google."
        )
      }
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In failed (${e::class.java.simpleName})", e)
      GoogleSignInOutcome.Error(mapFirebaseAuthError(e))
    }
  }

  suspend fun authenticateWithEmailAndMaybeLink(
    context: Context,
    isSignUp: Boolean,
    emailInput: String,
    password: String,
    pendingGoogleLink: PendingGoogleLink? = null
  ): EmailAuthOutcome {
    if (!isFirebaseReady(context)) {
      return EmailAuthOutcome.Error("Firebase no está inicializado en este dispositivo.")
    }
    val email = emailInput.trim()
    val auth = FirebaseAuth.getInstance()

    return try {
      if (isSignUp) {
        val methods = fetchSignInMethodsSafe(auth, email)
        when (decideEmailSignUpCollision(methods)) {
          EmailSignUpCollisionDecision.SUGGEST_LINK_WITH_GOOGLE -> {
            return EmailAuthOutcome.SuggestLinkWithGoogle(
              email = email,
              message = "Ya existe una cuenta con este correo usando Google. Continúa con Google para vincular esta contraseña a tu misma cuenta."
            )
          }
          EmailSignUpCollisionDecision.SUGGEST_SIGN_IN_WITH_PASSWORD -> {
            return EmailAuthOutcome.Error(
              "Ya existe una cuenta con este correo. Cambia a «Iniciar sesión»."
            )
          }
          EmailSignUpCollisionDecision.PROCEED_CREATE -> Unit
        }

        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user
        var linked = false
        if (user != null && pendingGoogleLink != null && areSameAccountEmail(pendingGoogleLink.email, email)) {
          linked = linkCredentialSafely(user, pendingGoogleLink.credential)
        }
        EmailAuthOutcome.Authenticated(
          email = user?.email ?: email,
          linkedGoogleCredential = linked
        )
      } else {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user
        var linked = false
        if (user != null && pendingGoogleLink != null && areSameAccountEmail(pendingGoogleLink.email, email)) {
          linked = linkCredentialSafely(user, pendingGoogleLink.credential)
        }
        EmailAuthOutcome.Authenticated(
          email = user?.email ?: email,
          linkedGoogleCredential = linked
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseAuthException) {
      val code = e.errorCode
      if (isSignUp && code == "ERROR_EMAIL_ALREADY_IN_USE") {
        // Si ya tenemos una credencial pendiente de Google para este mismo correo, probar inicio + vínculo
        if (pendingGoogleLink != null && areSameAccountEmail(pendingGoogleLink.email, email)) {
          val signInAttempt = runCatching {
            val res = auth.signInWithEmailAndPassword(email, password).await()
            res.user?.let { linkCredentialSafely(it, pendingGoogleLink.credential) } ?: false
          }.onFailure { err ->
            if (err is CancellationException) throw err
          }
          if (signInAttempt.isSuccess) {
            return EmailAuthOutcome.Authenticated(
              email = email,
              linkedGoogleCredential = signInAttempt.getOrDefault(false)
            )
          }
        }
        return EmailAuthOutcome.SuggestLinkWithGoogle(
          email = email,
          message = "Este correo ya está en uso. Si antes entraste con Google, pulsa «Continuar con Google y vincular contraseña» para usar la misma cuenta y conservar tus datos."
        )
      }

      if (!isSignUp && (code == "ERROR_INVALID_CREDENTIAL" || code == "ERROR_USER_NOT_FOUND")) {
        val methods = fetchSignInMethodsSafe(auth, email)
        if (decideEmailSignUpCollision(methods) == EmailSignUpCollisionDecision.SUGGEST_LINK_WITH_GOOGLE) {
          return EmailAuthOutcome.SuggestLinkWithGoogle(
            email = email,
            message = "Esta cuenta se creó con Google y aún no tiene contraseña. Pulsa «Continuar con Google y vincular contraseña» para añadirla a tu misma cuenta."
          )
        }
      }

      EmailAuthOutcome.Error(mapFirebaseAuthError(e))
    } catch (e: Exception) {
      EmailAuthOutcome.Error(mapFirebaseAuthError(e))
    }
  }

  suspend fun signInWithGoogleAndLinkPassword(
    activity: Activity,
    credentialManager: CredentialManager,
    emailInput: String,
    password: String
  ): EmailAuthOutcome {
    if (!isFirebaseReady(activity)) {
      return EmailAuthOutcome.Error("Firebase no está inicializado en este dispositivo.")
    }
    if (password.length < 6) {
      return EmailAuthOutcome.Error("Escribe una contraseña de al menos 6 caracteres para vincularla.")
    }
    return try {
      val idCred = requestGoogleIdCredential(activity, credentialManager)
        ?: return EmailAuthOutcome.Error("No se obtuvo una credencial de Google válida.")
      val googleEmail = idCred.id.trim()
      if (!areSameAccountEmail(googleEmail, emailInput)) {
        return EmailAuthOutcome.Error(
          "Elegiste $googleEmail en Google, que no coincide con ${emailInput.trim()}. Usa exactamente el mismo correo para mantener una sola cuenta."
        )
      }
      val auth = FirebaseAuth.getInstance()
      val googleCred = GoogleAuthProvider.getCredential(idCred.idToken, null)
      val authResult = auth.signInWithCredential(googleCred).await()
      val user = authResult.user
        ?: return EmailAuthOutcome.Error("No se pudo iniciar sesión con Google.")
      val emailCred = EmailAuthProvider.getCredential(googleEmail, password)
      val linked = linkCredentialSafely(user, emailCred)
      EmailAuthOutcome.Authenticated(
        email = user.email ?: googleEmail,
        linkedGoogleCredential = linked
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      EmailAuthOutcome.Error("Inicio con Google cancelado.")
    } catch (e: GoogleIdTokenParsingException) {
      EmailAuthOutcome.Error("La respuesta de Google no contenía un token válido.")
    } catch (e: GetCredentialException) {
      EmailAuthOutcome.Error(mapCredentialExceptionMessage(e))
    } catch (e: Exception) {
      EmailAuthOutcome.Error(mapFirebaseAuthError(e))
    }
  }

  suspend fun linkGoogleToCurrentUser(
    activity: Activity,
    credentialManager: CredentialManager
  ): Result<String> {
    if (!isFirebaseReady(activity)) {
      return Result.failure(IllegalStateException("Firebase no está inicializado"))
    }
    val user = FirebaseAuth.getInstance().currentUser
      ?: return Result.failure(IllegalStateException("Inicia sesión primero"))
    return try {
      val idCred = requestGoogleIdCredential(activity, credentialManager)
        ?: return Result.failure(IllegalStateException("Credencial de Google no válida"))
      val googleEmail = idCred.id.trim()
      val accountEmail = user.email.orEmpty()
      if (accountEmail.isNotBlank() && !areSameAccountEmail(accountEmail, googleEmail)) {
        return Result.failure(
          IllegalStateException("El correo de Google ($googleEmail) debe coincidir con $accountEmail.")
        )
      }
      val googleCred = GoogleAuthProvider.getCredential(idCred.idToken, null)
      linkCredentialSafely(user, googleCred)
      Result.success("Cuenta de Google vinculada a $googleEmail")
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Result.failure(IllegalStateException("Operación cancelada"))
    } catch (e: GoogleIdTokenParsingException) {
      Result.failure(IllegalStateException("La respuesta de Google no contenía un token válido."))
    } catch (e: GetCredentialException) {
      Result.failure(IllegalStateException(mapCredentialExceptionMessage(e)))
    } catch (e: Exception) {
      Result.failure(IllegalStateException(mapFirebaseAuthError(e)))
    }
  }

  suspend fun linkPasswordToCurrentUser(
    context: Context,
    password: String
  ): Result<String> {
    if (!isFirebaseReady(context)) {
      return Result.failure(IllegalStateException("Firebase no está inicializado"))
    }
    if (password.length < 6) {
      return Result.failure(IllegalStateException("La contraseña debe tener al menos 6 caracteres."))
    }
    val user = FirebaseAuth.getInstance().currentUser
      ?: return Result.failure(IllegalStateException("Inicia sesión primero"))
    val email = user.email?.trim().orEmpty()
    if (email.isBlank()) {
      return Result.failure(IllegalStateException("Tu cuenta actual no tiene un correo electrónico asociado."))
    }
    return try {
      val emailCred = EmailAuthProvider.getCredential(email, password)
      linkCredentialSafely(user, emailCred)
      Result.success("Contraseña vinculada a $email. Ya puedes entrar con Google o correo.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(IllegalStateException(mapFirebaseAuthError(e)))
    }
  }

  fun mapFirebaseAuthError(exception: Exception): String {
    val code = (exception as? FirebaseAuthException)?.errorCode.orEmpty()
    return when (code) {
      "ERROR_INVALID_EMAIL" -> "El formato del correo electrónico no es válido."
      "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
        "Correo o contraseña incorrectos. Verifica tus datos o usa «¿Olvidaste tu contraseña?»."
      "ERROR_USER_NOT_FOUND" ->
        "No encontramos una cuenta con ese correo. Puedes crear una desde la pestaña «Crear cuenta»."
      "ERROR_EMAIL_ALREADY_IN_USE" ->
        "Ya existe una cuenta registrada con este correo."
      "ERROR_CREDENTIAL_ALREADY_IN_USE" ->
        "Esta credencial ya está asociada a otra cuenta distinta."
      "ERROR_REQUIRES_RECENT_LOGIN" ->
        "Por seguridad, vuelve a iniciar sesión e inténtalo de nuevo."
      "ERROR_WEAK_PASSWORD" ->
        "La contraseña es muy débil. Usa al menos 6 caracteres."
      "ERROR_USER_DISABLED" ->
        "Esta cuenta ha sido deshabilitada."
      "ERROR_TOO_MANY_REQUESTS" ->
        "Demasiados intentos seguidos. Espera unos minutos e inténtalo de nuevo."
      "ERROR_OPERATION_NOT_ALLOWED" ->
        "El acceso con correo y contraseña aún no está habilitado en Firebase Authentication."
      else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "No se pudo completar la autenticación."
    }
  }
}
