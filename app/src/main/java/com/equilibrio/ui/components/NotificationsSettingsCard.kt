package com.equilibrio.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.data.NotificationPreferences
import com.equilibrio.notifications.NotificationHelper
import com.equilibrio.ui.theme.equilibrioColors
import java.util.Locale

private enum class PendingNotificationAction {
  NONE,
  ENABLE_DAILY,
  ENABLE_GUARDIAN
}

@Composable
fun NotificationsSettingsCard(
  prefs: NotificationPreferences,
  onUpdatePrefs: (NotificationPreferences) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  var hasPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
  var showPermissionSheet by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }
  var pendingAction by remember { mutableStateOf(PendingNotificationAction.NONE) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasPermission = granted || NotificationHelper.hasNotificationPermission(context)
    if (hasPermission) {
      when (pendingAction) {
        PendingNotificationAction.ENABLE_DAILY -> {
          onUpdatePrefs(
            prefs.copy(
              dailyReminderEnabled = true,
              hasPromptedNotificationPermission = true
            )
          )
        }
        PendingNotificationAction.ENABLE_GUARDIAN -> {
          onUpdatePrefs(
            prefs.copy(
              streakGuardianEnabled = true,
              hasPromptedNotificationPermission = true
            )
          )
        }
        PendingNotificationAction.NONE -> {
          onUpdatePrefs(prefs.copy(hasPromptedNotificationPermission = true))
        }
      }
    }
    pendingAction = PendingNotificationAction.NONE
  }

  fun requestWithGentleContext(action: PendingNotificationAction) {
    pendingAction = action
    if (NotificationHelper.hasNotificationPermission(context)) {
      hasPermission = true
      when (action) {
        PendingNotificationAction.ENABLE_DAILY ->
          onUpdatePrefs(prefs.copy(dailyReminderEnabled = true, hasPromptedNotificationPermission = true))
        PendingNotificationAction.ENABLE_GUARDIAN ->
          onUpdatePrefs(prefs.copy(streakGuardianEnabled = true, hasPromptedNotificationPermission = true))
        PendingNotificationAction.NONE -> Unit
      }
      pendingAction = PendingNotificationAction.NONE
    } else {
      showPermissionSheet = true
    }
  }

  val eqColors = MaterialTheme.equilibrioColors
  val timeInteraction = rememberBounceInteractionSource()
  val formattedTime = String.format(Locale.US, "%02d:%02d", prefs.dailyReminderHour, prefs.dailyReminderMinute)
  val switchColors = SwitchDefaults.colors(
    checkedThumbColor = eqColors.onAccentPrimary,
    checkedTrackColor = eqColors.accentPrimary,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = eqColors.textSecondary,
    uncheckedTrackColor = eqColors.surfaceVariant,
    uncheckedBorderColor = Color.Transparent
  )

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier
      .fillMaxWidth()
      .testTag("card_plan_notifications")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // 1. Recordatorio diario
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp)
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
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
              imageVector = Icons.Outlined.Notifications,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(19.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Recordatorio diario",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Un aviso al día si tienes acciones pendientes",
              style = MaterialTheme.typography.bodySmall,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
          checked = prefs.dailyReminderEnabled,
          onCheckedChange = { enabled ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (enabled) {
              requestWithGentleContext(PendingNotificationAction.ENABLE_DAILY)
            } else {
              onUpdatePrefs(prefs.copy(dailyReminderEnabled = false))
            }
          },
          colors = switchColors,
          modifier = Modifier.testTag("switch_daily_reminder")
        )
      }

      HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)

      // 2. Hora del recordatorio
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp)
          .bouncyScale(timeInteraction, scaleDown = 0.96f)
          .clickable(
            interactionSource = timeInteraction,
            indication = null,
            onClick = { showTimePicker = true }
          )
          .padding(horizontal = 16.dp)
          .testTag("btn_daily_reminder_time"),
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
            imageVector = Icons.Outlined.Schedule,
            contentDescription = "Elegir hora del recordatorio",
            tint = eqColors.accentPrimary,
            modifier = Modifier.size(19.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Hora del aviso",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Toca para ajustar la hora",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = formattedTime,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
          ),
          color = eqColors.accentText
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          tint = eqColors.textTertiary,
          modifier = Modifier.size(20.dp)
        )
      }

      HorizontalDivider(thickness = 0.8.dp, color = eqColors.hairlineBorder)

      // 3. Guardián de racha
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp)
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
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
              imageVector = Icons.Outlined.Shield,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(19.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Guardián de racha",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Tras las 21:00 si tienes racha ≥ 2 días",
              style = MaterialTheme.typography.bodySmall,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
          checked = prefs.streakGuardianEnabled,
          onCheckedChange = { enabled ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (enabled) {
              requestWithGentleContext(PendingNotificationAction.ENABLE_GUARDIAN)
            } else {
              onUpdatePrefs(prefs.copy(streakGuardianEnabled = false))
            }
          },
          colors = switchColors,
          modifier = Modifier.testTag("switch_streak_guardian")
        )
      }
    }
  }

  if (showPermissionSheet) {
    NotificationPermissionModal(
      onConfirm = {
        showPermissionSheet = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          runCatching { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        } else {
          hasPermission = true
          when (pendingAction) {
            PendingNotificationAction.ENABLE_DAILY ->
              onUpdatePrefs(prefs.copy(dailyReminderEnabled = true, hasPromptedNotificationPermission = true))
            PendingNotificationAction.ENABLE_GUARDIAN ->
              onUpdatePrefs(prefs.copy(streakGuardianEnabled = true, hasPromptedNotificationPermission = true))
            PendingNotificationAction.NONE ->
              onUpdatePrefs(prefs.copy(hasPromptedNotificationPermission = true))
          }
          pendingAction = PendingNotificationAction.NONE
        }
      },
      onDismiss = {
        showPermissionSheet = false
        pendingAction = PendingNotificationAction.NONE
        onUpdatePrefs(prefs.copy(hasPromptedNotificationPermission = true))
      }
    )
  }

  if (showTimePicker) {
    ReminderTimePickerDialog(
      initialHour = prefs.dailyReminderHour,
      initialMinute = prefs.dailyReminderMinute,
      onConfirm = { hour, minute ->
        showTimePicker = false
        onUpdatePrefs(prefs.copy(dailyReminderHour = hour, dailyReminderMinute = minute))
      },
      onDismiss = { showTimePicker = false }
    )
  }
}

