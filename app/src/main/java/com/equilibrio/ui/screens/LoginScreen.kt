package com.equilibrio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.ui.components.EquilibrioRestorationSkeleton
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
import kotlinx.coroutines.delay
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.material3.CircularProgressIndicator
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.compose.ui.platform.LocalContext
import com.equilibrio.data.AccountAuthCoordinator
import com.equilibrio.data.GoogleSignInOutcome
import com.google.firebase.auth.AuthCredential
import kotlinx.coroutines.launch

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@Composable
fun LoginScreen(
  onContinueWithGoogle: () -> Unit,
  onOpenEmailSignIn: () -> Unit = {},
  onRequiresPasswordLink: (email: String, credential: AuthCredential) -> Unit = { _, _ -> },
  onBack: (() -> Unit)? = null,
  onContinueWithoutAccount: (() -> Unit)? = null,
  isExternalLoading: Boolean = false,
  externalError: String? = null,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val scope = rememberCoroutineScope()

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val combinedLoading = isLoading || isExternalLoading
  val combinedError = errorMessage ?: externalError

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
          onRequiresPasswordLink(outcome.email, outcome.credential)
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

  val animScale = rememberAnimatorDurationScale()
  var showHeader by remember { mutableStateOf(animScale <= 0f) }
  var showSlogan by remember { mutableStateOf(animScale <= 0f) }
  var showButton by remember { mutableStateOf(animScale <= 0f) }
  var showLegal by remember { mutableStateOf(animScale <= 0f) }

  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      showHeader = true
      showSlogan = true
      showButton = true
      showLegal = true
    } else {
      showHeader = true
      delay((110 * animScale).toLong().coerceAtLeast(1L))
      showSlogan = true
      delay((110 * animScale).toLong().coerceAtLeast(1L))
      showButton = true
      delay((90 * animScale).toLong().coerceAtLeast(1L))
      showLegal = true
    }
  }

  val buttonInteraction = rememberBounceInteractionSource()
  val isButtonPressed by buttonInteraction.collectIsPressedAsState()
  val arrowNudge by animateDpAsState(
    targetValue = if (isButtonPressed && animScale > 0f) 4.dp else 0.dp,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "login_arrow_nudge"
  )

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.loginCanvas)
      .testTag("login_screen")
  ) {
    val isCompactWidth = maxWidth < 400.dp
    val squareSizeTopRight = if (isCompactWidth) 156.dp else 184.dp
    val squareSizeMidLeft = if (isCompactWidth) 144.dp else 168.dp
    val squareSizeLowerRight = if (isCompactWidth) 150.dp else 174.dp

    // 3 cuadrados grandes de esquinas muy redondeadas en gris (#F8F8F8) rotados sutilmente en el fondo
    FloatingEditorialSquare(
      size = squareSizeTopRight,
      baseRotation = 16f,
      entranceDelayMs = 40L,
      animScale = animScale,
      squareColor = eqColors.loginSquare,
      onBounce = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 46.dp, y = maxHeight * 0.16f)
        .testTag("login_bg_square_1")
    )

    FloatingEditorialSquare(
      size = squareSizeMidLeft,
      baseRotation = -14f,
      entranceDelayMs = 130L,
      animScale = animScale,
      squareColor = eqColors.loginSquare,
      onBounce = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
      modifier = Modifier
        .align(Alignment.CenterStart)
        .offset(x = (-42).dp, y = (-maxHeight * 0.05f))
        .testTag("login_bg_square_2")
    )

    FloatingEditorialSquare(
      size = squareSizeLowerRight,
      baseRotation = -11f,
      entranceDelayMs = 220L,
      animScale = animScale,
      squareColor = eqColors.loginSquare,
      onBounce = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .offset(x = 40.dp, y = maxHeight * 0.11f)
        .testTag("login_bg_square_3")
    )

    // Contenido editorial principal
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 28.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Nombre de la app arriba a la izquierda + botón atrás opcional
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        androidx.compose.animation.AnimatedVisibility(
          visible = showHeader,
          enter = fadeIn(equilibrioTween(340, animScale)) + slideInVertically(
            animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
            initialOffsetY = { -it / 2 }
          )
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
              Surface(
                onClick = {
                  if (!combinedLoading) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBack()
                  }
                },
                shape = CircleShape,
                color = eqColors.surfaceCard,
                modifier = Modifier
                  .padding(end = 12.dp)
                  .size(48.dp)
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
              fontSize = 32.sp,
              letterSpacing = (-0.4).sp,
              color = eqColors.loginInk,
              modifier = Modifier
                .padding(top = 6.dp)
                .testTag("login_brand_title")
            )
          }
        }
      }

      // Espacio editorial amplio superior
      Spacer(modifier = Modifier.weight(1f))

      // Mitad inferior centrada: Eslogan Serif grande + botón píldora + texto legal
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        AnimatedVisibility(
          visible = showSlogan,
          enter = fadeIn(equilibrioTween(380, animScale)) +
            scaleIn(
              initialScale = 0.90f,
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
            ) +
            slideInVertically(
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
              initialOffsetY = { it / 3 }
            )
        ) {
          Text(
            text = if (onBack != null) "Guarda tu progreso\nen la nube" else "Tu día,\nen equilibrio",
            fontFamily = EditorialSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.5).sp,
            textAlign = TextAlign.Center,
            color = eqColors.loginInk,
            modifier = Modifier
              .padding(horizontal = 8.dp)
              .testTag("login_slogan")
          )
        }

        Spacer(modifier = Modifier.height(34.dp))

        AnimatedVisibility(
          visible = showButton,
          enter = fadeIn(equilibrioTween(340, animScale)) +
            scaleIn(
              initialScale = 0.88f,
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
            ) +
            slideInVertically(
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
              initialOffsetY = { it / 2 }
            )
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            var showSignInOptions by remember { mutableStateOf(onBack != null) }

            if (onBack == null && onContinueWithoutAccount != null) {
              Button(
                onClick = {
                  if (!combinedLoading) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onContinueWithoutAccount()
                  }
                },
                enabled = !combinedLoading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.loginInk,
                  contentColor = eqColors.canvasBackground
                ),
                elevation = ButtonDefaults.buttonElevation(
                  defaultElevation = 0.dp,
                  pressedElevation = 0.dp,
                  disabledElevation = 0.dp
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(56.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("login_discover_button")
              ) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = eqColors.canvasBackground,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Descubrir mi equilibrio",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp
                  ),
                  color = eqColors.canvasBackground
                )
              }

              Spacer(modifier = Modifier.height(4.dp))

              TextButton(
                onClick = {
                  showSignInOptions = !showSignInOptions
                  if (animScale > 0f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("login_toggle_sign_in")
              ) {
                Text(
                  text = if (showSignInOptions) {
                    "Ocultar inicio de sesión"
                  } else {
                    "¿Ya tienes cuenta? Inicia sesión"
                  },
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                  color = eqColors.loginInk.copy(alpha = 0.82f)
                )
              }

              Spacer(modifier = Modifier.height(4.dp))
            }

            AnimatedVisibility(
              visible = showSignInOptions || onBack != null,
              enter = expandVertically(
                animationSpec = equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 380f)
              ) + fadeIn(equilibrioTween(240, animScale)),
              exit = shrinkVertically(
                animationSpec = equilibrioTween(200, animScale)
              ) + fadeOut(equilibrioTween(160, animScale))
            ) {
              Column {
                Button(
                  onClick = {
                    if (!combinedLoading) {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      handleGoogleSignIn()
                    }
                  },
              enabled = !combinedLoading,
              interactionSource = buttonInteraction,
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.loginInk,
                contentColor = eqColors.loginOnInk
              ),
              elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                disabledElevation = 0.dp
              ),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .minimumInteractiveComponentSize()
                .bouncyScale(buttonInteraction, scaleDown = 0.96f)
                .testTag("login_google_button")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
              ) {
                if (combinedLoading) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = eqColors.loginOnInk,
                    strokeWidth = 2.5.dp
                  )
                  if (isExternalLoading) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                      text = "Restaurando tu cuenta...",
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                      ),
                      color = eqColors.loginOnInk
                    )
                  }
                } else {
                  GoogleGMark(modifier = Modifier.size(19.dp))
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(
                    text = "Continuar con Google",
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.SemiBold,
                      letterSpacing = 0.1.sp
                    ),
                    color = eqColors.loginOnInk
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = eqColors.loginOnInk.copy(alpha = 0.82f),
                    modifier = Modifier
                      .size(17.dp)
                      .offset(x = arrowNudge)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val emailButtonInteraction = rememberBounceInteractionSource()
            Button(
              onClick = {
                if (!combinedLoading) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onOpenEmailSignIn()
                }
              },
              enabled = !combinedLoading,
              interactionSource = emailButtonInteraction,
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.surfaceCard,
                contentColor = eqColors.loginInk
              ),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .bouncyScale(emailButtonInteraction, scaleDown = 0.96f)
                .testTag("login_email_button")
            ) {
              Icon(
                imageVector = Icons.Outlined.Email,
                contentDescription = null,
                tint = eqColors.loginInk,
                modifier = Modifier.size(19.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Continuar con correo",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  letterSpacing = 0.1.sp
                ),
                color = eqColors.loginInk
              )
            }
              }
            }

            AnimatedVisibility(visible = isExternalLoading) {
              EquilibrioRestorationSkeleton(
                modifier = Modifier.padding(top = 12.dp)
              )
            }

            AnimatedVisibility(visible = combinedError != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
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

          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        AnimatedVisibility(
          visible = showLegal,
          enter = fadeIn(equilibrioTween(400, animScale)) + slideInVertically(
            animationSpec = equilibrioSpring(animScale, dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
            initialOffsetY = { it / 2 }
          )
        ) {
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
              tint = eqColors.loginMuted,
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Al usar Equilibrio aceptas nuestros Términos y Política de Privacidad",
              style = MaterialTheme.typography.labelSmall.copy(
                lineHeight = 15.sp,
                fontWeight = FontWeight.Normal
              ),
              color = eqColors.loginMuted,
              textAlign = TextAlign.Center
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))
      }
    }
  }
}

