package com.equilibrio.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.equilibrio.BuildConfig
import com.equilibrio.data.AccountAuthCoordinator
import com.equilibrio.data.AppPreferences
import com.equilibrio.data.AppThemeMode
import com.equilibrio.data.BalanceRepository
import com.equilibrio.data.FirstDayOfWeek
import com.equilibrio.data.NotificationPreferences
import com.equilibrio.data.ProfilePhotoStorage
import com.equilibrio.model.CosmeticCatalog
import com.equilibrio.model.CosmeticItem
import com.equilibrio.model.CosmeticType
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.components.NotificationsSettingsCard
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.EditorialSerif
import com.equilibrio.ui.theme.equilibrioColors
import com.equilibrio.updater.AppUpdateManager
import com.equilibrio.updater.AppUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsSection(
  val title: String,
  val subtitle: String,
  val icon: ImageVector
) {
  PROFILE(
    title = "Perfil",
    subtitle = "Tu nombre y foto de perfil",
    icon = Icons.Outlined.Person
  ),
  SHOP(
    title = "Tienda EXP",
    subtitle = "Temas, marcos y pausa de racha",
    icon = Icons.Outlined.WorkspacePremium
  ),
  SYNC(
    title = "Sincronización",
    subtitle = "Respaldo en la nube",
    icon = Icons.Outlined.Sync
  ),
  NOTIFICATIONS(
    title = "Notificaciones",
    subtitle = "Horario de avisos y guardián",
    icon = Icons.Outlined.Notifications
  ),
  HABITS(
    title = "Hábitos",
    subtitle = "Semana, objetivo diario y confirmación",
    icon = Icons.Outlined.EventRepeat
  )
}

enum class SettingsSheet {
  APPEARANCE,
  UPDATES,
  MESSAGES,
  ABOUT
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  userProfile: UserProfile,
  appPreferences: AppPreferences,
  notificationPreferences: NotificationPreferences,
  onBack: () -> Unit,
  onUpdateAppPreferences: (AppPreferences) -> Unit,
  onUpdateNotificationPreferences: (NotificationPreferences) -> Unit,
  onUpdateProfileIdentity: (name: String, zodiacSign: String, zodiacSymbol: String) -> Unit,
  onUpdateProfilePhoto: (String?) -> Unit = {},
  onShowFeedback: (String) -> Unit,
  onSyncNow: (onComplete: (Boolean, String) -> Unit) -> Unit = { cb -> cb(true, "Sincronizado") },
  unlockedCosmeticIds: Set<String> = emptySet(),
  isFrozenToday: Boolean = false,
  isFreezingStreak: Boolean = false,
  onPurchaseOrEquipCosmetic: (String) -> Unit = {},
  onFreezeStreak: () -> Unit = {},
  onConnectCloud: (openEmailDirectly: Boolean) -> Unit = {},
  onSignOut: (() -> Unit)? = null,
  onDeleteAccount: (() -> Unit)? = null,
  sharedTransitionScope: SharedTransitionScope? = null,
  settingsAnimatedVisibilityScope: AnimatedVisibilityScope? = null,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  var activeSection by remember { mutableStateOf<SettingsSection?>(null) }
  var activeSheet by remember { mutableStateOf<SettingsSheet?>(null) }

  BackHandler {
    when {
      activeSheet != null -> activeSheet = null
      activeSection != null -> activeSection = null
      else -> onBack()
    }
  }

