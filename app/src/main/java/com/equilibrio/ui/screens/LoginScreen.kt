package com.equilibrio.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.equilibrio.data.AccountAuthCoordinator
import com.equilibrio.data.EmailAuthOutcome
import com.equilibrio.data.GoogleSignInOutcome
import com.equilibrio.data.PendingGoogleLink
import com.equilibrio.ui.components.EquilibrioRestorationSkeleton
import com.equilibrio.ui.components.StaggeredEntrance
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.GoogleBrandBlue
import com.equilibrio.ui.theme.GoogleBrandGreen
import com.equilibrio.ui.theme.GoogleBrandRed
import com.equilibrio.ui.theme.GoogleBrandYellow
import com.equilibrio.ui.theme.equilibrioColors
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Modos de la pantalla única de acceso: bienvenida, iniciar sesión y crear cuenta. */
enum class LoginFlowMode {
  Welcome,
  SignIn,
  SignUp
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

/**
 * Pantalla única de acceso (rediseñada desde cero):
 * - Bienvenida, iniciar sesión y crear cuenta viven en la MISMA pantalla.
 * - El fondo es una ola viva (Canvas) cuyos colores mutan suavemente según el
 *   modo, manteniendo la paleta de la app (salvia / cálido obsidiana-alabastro).
 * - Las transiciones entre modos usan springs (deslizamiento + escala + fade)
 *   y la ola nunca se detiene del todo: avanza despacio como un oleaje.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LoginScreen(
  onContinueWithGoogle: () -> Unit,
  onOpenEmailSignIn: () -> Unit = {},
  onRequiresPasswordLink: (email: String, credential: AuthCredential) -> Unit = { _, _ -> },
  onBack: (() -> Unit)? = null,
  onContinueWithoutAccount: (() -> Unit)? = null,
  onEmailAuthSuccess: (() -> Unit)? = null,
  isExternalLoading: Boolean = false,
  externalError: String? = null,
  initialMode: LoginFlowMode = LoginFlowMode.Welcome,
  initialEmail: String = "",
  initialPendingGoogleLink: PendingGoogleLink? = null,
  initialInfoMessage: String? = null,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val scope = rememberCoroutineScope()
  val animScale = rememberAnimatorDurationScale()

  var flowMode by remember { mutableStateOf(initialMode) }
  var email by remember { mutableStateOf(initialEmail) }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var infoMessage by remember { mutableStateOf(initialInfoMessage) }
  var offerGoogleLink by remember { mutableStateOf(false) }
  var pendingGoogleLink by remember { mutableStateOf(initialPendingGoogleLink) }

  val combinedLoading = isLoading || isExternalLoading
  val combinedError = errorMessage ?: externalError
  val isSignUp = flowMode == LoginFlowMode.SignUp

  val authSuccess: () -> Unit = { (onEmailAuthSuccess ?: onContinueWithGoogle)() }

  val backInteraction = rememberBounceInteractionSource()
  val discoverInteraction = rememberBounceInteractionSource()
  val googleInteraction = rememberBounceInteractionSource()
  val emailEntryInteraction = rememberBounceInteractionSource()
  val submitInteraction = rememberBounceInteractionSource()
  val optionsInteraction = rememberBounceInteractionSource()

  BackHandler(enabled = flowMode != LoginFlowMode.Welcome && !combinedLoading) {
    flowMode = LoginFlowMode.Welcome
  }

  // ---------- Acciones de autenticación (Google + correo, todo en esta pantalla) ----------
  val handleGoogleSignIn: () -> Unit = {
    if (!isLoading && !isExternalLoading) {
      isLoading = true
      errorMessage = null
      scope.launch {
        val activity = context.findActivity()
        if (activity == null) {
          isLoading = false
          errorMessage = "No se pudo obtener la ventana de la aplicación"
          return@launch
        }
        when (val outcome = AccountAuthCoordinator.signInWithGoogle(activity, credentialManager)) {
          is GoogleSignInOutcome.Authenticated -> {
            isLoading = false
            onContinueWithGoogle()
          }
          is GoogleSignInOutcome.NeedsPasswordToLinkGoogle -> {
            isLoading = false
            pendingGoogleLink = PendingGoogleLink(email = outcome.email, credential = outcome.credential)
            email = outcome.email
            infoMessage =
              "Este correo ya tiene una cuenta con contraseña. Ingrésala una vez para vincular tu acceso con Google a la misma cuenta y datos."
            errorMessage = null
            offerGoogleLink = false
            flowMode = LoginFlowMode.SignIn
          }
          is GoogleSignInOutcome.Cancelled -> {
            isLoading = false
          }
          is GoogleSignInOutcome.Error -> {
            isLoading = false
            errorMessage = outcome.message
          }
        }
      }
    }
  }

  val submitAuth: () -> Unit = {
    focusManager.clearFocus()
    val trimmedEmail = email.trim()
    when {
      trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
        errorMessage = "Ingresa un correo electrónico válido."
      }
      password.length < 6 -> {
        errorMessage = "La contraseña debe tener al menos 6 caracteres."
      }
      isSignUp && password != confirmPassword -> {
        errorMessage = "Las contraseñas no coinciden."
      }
      !runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false) -> {
        errorMessage = "Firebase no está inicializado en este dispositivo."
      }
      else -> {
        isLoading = true
        errorMessage = null
        infoMessage = null
        offerGoogleLink = false
        scope.launch {
          when (
            val outcome = AccountAuthCoordinator.authenticateWithEmailAndMaybeLink(
              context = context,
              isSignUp = isSignUp,
              emailInput = trimmedEmail,
              password = password,
              pendingGoogleLink = pendingGoogleLink
            )
          ) {
            is EmailAuthOutcome.Authenticated -> {
              isLoading = false
              authSuccess()
            }
            is EmailAuthOutcome.SuggestLinkWithGoogle -> {
              isLoading = false
              offerGoogleLink = true
              infoMessage = outcome.message
            }
            is EmailAuthOutcome.Error -> {
              isLoading = false
              errorMessage = outcome.message
            }
          }
        }
      }
    }
  }

  val linkWithGoogleNow: () -> Unit = {
    focusManager.clearFocus()
    val trimmedEmail = email.trim()
    val activity = context.findActivity()
    when {
      trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
        errorMessage = "Ingresa un correo electrónico válido."
      }
      password.length < 6 -> {
        errorMessage = "Escribe una contraseña de al menos 6 caracteres para vincularla a tu cuenta de Google."
      }
      activity == null -> {
        errorMessage = "No se pudo abrir el selector de Google en esta pantalla."
      }
      else -> {
        isLoading = true
        errorMessage = null
        scope.launch {
          when (
            val outcome = AccountAuthCoordinator.signInWithGoogleAndLinkPassword(
              activity = activity,
              credentialManager = credentialManager,
              emailInput = trimmedEmail,
              password = password
            )
          ) {
            is EmailAuthOutcome.Authenticated -> {
              isLoading = false
              authSuccess()
            }
            is EmailAuthOutcome.SuggestLinkWithGoogle -> {
              isLoading = false
              infoMessage = outcome.message
            }
            is EmailAuthOutcome.Error -> {
              isLoading = false
              errorMessage = outcome.message
            }
          }
        }
      }
    }
  }

  val sendPasswordReset: () -> Unit = {
    focusManager.clearFocus()
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
      errorMessage = "Escribe primero tu correo electrónico para enviarte el enlace de recuperación."
    } else if (!runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false)) {
      errorMessage = "Firebase no está inicializado en este dispositivo."
    } else {
      isLoading = true
      errorMessage = null
      infoMessage = null
      scope.launch {
        try {
          FirebaseAuth.getInstance().sendPasswordResetEmail(trimmedEmail).await()
          isLoading = false
          infoMessage = "Te enviamos un correo para restablecer tu contraseña a $trimmedEmail."
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          isLoading = false
          errorMessage = AccountAuthCoordinator.mapFirebaseAuthError(e)
        }
      }
    }
  }

  val goToMode: (LoginFlowMode) -> Unit = { target ->
    if (!combinedLoading && flowMode != target) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      errorMessage = null
      if (target == LoginFlowMode.SignIn || target == LoginFlowMode.SignUp) {
        infoMessage = initialInfoMessage?.takeIf { pendingGoogleLink != null }
        offerGoogleLink = false
      }
      flowMode = target
    }
  }

  // ---------- Fondo vivo: ola + manchas suaves que mutan con el modo ----------
  val bgTarget = when (flowMode) {
    LoginFlowMode.Welcome -> eqColors.loginCanvas
    LoginFlowMode.SignIn -> lerp(eqColors.loginCanvas, eqColors.accentPrimary, 0.12f)
    LoginFlowMode.SignUp -> lerp(eqColors.loginCanvas, eqColors.secondaryContainer, 0.65f)
  }
  val bgAnimated by animateColorAsState(
    targetValue = bgTarget,
    animationSpec = equilibrioTween(900, animScale),
    label = "login_bg_mode"
  )
  val waveBackTarget = when (flowMode) {
    LoginFlowMode.Welcome -> eqColors.accentPrimary.copy(alpha = 0.14f)
    LoginFlowMode.SignIn -> eqColors.accentPrimary.copy(alpha = 0.22f)
    LoginFlowMode.SignUp -> eqColors.secondaryAccent.copy(alpha = 0.26f)
  }
  val waveBack by animateColorAsState(
    targetValue = waveBackTarget,
    animationSpec = equilibrioTween(900, animScale),
    label = "login_wave_back"
  )
  val waveFrontTarget = when (flowMode) {
    LoginFlowMode.Welcome -> eqColors.secondaryContainer.copy(alpha = 0.55f)
    LoginFlowMode.SignIn -> eqColors.secondaryContainer.copy(alpha = 0.75f)
    LoginFlowMode.SignUp -> eqColors.accentPrimary.copy(alpha = 0.16f)
  }
  val waveFront by animateColorAsState(
    targetValue = waveFrontTarget,
    animationSpec = equilibrioTween(900, animScale),
    label = "login_wave_front"
  )
  val blobTarget = when (flowMode) {
    LoginFlowMode.Welcome -> eqColors.accentPrimary.copy(alpha = 0.16f)
    LoginFlowMode.SignIn -> eqColors.accentPrimary.copy(alpha = 0.24f)
    LoginFlowMode.SignUp -> eqColors.secondaryAccent.copy(alpha = 0.24f)
  }
  val blobColor by animateColorAsState(
    targetValue = blobTarget,
    animationSpec = equilibrioTween(900, animScale),
    label = "login_blob"
  )

  val wavePhase1 = remember { Animatable(0f) }
  val wavePhase2 = remember { Animatable(2.1f) }
  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      wavePhase1.snapTo(0f)
      wavePhase2.snapTo(2.1f)
    } else {
      launch {
        while (true) {
          wavePhase1.animateTo(2f * PI.toFloat(), tween(14000, easing = LinearEasing))
          wavePhase1.snapTo(0f)
        }
      }
      while (true) {
        wavePhase2.animateTo(2f * PI.toFloat(), tween(19000, easing = LinearEasing))
        wavePhase2.snapTo(0f)
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .testTag("login_screen")
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val viewportHeight = maxHeight
      val phase1 = wavePhase1.value
      val phase2 = wavePhase2.value

      // Ola de fondo (fondo animado por modo + dos oleajes + halos)
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = bgAnimated)

        fun wavePath(baseY: Float, amplitude: Float, phase: Float, cycles: Float): Path {
          val path = Path()
          path.moveTo(0f, size.height)
          var x = 0f
          while (x <= size.width) {
            val fraction = x / size.width.coerceAtLeast(1f)
            val y = baseY +
              sin(fraction * 2f * PI.toFloat() * cycles + phase) * amplitude +
              cos(fraction * 2f * PI.toFloat() * cycles * 0.5f + phase * 1.3f) * amplitude * 0.4f
            path.lineTo(x, y)
            x += 10f
          }
          path.lineTo(size.width, size.height)
          path.close()
          return path
        }

        val blobRadius = size.minDimension * 0.55f
        val blob1Center = Offset(
          size.width * 0.86f,
          size.height * 0.16f + sin(phase1 * 0.7f) * 22f
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(blobColor, Color.Transparent),
            center = blob1Center,
            radius = blobRadius
          ),
          radius = blobRadius,
          center = blob1Center
        )
        val blob2Center = Offset(
          size.width * 0.08f,
          size.height * 0.52f + cos(phase2 * 0.6f) * 26f
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(blobColor.copy(alpha = blobColor.alpha * 0.6f), Color.Transparent),
            center = blob2Center,
            radius = blobRadius * 0.8f
          ),
          radius = blobRadius * 0.8f,
          center = blob2Center
        )

        drawPath(
          path = wavePath(size.height * 0.68f, 24.dp.toPx(), phase1, 1.6f),
          color = waveBack
        )
        drawPath(
          path = wavePath(size.height * 0.79f, 17.dp.toPx(), phase2, 2.2f),
          color = waveFront
        )
      }

      // Cabecera fija: atrás (según modo) + marca
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (flowMode != LoginFlowMode.Welcome || onBack != null) {
            Surface(
              onClick = {
                if (!combinedLoading) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  if (flowMode != LoginFlowMode.Welcome) {
                    flowMode = LoginFlowMode.Welcome
                  } else {
                    onBack?.invoke()
                  }
                }
              },
              interactionSource = backInteraction,
              shape = CircleShape,
              color = eqColors.surfaceCard,
              border = androidx.compose.foundation.BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier
                .padding(end = 12.dp)
                .size(48.dp)
                .bouncyScale(backInteraction, scaleDown = 0.92f)
                .testTag("btn_login_back")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Volver",
                  tint = eqColors.loginInk,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
          Text(
            text = "Equilibrio",
            fontFamily = EditorialSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            letterSpacing = (-0.4).sp,
            color = eqColors.loginInk,
            modifier = Modifier.testTag("login_brand_title")
          )
        }

        if (flowMode != LoginFlowMode.Welcome) {
          Text(
            text = if (isSignUp) "Crear cuenta" else "Iniciar sesión",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.loginMuted
          )
        }
      }

      // Panel inferior que cambia de modo con transición direccional
      Box(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.BottomCenter
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp)
            .heightIn(max = viewportHeight * 0.82f)
            .verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          AnimatedContent(
            targetState = flowMode,
            transitionSpec = {
              val signInToSignUp = initialState == LoginFlowMode.SignIn && targetState == LoginFlowMode.SignUp
              val signUpToSignIn = initialState == LoginFlowMode.SignUp && targetState == LoginFlowMode.SignIn
              val toWelcome = targetState == LoginFlowMode.Welcome
              val slideSpec = equilibrioSpring<IntOffset>(animScale, dampingRatio = 0.85f, stiffness = 380f)
              val enter = when {
                signInToSignUp -> slideInHorizontally(slideSpec) { it / 3 } +
                  fadeIn(equilibrioTween(220, animScale)) +
                  scaleIn(initialScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 400f))
                signUpToSignIn -> slideInHorizontally(slideSpec) { -it / 3 } +
                  fadeIn(equilibrioTween(220, animScale)) +
                  scaleIn(initialScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 400f))
                toWelcome -> slideInVertically(slideSpec) { it / 4 } +
                  fadeIn(equilibrioTween(220, animScale)) +
                  scaleIn(initialScale = 0.96f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 400f))
                else -> slideInVertically(slideSpec) { it / 4 } +
                  fadeIn(equilibrioTween(220, animScale)) +
                  scaleIn(initialScale = 0.96f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 400f))
              }
              val exit = when {
                signInToSignUp -> slideOutHorizontally(slideSpec) { -it / 3 } +
                  fadeOut(equilibrioTween(160, animScale)) +
                  scaleOut(targetScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.85f, stiffness = 420f))
                signUpToSignIn -> slideOutHorizontally(slideSpec) { it / 3 } +
                  fadeOut(equilibrioTween(160, animScale)) +
                  scaleOut(targetScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.85f, stiffness = 420f))
                toWelcome -> slideOutVertically(slideSpec) { -it / 5 } +
                  fadeOut(equilibrioTween(160, animScale)) +
                  scaleOut(targetScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.85f, stiffness = 420f))
                else -> slideOutVertically(slideSpec) { -it / 5 } +
                  fadeOut(equilibrioTween(160, animScale)) +
                  scaleOut(targetScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.85f, stiffness = 420f))
              }
              (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "login_flow_mode"
          ) { activeMode ->
            when (activeMode) {
              LoginFlowMode.Welcome -> {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  StaggeredEntrance(index = 0) {
                    Text(
                      text = if (onBack != null) "Guarda tu progreso\nen la nube" else "Tu día,\nen equilibrio",
                      fontFamily = EditorialSerif,
                      fontWeight = FontWeight.Bold,
                      fontSize = 34.sp,
                      lineHeight = 40.sp,
                      letterSpacing = (-0.5).sp,
                      textAlign = TextAlign.Center,
                      color = eqColors.loginInk,
                      modifier = Modifier.testTag("login_slogan")
                    )
                  }

                  StaggeredEntrance(index = 1) {
                    Text(
                      text = if (onBack != null) {
                        "Tu progreso se guarda en la nube y podrás recuperarlo en cualquier dispositivo."
                      } else {
                        "Un paso cada día para cuidar tu equilibrio, a tu ritmo."
                      },
                      style = MaterialTheme.typography.bodyMedium,
                      color = eqColors.loginMuted,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.padding(top = 10.dp, start = 12.dp, end = 12.dp)
                    )
                  }

                  Spacer(modifier = Modifier.height(26.dp))

                  StaggeredEntrance(index = 2) {
                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                      if (onBack == null && onContinueWithoutAccount != null) {
                        Button(
                          onClick = {
                            if (!combinedLoading) {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              onContinueWithoutAccount()
                            }
                          },
                          enabled = !combinedLoading,
                          interactionSource = discoverInteraction,
                          shape = RoundedCornerShape(24.dp),
                          colors = ButtonDefaults.buttonColors(
                            containerColor = eqColors.accentPrimary,
                            contentColor = eqColors.onAccentPrimary,
                            disabledContainerColor = eqColors.surfaceVariant,
                            disabledContentColor = eqColors.textTertiary
                          ),
                          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                          contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                          modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .minimumInteractiveComponentSize()
                            .bouncyScale(discoverInteraction, scaleDown = 0.96f)
                            .testTag("login_discover_button")
                        ) {
                          Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                          )
                          Spacer(modifier = Modifier.width(10.dp))
                          Text(
                            text = "Descubrir mi equilibrio",
                            style = MaterialTheme.typography.titleMedium.copy(
                              fontWeight = FontWeight.SemiBold,
                              letterSpacing = 0.1.sp
                            )
                          )
                        }
                      }

                      Button(
                        onClick = {
                          if (!combinedLoading) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            handleGoogleSignIn()
                          }
                        },
                        enabled = !combinedLoading,
                        interactionSource = googleInteraction,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = eqColors.loginInk,
                          contentColor = eqColors.loginOnInk,
                          disabledContainerColor = eqColors.surfaceVariant,
                          disabledContentColor = eqColors.textTertiary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(56.dp)
                          .minimumInteractiveComponentSize()
                          .bouncyScale(googleInteraction, scaleDown = 0.96f)
                          .testTag("login_google_button")
                      ) {
                        if (combinedLoading) {
                          CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp
                          )
                          Spacer(modifier = Modifier.width(12.dp))
                          Text(
                            text = if (isExternalLoading) "Restaurando tu cuenta..." else "Conectando...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                          )
                        } else {
                          GoogleGMark(modifier = Modifier.size(19.dp))
                          Spacer(modifier = Modifier.width(12.dp))
                          Text(
                            text = "Continuar con Google",
                            style = MaterialTheme.typography.titleMedium.copy(
                              fontWeight = FontWeight.SemiBold,
                              letterSpacing = 0.1.sp
                            )
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                          )
                        }
                      }

                      Button(
                        onClick = { goToMode(LoginFlowMode.SignIn) },
                        enabled = !combinedLoading,
                        interactionSource = emailEntryInteraction,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = eqColors.surfaceCard,
                          contentColor = eqColors.textPrimary,
                          disabledContainerColor = eqColors.surfaceVariant,
                          disabledContentColor = eqColors.textTertiary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(56.dp)
                          .minimumInteractiveComponentSize()
                          .bouncyScale(emailEntryInteraction, scaleDown = 0.96f)
                          .testTag("login_email_button")
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.Email,
                          contentDescription = null,
                          tint = eqColors.accentText,
                          modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                          text = "Continuar con correo",
                          style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp
                          )
                        )
                      }
                    }
                  }

                  AnimatedVisibility(visible = isExternalLoading) {
                    EquilibrioRestorationSkeleton(modifier = Modifier.padding(top = 12.dp))
                  }

                  AnimatedVisibility(
                    visible = combinedError != null,
                    enter = fadeIn(equilibrioTween(200, animScale)) + expandVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 380f)),
                    exit = fadeOut(equilibrioTween(150, animScale)) + shrinkVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f))
                  ) {
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.errorContainer,
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("login_error_banner")
                    ) {
                      Text(
                        text = combinedError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                      )
                    }
                  }

                  Spacer(modifier = Modifier.height(14.dp))

                  StaggeredEntrance(index = 3) {
                    Row(
                      horizontalArrangement = Arrangement.Center,
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.testTag("login_toggle_sign_in")
                    ) {
                      Text(
                        text = "¿Ya tienes cuenta?",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = eqColors.loginMuted
                      )
                      TextButton(
                        onClick = { goToMode(LoginFlowMode.SignIn) },
                        enabled = !combinedLoading,
                        modifier = Modifier.minimumInteractiveComponentSize()
                      ) {
                        Text(
                          text = "Inicia sesión",
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          color = eqColors.loginInk
                        )
                      }
                      Text(
                        text = "·",
                        style = MaterialTheme.typography.labelMedium,
                        color = eqColors.loginMuted
                      )
                      TextButton(
                        onClick = { goToMode(LoginFlowMode.SignUp) },
                        enabled = !combinedLoading,
                        modifier = Modifier.minimumInteractiveComponentSize()
                      ) {
                        Text(
                          text = "Crear cuenta",
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          color = eqColors.loginInk
                        )
                      }
                    }
                  }
                }
              }

              LoginFlowMode.SignIn, LoginFlowMode.SignUp -> {
                val activeIsSignUp = activeMode == LoginFlowMode.SignUp
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text(
                    text = if (activeIsSignUp) "Crea tu cuenta\ncon correo" else "Inicia sesión\ncon tu correo",
                    fontFamily = EditorialSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center,
                    color = eqColors.loginInk
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = if (activeIsSignUp) {
                      "Guarda tu progreso en la nube para no perderlo."
                    } else {
                      "Recupera tu progreso y hábitos guardados."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = eqColors.loginMuted,
                    textAlign = TextAlign.Center
                  )

                  Spacer(modifier = Modifier.height(18.dp))

                  // Selector de modo dentro de la misma pantalla
                  Surface(
                    shape = CircleShape,
                    color = eqColors.surfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      LoginModePill(
                        label = "Iniciar sesión",
                        selected = activeMode == LoginFlowMode.SignIn,
                        enabled = !combinedLoading,
                        onClick = { goToMode(LoginFlowMode.SignIn) },
                        modifier = Modifier
                          .weight(1f)
                          .testTag("tab_email_sign_in")
                      )
                      LoginModePill(
                        label = "Crear cuenta",
                        selected = activeMode == LoginFlowMode.SignUp,
                        enabled = !combinedLoading,
                        onClick = { goToMode(LoginFlowMode.SignUp) },
                        modifier = Modifier
                          .weight(1f)
                          .testTag("tab_email_sign_up")
                      )
                    }
                  }

                  Spacer(modifier = Modifier.height(16.dp))

                  Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = eqColors.surfaceCard,
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, eqColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                      verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                      OutlinedTextField(
                        value = email,
                        onValueChange = {
                          email = it
                          errorMessage = null
                        },
                        label = { Text("Correo electrónico") },
                        placeholder = { Text("tucorreo@ejemplo.com") },
                        leadingIcon = {
                          Icon(
                            imageVector = Icons.Outlined.AlternateEmail,
                            contentDescription = null,
                            tint = eqColors.accentPrimary
                          )
                        },
                        enabled = !combinedLoading,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                          keyboardType = KeyboardType.Email,
                          imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = authFieldColors(),
                        modifier = Modifier
                          .fillMaxWidth()
                          .testTag("input_email_auth_address")
                      )

                      OutlinedTextField(
                        value = password,
                        onValueChange = {
                          password = it
                          errorMessage = null
                        },
                        label = { Text("Contraseña") },
                        placeholder = { Text("Mínimo 6 caracteres") },
                        leadingIcon = {
                          Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = eqColors.accentPrimary
                          )
                        },
                        trailingIcon = {
                          val visibilityInteraction = rememberBounceInteractionSource()
                          IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            interactionSource = visibilityInteraction,
                            modifier = Modifier
                              .minimumInteractiveComponentSize()
                              .bouncyScale(visibilityInteraction, scaleDown = 0.88f)
                          ) {
                            Icon(
                              imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                              contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                              tint = eqColors.textSecondary
                            )
                          }
                        },
                        enabled = !combinedLoading,
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                          keyboardType = KeyboardType.Password,
                          imeAction = if (activeIsSignUp) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                          onDone = {
                            if (!activeIsSignUp) submitAuth()
                          }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = authFieldColors(),
                        modifier = Modifier
                          .fillMaxWidth()
                          .testTag("input_email_auth_password")
                      )

                      AnimatedVisibility(
                        visible = activeIsSignUp,
                        enter = fadeIn(equilibrioTween(200, animScale)) +
                          expandVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 380f)),
                        exit = fadeOut(equilibrioTween(150, animScale)) +
                          shrinkVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f))
                      ) {
                        OutlinedTextField(
                          value = confirmPassword,
                          onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                          },
                          label = { Text("Confirmar contraseña") },
                          placeholder = { Text("Repite tu contraseña") },
                          leadingIcon = {
                            Icon(
                              imageVector = Icons.Outlined.Lock,
                              contentDescription = null,
                              tint = eqColors.accentPrimary
                            )
                          },
                          enabled = !combinedLoading,
                          singleLine = true,
                          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                          keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                          ),
                          keyboardActions = KeyboardActions(
                            onDone = { submitAuth() }
                          ),
                          shape = RoundedCornerShape(18.dp),
                          colors = authFieldColors(),
                          modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_email_auth_confirm_password")
                        )
                      }

                      if (!activeIsSignUp) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                          val forgotInteraction = rememberBounceInteractionSource()
                          TextButton(
                            onClick = sendPasswordReset,
                            enabled = !combinedLoading,
                            interactionSource = forgotInteraction,
                            modifier = Modifier
                              .align(Alignment.CenterEnd)
                              .minimumInteractiveComponentSize()
                              .bouncyScale(forgotInteraction, scaleDown = 0.96f)
                              .testTag("btn_forgot_password")
                          ) {
                            Text(
                              text = "¿Olvidaste tu contraseña?",
                              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                              color = eqColors.accentPrimary
                            )
                          }
                        }
                      }

                      AnimatedVisibility(
                        visible = combinedError != null,
                        enter = fadeIn(equilibrioTween(200, animScale)) +
                          expandVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 380f)),
                        exit = fadeOut(equilibrioTween(150, animScale)) +
                          shrinkVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f))
                      ) {
                        Surface(
                          shape = RoundedCornerShape(12.dp),
                          color = MaterialTheme.colorScheme.errorContainer,
                          modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_auth_error_banner")
                        ) {
                          Text(
                            text = combinedError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                          )
                        }
                      }

                      AnimatedVisibility(
                        visible = infoMessage != null,
                        enter = fadeIn(equilibrioTween(200, animScale)) +
                          expandVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 380f)),
                        exit = fadeOut(equilibrioTween(150, animScale)) +
                          shrinkVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f))
                      ) {
                        Surface(
                          shape = RoundedCornerShape(12.dp),
                          color = eqColors.successContainer,
                          modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_auth_info_banner")
                        ) {
                          Text(
                            text = infoMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = eqColors.successStrongText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                          )
                        }
                      }

                      AnimatedVisibility(
                        visible = offerGoogleLink,
                        enter = fadeIn(equilibrioTween(200, animScale)) +
                          expandVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 380f)) +
                          scaleIn(initialScale = 0.97f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 400f)),
                        exit = fadeOut(equilibrioTween(150, animScale)) +
                          shrinkVertically(equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f))
                      ) {
                        val linkInteraction = rememberBounceInteractionSource()
                        Button(
                          onClick = {
                            if (!combinedLoading) {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              linkWithGoogleNow()
                            }
                          },
                          enabled = !combinedLoading,
                          interactionSource = linkInteraction,
                          shape = RoundedCornerShape(24.dp),
                          colors = ButtonDefaults.buttonColors(
                            containerColor = eqColors.accentPrimary,
                            contentColor = eqColors.onAccentPrimary
                          ),
                          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                          modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .bouncyScale(linkInteraction, scaleDown = 0.96f)
                            .testTag("btn_link_google_with_password")
                        ) {
                          Text(
                            text = "Continuar con Google y vincular contraseña",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                          )
                        }
                      }

                      AnimatedVisibility(visible = isExternalLoading) {
                        EquilibrioRestorationSkeleton()
                      }

                      Button(
                        onClick = {
                          if (!combinedLoading) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            submitAuth()
                          }
                        },
                        enabled = !combinedLoading,
                        interactionSource = submitInteraction,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = eqColors.loginInk,
                          contentColor = eqColors.loginOnInk,
                          disabledContainerColor = eqColors.surfaceVariant,
                          disabledContentColor = eqColors.textTertiary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(54.dp)
                          .minimumInteractiveComponentSize()
                          .bouncyScale(submitInteraction, scaleDown = 0.96f)
                          .testTag("btn_email_auth_submit")
                      ) {
                        if (combinedLoading) {
                          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                          Spacer(modifier = Modifier.width(10.dp))
                          Text(
                            text = if (isExternalLoading) "Restaurando tu cuenta..." else "Conectando...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                          )
                        } else {
                          Text(
                            text = when {
                              pendingGoogleLink != null && !activeIsSignUp -> "Entrar y vincular Google"
                              !activeIsSignUp -> "Iniciar sesión"
                              else -> "Crear cuenta"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                          )
                        }
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(10.dp))

                  TextButton(
                    onClick = { goToMode(LoginFlowMode.Welcome) },
                    enabled = !combinedLoading,
                    interactionSource = optionsInteraction,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bouncyScale(optionsInteraction, scaleDown = 0.96f)
                  ) {
                    Text(
                      text = "Volver a opciones de acceso",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                      color = eqColors.loginMuted
                    )
                  }

                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.CloudSync,
                      contentDescription = null,
                      tint = eqColors.loginMuted,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Tu progreso y hábitos se respaldan de forma segura en la nube.",
                      style = MaterialTheme.typography.bodySmall,
                      color = eqColors.loginMuted
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          StaggeredEntrance(index = 4) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("login_legal_text")
            ) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = eqColors.loginMuted.copy(alpha = 0.8f),
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Al usar Equilibrio aceptas nuestros Términos y Política de Privacidad",
                style = MaterialTheme.typography.labelSmall.copy(
                  lineHeight = 15.sp,
                  fontWeight = FontWeight.Normal
                ),
                color = eqColors.loginMuted.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
        }
      }
    }
  }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedBorderColor = Color.Transparent,
  unfocusedBorderColor = Color.Transparent,
  disabledBorderColor = Color.Transparent,
  focusedContainerColor = MaterialTheme.equilibrioColors.surfaceElevated,
  unfocusedContainerColor = MaterialTheme.equilibrioColors.surfaceVariant,
  disabledContainerColor = MaterialTheme.equilibrioColors.surfaceVariant,
  focusedTextColor = MaterialTheme.equilibrioColors.textPrimary,
  unfocusedTextColor = MaterialTheme.equilibrioColors.textPrimary,
  disabledTextColor = MaterialTheme.equilibrioColors.textTertiary,
  focusedLabelColor = MaterialTheme.equilibrioColors.accentPrimary,
  unfocusedLabelColor = MaterialTheme.equilibrioColors.textSecondary,
  cursorColor = MaterialTheme.equilibrioColors.accentPrimary
)

@Composable
private fun LoginModePill(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  val bg by animateColorAsState(
    targetValue = if (selected) eqColors.surfaceCard else Color.Transparent,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "login_mode_pill_$label"
  )
  val selectedScale by animateColorAsState(
    targetValue = if (selected) eqColors.textPrimary else eqColors.textSecondary,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "login_mode_pill_text_$label"
  )

  Surface(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interaction,
    shape = CircleShape,
    color = bg,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .bouncyScale(interaction, scaleDown = 0.96f)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        ),
        color = selectedScale,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val diameter = size.minDimension
    val strokeWidth = diameter * 0.20f
    val arcInset = strokeWidth / 2f
    val arcSize = Size(diameter - strokeWidth, diameter - strokeWidth)
    val topLeft = Offset(arcInset, arcInset)
    val radius = diameter / 2f
    val center = Offset(radius, radius)

    drawArc(
      color = GoogleBrandRed,
      startAngle = -142f,
      sweepAngle = 97f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    drawArc(
      color = GoogleBrandYellow,
      startAngle = 140f,
      sweepAngle = 80f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    drawArc(
      color = GoogleBrandGreen,
      startAngle = 38f,
      sweepAngle = 104f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    drawArc(
      color = GoogleBrandBlue,
      startAngle = -4f,
      sweepAngle = 44f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    drawLine(
      color = GoogleBrandBlue,
      start = Offset(center.x, center.y),
      end = Offset(diameter - arcInset * 0.25f, center.y),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Butt
    )
  }
}