@Composable
private fun FloatingEditorialSquare(
  size: Dp,
  baseRotation: Float,
  entranceDelayMs: Long,
  animScale: Float,
  squareColor: androidx.compose.ui.graphics.Color,
  onBounce: () -> Unit,
  modifier: Modifier = Modifier
) {
  val scope = rememberCoroutineScope()
  val entranceScale = remember { Animatable(if (animScale <= 0f) 1f else 0.72f) }
  val entranceAlpha = remember { Animatable(if (animScale <= 0f) 1f else 0f) }
  val tapRotationPulse = remember { Animatable(0f) }
  val tapScalePulse = remember { Animatable(1f) }
  val interactionSource = rememberBounceInteractionSource()

  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      entranceScale.snapTo(1f)
      entranceAlpha.snapTo(1f)
    } else {
      delay((entranceDelayMs * animScale).toLong().coerceAtLeast(1L))
      launch {
        entranceAlpha.animateTo(1f, animationSpec = equilibrioTween(420, animScale))
      }
      entranceScale.animateTo(
        targetValue = 1f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
      )
    }
  }

  Surface(
    onClick = {
      onBounce()
      if (animScale > 0f) {
        scope.launch {
          launch {
            tapScalePulse.snapTo(0.92f)
            tapScalePulse.animateTo(
              targetValue = 1f,
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
            )
          }
          launch {
            tapRotationPulse.snapTo(if (baseRotation >= 0f) 7f else -7f)
            tapRotationPulse.animateTo(
              targetValue = 0f,
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
            )
          }
        }
      }
    },
    interactionSource = interactionSource,
    shape = RoundedCornerShape(26.dp),
    color = squareColor,
    modifier = modifier
      .size(size)
      .bouncyScale(interactionSource, scaleDown = 0.96f)
      .graphicsLayer {
        val totalScale = entranceScale.value * tapScalePulse.value
        scaleX = totalScale
        scaleY = totalScale
        alpha = entranceAlpha.value
        rotationZ = baseRotation + tapRotationPulse.value
      }
  ) {}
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

    // Red (top)
    drawArc(
      color = GoogleBrandRed,
      startAngle = -142f,
      sweepAngle = 97f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    // Yellow (left)
    drawArc(
      color = GoogleBrandYellow,
      startAngle = 140f,
      sweepAngle = 80f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    // Green (bottom)
    drawArc(
      color = GoogleBrandGreen,
      startAngle = 38f,
      sweepAngle = 104f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
    )
    // Blue (right lower arc + horizontal crossbar)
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
