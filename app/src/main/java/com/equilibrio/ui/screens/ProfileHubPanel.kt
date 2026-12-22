package com.equilibrio.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.equilibrio.BuildConfig
import com.equilibrio.data.AppPreferences
import com.equilibrio.data.AppThemeMode
import com.equilibrio.data.FirstDayOfWeek
import com.equilibrio.data.NotificationPreferences
import com.equilibrio.data.ProfilePhotoStorage
import com.equilibrio.model.CosmeticCatalog
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.Manrope
import com.equilibrio.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val PROFILE_HERO_SHARED_KEY = "profile_avatar_hero"

private class MorphingCardToCircleShape(
  private val fractionProvider: () -> Float,
  private val expandedCornerDp: Dp = 28.dp
) : Shape {
  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density
  ): Outline {
    val p = fractionProvider().coerceIn(0f, 1f)
    val targetHeight = lerp(size.height, size.width, p)
    val topOffset = lerp(0f, (size.height - targetHeight) * 0.25f, p)
    val expandedRadiusPx = with(density) { expandedCornerDp.toPx() }
    val cornerRadius = lerp(expandedRadiusPx, size.width / 2f, p)
    return Outline.Rounded(
      RoundRect(
        left = 0f,
        top = topOffset,
        right = size.width,
        bottom = topOffset + targetHeight,
        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
      )
    )
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun ProfileHubPanel(
  userProfile: UserProfile,
  appPreferences: AppPreferences,
  notificationPreferences: NotificationPreferences,
  onBack: () -> Unit,
  onSelectSection: (SettingsSection) -> Unit,
  onOpenSheet: (SettingsSheet) -> Unit,
  onSaveProfileInline: (name: String, goal: String) -> Unit,
  onUpdateProfilePhoto: (String?) -> Unit = {},
  onConnectCloud: (openEmailDirectly: Boolean) -> Unit = {},
  onSignOut: (() -> Unit)?,
  onDeleteAccount: (() -> Unit)? = null,
  sharedTransitionScope: SharedTransitionScope? = null,
  animatedVisibilityScope: AnimatedVisibilityScope? = null,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val animScale = rememberAnimatorDurationScale()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  val scrollState = rememberScrollState()
  val profileHazeState = rememberHazeState()
  val cardHazeState = rememberHazeState()

  val resolvedPhotoUri = remember(userProfile.photoUri) {
    ProfilePhotoStorage.resolveHighResPhotoUrl(userProfile.photoUri)
  }
  var isEditingCard by remember { mutableStateOf(false) }
  var draftName by remember(userProfile.name) { mutableStateOf(userProfile.name) }
  var draftGoal by remember(userProfile.monthlyGoal) { mutableStateOf(userProfile.monthlyGoal) }
  var imageLoadFailed by remember(resolvedPhotoUri) { mutableStateOf(false) }

  // Cambiar la foto desde la esquina superior izquierda de la tarjeta.
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { pickedUri ->
    if (pickedUri != null) {
      scope.launch {
        val durable = withContext(Dispatchers.IO) {
          ProfilePhotoStorage.persistPickedPhotoToInternalStorage(context, pickedUri)
            ?: pickedUri.toString()
        }
        onUpdateProfilePhoto(durable)
      }
    }
  }

  // Animación de entrada de la tarjeta y nombre
  val cardEntryAnim = remember { Animatable(if (animScale <= 0f) 1f else 0f) }
  val nameRevealAnim = remember { Animatable(if (animScale <= 0f) 1f else 0f) }
  val controlsRevealAnim = remember { Animatable(if (animScale <= 0f) 1f else 0f) }

  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      cardEntryAnim.snapTo(1f)
      nameRevealAnim.snapTo(1f)
      controlsRevealAnim.snapTo(1f)
    } else {
      val entrySpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 380f)
      launch { cardEntryAnim.animateTo(1f, entrySpec) }
      launch {
        delay(40L)
        nameRevealAnim.animateTo(1f, entrySpec)
      }
      launch {
        delay(80L)
        controlsRevealAnim.animateTo(1f, entrySpec)
      }
    }
  }

  LaunchedEffect(isEditingCard) {
    if (isEditingCard && scrollState.value > 0) {
      scrollState.animateScrollTo(0)
    }
  }

  // Resistencia elástica en los extremos del scroll con rebote spring (0.6, 350)
  val overscrollAnim = remember { Animatable(0f) }
  val maxOverscrollPx = with(density) { 44.dp.toPx() }
  val nestedScrollConnection = remember(scrollState, animScale, maxOverscrollPx) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || animScale <= 0f) return Offset.Zero
        val current = overscrollAnim.value
        if (abs(current) <= 0.5f) return Offset.Zero
        val sameDirection = (current > 0f && available.y < 0f) || (current < 0f && available.y > 0f)
        if (!sameDirection) return Offset.Zero
        val next = (current + available.y * 0.5f).let {
          if (current > 0f) it.coerceAtLeast(0f) else it.coerceAtMost(0f)
        }
        scope.launch { overscrollAnim.snapTo(next) }
        return Offset(0f, available.y * 0.5f)
      }

      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
      ): Offset {
        if (source != NestedScrollSource.UserInput || animScale <= 0f || abs(available.y) <= 0.5f) {
          return Offset.Zero
        }
        val atTopPullDown = scrollState.value == 0 && available.y > 0f
        val atBottomPushUp = scrollState.value >= scrollState.maxValue && available.y < 0f
        if (!atTopPullDown && !atBottomPushUp) return Offset.Zero
        val current = overscrollAnim.value
        val resistance = 1f / (1f + (abs(current) / (maxOverscrollPx * 0.65f)))
        val next = (current + available.y * 0.42f * resistance)
          .coerceIn(-maxOverscrollPx, maxOverscrollPx)
        scope.launch { overscrollAnim.snapTo(next) }
        return Offset(0f, available.y)
      }

      override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (abs(overscrollAnim.value) > 0.5f) {
          overscrollAnim.animateTo(
            targetValue = 0f,
            animationSpec = equilibrioSpring(animScale, dampingRatio = 0.6f, stiffness = 350f)
          )
        }
        return Velocity.Zero
      }
    }
  }

  val formattedTime = remember(notificationPreferences.dailyReminderHour, notificationPreferences.dailyReminderMinute) {
    String.format(
      Locale.US,
      "%02d:%02d",
      notificationPreferences.dailyReminderHour,
      notificationPreferences.dailyReminderMinute
    )
  }

  val themeLabel = when (appPreferences.themeMode) {
    AppThemeMode.LIGHT -> "Claro"
    AppThemeMode.DARK -> "Oscuro"
    AppThemeMode.SYSTEM -> "Sistema"
  }
  val weekDayLabel = if (appPreferences.firstDayOfWeek == FirstDayOfWeek.MONDAY) "Lunes" else "Domingo"

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
  ) {
    // Misma anchura que las tarjetas de abajo (contenido con 16dp por lado).
    val cardWidth = (maxWidth - 32.dp).coerceAtMost(600.dp)
    val cardHeight = cardWidth * 1.25f // Relación 4:5 a lo ancho del contenedor
    val expandedTopOffset = 58.dp
    val compactHeroHeight = 64.dp
    val compactDiameter = 44.dp
    val collapseRangeDp = (expandedTopOffset + cardHeight - compactHeroHeight).coerceAtLeast(120.dp)
    val collapseRangePx = with(density) { collapseRangeDp.toPx() }.coerceAtLeast(1f)

    val cardWidthPx = with(density) { cardWidth.toPx() }.coerceAtLeast(1f)
    val cardHeightPx = with(density) { cardHeight.toPx() }.coerceAtLeast(1f)
    val cardWidthPxInt = cardWidthPx.roundToInt().coerceAtLeast(1)
    val cardHeightPxInt = cardHeightPx.roundToInt().coerceAtLeast(1)
    val heroImageModel = remember(context, resolvedPhotoUri, cardWidthPxInt, cardHeightPxInt) {
      resolvedPhotoUri?.let { uri ->
        ImageRequest.Builder(context)
          .data(uri)
          .size(cardWidthPxInt, cardHeightPxInt)
          .precision(Precision.INEXACT)
          .crossfade(false)
          .build()
      }
    }
    val compactDiameterPx = with(density) { compactDiameter.toPx() }
    val compactHeroHeightPx = with(density) { compactHeroHeight.toPx() }
    val expandedTopOffsetPx = with(density) { expandedTopOffset.toPx() }

    val compactScale = compactDiameterPx / cardWidthPx
    val topOffsetAtOne = (cardHeightPx - cardWidthPx) * 0.25f
    val compactTopY = ((compactHeroHeightPx - compactDiameterPx) / 2f) - (topOffsetAtOne * compactScale)

    val isCollapsed by remember(collapseRangePx) {
      derivedStateOf { scrollState.value > collapseRangePx * 0.5f }
    }
    val isScrolledHeaderVisible by remember(collapseRangePx) {
      derivedStateOf { scrollState.value > collapseRangePx * 0.04f }
    }

    val morphShape = remember(collapseRangePx) {
      MorphingCardToCircleShape(
        fractionProvider = { (scrollState.value / collapseRangePx).coerceIn(0f, 1f) },
        expandedCornerDp = 28.dp
      )
    }

    // 1. Contenido desplazable: TU CUENTA, TU RITMO, LA APP + Cerrar sesión discreto
    Column(
      modifier = Modifier
        .fillMaxSize()
        .nestedScroll(nestedScrollConnection)
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = profileHazeState) else Modifier)
        .verticalScroll(scrollState)
        .graphicsLayer {
          translationY = overscrollAnim.value * 0.35f
        }
        .padding(horizontal = 16.dp)
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .height(expandedTopOffset + cardHeight + 24.dp)
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
      ) {
        if (appPreferences.accountEmail.isBlank()) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("card_save_in_cloud")
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(eqColors.secondaryContainer),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CloudUpload,
                    contentDescription = null,
                    tint = eqColors.accentText,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Guardar en la nube",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = "Opcional · Respalda tu progreso sin perder nada",
                    style = MaterialTheme.typography.bodySmall,
                    color = eqColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                val hubGoogleInteraction = rememberBounceInteractionSource()
                Button(
                  interactionSource = hubGoogleInteraction,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onConnectCloud(false)
                  },
                  shape = RoundedCornerShape(50),
                  elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = eqColors.ctaPill,
                    contentColor = eqColors.onCtaPill
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .bouncyScale(hubGoogleInteraction, scaleDown = 0.96f)
                    .testTag("btn_hub_connect_google")
                ) {
                  Text("Google", fontWeight = FontWeight.Bold)
                }
                val hubEmailInteraction = rememberBounceInteractionSource()
                Button(
                  interactionSource = hubEmailInteraction,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onConnectCloud(true)
                  },
                  shape = RoundedCornerShape(50),
                  elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = eqColors.surfaceVariant,
                    contentColor = eqColors.textPrimary
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .bouncyScale(hubEmailInteraction, scaleDown = 0.96f)
                    .testTag("btn_hub_connect_email")
                ) {
                  Text("Correo", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }

        // TU CUENTA: Tienda EXP, Sincronización, Apariencia
        ProfileOptionGroup(title = "TU CUENTA") {
          ProfileOptionRow(
            icon = Icons.Outlined.WorkspacePremium,
            title = "Tienda EXP",
            subtitle = "Tu EXP: ${userProfile.exp}",
            onClick = { onSelectSection(SettingsSection.SHOP) },
            testTag = "settings_section_shop"
          )
          HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          ProfileOptionRow(
            icon = Icons.Outlined.Sync,
            title = "Sincronización",
            subtitle = appPreferences.accountEmail.ifBlank { "Guardar en la nube" },
            onClick = { onSelectSection(SettingsSection.SYNC) },
            testTag = "settings_section_sync"
          )
          HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          ProfileOptionRow(
            icon = Icons.Outlined.Palette,
            title = "Apariencia",
            subtitle = "Tema $themeLabel",
            onClick = { onOpenSheet(SettingsSheet.APPEARANCE) },
            testTag = "settings_section_appearance"
          )
        }

        // TU RITMO: Notificaciones, Hábitos
        ProfileOptionGroup(title = "TU RITMO") {
          ProfileOptionRow(
            icon = Icons.Outlined.Notifications,
            title = "Notificaciones",
            subtitle = if (notificationPreferences.dailyReminderEnabled) {
              "Aviso diario a las $formattedTime"
            } else {
              "Avisos en pausa"
            },
            onClick = { onSelectSection(SettingsSection.NOTIFICATIONS) },
            testTag = "settings_section_notifications"
          )
          HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          ProfileOptionRow(
            icon = Icons.Outlined.EventRepeat,
            title = "Hábitos",
            subtitle = "${appPreferences.dailyGoalCount} al día · Empieza en $weekDayLabel",
            onClick = { onSelectSection(SettingsSection.HABITS) },
            testTag = "settings_section_habits"
          )
        }

        // LA APP: Actualizaciones, Acerca de
        ProfileOptionGroup(title = "LA APP") {
          ProfileOptionRow(
            icon = Icons.Outlined.SystemUpdate,
            title = "Actualizaciones",
            subtitle = "Versión v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            onClick = { onOpenSheet(SettingsSheet.UPDATES) },
            testTag = "settings_section_updates"
          )
          HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          ProfileOptionRow(
            icon = Icons.Outlined.FavoriteBorder,
            title = "Acerca de",
            subtitle = "Dedicatoria e información",
            onClick = { onOpenSheet(SettingsSheet.ABOUT) },
            testTag = "settings_section_about"
          )
        }

        // Cuenta: cerrar sesión o eliminar la cuenta y sus datos
        if (onSignOut != null || onDeleteAccount != null) {
          var showSignOutConfirm by remember { mutableStateOf(false) }
          var showDeleteConfirm by remember { mutableStateOf(false) }

          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            if (onSignOut != null) {
              val signOutInteraction = rememberBounceInteractionSource()
              TextButton(
                interactionSource = signOutInteraction,
                onClick = { showSignOutConfirm = true },
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(signOutInteraction, scaleDown = 0.96f)
                  .testTag("btn_sign_out")
              ) {
                Text(
                  text = "Cerrar sesión",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                  color = eqColors.alertText.copy(alpha = 0.88f)
                )
              }
            }

            if (onDeleteAccount != null) {
              val deleteAccountInteraction = rememberBounceInteractionSource()
              TextButton(
                interactionSource = deleteAccountInteraction,
                onClick = { showDeleteConfirm = true },
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(deleteAccountInteraction, scaleDown = 0.96f)
                  .testTag("btn_delete_account")
              ) {
                Text(
                  text = "Eliminar cuenta y datos",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                  color = eqColors.textTertiary
                )
              }
            }
          }

          if (showSignOutConfirm && onSignOut != null) {
            AlertDialog(
              onDismissRequest = { showSignOutConfirm = false },
              title = { Text("¿Cerrar sesión?", style = MaterialTheme.typography.titleLarge) },
              text = { Text("Tu progreso local se limpiará de este dispositivo. Podrás recuperarlo al volver a iniciar sesión.") },
              confirmButton = {
                val confirmSignOutInteraction = rememberBounceInteractionSource()
                TextButton(
                  onClick = {
                    showSignOutConfirm = false
                    onSignOut()
                  },
                  interactionSource = confirmSignOutInteraction,
                  modifier = Modifier
                    .bouncyScale(confirmSignOutInteraction, scaleDown = 0.96f)
                    .testTag("btn_confirm_sign_out")
                ) { Text("Cerrar sesión") }
              },
              dismissButton = {
                val cancelSignOutInteraction = rememberBounceInteractionSource()
                TextButton(
                  onClick = { showSignOutConfirm = false },
                  interactionSource = cancelSignOutInteraction,
                  modifier = Modifier.bouncyScale(cancelSignOutInteraction, scaleDown = 0.96f)
                ) { Text("Cancelar") }
              }
            )
          }

          if (showDeleteConfirm && onDeleteAccount != null) {
            AlertDialog(
              onDismissRequest = { showDeleteConfirm = false },
              title = { Text("¿Eliminar cuenta y datos?", style = MaterialTheme.typography.titleLarge) },
              text = { Text("Se borrarán tu cuenta, tus misiones, tu historial y tu respaldo en la nube. Esta acción no se puede deshacer.") },
              confirmButton = {
                val confirmDeleteInteraction = rememberBounceInteractionSource()
                TextButton(
                  onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                  },
                  interactionSource = confirmDeleteInteraction,
                  modifier = Modifier
                    .bouncyScale(confirmDeleteInteraction, scaleDown = 0.96f)
                    .testTag("btn_confirm_delete_account")
                ) {
                  Text("Sí, eliminar", color = eqColors.alertText)
                }
              },
              dismissButton = {
                val cancelDeleteInteraction = rememberBounceInteractionSource()
                TextButton(
                  onClick = { showDeleteConfirm = false },
                  interactionSource = cancelDeleteInteraction,
                  modifier = Modifier.bouncyScale(cancelDeleteInteraction, scaleDown = 0.96f)
                ) { Text("Cancelar") }
              }
            )
          }
        }

        Spacer(modifier = Modifier.height(120.dp))
      }
    }

    // 2. Header sticky con blur Haze y botón atrás
    val headerBlurStyle = remember(eqColors.canvasBackground) {
      HazeStyle(
        backgroundColor = eqColors.canvasBackground.copy(alpha = 0.78f),
        tint = HazeTint(eqColors.canvasBackground.copy(alpha = 0.65f)),
        blurRadius = 22.dp
      )
    }

    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
    ) {
      Box(
        modifier = Modifier
          .matchParentSize()
          .graphicsLayer {
            alpha = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
          }
          .then(
            if (supportsNativeBlur && isScrolledHeaderVisible) {
              Modifier.hazeEffect(state = profileHazeState, style = headerBlurStyle)
            } else {
              Modifier.background(eqColors.canvasBackground.copy(alpha = 0.94f))
            }
          )
      ) {
        HorizontalDivider(
          thickness = 0.8.dp,
          color = eqColors.hairlineBorder,
          modifier = Modifier.align(Alignment.BottomCenter)
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .height(compactHeroHeight)
          .padding(horizontal = 16.dp)
      ) {
        val backInteraction = rememberBounceInteractionSource()
        Surface(
          onClick = onBack,
          interactionSource = backInteraction,
          shape = CircleShape,
          color = eqColors.surfaceCard,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .align(Alignment.CenterStart)
            .size(48.dp)
            .bouncyScale(
              interactionSource = backInteraction,
              scaleDown = 0.96f,
              dampingRatio = 0.75f,
              stiffness = 400f
            )
            .testTag("btn_settings_back")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Volver",
              tint = eqColors.textPrimary,
              modifier = Modifier.size(22.dp)
            )
          }
        }
      }
    }

    // 3. Árbol único de Tarjeta de Perfil 4:5 -> Círculo centrado dentro del hero compacto
    val cardSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
      with(sharedTransitionScope) {
        Modifier.sharedBounds(
          sharedContentState = rememberSharedContentState(key = PROFILE_HERO_SHARED_KEY),
          animatedVisibilityScope = animatedVisibilityScope,
          boundsTransform = { _, _ ->
            equilibrioSpring(animScale, dampingRatio = 0.88f, stiffness = 420f)
          },
          resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
            contentScale = ContentScale.FillWidth,
            alignment = BiasAlignment(0f, -0.35f)
          ),
          clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(28.dp))
        )
      }
    } else {
      Modifier
    }

    val frameColor = when (appPreferences.equippedFrameId) {
      CosmeticCatalog.FRAME_ARO_OCRE -> eqColors.dimRelaciones
      CosmeticCatalog.FRAME_SALVIA_BOTANICA -> eqColors.dimAutoestima
      else -> eqColors.hairlineBorder
    }
    val hasCustomFrame = appPreferences.equippedFrameId == CosmeticCatalog.FRAME_ARO_OCRE ||
      appPreferences.equippedFrameId == CosmeticCatalog.FRAME_SALVIA_BOTANICA
    val strokeWidthPx = with(density) { (if (hasCustomFrame) 2.5.dp else 0.9.dp).toPx() }

    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = expandedTopOffset)
        .then(cardSharedModifier)
        .size(width = cardWidth, height = cardHeight)
        .graphicsLayer {
          val p = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
          val pullFraction = (overscrollAnim.value / maxOverscrollPx).coerceIn(-1f, 1f)
          val scrollScale = lerp(1f, compactScale, p) + (pullFraction.coerceAtLeast(0f) * 0.025f)

          transformOrigin = TransformOrigin(0.5f, 0f)
          scaleX = scrollScale
          scaleY = scrollScale
          translationY = lerp(0f, compactTopY - expandedTopOffsetPx, p) + (overscrollAnim.value * (1f - p * 0.7f))
          shape = morphShape
          clip = true
        }
        .drawWithContent {
          drawContent()
          val outline = morphShape.createOutline(size, layoutDirection, this)
          drawOutline(
            outline = outline,
            color = frameColor,
            style = Stroke(width = strokeWidthPx)
          )
        }
        .testTag("profile_hero_card")
    ) {
      // Foto recortada al cuadro completo, centrada en el rostro: sin franjas ni blur.
      Box(
        modifier = Modifier
          .fillMaxSize()
          .then(if (supportsNativeBlur) Modifier.hazeSource(state = cardHazeState) else Modifier)
          .background(
            Brush.verticalGradient(
              colors = listOf(eqColors.surfaceElevated, eqColors.heroSurface)
            )
          ),
        contentAlignment = Alignment.Center
      ) {
        if (heroImageModel != null && !imageLoadFailed) {
          AsyncImage(
            model = heroImageModel,
            contentDescription = "Foto de perfil",
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, -0.25f),
            onError = { imageLoadFailed = true },
            modifier = Modifier
              .fillMaxSize()
              .testTag("profile_hero_image")
          )
        } else {
          Text(
            text = userProfile.name.trim().firstOrNull()?.uppercase() ?: "E",
            style = MaterialTheme.typography.displayLarge.copy(
              fontFamily = Manrope,
              fontSize = 72.sp,
              fontWeight = FontWeight.Bold
            ),
            color = eqColors.onHeroSurface.copy(alpha = 0.88f)
          )
        }
      }

      // Scrim cálido inferior para legibilidad
      Box(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            val p = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
            alpha = (1f - p * 2.1f).coerceIn(0f, 1f)
          }
          .background(
            Brush.verticalGradient(
              colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.42f to Color.Transparent,
                0.68f to eqColors.heroSurface.copy(alpha = 0.56f),
                0.86f to eqColors.heroSurface.copy(alpha = 0.88f),
                1.0f to eqColors.heroSurface.copy(alpha = 0.96f)
              )
            )
          )
      )

      // Botones de la tarjeta: cambiar foto (izquierda) y editar/guardar (derecha)
      val photoInteraction = rememberBounceInteractionSource()
      val editInteraction = rememberBounceInteractionSource()
      val editBlurStyle = remember(eqColors.heroSurface) {
        HazeStyle(
          backgroundColor = eqColors.heroSurface.copy(alpha = 0.55f),
          tint = HazeTint(eqColors.heroSurface.copy(alpha = 0.45f)),
          blurRadius = 18.dp
        )
      }

      // Cambiar foto: solo aparece al editar, con rebote spring.
      AnimatedVisibility(
        visible = isEditingCard,
        enter = fadeIn() + scaleIn(
          initialScale = 0.5f,
          animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.55f, stiffness = 520f)
        ),
        exit = fadeOut() + scaleOut(
          targetScale = 0.6f,
          animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 500f)
        ),
        modifier = Modifier.align(Alignment.TopStart)
      ) {
      Box(
        modifier = Modifier
          .padding(12.dp)
          .graphicsLayer {
            val p = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
            val reveal = controlsRevealAnim.value.coerceIn(0f, 1f)
            alpha = ((1f - p * 2.4f).coerceIn(0f, 1f)) * reveal
            val s = lerp(0.92f, 1f, reveal)
            scaleX = s
            scaleY = s
          }
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .bouncyScale(
              interactionSource = photoInteraction,
              scaleDown = 0.96f,
              dampingRatio = 0.75f,
              stiffness = 400f
            )
            .clickable(
              enabled = !isCollapsed,
              interactionSource = photoInteraction,
              indication = null,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                runCatching {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              }
            )
            .testTag("btn_profile_card_photo"),
          contentAlignment = Alignment.Center
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .then(
                if (supportsNativeBlur) {
                  Modifier.hazeEffect(state = cardHazeState, style = editBlurStyle)
                } else {
                  Modifier.background(eqColors.heroSurface.copy(alpha = 0.78f))
                }
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Outlined.AddAPhoto,
              contentDescription = "Cambiar foto de perfil",
              tint = eqColors.onHeroSurface,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
      }

      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(12.dp)
          .graphicsLayer {
            val p = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
            val reveal = controlsRevealAnim.value.coerceIn(0f, 1f)
            alpha = ((1f - p * 2.4f).coerceIn(0f, 1f)) * reveal
            val s = lerp(0.92f, 1f, reveal)
            scaleX = s
            scaleY = s
          }
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .bouncyScale(
              interactionSource = editInteraction,
              scaleDown = 0.96f,
              dampingRatio = 0.75f,
              stiffness = 400f
            )
            .clickable(
              enabled = !isCollapsed,
              interactionSource = editInteraction,
              indication = null,
              onClick = {
                if (isEditingCard) {
                  val finalName = draftName.trim().ifBlank { userProfile.name.ifBlank { "Equilibrio" } }
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onSaveProfileInline(finalName, draftGoal.trim())
                  isEditingCard = false
                } else {
                  draftName = userProfile.name
                  draftGoal = userProfile.monthlyGoal
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  isEditingCard = true
                }
              }
            )
            .testTag("btn_profile_card_edit"),
          contentAlignment = Alignment.Center
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .then(
                if (supportsNativeBlur) {
                  Modifier.hazeEffect(state = cardHazeState, style = editBlurStyle)
                } else {
                  Modifier.background(eqColors.heroSurface.copy(alpha = 0.78f))
                }
              ),
            contentAlignment = Alignment.Center
          ) {
            // El lápiz se transforma fluidamente en el ganchito de guardar.
            AnimatedContent(
              targetState = isEditingCard,
              transitionSpec = {
                (
                  fadeIn() + scaleIn(
                    initialScale = 0.55f,
                    animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.6f, stiffness = 520f)
                  )
                  ) togetherWith (
                  fadeOut() + scaleOut(
                    targetScale = 0.55f,
                    animationSpec = equilibrioSpring<Float>(animScale, dampingRatio = 0.8f, stiffness = 500f)
                  )
                  )
              },
              label = "profile_edit_check_morph"
            ) { editing ->
              Icon(
                imageVector = if (editing) Icons.Rounded.Check else Icons.Default.Edit,
                contentDescription = if (editing) "Guardar cambios" else "Editar perfil",
                tint = eqColors.onHeroSurface,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      // Contenido inferior: nombre y meta. Al editar, los campos aparecen debajo
      // y el bloque entero se desplaza hacia arriba con spring (columna anclada abajo).
      val textLiftPx = with(density) { 10.dp.toPx() }
      val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = eqColors.onHeroSurface.copy(alpha = 0.14f),
        unfocusedContainerColor = eqColors.onHeroSurface.copy(alpha = 0.10f),
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        focusedTextColor = eqColors.onHeroSurface,
        unfocusedTextColor = eqColors.onHeroSurface,
        focusedLabelColor = eqColors.onHeroSurface.copy(alpha = 0.85f),
        unfocusedLabelColor = eqColors.onHeroSurface.copy(alpha = 0.72f),
        cursorColor = eqColors.onHeroSurface
      )
      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .graphicsLayer {
            val p = (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
            alpha = (1f - p * 2.2f).coerceIn(0f, 1f)
          }
          .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 30.dp)
          .animateContentSize(
            animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f)
          ),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = userProfile.name.ifBlank { "Equilibrio" },
          style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = Manrope,
            fontSize = 32.sp,
            lineHeight = 37.sp,
            fontWeight = FontWeight.Bold
          ),
          color = eqColors.onHeroSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .graphicsLayer {
              val r = nameRevealAnim.value.coerceIn(0f, 1f)
              alpha = r
              translationY = (1f - r) * textLiftPx
            }
            .testTag("profile_card_name")
        )

        Text(
          text = userProfile.monthlyGoal.ifBlank { "Define tu meta del mes" },
          style = MaterialTheme.typography.bodyMedium,
          color = eqColors.onHeroSurface.copy(alpha = 0.82f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .graphicsLayer {
              val r = nameRevealAnim.value.coerceIn(0f, 1f)
              alpha = r
              translationY = (1f - r) * textLiftPx
            }
            .testTag("profile_card_goal")
        )

        AnimatedVisibility(
          visible = isEditingCard,
          enter = fadeIn() +
            expandVertically(
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.8f, stiffness = 380f)
            ),
          exit = fadeOut() +
            shrinkVertically(
              animationSpec = equilibrioSpring(animScale, dampingRatio = 0.85f, stiffness = 420f)
            )
        ) {
          // El único elemento nuevo al editar: el cuadro con los dos campos.
          // Los textos de nombre y meta de arriba se quedan y suben con spring.
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = eqColors.onHeroSurface.copy(alpha = 0.12f),
            border = BorderStroke(0.8.dp, eqColors.onHeroSurface.copy(alpha = 0.28f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp)
              .testTag("profile_card_edit_box")
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              TextField(
                value = draftName,
                onValueChange = { draftName = it },
                label = { Text("Nombre") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_profile_card_name")
              )
              TextField(
                value = draftGoal,
                onValueChange = { draftGoal = it },
                label = { Text("Meta personal") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_profile_card_goal")
              )
            }
          }
        }
      }
    }

    // Zona táctil centrada por encima de la tarjeta colapsada para regresar arriba suavemente
    if (isCollapsed) {
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .height(compactHeroHeight)
          .width(64.dp),
        contentAlignment = Alignment.Center
      ) {
        val collapsedAvatarInteraction = rememberBounceInteractionSource()
        Box(
          modifier = Modifier
            .size(48.dp)
            .bouncyScale(collapsedAvatarInteraction, scaleDown = 0.94f)
            .clip(CircleShape)
            .clickable(
              interactionSource = collapsedAvatarInteraction,
              indication = null
            ) {
              scope.launch { scrollState.animateScrollTo(0) }
            }
            .testTag("btn_profile_collapsed_avatar")
        )
      }
    }
  }
}

@Composable
internal fun SettingsOverlineLabel(
  text: String,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  Text(
    text = text.uppercase(Locale.getDefault()),
    style = MaterialTheme.typography.labelSmall.copy(
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.0.sp
    ),
    color = eqColors.textTertiary,
    modifier = modifier.padding(horizontal = 4.dp)
  )
}

@Composable
private fun ProfileOptionGroup(
  title: String,
  content: @Composable () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    SettingsOverlineLabel(text = title)
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        content()
      }
    }
  }
}

@Composable
private fun ProfileOptionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(64.dp)
      .bouncyScale(
        interactionSource = interaction,
        scaleDown = 0.96f,
        dampingRatio = 0.75f,
        stiffness = 400f
      )
      .clickable(
        interactionSource = interaction,
        indication = null,
        onClick = onClick
      )
      .padding(horizontal = 16.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(eqColors.surfaceVariant),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = eqColors.accentPrimary,
        modifier = Modifier.size(20.dp)
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = eqColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = "Abrir $title",
      tint = eqColors.textTertiary,
      modifier = Modifier.size(22.dp)
    )
  }
}
