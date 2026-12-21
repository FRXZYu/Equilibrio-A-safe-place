package com.equilibrio.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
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
import com.equilibrio.ui.components.AmbientLights
import com.equilibrio.ui.components.EquilibrioRestorationSkeleton
import com.equilibrio.ui.components.StaggeredEntrance
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.SageAccent
import com.equilibrio.ui.theme.SageAccentSoft
import com.equilibrio.ui.theme.GoogleBrandBlue
import com.equilibrio.ui.theme.GoogleBrandGreen
import com.equilibrio.ui.theme.GoogleBrandRed
import com.equilibrio.ui.theme.GoogleBrandYellow
import com.equilibrio.ui.theme.equilibrioColors
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Etapas de la pantalla única de acceso:
 * - [Welcome]: galaxia + «Empezar» y «Ya tengo una cuenta».
 * - [AccountOptions]: aparecen Continuar con Google / correo (la de Empezar desaparece).
 * - [RequiredAccount]: igual que la anterior, pero obligatoria tras el informe.
 * - [SignIn] / [SignUp]: formulario de correo.
 */
enum class LoginFlowMode {
  Welcome,
  AccountOptions,
  RequiredAccount,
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
  // Etapa de puerta a la que vuelve el formulario de correo (opciones u obligatoria).
  var formReturnMode by remember {
    mutableStateOf(
      if (initialMode == LoginFlowMode.RequiredAccount) LoginFlowMode.RequiredAccount
      else LoginFlowMode.AccountOptions
    )
  }

  val combinedLoading = isLoading || isExternalLoading
  val combinedError = errorMessage ?: externalError
  val isSignUp = flowMode == LoginFlowMode.SignUp

  val authSuccess: () -> Unit = { (onEmailAuthSuccess ?: onContinueWithGoogle)() }

  val backInteraction = rememberBounceInteractionSource()
  val discoverInteraction = rememberBounceInteractionSource()
  val submitInteraction = rememberBounceInteractionSource()
  val optionsInteraction = rememberBounceInteractionSource()

