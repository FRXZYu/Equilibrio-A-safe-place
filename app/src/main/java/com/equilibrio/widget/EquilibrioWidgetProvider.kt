package com.equilibrio.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import com.equilibrio.MainActivity
import com.equilibrio.R
import com.equilibrio.data.BalanceRepository
import com.equilibrio.ui.HomeTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class EquilibrioWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    if (appWidgetIds.isEmpty()) return
    updateWidgetsAsync(context, appWidgetManager, appWidgetIds)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle
  ) {
    updateWidgetsAsync(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    val action = intent.action
    if (
      action == Intent.ACTION_DATE_CHANGED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == ACTION_REFRESH_WIDGET
    ) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, EquilibrioWidgetProvider::class.java)
      val appWidgetIds = manager.getAppWidgetIds(component)
      if (appWidgetIds.isNotEmpty()) {
        updateWidgetsAsync(context, manager, appWidgetIds)
      }
    }
  }

  private fun updateWidgetsAsync(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val appContext = context.applicationContext
        val repository = BalanceRepository(appContext)
        repository.refreshDayIfNeeded()

        val todayPlan = repository.todayDailyPlan.first()
        val todayCompleted = repository.todayCompletedMissionIds.first()
        val realScoresFloat = repository.realScoresFloat.first()
        val userProfile = repository.userProfileFlow.first()
        val dailyGoalCount = repository.readAppPreferences().dailyGoalCount
        val allCompletions = repository.allCompletions.first()
        val frozenDates = repository.frozenDates.first()
        val todayKey = repository.dayKey.today()
        val monthLabel = SimpleDateFormat("MMMM yyyy", Locale("es", "ES"))
          .format(Date(repository.dayKey.currentMillis()))
          .replaceFirstChar { it.titlecase(Locale("es", "ES")) }

        val snapshot = EquilibrioWidgetCalculator.calculateSnapshot(
          todayPlanMissionIds = todayPlan.map { it.missionId },
          todayCompletedMissionIds = todayCompleted,
          realScoresFloat = realScoresFloat,
          activeStreakDays = userProfile.activeStreakDays,
          dailyGoalCount = dailyGoalCount,
          nextMissionId = todayPlan
            .sortedBy { it.slotIndex }
            .firstOrNull { it.missionId !in todayCompleted }
            ?.missionId,
          activeDates = allCompletions.map { it.date }.toSet() + frozenDates,
          todayKey = todayKey,
          monthLabel = monthLabel,
          hasCompletedToday = allCompletions.any { it.date == todayKey }
        )

        for (widgetId in appWidgetIds) {
          val options = appWidgetManager.getAppWidgetOptions(widgetId)
          val layoutMode = EquilibrioWidgetCalculator.resolveLayoutMode(
            minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
          )
          val views = buildRemoteViews(appContext, snapshot, layoutMode)
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_REFRESH_WIDGET = "com.equilibrio.widget.ACTION_REFRESH_EQUILIBRIO_WIDGET"
    private const val WIDGET_TAP_REQUEST_CODE = 4202
    private const val WIDGET_ACTION_REQUEST_CODE = 4203

    fun buildRemoteViews(
      context: Context,
      snapshot: EquilibrioWidgetSnapshot,
      layoutMode: WidgetLayoutMode
    ): RemoteViews {
      if (layoutMode == WidgetLayoutMode.EXPANDED_4X2) {
        return buildCalendarRemoteViews(context, snapshot)
      }

      val layoutRes = when (layoutMode) {
        WidgetLayoutMode.COMPACT_4X1 -> R.layout.widget_equilibrio_4x1
        WidgetLayoutMode.EXPANDED_4X2 -> R.layout.widget_equilibrio_calendar
      }
      val views = RemoteViews(context.packageName, layoutRes)

      val hexSizeDp = if (layoutMode == WidgetLayoutMode.COMPACT_4X1) 48f else 96f
      val hexSizePx = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        hexSizeDp,
        context.resources.displayMetrics
      ).toInt().coerceAtLeast(72)

      val hexBitmap = EquilibrioWidgetHexagonRenderer.renderForContext(
        context = context,
        realScores = snapshot.realScoresFloat,
        sizePx = hexSizePx
      )

      views.setImageViewBitmap(R.id.widget_hexagon_image, hexBitmap)
      views.setTextViewText(R.id.widget_missions_text, snapshot.missionsLabel)
      views.setTextViewText(R.id.widget_streak_text, snapshot.streakLabel)

      val tapIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_TARGET_TAB, HomeTab.HOY.index)
        putExtra(MainActivity.EXTRA_TARGET_DESTINATION, HomeTab.HOY.name)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_CLEAR_TOP or
          Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
      val pendingIntent = PendingIntent.getActivity(
        context,
        WIDGET_TAP_REQUEST_CODE,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

      val actionIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_TARGET_TAB, HomeTab.HOY.index)
        putExtra(MainActivity.EXTRA_TARGET_DESTINATION, HomeTab.HOY.name)
        snapshot.nextMissionId?.let { putExtra(MainActivity.EXTRA_TARGET_MISSION_ID, it) }
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_CLEAR_TOP or
          Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
      val actionPendingIntent = PendingIntent.getActivity(
        context,
        WIDGET_ACTION_REQUEST_CODE,
        actionIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      runCatching { views.setOnClickPendingIntent(R.id.widget_action_button, actionPendingIntent) }

      return views
    }

    /**
     * Calendario mensual de racha: mes arriba, puntitos por día y el número
     * grande de días de racha. Fuego en gris hasta completar hoy.
     */
    private fun buildCalendarRemoteViews(
      context: Context,
      snapshot: EquilibrioWidgetSnapshot
    ): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_equilibrio_calendar)
      val calendar = snapshot.calendar

      views.setTextViewText(R.id.widget_month_text, calendar.monthLabel.ifBlank { "Mes" })
      views.setTextViewText(R.id.widget_streak_big_text, snapshot.streakDays.toString())
      views.setTextViewText(R.id.widget_missions_text, snapshot.missionsLabel)
      views.setImageViewResource(
        R.id.widget_fire_image,
        if (snapshot.hasCompletedToday) R.drawable.ic_widget_flame else R.drawable.ic_widget_flame_gray
      )

      val weeksNeeded = ((calendar.firstDayOffset + calendar.daysInMonth + 6) / 7).coerceIn(1, 6)
      for (row in 0 until 6) {
        val rowId = context.resources.getIdentifier(
          "widget_week_row_$row", "id", context.packageName
        )
        if (rowId != 0 && row >= weeksNeeded) {
          views.setViewVisibility(rowId, android.view.View.GONE)
        }
      }

      for (index in 0 until 42) {
        val dotId = context.resources.getIdentifier(
          "widget_dot_$index", "id", context.packageName
        )
        if (dotId == 0) continue
        val dayNum = index - calendar.firstDayOffset + 1
        val dotRes = when {
          dayNum !in 1..calendar.daysInMonth -> R.drawable.bg_widget_dot_future
          dayNum in calendar.activeDays -> R.drawable.bg_widget_dot_active
          dayNum == calendar.todayDay -> R.drawable.bg_widget_dot_today_pending
          dayNum < calendar.todayDay -> R.drawable.bg_widget_dot_missed
          else -> R.drawable.bg_widget_dot_future
        }
        views.setImageViewResource(dotId, dotRes)
      }

      val tapIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_TARGET_TAB, HomeTab.HOY.index)
        putExtra(MainActivity.EXTRA_TARGET_DESTINATION, HomeTab.HOY.name)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_CLEAR_TOP or
          Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
      val pendingIntent = PendingIntent.getActivity(
        context,
        WIDGET_TAP_REQUEST_CODE,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

      val actionIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_TARGET_TAB, HomeTab.HOY.index)
        putExtra(MainActivity.EXTRA_TARGET_DESTINATION, HomeTab.HOY.name)
        snapshot.nextMissionId?.let { putExtra(MainActivity.EXTRA_TARGET_MISSION_ID, it) }
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
          Intent.FLAG_ACTIVITY_CLEAR_TOP or
          Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
      val actionPendingIntent = PendingIntent.getActivity(
        context,
        WIDGET_ACTION_REQUEST_CODE,
        actionIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      runCatching { views.setOnClickPendingIntent(R.id.widget_action_button, actionPendingIntent) }

      return views
    }
  }
}

object EquilibrioWidgetUpdater {
  fun requestUpdate(context: Context) {
    runCatching {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val component = ComponentName(appContext, EquilibrioWidgetProvider::class.java)
      val widgetIds = manager.getAppWidgetIds(component)
      if (widgetIds.isEmpty()) return

      val intent = Intent(appContext, EquilibrioWidgetProvider::class.java).apply {
        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
      }
      appContext.sendBroadcast(intent)
    }
  }
}