@Composable
fun NotificationPermissionModal(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val confirmInteraction = rememberBounceInteractionSource()
  val dismissInteraction = rememberBounceInteractionSource()

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = eqColors.canvasBackground,
    shape = RoundedCornerShape(26.dp),
    icon = {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(eqColors.accentPrimary.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Outlined.NotificationsActive,
          contentDescription = null,
          tint = eqColors.accentPrimary,
          modifier = Modifier.size(26.dp)
        )
      }
    },
    title = {
      Text(
        text = "Recordatorios a tu ritmo",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = eqColors.textPrimary
      )
    },
    text = {
      Text(
        text = "Te avisamos una vez al día, sin spam. Puedes ajustar la hora o apagar cada aviso cuando quieras.",
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
        color = eqColors.textSecondary
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        interactionSource = confirmInteraction,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.ctaPill,
          contentColor = eqColors.onCtaPill
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier
          .bouncyScale(confirmInteraction, scaleDown = 0.96f)
          .testTag("btn_confirm_notification_permission")
      ) {
        Text("Activar avisos", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        interactionSource = dismissInteraction,
        modifier = Modifier
          .bouncyScale(dismissInteraction)
          .testTag("btn_dismiss_notification_permission")
      ) {
        Text("Ahora no", color = eqColors.textSecondary, fontWeight = FontWeight.Medium)
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
  initialHour: Int,
  initialMinute: Int,
  onConfirm: (Int, Int) -> Unit,
  onDismiss: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val timeState = rememberTimePickerState(
    initialHour = initialHour,
    initialMinute = initialMinute,
    is24Hour = true
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = eqColors.canvasBackground,
    shape = RoundedCornerShape(26.dp),
    title = {
      Text(
        text = "Elige la hora de tu recordatorio",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = eqColors.textPrimary
      )
    },
    text = {
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        TimePicker(
          state = timeState,
          colors = TimePickerDefaults.colors(
            containerColor = eqColors.canvasBackground,
            clockDialColor = eqColors.surfaceVariant,
            clockDialSelectedContentColor = eqColors.onAccentPrimary,
            clockDialUnselectedContentColor = eqColors.textPrimary,
            selectorColor = eqColors.accentPrimary,
            periodSelectorBorderColor = Color.Transparent,
            periodSelectorSelectedContainerColor = eqColors.accentPrimary,
            periodSelectorUnselectedContainerColor = eqColors.surfaceCard,
            periodSelectorSelectedContentColor = eqColors.onAccentPrimary,
            periodSelectorUnselectedContentColor = eqColors.textSecondary,
            timeSelectorSelectedContainerColor = eqColors.accentPrimary,
            timeSelectorUnselectedContainerColor = eqColors.surfaceVariant,
            timeSelectorSelectedContentColor = eqColors.onAccentPrimary,
            timeSelectorUnselectedContentColor = eqColors.textPrimary
          )
        )
      }
    },
    confirmButton = {
      val timeConfirmInteraction = rememberBounceInteractionSource()
      Button(
        onClick = { onConfirm(timeState.hour, timeState.minute) },
        interactionSource = timeConfirmInteraction,
        modifier = Modifier.bouncyScale(timeConfirmInteraction, scaleDown = 0.96f),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.ctaPill,
          contentColor = eqColors.onCtaPill
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
      ) {
        Text("Guardar hora", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      val timeCancelInteraction = rememberBounceInteractionSource()
      TextButton(
        onClick = onDismiss,
        interactionSource = timeCancelInteraction,
        modifier = Modifier.bouncyScale(timeCancelInteraction, scaleDown = 0.96f)
      ) {
        Text("Cancelar", color = eqColors.textSecondary)
      }
    }
  )
}