  Surface(
    color = eqColors.canvasBackground,
    modifier = modifier
      .fillMaxSize()
      .testTag("settings_screen_root")
  ) {
    AnimatedContent(
      targetState = activeSection,
      transitionSpec = {
        if (targetState != null) {
          (slideInHorizontally(
            animationSpec = spring(
              dampingRatio = 0.82f,
              stiffness = Spring.StiffnessMediumLow
            )
          ) { it / 3 } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally { -it / 4 } + fadeOut(tween(160)))
        } else {
          (slideInHorizontally(
            animationSpec = spring(
              dampingRatio = 0.82f,
              stiffness = Spring.StiffnessMediumLow
            )
          ) { -it / 3 } + fadeIn(tween(220))) togetherWith
            (slideOutHorizontally { it / 4 } + fadeOut(tween(160)))
        }
      },
      label = "settings_section_transition",
      modifier = Modifier.fillMaxSize()
    ) { section ->
      if (section == null) {
        ProfileHubPanel(
          userProfile = userProfile,
          appPreferences = appPreferences,
          notificationPreferences = notificationPreferences,
          onBack = onBack,
          onSelectSection = { selected ->
            activeSection = selected
          },
          onOpenSheet = { sheet ->
            activeSheet = sheet
          },
          onSaveProfileInline = { newName ->
            onUpdateProfileIdentity(
              newName,
              userProfile.zodiacSign,
              userProfile.zodiacSymbol
            )
            onShowFeedback("Perfil actualizado")
          },
          onConnectCloud = onConnectCloud,
          onSignOut = onSignOut,
          onDeleteAccount = onDeleteAccount,
          sharedTransitionScope = sharedTransitionScope,
          animatedVisibilityScope = settingsAnimatedVisibilityScope,
          modifier = Modifier.fillMaxSize()
        )
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          SettingsLargeHeader(
            title = section.title,
            subtitle = section.subtitle,
            onBackClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              activeSection = null
            }
          )

          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
              verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
              when (section) {
                SettingsSection.PROFILE -> {
                  ProfileDetailScreen(
                    userProfile = userProfile,
                    onSaveName = { name ->
                      onUpdateProfileIdentity(name, userProfile.zodiacSign, userProfile.zodiacSymbol)
                      onShowFeedback("Perfil actualizado")
                    },
                    onUpdatePhoto = { photoUri ->
                      onUpdateProfilePhoto(photoUri)
                      onShowFeedback(if (photoUri == null) "Foto quitada" else "Foto actualizada")
                    }
                  )
                }

                SettingsSection.SHOP -> {
                  ShopDetailScreen(
                    userProfile = userProfile,
                    appPreferences = appPreferences,
                    unlockedCosmeticIds = unlockedCosmeticIds,
                    isFrozenToday = isFrozenToday,
                    isFreezingStreak = isFreezingStreak,
                    onPurchaseOrEquip = onPurchaseOrEquipCosmetic,
                    onFreezeStreak = onFreezeStreak
                  )
                }

                SettingsSection.SYNC -> {
                  SyncDetailScreen(
                    accountEmail = appPreferences.accountEmail,
                    completedMissionsCount = userProfile.completedMissions,
                    onConnectCloud = onConnectCloud,
                    onSyncNow = { onResult ->
                      onSyncNow { success, message ->
                        onShowFeedback(message)
                        onResult(success, message)
                      }
                    }
                  )
                }

                SettingsSection.NOTIFICATIONS -> {
                  NotificationsDetailScreen(
                    prefs = notificationPreferences,
                    onUpdatePrefs = onUpdateNotificationPreferences
                  )
                }

                SettingsSection.HABITS -> {
                  HabitsDetailScreen(
                    appPreferences = appPreferences,
                    onUpdateAppPreferences = onUpdateAppPreferences
                  )
                }
              }

              Spacer(modifier = Modifier.height(24.dp))
            }
          }
        }
      }
    }
  }

  // ModalBottomSheets para Apariencia, Actualizaciones y Acerca de
  activeSheet?.let { sheet ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { activeSheet = null },
      sheetState = sheetState,
      containerColor = eqColors.canvasBackground,
      contentColor = eqColors.textPrimary,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      dragHandle = {
        BottomSheetDefaults.DragHandle(color = eqColors.hairlineBorder)
      }
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 24.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        when (sheet) {
          SettingsSheet.APPEARANCE -> {
            AppearanceBottomSheetContent(
              currentMode = appPreferences.themeMode,
              onSelectMode = { mode ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateAppPreferences(appPreferences.copy(themeMode = mode))
              },
              hexagonWindowDays = appPreferences.hexagonWindowDays,
              onSelectHexagonWindow = { days ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateAppPreferences(appPreferences.copy(hexagonWindowDays = days))
              }
            )
          }

          SettingsSheet.UPDATES -> {
            UpdatesBottomSheetContent()
          }

          SettingsSheet.MESSAGES -> {
            MessagesEditorSheetContent()
          }

          SettingsSheet.ABOUT -> {
            AboutBottomSheetContent()
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsLargeHeader(
  title: String,
  subtitle: String,
  onBackClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val backInteraction = rememberBounceInteractionSource()

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 600.dp)
      .padding(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Surface(
      onClick = onBackClick,
      interactionSource = backInteraction,
      shape = CircleShape,
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier
        .size(48.dp)
        .bouncyScale(backInteraction, scaleDown = 0.90f)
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

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.displayLarge.copy(
          fontFamily = EditorialSerif,
          fontSize = 32.sp,
          lineHeight = 38.sp,
          fontWeight = FontWeight.Bold
        ),
        color = eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("settings_detail_title")
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

// ==========================================
// 1. PERFIL: FOTO Y NOMBRE (SIN ZODÍACO NI META)
// ==========================================
@Composable
private fun ProfileDetailScreen(
  userProfile: UserProfile,
  onSaveName: (String) -> Unit,
  onUpdatePhoto: (String?) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  var editedName by remember(userProfile.name) { mutableStateOf(userProfile.name) }
  var currentPhoto by remember(userProfile.photoUri) { mutableStateOf(userProfile.photoUri) }
  var photoLoadFailed by remember(currentPhoto) { mutableStateOf(false) }
  var isSavingPhoto by remember { mutableStateOf(false) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { pickedUri ->
    if (pickedUri != null) {
      isSavingPhoto = true
      scope.launch {
        val durable = withContext(Dispatchers.IO) {
          ProfilePhotoStorage.persistPickedPhotoToInternalStorage(context, pickedUri) ?: pickedUri.toString()
        }
        currentPhoto = durable
        photoLoadFailed = false
        isSavingPhoto = false
        onUpdatePhoto(durable)
      }
    }
  }

  val saveIdentityInteraction = rememberBounceInteractionSource()
  val changePhotoInteraction = rememberBounceInteractionSource()
  val removePhotoInteraction = rememberBounceInteractionSource()

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "FOTO DE PERFIL")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Surface(
          shape = CircleShape,
          color = eqColors.surfaceVariant,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier.size(64.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            val resolvedDetailPhoto = remember(currentPhoto) {
              ProfilePhotoStorage.resolveHighResPhotoUrl(currentPhoto)
            }
            if (!resolvedDetailPhoto.isNullOrBlank() && !photoLoadFailed) {
              AsyncImage(
                model = resolvedDetailPhoto,
                contentDescription = "Foto de perfil actual",
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                onError = { photoLoadFailed = true },
                modifier = Modifier
                  .fillMaxSize()
                  .clip(CircleShape)
              )
            } else {
              Text(
                text = editedName.trim().firstOrNull()?.uppercase() ?: "E",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = EditorialSerif,
                  fontWeight = FontWeight.Bold
                ),
                color = eqColors.textPrimary
              )
            }
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = if (currentPhoto.isNullOrBlank()) "Sin foto asignada" else "Tu retrato actual",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            TextButton(
              onClick = {
                if (!isSavingPhoto) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  runCatching {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                }
              },
              enabled = !isSavingPhoto,
              interactionSource = changePhotoInteraction,
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .bouncyScale(changePhotoInteraction, scaleDown = 0.96f)
                .testTag("btn_settings_change_photo")
            ) {
              Text(
                text = if (isSavingPhoto) "Guardando..." else if (currentPhoto.isNullOrBlank()) "Elegir foto" else "Cambiar foto",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = eqColors.accentText
              )
            }

            if (!currentPhoto.isNullOrBlank()) {
              TextButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPhoto = null
                  onUpdatePhoto(null)
                },
                interactionSource = removePhotoInteraction,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(removePhotoInteraction, scaleDown = 0.96f)
                  .testTag("btn_settings_remove_photo")
              ) {
                Text(
                  text = "Quitar",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                  color = eqColors.alertText
                )
              }
            }
          }
        }
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "IDENTIDAD")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = "Nombre",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textSecondary
        )
        TextField(
          value = editedName,
          onValueChange = { editedName = it },
          placeholder = { Text("¿Cómo prefieres que te llamemos?") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = TextFieldDefaults.colors(
            focusedContainerColor = eqColors.surfaceVariant,
            unfocusedContainerColor = eqColors.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = eqColors.textPrimary,
            unfocusedTextColor = eqColors.textPrimary,
            focusedPlaceholderColor = eqColors.textTertiary,
            unfocusedPlaceholderColor = eqColors.textTertiary,
            cursorColor = eqColors.accentPrimary
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_settings_profile_name")
        )
      }
    }
  }

  // Máximo un botón primario por pantalla
  Button(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onSaveName(editedName.trim())
    },
    enabled = editedName.isNotBlank(),
    interactionSource = saveIdentityInteraction,
    shape = RoundedCornerShape(50),
    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = eqColors.ctaPill,
      contentColor = eqColors.onCtaPill
    ),
    contentPadding = PaddingValues(vertical = 15.dp),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .bouncyScale(saveIdentityInteraction, scaleDown = 0.96f)
      .testTag("btn_save_profile_identity")
  ) {
    Text("Guardar cambios", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
  }
}