  val handleBack: () -> Unit = {
    if (!combinedLoading) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      when (flowMode) {
        LoginFlowMode.Welcome -> onBack?.invoke()
        LoginFlowMode.AccountOptions -> {
          if (onBack != null) onBack.invoke() else flowMode = LoginFlowMode.Welcome
        }
        LoginFlowMode.RequiredAccount -> Unit
        LoginFlowMode.SignIn, LoginFlowMode.SignUp -> flowMode = formReturnMode
      }
    }
  }

  BackHandler(
    enabled = flowMode != LoginFlowMode.RequiredAccount &&
      !combinedLoading &&
      (flowMode != LoginFlowMode.Welcome || onBack != null)
  ) {
    handleBack()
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
        if (flowMode == LoginFlowMode.AccountOptions || flowMode == LoginFlowMode.RequiredAccount) {
          formReturnMode = flowMode
        }
        infoMessage = initialInfoMessage?.takeIf { pendingGoogleLink != null }
        offerGoogleLink = false
      }
      flowMode = target
    }
  }

  // ---------- Fondo galaxia: obsidiana + nebulosa diagonal + luces con blur ----------
  // La puerta de acceso es siempre oscura (como la referencia), en cualquier tema.
  val loginCanvasOnDark = Color(0xFF0A0B09)
  val loginInkOnDark = Color(0xFFF5F3EF)
  val loginMutedOnDark = Color(0xFFB9B6AF)
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val galaxyPalette = remember(eqColors) {
    listOf(
      eqColors.accentPrimary,
      eqColors.dimensionColor(2),
      eqColors.dimensionColor(4),
      eqColors.dimensionColor(3)
    )
  }
  val bgTarget = when (flowMode) {
    LoginFlowMode.SignIn -> lerp(loginCanvasOnDark, galaxyPalette[1], 0.16f)
    LoginFlowMode.SignUp -> lerp(loginCanvasOnDark, galaxyPalette[2], 0.18f)
    else -> loginCanvasOnDark
  }
  val bgAnimated by animateColorAsState(
    targetValue = bgTarget,
    animationSpec = equilibrioTween(900, animScale),
    label = "login_bg_mode"
  )
  // Campo de estrellas fijo (semilla estable): fracción x, fracción y, radio en dp.
  val starField = remember {
    val rnd = Random(20261221)
    List(90) {
      Triple(rnd.nextFloat(), rnd.nextFloat() * 0.72f, 0.7f + rnd.nextFloat() * 1.5f)
    }
  }

  // Respiración muy sutil del botón principal (desactivada con movimiento reducido).
  val breatheTransition = rememberInfiniteTransition(label = "login_breathe")
  val breatheAnimated by breatheTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.025f,
    animationSpec = infiniteRepeatable(
      animation = tween(2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "login_breathe_scale"
  )
  val breatheScale = if (animScale <= 0f) 1f else breatheAnimated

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

      // Nebulosa diagonal (como la galaxia de la referencia) con núcleo brillante.
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = bgAnimated)

        val bandStart = Offset(size.width * 0.16f, size.height * 0.36f)
        val bandEnd = Offset(size.width * 0.88f, size.height * 0.11f)
        for (i in 0..6) {
          val t = i / 6f
          val bulge = abs(sin(PI.toFloat() * t))
          val center = Offset(
            bandStart.x + (bandEnd.x - bandStart.x) * t,
            bandStart.y + (bandEnd.y - bandStart.y) * t + sin(phase1 * 0.55f + i * 1.3f) * 14f
          )
          val radius = size.minDimension * (0.20f + 0.14f * bulge)
          val color = galaxyPalette[i % galaxyPalette.size]
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                color.copy(alpha = 0.32f),
                color.copy(alpha = 0.10f),
                Color.Transparent
              ),
              center = center,
              radius = radius
            ),
            radius = radius,
            center = center
          )
        }

        val coreCenter = Offset(
          bandStart.x + (bandEnd.x - bandStart.x) * 0.46f,
          bandStart.y + (bandEnd.y - bandStart.y) * 0.46f + sin(phase1 * 0.55f + 2.6f) * 10f
        )
        val coreRadius = size.minDimension * 0.20f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.White.copy(alpha = 0.50f),
              galaxyPalette[0].copy(alpha = 0.34f),
              Color.Transparent
            ),
            center = coreCenter,
            radius = coreRadius
          ),
          radius = coreRadius,
          center = coreCenter
        )

        val haloCenter = Offset(
          size.width * 0.10f,
          size.height * 0.72f + cos(phase2 * 0.6f) * 18f
        )
        val haloRadius = size.minDimension * 0.50f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(galaxyPalette[0].copy(alpha = 0.14f), Color.Transparent),
            center = haloCenter,
            radius = haloRadius
          ),
          radius = haloRadius,
          center = haloCenter
        )
      }

      // Luces ambientales a pantalla completa con blur nativo real (Android 12+).
      AmbientLights(
        palette = galaxyPalette,
        constellationSeed = when (flowMode) {
          LoginFlowMode.SignIn -> 1
          LoginFlowMode.SignUp -> 2
          else -> 0
        },
        modifier = Modifier
          .fillMaxSize()
          .then(
            if (supportsNativeBlur) {
              Modifier.blur(44.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
            } else {
              Modifier
            }
          )
      )

      // Estrellas nítidas sobre la nebulosa, con destellos suaves.
      Canvas(modifier = Modifier.fillMaxSize()) {
        starField.forEachIndexed { index, star ->
          val twinkle = 0.30f + 0.70f * abs(sin(phase1 * 1.4f + index * 1.73f))
          val center = Offset(
            size.width * star.first,
            size.height * star.second + sin(phase2 + index.toFloat()) * 2f
          )
          val radius = star.third.dp.toPx()
          drawCircle(
            color = Color.White.copy(alpha = 0.75f * twinkle),
            radius = radius,
            center = center
          )
          if (index % 17 == 0) {
            val haloRadius = radius * 4f
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  Color.White.copy(alpha = 0.35f * twinkle),
                  Color.Transparent
                ),
                center = center,
                radius = haloRadius
              ),
              radius = haloRadius,
              center = center
            )
          }
        }
      }

      // Solo el botón atrás cuando aplica: sin marca arriba a la izquierda.
      if (
        onBack != null ||
        flowMode == LoginFlowMode.AccountOptions ||
        flowMode == LoginFlowMode.SignIn ||
        flowMode == LoginFlowMode.SignUp
      ) {
        Surface(
          onClick = handleBack,
          interactionSource = backInteraction,
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.10f),
          border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
          modifier = Modifier
            .statusBarsPadding()
            .padding(20.dp)
            .size(48.dp)
            .bouncyScale(backInteraction, scaleDown = 0.92f)
            .testTag("btn_login_back")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Volver",
              tint = loginInkOnDark,
              modifier = Modifier.size(20.dp)
            )
          }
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
                      text = "Bienvenido",
                      style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 44.sp,
                        lineHeight = 50.sp,
                        letterSpacing = (-0.6).sp
                      ),
                      textAlign = TextAlign.Center,
                      color = loginInkOnDark,
                      modifier = Modifier.testTag("login_slogan")
                    )
                  }

                  StaggeredEntrance(index = 1) {
                    WelcomePhraseCarousel(
                      animScale = animScale,
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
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
                              onContinueWithoutAccount?.invoke()
                            }
                          },
                          enabled = !combinedLoading,
                          interactionSource = discoverInteraction,
                          shape = RoundedCornerShape(50.dp),
                          colors = ButtonDefaults.buttonColors(
                            containerColor = loginInkOnDark,
                            contentColor = Color(0xFF101210),
                            disabledContainerColor = eqColors.surfaceVariant,
                            disabledContentColor = eqColors.textTertiary
                          ),
                          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                          contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                          modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                              scaleX = breatheScale
                              scaleY = breatheScale
                            }
                            .bouncyScale(discoverInteraction, scaleDown = 0.96f)
                            .testTag("login_start_button")
                        ) {
                          Text(
                            text = "Empezar",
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

                      // Google y correo aparecen solo tras tocar «Ya tengo una cuenta».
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
                    TextButton(
                      onClick = { goToMode(LoginFlowMode.AccountOptions) },
                      enabled = !combinedLoading,
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("login_existing_account_button")
                    ) {
                      Text(
                        text = "Ya tengo una cuenta",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = loginInkOnDark
                      )
                    }
                  }
                }
              }

              LoginFlowMode.AccountOptions, LoginFlowMode.RequiredAccount -> {
                val isRequired = activeMode == LoginFlowMode.RequiredAccount
                val gateGoogleInteraction = rememberBounceInteractionSource()
                val gateEmailInteraction = rememberBounceInteractionSource()
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  StaggeredEntrance(index = 0) {
                    Text(
                      text = if (isRequired) "Crea tu cuenta" else "Bienvenido de nuevo",
                      style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        lineHeight = 44.sp,
                        letterSpacing = (-0.5).sp
                      ),
                      textAlign = TextAlign.Center,
                      color = loginInkOnDark
                    )
                  }

                  StaggeredEntrance(index = 1) {
                    Text(
                      text = if (isRequired) {
                        "Guarda tu hexágono y tu progreso para continuar a tu pantalla principal."
                      } else {
                        "Recupera tu progreso y tus hábitos en cualquier dispositivo."
                      },
                      style = MaterialTheme.typography.bodyLarge,
                      color = loginMutedOnDark,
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
                      Button(
                        onClick = {
                          if (!combinedLoading) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            handleGoogleSignIn()
                          }
                        },
                        enabled = !combinedLoading,
                        interactionSource = gateGoogleInteraction,
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = loginInkOnDark,
                          contentColor = Color(0xFF101210),
                          disabledContainerColor = eqColors.surfaceVariant,
                          disabledContentColor = eqColors.textTertiary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(56.dp)
                          .minimumInteractiveComponentSize()
                          .bouncyScale(gateGoogleInteraction, scaleDown = 0.96f)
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
                        }
                      }

                      Button(
                        onClick = {
                          goToMode(if (isRequired) LoginFlowMode.SignUp else LoginFlowMode.SignIn)
                        },
                        enabled = !combinedLoading,
                        interactionSource = gateEmailInteraction,
                        shape = RoundedCornerShape(50.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = Color.White.copy(alpha = 0.12f),
                          contentColor = loginInkOnDark,
                          disabledContainerColor = eqColors.surfaceVariant,
                          disabledContentColor = eqColors.textTertiary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(56.dp)
                          .minimumInteractiveComponentSize()
                          .bouncyScale(gateEmailInteraction, scaleDown = 0.96f)
                          .testTag("login_email_button")
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.Email,
                          contentDescription = null,
                          tint = loginInkOnDark,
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
                        .testTag("login_gate_error_banner")
                    ) {
                      Text(
                        text = combinedError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                      )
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
                    color = loginInkOnDark
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = if (activeIsSignUp) {
                      "Guarda tu progreso en la nube para no perderlo."
                    } else {
                      "Recupera tu progreso y hábitos guardados."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = loginMutedOnDark,
                    textAlign = TextAlign.Center
                  )

                  Spacer(modifier = Modifier.height(18.dp))

                  // Selector de modo dentro de la misma pantalla
                  Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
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
                    color = Color(0xFF151714),
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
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
                              tint = Color(0xFFB9B6AF)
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
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = Color(0xFFF5F3EF),
                          contentColor = Color(0xFF101210),
                          disabledContainerColor = Color(0xFF2A2D27),
                          disabledContentColor = Color(0xFF8F8C86)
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
                    onClick = { goToMode(formReturnMode) },
                    enabled = !combinedLoading,
                    interactionSource = optionsInteraction,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .bouncyScale(optionsInteraction, scaleDown = 0.96f)
                  ) {
                    Text(
                      text = "Volver a opciones de acceso",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                      color = loginMutedOnDark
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
                      tint = loginMutedOnDark,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Tu progreso y hábitos se respaldan de forma segura en la nube.",
                      style = MaterialTheme.typography.bodySmall,
                      color = loginMutedOnDark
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
                tint = loginMutedOnDark.copy(alpha = 0.8f),
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Al usar Equilibrio aceptas nuestros Términos y Política de Privacidad",
                style = MaterialTheme.typography.labelSmall.copy(
                  lineHeight = 15.sp,
                  fontWeight = FontWeight.Normal
                ),
                color = loginMutedOnDark.copy(alpha = 0.9f),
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
  focusedContainerColor = Color(0xFF232621),
  unfocusedContainerColor = Color(0xFF1C1F1A),
  disabledContainerColor = Color(0xFF1C1F1A),
  focusedTextColor = Color(0xFFF5F3EF),
  unfocusedTextColor = Color(0xFFF5F3EF),
  disabledTextColor = Color(0xFF8F8C86),
  focusedLabelColor = SageAccent,
  unfocusedLabelColor = Color(0xFFB9B6AF),
  cursorColor = SageAccent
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
    targetValue = if (selected) Color(0xFF2A2D27) else Color.Transparent,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "login_mode_pill_$label"
  )
  val selectedScale by animateColorAsState(
    targetValue = if (selected) Color(0xFFF5F3EF) else Color(0xFFB9B6AF),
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

/**
 * Frases de bienvenida: van rotando cada ~1.8 s con una transición vertical
 * (la actual sale hacia arriba y la siguiente entra desde abajo) usando springs.
 * El énfasis es casi el del título, en serif editorial para acompañar a «Bienvenido».
 */
private val WelcomePhrases: List<String> = listOf(
  "Un paso cada día.",
  "Tu equilibrio, a tu ritmo.",
  "Pequeños hábitos, grandes cambios.",
  "Cuida tus 6 dimensiones.",
  "Hoy es un buen día para empezar.",
  "Lo que repites te construye.",
  "Respira, planifica, actúa.",
  "Tu progreso también se guarda.",
  "Menos ruido, más foco.",
  "Constancia antes que perfección.",
  "Cada acción suma a tu hexágono.",
  "Elige una misión y hazla.",
  "Tu bienestar merece prioridad.",
  "Avanzar despacio también es avanzar.",
  "Dormir bien también es progresar.",
  "Muévete: tu cuerpo escucha.",
  "Agradece lo que ya tienes.",
  "Aprende algo nuevo hoy.",
  "Conéctate con quien te suma.",
  "Tu mejor versión se entrena."
)

@Composable
private fun WelcomePhraseCarousel(
  animScale: Float,
  modifier: Modifier = Modifier
) {
  var phraseIndex by remember { mutableIntStateOf(0) }

  LaunchedEffect(animScale) {
    if (animScale <= 0f) return@LaunchedEffect
    while (true) {
      delay(1800)
      phraseIndex = (phraseIndex + 1) % WelcomePhrases.size
    }
  }

  AnimatedContent(
    targetState = phraseIndex,
    transitionSpec = {
      val moveSpec = equilibrioSpring<IntOffset>(animScale, dampingRatio = 0.82f, stiffness = 260f)
      (
        slideInVertically(animationSpec = moveSpec, initialOffsetY = { it }) +
          fadeIn(equilibrioTween(260, animScale)) +
          scaleIn(initialScale = 0.94f, animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 320f))
        ) togetherWith (
        slideOutVertically(animationSpec = moveSpec, targetOffsetY = { -it }) +
          fadeOut(equilibrioTween(180, animScale))
        )
    },
    contentAlignment = Alignment.Center,
    label = "welcome_phrase_carousel",
    modifier = modifier.heightIn(min = 68.dp)
  ) { index ->
    Text(
      text = WelcomePhrases[index % WelcomePhrases.size],
      style = MaterialTheme.typography.headlineSmall.copy(
        fontFamily = EditorialSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp
      ),
      color = Color(0xFFE9E6DF),
      textAlign = TextAlign.Center,
      maxLines = 2,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp)
        .testTag("login_rotating_phrase")
    )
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