// ==========================================
// 2. SINCRONIZACIÓN: UNA SOLA CUENTA, SIN CERRAR SESIÓN
// ==========================================
private tailrec fun Context.findSettingsActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findSettingsActivity()
  else -> null
}

@Composable
private fun SyncDetailScreen(
  accountEmail: String,
  completedMissionsCount: Int,
  onConnectCloud: (openEmailDirectly: Boolean) -> Unit,
  onSyncNow: ((Boolean, String) -> Unit) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var summary by remember { mutableStateOf(AccountAuthCoordinator.summarizeLinkedProviders(context)) }
  var isSyncing by remember { mutableStateOf(false) }
  var lastSyncStatus by remember { mutableStateOf<String?>(null) }

  var isLinking by remember { mutableStateOf(false) }
  var showPasswordForm by remember { mutableStateOf(false) }
  var newPassword by remember { mutableStateOf("") }
  var linkFeedback by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    summary = AccountAuthCoordinator.summarizeLinkedProviders(context)
  }

  val isSignedInCloud = summary.email.isNotBlank() || accountEmail.isNotBlank()
  val singleAccountEmail = remember(summary.email, accountEmail) {
    summary.email.ifBlank { accountEmail }.ifBlank { "Modo local (sin cuenta)" }
  }
  val syncNowInteraction = rememberBounceInteractionSource()
  val connectGoogleInteraction = rememberBounceInteractionSource()
  val connectEmailInteraction = rememberBounceInteractionSource()
  val linkGoogleInteraction = rememberBounceInteractionSource()
  val openLinkPasswordInteraction = rememberBounceInteractionSource()
  val cancelLinkPasswordInteraction = rememberBounceInteractionSource()
  val linkPasswordInteraction = rememberBounceInteractionSource()

  // Sección 1: Cuenta o Guardar en la nube
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "CUENTA ACTIVA")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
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
              imageVector = Icons.Outlined.CloudDone,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = singleAccountEmail,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("sync_single_account_email")
            )
            Text(
              text = if (isSignedInCloud) {
                "$completedMissionsCount acciones guardadas en la nube"
              } else {
                "$completedMissionsCount acciones guardadas en este dispositivo"
              },
              style = MaterialTheme.typography.bodySmall,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)

        Text(
          text = lastSyncStatus ?: if (isSignedInCloud) {
            "Tus puntajes, hábitos, rachas y compras se restauran al iniciar sesión."
          } else {
            "Puedes seguir usando Equilibrio sin cuenta o guardar una copia en la nube."
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (lastSyncStatus != null) eqColors.accentText else eqColors.textSecondary,
          modifier = Modifier.padding(16.dp)
        )
      }
    }
  }

  if (!isSignedInCloud) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onConnectCloud(false)
        },
        interactionSource = connectGoogleInteraction,
        shape = RoundedCornerShape(50),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.ctaPill,
          contentColor = eqColors.onCtaPill
        ),
        contentPadding = PaddingValues(vertical = 15.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .bouncyScale(connectGoogleInteraction, scaleDown = 0.96f)
          .testTag("btn_sync_connect_google")
      ) {
        Text(
          text = "Guardar en la nube con Google",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
      }

      Button(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onConnectCloud(true)
        },
        interactionSource = connectEmailInteraction,
        shape = RoundedCornerShape(50),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.surfaceCard,
          contentColor = eqColors.textPrimary
        ),
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        contentPadding = PaddingValues(vertical = 14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .bouncyScale(connectEmailInteraction, scaleDown = 0.96f)
          .testTag("btn_sync_connect_email")
      ) {
        Text(
          text = "Usar correo y contraseña",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
      }
    }
    return
  }

  // Máximo un botón primario en Sincronización
  Button(
    onClick = {
      if (!isSyncing) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isSyncing = true
        onSyncNow { _, message ->
          isSyncing = false
          lastSyncStatus = message
        }
      }
    },
    enabled = !isSyncing,
    interactionSource = syncNowInteraction,
    shape = RoundedCornerShape(50),
    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = eqColors.ctaPill,
      contentColor = eqColors.onCtaPill
    ),
    contentPadding = PaddingValues(vertical = 15.dp),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .bouncyScale(syncNowInteraction, scaleDown = 0.96f)
      .testTag("btn_sync_now")
  ) {
    if (isSyncing) {
      CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        color = eqColors.onCtaPill,
        strokeWidth = 2.dp
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Sincronizando...",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
      )
    } else {
      Icon(
        imageVector = Icons.Outlined.CloudUpload,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Sincronizar ahora",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
      )
    }
  }

  // Sección 2: Métodos vinculados (acciones secundarias en texto)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "MÉTODOS DE ACCESO")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Fila Google
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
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
              imageVector = Icons.Outlined.Security,
              contentDescription = null,
              tint = if (summary.hasGoogle) eqColors.successText else eqColors.accentPrimary,
              modifier = Modifier.size(19.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Google",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = if (summary.hasGoogle) "Conectado" else "Sin vincular",
              style = MaterialTheme.typography.bodySmall,
              color = if (summary.hasGoogle) eqColors.successText else eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          if (!summary.hasGoogle && summary.email.isNotBlank()) {
            TextButton(
              onClick = {
                if (!isLinking) {
                  val activity = context.findSettingsActivity()
                  if (activity == null) {
                    linkFeedback = "No se pudo abrir el selector de Google."
                    return@TextButton
                  }
                  isLinking = true
                  linkFeedback = null
                  scope.launch {
                    val res = AccountAuthCoordinator.linkGoogleToCurrentUser(activity, credentialManager)
                    isLinking = false
                    res.fold(
                      onSuccess = { msg ->
                        linkFeedback = msg
                        summary = AccountAuthCoordinator.summarizeLinkedProviders(context)
                      },
                      onFailure = { err ->
                        linkFeedback = err.localizedMessage ?: "No se pudo vincular Google."
                      }
                    )
                  }
                }
              },
              enabled = !isLinking,
              interactionSource = linkGoogleInteraction,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .bouncyScale(linkGoogleInteraction, scaleDown = 0.96f)
                .testTag("btn_link_google_account")
            ) {
              Text(
                text = if (isLinking) "Vinculando..." else "Vincular",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = eqColors.accentText
              )
            }
          }
        }

        HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)

        // Fila Contraseña
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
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
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = if (summary.hasPassword) eqColors.successText else eqColors.accentPrimary,
              modifier = Modifier.size(19.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Contraseña",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = if (summary.hasPassword) "Conectada" else "Sin clave configurada",
              style = MaterialTheme.typography.bodySmall,
              color = if (summary.hasPassword) eqColors.successText else eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          if (!summary.hasPassword && summary.email.isNotBlank() && !showPasswordForm) {
            TextButton(
              onClick = { showPasswordForm = true },
              enabled = !isLinking,
              interactionSource = openLinkPasswordInteraction,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .bouncyScale(openLinkPasswordInteraction, scaleDown = 0.96f)
                .testTag("btn_open_link_password")
            ) {
              Text(
                text = "Añadir",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = eqColors.accentText
              )
            }
          }
        }

        if (!summary.hasPassword && summary.email.isNotBlank() && showPasswordForm) {
          HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            TextField(
              value = newPassword,
              onValueChange = { newPassword = it },
              placeholder = { Text("Nueva contraseña (mínimo 6 caracteres)") },
              singleLine = true,
              visualTransformation = PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              shape = RoundedCornerShape(14.dp),
              colors = TextFieldDefaults.colors(
                focusedContainerColor = eqColors.surfaceVariant,
                unfocusedContainerColor = eqColors.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = eqColors.textPrimary,
                unfocusedTextColor = eqColors.textPrimary,
                cursorColor = eqColors.accentPrimary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_link_password")
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
              TextButton(
                onClick = {
                  newPassword = ""
                  showPasswordForm = false
                },
                interactionSource = cancelLinkPasswordInteraction,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(cancelLinkPasswordInteraction, scaleDown = 0.96f)
              ) {
                Text("Cancelar", color = eqColors.textSecondary)
              }
              TextButton(
                onClick = {
                  if (!isLinking) {
                    isLinking = true
                    linkFeedback = null
                    scope.launch {
                      val res = AccountAuthCoordinator.linkPasswordToCurrentUser(context, newPassword)
                      isLinking = false
                      res.fold(
                        onSuccess = { msg ->
                          linkFeedback = msg
                          newPassword = ""
                          showPasswordForm = false
                          summary = AccountAuthCoordinator.summarizeLinkedProviders(context)
                        },
                        onFailure = { err ->
                          linkFeedback = err.localizedMessage ?: "No se pudo vincular la contraseña."
                        }
                      )
                    }
                  }
                },
                enabled = !isLinking && newPassword.length >= 6,
                interactionSource = linkPasswordInteraction,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(linkPasswordInteraction, scaleDown = 0.96f)
                  .testTag("btn_link_password_account")
              ) {
                Text(
                  text = if (isLinking) "Vinculando..." else "Guardar contraseña",
                  fontWeight = FontWeight.Bold,
                  color = eqColors.accentText
                )
              }
            }
          }
        }

        if (linkFeedback != null) {
          HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          Text(
            text = linkFeedback.orEmpty(),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = eqColors.accentText,
            modifier = Modifier.padding(16.dp)
          )
        }
      }
    }
  }
}

// ==========================================
// 2B. TIENDA EXP: TEMAS, MARCOS Y PAUSA DE RACHA
// ==========================================
@Composable
private fun ShopDetailScreen(
  userProfile: UserProfile,
  appPreferences: AppPreferences,
  unlockedCosmeticIds: Set<String>,
  isFrozenToday: Boolean,
  isFreezingStreak: Boolean,
  onPurchaseOrEquip: (String) -> Unit,
  onFreezeStreak: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = eqColors.heroSurface,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("card_shop_balance")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Tu EXP: ${userProfile.exp}",
          style = MaterialTheme.typography.headlineSmall.copy(
            fontFamily = EditorialSerif,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
          ),
          color = eqColors.onHeroSurface,
          modifier = Modifier.testTag("shop_exp_balance")
        )
        Text(
          text = "Nivel ${userProfile.level} · Gastar EXP no baja tu nivel",
          style = MaterialTheme.typography.bodySmall,
          color = eqColors.textSecondary
        )
      }
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(eqColors.secondaryContainer),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Outlined.WorkspacePremium,
          contentDescription = null,
          tint = eqColors.accentText,
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "TEMAS DE COLOR")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        val themes = CosmeticCatalog.themes()
        themes.forEachIndexed { idx, item ->
          val unlocked = item.isDefault || item.id in unlockedCosmeticIds
          val equipped = appPreferences.equippedThemeId == item.id
          ShopCosmeticRow(
            item = item,
            unlocked = unlocked,
            equipped = equipped,
            canAfford = userProfile.exp >= item.expCost,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onPurchaseOrEquip(item.id)
            }
          )
          if (idx < themes.lastIndex) {
            HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          }
        }
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "MARCOS DE AVATAR")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        val frames = CosmeticCatalog.frames()
        frames.forEachIndexed { idx, item ->
          val unlocked = item.isDefault || item.id in unlockedCosmeticIds
          val equipped = appPreferences.equippedFrameId == item.id
          ShopCosmeticRow(
            item = item,
            unlocked = unlocked,
            equipped = equipped,
            canAfford = userProfile.exp >= item.expCost,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onPurchaseOrEquip(item.id)
            }
          )
          if (idx < frames.lastIndex) {
            HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
          }
        }
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "RACHA")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      val canFreeze = !isFrozenToday &&
        !isFreezingStreak &&
        userProfile.activeStreakDays >= BalanceRepository.MIN_STREAK_FOR_FREEZE &&
        userProfile.exp >= BalanceRepository.STREAK_FREEZE_COST_EXP
      val actionLabel = when {
        isFrozenToday -> "Activa hoy"
        isFreezingStreak -> "..."
        userProfile.activeStreakDays < BalanceRepository.MIN_STREAK_FOR_FREEZE -> "Racha 2d+"
        else -> "${BalanceRepository.STREAK_FREEZE_COST_EXP} EXP"
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 68.dp)
          .padding(horizontal = 16.dp, vertical = 12.dp),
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
            imageVector = Icons.Outlined.AcUnit,
            contentDescription = null,
            tint = eqColors.accentPrimary,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Pausa de racha",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.textPrimary
          )
          Text(
            text = "Protege tu racha si hoy no puedes hacer misiones",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        val freezeStreakInteraction = rememberBounceInteractionSource()
        Surface(
          onClick = {
            if (canFreeze) {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onFreezeStreak()
            }
          },
          enabled = canFreeze,
          interactionSource = freezeStreakInteraction,
          shape = RoundedCornerShape(50),
          color = if (isFrozenToday) eqColors.secondaryContainer else if (canFreeze) eqColors.ctaPill else eqColors.surfaceVariant,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .bouncyScale(freezeStreakInteraction, scaleDown = 0.94f)
            .testTag("btn_shop_freeze_streak")
        ) {
          Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              fontFeatureSettings = "tnum"
            ),
            color = if (isFrozenToday) eqColors.accentText else if (canFreeze) eqColors.onCtaPill else eqColors.textTertiary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun ShopCosmeticRow(
  item: CosmeticItem,
  unlocked: Boolean,
  equipped: Boolean,
  canAfford: Boolean,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val previewColor = Color(item.previewHex)
  val interaction = rememberBounceInteractionSource()
  val enabled = !equipped && (unlocked || canAfford)
  val badgeLabel = when {
    equipped -> "Equipado"
    unlocked -> "Equipar"
    else -> "${item.expCost} EXP"
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 68.dp)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(
          if (item.type == CosmeticType.THEME_ACCENT) previewColor else eqColors.surfaceVariant
        ),
      contentAlignment = Alignment.Center
    ) {
      if (item.type == CosmeticType.AVATAR_FRAME) {
        Surface(
          shape = CircleShape,
          color = eqColors.surfaceCard,
          border = BorderStroke(if (item.isDefault) 1.dp else 2.5.dp, previewColor),
          modifier = Modifier.size(22.dp)
        ) {}
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = item.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = eqColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Surface(
      onClick = onClick,
      enabled = enabled,
      interactionSource = interaction,
      shape = RoundedCornerShape(50),
      color = when {
        equipped -> eqColors.secondaryContainer
        unlocked -> eqColors.surfaceVariant
        canAfford -> eqColors.ctaPill
        else -> eqColors.surfaceVariant
      },
      border = if (unlocked && !equipped) BorderStroke(0.8.dp, eqColors.hairlineBorder) else null,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .bouncyScale(interaction, scaleDown = 0.96f)
        .testTag("btn_shop_item_${item.id}")
    ) {
      Text(
        text = badgeLabel,
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        color = when {
          equipped -> eqColors.accentText
          unlocked -> eqColors.textPrimary
          canAfford -> eqColors.onCtaPill
          else -> eqColors.textTertiary
        },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
      )
    }
  }
}

// ==========================================
// 3. NOTIFICACIONES: SIN CONGELAR RACHA
// ==========================================
@Composable
private fun NotificationsDetailScreen(
  prefs: NotificationPreferences,
  onUpdatePrefs: (NotificationPreferences) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "AVISOS")
    NotificationsSettingsCard(
      prefs = prefs,
      onUpdatePrefs = onUpdatePrefs
    )
  }
}

// ==========================================
// 4. HÁBITOS: SEMANA, OBJETIVO DIARIO Y CONFIRMACIÓN
// ==========================================
@Composable
private fun HabitsDetailScreen(
  appPreferences: AppPreferences,
  onUpdateAppPreferences: (AppPreferences) -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "SEMANA Y RITMO")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Primer día de la semana
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Primer día de la semana",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary
            )
            Text(
              text = "Orden del calendario en Semana",
              style = MaterialTheme.typography.bodySmall,
              color = eqColors.textSecondary
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            WeekStartOptionCard(
              label = "Domingo",
              sequence = "D · L · M · X · J · V · S",
              isSelected = appPreferences.firstDayOfWeek == FirstDayOfWeek.SUNDAY,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateAppPreferences(appPreferences.copy(firstDayOfWeek = FirstDayOfWeek.SUNDAY))
              },
              modifier = Modifier
                .weight(1f)
                .testTag("btn_first_day_sunday")
            )

            WeekStartOptionCard(
              label = "Lunes",
              sequence = "L · M · X · J · V · S · D",
              isSelected = appPreferences.firstDayOfWeek == FirstDayOfWeek.MONDAY,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateAppPreferences(appPreferences.copy(firstDayOfWeek = FirstDayOfWeek.MONDAY))
              },
              modifier = Modifier
                .weight(1f)
                .testTag("btn_first_day_monday")
            )
          }
        }

        HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)

        // Objetivo diario (1-6)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Objetivo diario",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
              Text(
                text = "Acciones sugeridas cada día",
                style = MaterialTheme.typography.bodySmall,
                color = eqColors.textSecondary
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${appPreferences.dailyGoalCount} / día",
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.accentText,
              modifier = Modifier.testTag("txt_daily_goal_count")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            val minusInteraction = rememberBounceInteractionSource()
            val plusInteraction = rememberBounceInteractionSource()

            Surface(
              onClick = {
                if (appPreferences.dailyGoalCount > 1) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onUpdateAppPreferences(
                    appPreferences.copy(dailyGoalCount = appPreferences.dailyGoalCount - 1)
                  )
                }
              },
              enabled = appPreferences.dailyGoalCount > 1,
              interactionSource = minusInteraction,
              shape = CircleShape,
              color = eqColors.surfaceVariant,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier
                .size(48.dp)
                .bouncyScale(minusInteraction, scaleDown = 0.88f)
                .testTag("btn_daily_goal_minus")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.Remove,
                  contentDescription = "Disminuir objetivo diario",
                  tint = if (appPreferences.dailyGoalCount > 1) eqColors.textPrimary else eqColors.textTertiary,
                  modifier = Modifier.size(20.dp)
                )
              }
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              (1..6).forEach { count ->
                val selected = appPreferences.dailyGoalCount == count
                val chipInteraction = rememberBounceInteractionSource()
                Surface(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateAppPreferences(appPreferences.copy(dailyGoalCount = count))
                  },
                  interactionSource = chipInteraction,
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) eqColors.ctaPill else eqColors.surfaceVariant,
                  border = BorderStroke(
                    0.8.dp,
                    if (selected) eqColors.ctaPill else eqColors.hairlineBorder
                  ),
                  modifier = Modifier
                    .size(36.dp)
                    .bouncyScale(chipInteraction, scaleDown = 0.88f)
                    .testTag("chip_daily_goal_$count")
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "$count",
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                      ),
                      color = if (selected) eqColors.onCtaPill else eqColors.textPrimary
                    )
                  }
                }
              }
            }

            Surface(
              onClick = {
                if (appPreferences.dailyGoalCount < 6) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onUpdateAppPreferences(
                    appPreferences.copy(dailyGoalCount = appPreferences.dailyGoalCount + 1)
                  )
                }
              },
              enabled = appPreferences.dailyGoalCount < 6,
              interactionSource = plusInteraction,
              shape = CircleShape,
              color = eqColors.surfaceVariant,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier
                .size(48.dp)
                .bouncyScale(plusInteraction, scaleDown = 0.88f)
                .testTag("btn_daily_goal_plus")
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = "Aumentar objetivo diario",
                  tint = if (appPreferences.dailyGoalCount < 6) eqColors.textPrimary else eqColors.textTertiary,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
        }
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SettingsOverlineLabel(text = "CONFIRMACIÓN")
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 64.dp)
          .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(eqColors.surfaceVariant),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Outlined.Verified,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(19.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Confirmación de hábitos",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary
            )
            Text(
              text = "Preguntar antes de marcar un hábito",
              style = MaterialTheme.typography.bodySmall,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
          checked = appPreferences.confirmHabitCompletion,
          onCheckedChange = { enabled ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onUpdateAppPreferences(appPreferences.copy(confirmHabitCompletion = enabled))
          },
          colors = SwitchDefaults.colors(
            checkedThumbColor = eqColors.onAccentPrimary,
            checkedTrackColor = eqColors.accentPrimary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = eqColors.textSecondary,
            uncheckedTrackColor = eqColors.surfaceVariant,
            uncheckedBorderColor = Color.Transparent
          ),
          modifier = Modifier.testTag("switch_confirm_habits")
        )
      }
    }
  }
}

@Composable
private fun WeekStartOptionCard(
  label: String,
  sequence: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  val bg by animateColorAsState(
    targetValue = if (isSelected) eqColors.secondaryContainer else eqColors.surfaceVariant,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "week_start_bg_$label"
  )

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(16.dp),
    color = bg,
    border = BorderStroke(
      0.8.dp,
      if (isSelected) eqColors.accentPrimary.copy(alpha = 0.5f) else eqColors.hairlineBorder
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .bouncyScale(interaction, scaleDown = 0.94f)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = if (isSelected) eqColors.onSecondaryContainer else eqColors.textPrimary
        )
        if (isSelected) {
          Icon(
            imageVector = Icons.Default.Check,
            contentDescription = "Seleccionado",
            tint = eqColors.accentText,
            modifier = Modifier.size(16.dp)
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = sequence,
        style = MaterialTheme.typography.labelSmall,
        color = if (isSelected) eqColors.onSecondaryContainer.copy(alpha = 0.80f) else eqColors.textSecondary
      )
    }
  }
}

// ==========================================
// 5. SHEETS MODALES: APARIENCIA, ACTUALIZACIONES, ACERCA DE
// ==========================================
@Composable
private fun AppearanceBottomSheetContent(
  currentMode: AppThemeMode,
  onSelectMode: (AppThemeMode) -> Unit,
  hexagonWindowDays: Int = 14,
  onSelectHexagonWindow: (Int) -> Unit = {}
) {
  val eqColors = MaterialTheme.equilibrioColors

  Column(
    modifier = Modifier.testTag("sheet_appearance"),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Apariencia",
        style = MaterialTheme.typography.headlineLarge.copy(
          fontFamily = EditorialSerif,
          fontSize = 28.sp,
          fontWeight = FontWeight.Bold
        ),
        color = eqColors.textPrimary
      )
      Text(
        text = "Elige cómo se siente mejor tu espacio.",
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary
      )
    }

    SettingsOverlineLabel(text = "TEMA")

    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        AppearanceOptionRow(
          title = "Claro",
          subtitle = "Lienzo editorial luminoso",
          icon = Icons.Outlined.LightMode,
          isSelected = currentMode == AppThemeMode.LIGHT,
          onClick = { onSelectMode(AppThemeMode.LIGHT) },
          testTag = "btn_theme_light"
        )
        HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
        AppearanceOptionRow(
          title = "Oscuro",
          subtitle = "Paleta serena para descansar la vista",
          icon = Icons.Outlined.DarkMode,
          isSelected = currentMode == AppThemeMode.DARK,
          onClick = { onSelectMode(AppThemeMode.DARK) },
          testTag = "btn_theme_dark"
        )
        HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
        AppearanceOptionRow(
          title = "Automático del sistema",
          subtitle = "Se adapta al tema de tu dispositivo",
          icon = Icons.Outlined.Contrast,
          isSelected = currentMode == AppThemeMode.SYSTEM,
          onClick = { onSelectMode(AppThemeMode.SYSTEM) },
          testTag = "btn_theme_system"
        )
      }
    }

    SettingsOverlineLabel(text = "HEXÁGONO")

    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "Ventana de equilibrio",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.textPrimary
        )
        Text(
          text = "Cuántos días mira el hexágono. Menos días reacciona más rápido; más días, más estable.",
          style = MaterialTheme.typography.bodySmall,
          color = eqColors.textSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(7 to "Semana", 14 to "Quincena", 30 to "Mes").forEach { (days, label) ->
            val selected = hexagonWindowDays == days
            val hexagonWindowInteraction = rememberBounceInteractionSource()
            Surface(
              onClick = { onSelectHexagonWindow(days) },
              interactionSource = hexagonWindowInteraction,
              shape = RoundedCornerShape(14.dp),
              color = if (selected) eqColors.accentPrimary else eqColors.surfaceVariant,
              modifier = Modifier
                .weight(1f)
                .bouncyScale(hexagonWindowInteraction, scaleDown = 0.94f)
                .testTag("btn_hexagon_window_$days")
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = if (selected) eqColors.onAccentPrimary else eqColors.textPrimary
                )
                Text(
                  text = "$days días",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) eqColors.onAccentPrimary.copy(alpha = 0.8f) else eqColors.textTertiary
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppearanceOptionRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit,
  testTag: String
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  val checkScale by animateFloatAsState(
    targetValue = if (isSelected) 1f else 0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "theme_check_$title"
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(64.dp)
      .bouncyScale(interaction, scaleDown = 0.98f)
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
        .background(if (isSelected) eqColors.secondaryContainer else eqColors.surfaceVariant),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isSelected) eqColors.accentText else eqColors.accentPrimary,
        modifier = Modifier.size(19.dp)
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
    if (isSelected) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = "Seleccionado",
        tint = eqColors.accentText,
        modifier = Modifier
          .size(20.dp)
          .graphicsLayer {
            scaleX = checkScale
            scaleY = checkScale
          }
      )
    }
  }
}

@Composable
private fun UpdatesBottomSheetContent() {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current
  val updateState by AppUpdateManager.updateState.collectAsStateWithLifecycle()

  val unknownSourcesLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) {
    AppUpdateManager.refreshPermissionStateIfNeeded(context)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        AppUpdateManager.refreshPermissionStateIfNeeded(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  Column(
    modifier = Modifier.testTag("sheet_updates"),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Actualizaciones",
        style = MaterialTheme.typography.headlineLarge.copy(
          fontFamily = EditorialSerif,
          fontSize = 28.sp,
          fontWeight = FontWeight.Bold
        ),
        color = eqColors.textPrimary
      )
      Text(
        text = "Versión instalada v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary
      )
    }

    SettingsOverlineLabel(text = "GITHUB RELEASES")

    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("card_about_updater")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        when (val current = updateState) {
          AppUpdateState.Idle -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(eqColors.surfaceVariant),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Outlined.SystemUpdate,
                  contentDescription = null,
                  tint = eqColors.accentPrimary,
                  modifier = Modifier.size(20.dp)
                )
              }
              Text(
                text = "Comprueba si hay una nueva compilación disponible.",
                style = MaterialTheme.typography.bodyMedium,
                color = eqColors.textSecondary,
                modifier = Modifier.weight(1f)
              )
            }

            val checkInteraction = rememberBounceInteractionSource()
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { AppUpdateManager.checkForUpdates(context) }
              },
              interactionSource = checkInteraction,
              shape = RoundedCornerShape(50),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.ctaPill,
                contentColor = eqColors.onCtaPill
              ),
              contentPadding = PaddingValues(vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .bouncyScale(checkInteraction, scaleDown = 0.96f)
                .testTag("btn_check_updates")
            ) {
              Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Buscar actualizaciones",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
            }
          }

          AppUpdateState.Checking -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_state_checking"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = eqColors.accentPrimary
              )
              Text(
                text = "Consultando la última versión en GitHub...",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = eqColors.textPrimary
              )
            }
          }

          is AppUpdateState.UpToDate -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_state_up_to_date"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = eqColors.successText,
                modifier = Modifier.size(22.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Estás al día",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
                Text(
                  text = "Ya tienes v${current.currentVersionName} (${current.currentVersionCode}).",
                  style = MaterialTheme.typography.bodySmall,
                  color = eqColors.textSecondary
                )
              }
            }

            val recheckInteraction = rememberBounceInteractionSource()
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { AppUpdateManager.checkForUpdates(context) }
              },
              interactionSource = recheckInteraction,
              shape = RoundedCornerShape(50),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.ctaPill,
                contentColor = eqColors.onCtaPill
              ),
              contentPadding = PaddingValues(vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .bouncyScale(recheckInteraction, scaleDown = 0.96f)
                .testTag("btn_check_updates")
            ) {
              Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Buscar de nuevo",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
            }
          }

          is AppUpdateState.Available -> {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_state_available"),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "Disponible: v${current.release.versionName} (${current.release.versionCode})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textPrimary
              )
              if (current.release.changelog.isNotBlank()) {
                Text(
                  text = current.release.changelog,
                  style = MaterialTheme.typography.bodySmall,
                  color = eqColors.textSecondary
                )
              }
            }

            if (current.needsUnknownSourcesPermission) {
              HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Activa «Instalar apps desconocidas» para actualizar directamente.",
                  style = MaterialTheme.typography.bodySmall,
                  color = eqColors.textSecondary
                )
                val unknownSourcesInteraction = rememberBounceInteractionSource()
                TextButton(
                  interactionSource = unknownSourcesInteraction,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    runCatching {
                      unknownSourcesLauncher.launch(AppUpdateManager.buildUnknownSourcesSettingsIntent(context))
                    }
                  },
                  contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bouncyScale(unknownSourcesInteraction, scaleDown = 0.96f)
                    .testTag("btn_enable_unknown_sources")
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = eqColors.accentText,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Abrir permiso del sistema",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.accentText
                  )
                }
              }
            }

            val downloadInteraction = rememberBounceInteractionSource()
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch { AppUpdateManager.downloadAndInstall(context, current.release) }
              },
              interactionSource = downloadInteraction,
              shape = RoundedCornerShape(50),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.ctaPill,
                contentColor = eqColors.onCtaPill
              ),
              contentPadding = PaddingValues(vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .bouncyScale(downloadInteraction, scaleDown = 0.96f)
                .testTag("btn_download_install_update")
            ) {
              Icon(imageVector = Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Descargar e instalar",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
            }

            Text(
              text = "Si Play Protect pide analizar la app, elige «Instalar sin analizar». Es normal en apps fuera de Play: el APK ya se verificó con su checksum.",
              style = MaterialTheme.typography.bodySmall,
              color = eqColors.textSecondary,
              modifier = Modifier.testTag("updater_play_protect_hint")
            )
          }

          is AppUpdateState.Downloading -> {
            val percent = (current.progress * 100f).toInt().coerceIn(0, 100)
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_state_downloading"),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (current.verifying) {
                    "Verificando firma SHA-256..."
                  } else {
                    "Descargando v${current.release.versionName}..."
                  },
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
                Text(
                  text = if (current.verifying) "100%" else "$percent%",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.accentText
                )
              }
              if (current.verifying || current.totalBytes <= 0L) {
                LinearProgressIndicator(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                  color = eqColors.accentPrimary,
                  trackColor = eqColors.surfaceVariant,
                  strokeCap = StrokeCap.Round
                )
              } else {
                LinearProgressIndicator(
                  progress = { current.progress.coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                  color = eqColors.accentPrimary,
                  trackColor = eqColors.surfaceVariant,
                  strokeCap = StrokeCap.Round
                )
              }
            }
          }

          is AppUpdateState.Installing -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_state_installing"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = eqColors.accentPrimary
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Instalando v${current.release.versionName}...",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
                Text(
                  text = "Acepta la confirmación del sistema si aparece.",
                  style = MaterialTheme.typography.bodySmall,
                  color = eqColors.textSecondary
                )
              }
            }
          }

          is AppUpdateState.Error -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("updater_state_error"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = eqColors.alertText,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = current.message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = eqColors.alertText,
                modifier = Modifier.weight(1f)
              )
            }

            val retryInteraction = rememberBounceInteractionSource()
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                  if (current.canRetryInstall && current.lastRelease != null) {
                    AppUpdateManager.downloadAndInstall(context, current.lastRelease)
                  } else {
                    AppUpdateManager.checkForUpdates(context)
                  }
                }
              },
              interactionSource = retryInteraction,
              shape = RoundedCornerShape(50),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.ctaPill,
                contentColor = eqColors.onCtaPill
              ),
              contentPadding = PaddingValues(vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .bouncyScale(retryInteraction, scaleDown = 0.96f)
                .testTag("btn_retry_update")
            ) {
              Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Reintentar",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AboutBottomSheetContent() {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val heartScale = remember { Animatable(if (animScale <= 0f) 1f else 0.86f) }
  LaunchedEffect(animScale) {
    if (animScale <= 0f) {
      heartScale.snapTo(1f)
    } else {
      heartScale.animateTo(
        targetValue = 1f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)
      )
    }
  }

  Column(
    modifier = Modifier.testTag("sheet_about"),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = eqColors.surfaceCard,
      border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("card_about_dedication")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Surface(
          shape = CircleShape,
          color = eqColors.alertBadge,
          modifier = Modifier.size(64.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Favorite,
              contentDescription = "Con cariño",
              tint = eqColors.alertText,
              modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                  scaleX = heartScale.value
                  scaleY = heartScale.value
                }
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "Equilibrio",
          style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = EditorialSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp
          ),
          color = eqColors.textPrimary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "Equilibrio está exclusivamente hecha para Kirenia Gutiérrez. Con amor, Juan Burdick",
          style = MaterialTheme.typography.titleLarge.copy(
            fontFamily = EditorialSerif,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Medium
          ),
          color = eqColors.textPrimary,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "Versión ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
          style = MaterialTheme.typography.bodySmall,
          color = eqColors.textSecondary,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}
