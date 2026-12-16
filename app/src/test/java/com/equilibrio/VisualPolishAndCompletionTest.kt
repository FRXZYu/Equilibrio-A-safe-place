package com.equilibrio

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.equilibrio.analysis.LifeAnalysisEngine
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.model.UserProfile
import androidx.compose.material3.MaterialTheme
import com.equilibrio.ui.screens.MainHomeScreen
import com.equilibrio.ui.theme.EquilibrioColors
import com.equilibrio.ui.theme.MyApplicationTheme
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class VisualPolishAndCompletionTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val sampleProfile = UserProfile(
    name = "Andrea",
    level = 2,
    rank = "Exploradora",
    exp = 240,
    expToday = 40,
    completedMissions = 5,
    activeStreakDays = 3
  )

  private val sampleReport = LifeAnalysisEngine.generateReport(
    mapOf(0 to 6, 1 to 7, 2 to 5, 3 to 8, 4 to 6, 5 to 7)
  )

  @Before
  fun setUp() {
    runBlocking {
      CloudSyncHelper.clearLocalUserData(composeRule.activity.applicationContext)
    }
    Settings.Global.putFloat(
      composeRule.activity.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1.0f
    )
  }

  @After
  fun tearDown() {
    Settings.Global.putFloat(
      composeRule.activity.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1.0f
    )
  }

  private fun setHomeContent() {
    kotlinx.coroutines.runBlocking {
      seedTestMissions(com.equilibrio.data.BalanceRepository(composeRule.activity.applicationContext))
    }
    composeRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        MainHomeScreen(
          userProfile = sampleProfile,
          report = sampleReport,
          onOpenReport = {},
          onUpdateGoal = {},
          onUpdateGoalWithReason = { _, _ -> },
          onUpdateProfileIdentity = { _, _, _ -> },
          onSignOut = null
        )
      }
    }
    composeRule.waitForIdle()
  }

  @Test
  fun six_dimension_colors_are_distinct_and_chromatic_in_light_and_dark_themes() {
    var lightPalette: EquilibrioColors? = null
    var darkPalette: EquilibrioColors? = null
    composeRule.setContent {
      MyApplicationTheme(darkTheme = false) {
        lightPalette = MaterialTheme.equilibrioColors
      }
      MyApplicationTheme(darkTheme = true) {
        darkPalette = MaterialTheme.equilibrioColors
      }
    }
    composeRule.waitForIdle()

    val light = lightPalette
    val dark = darkPalette
    assertNotNull(light)
    assertNotNull(dark)

    listOf(light!!, dark!!).forEach { palette ->
      val colors = (0..5).map { palette.dimensionColor(it) }
      assertEquals("All 6 dimension colors must be distinct", 6, colors.distinct().size)
      colors.forEachIndexed { idx, c ->
        val maxChannel = maxOf(c.red, c.green, c.blue)
        val minChannel = minOf(c.red, c.green, c.blue)
        val chroma = maxChannel - minChannel
        assertTrue(
          "Dimension $idx color must be chromatic (not gray), chroma=$chroma",
          chroma >= 0.08f
        )
      }
    }
  }

  @Test
  fun completing_active_mission_in_hoy_shows_undo_without_toast_and_undo_restores_card() {
    setHomeContent()
    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("btn_daily_complete_0").fetchSemanticsNodes().isNotEmpty()
    }

    composeRule.onNodeWithTag("hoy_scroll_container").performTouchInput { swipeUp() }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("btn_daily_complete_0").performClick()
    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("undo_completion_banner").fetchSemanticsNodes().isNotEmpty()
    }

    // Completar con jugo: sin toast invasivo y con banner Deshacer
    assertTrue(
      "Toast banner should not appear when completing a mission",
      composeRule.onAllNodesWithTag("equilibrio_toast_banner").fetchSemanticsNodes().isEmpty()
    )
    composeRule.onNodeWithTag("undo_completion_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_undo_completion").assertIsDisplayed()

    // Deshacer revierte la misión y oculta el banner
    composeRule.onNodeWithTag("btn_undo_completion").performClick()
    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("undo_completion_banner").fetchSemanticsNodes().isEmpty() &&
        composeRule.onAllNodesWithTag("btn_daily_complete_0").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("btn_daily_complete_0").assertIsDisplayed()
  }

  @Test
  fun reduced_motion_animator_scale_zero_completes_undoes_and_navigates_cleanly() {
    Settings.Global.putFloat(
      composeRule.activity.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      0f
    )
    setHomeContent()
    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("btn_daily_complete_0").fetchSemanticsNodes().isNotEmpty()
    }

    composeRule.onNodeWithTag("hoy_scroll_container").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_daily_complete_0").performClick()
    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("btn_undo_completion").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("btn_undo_completion").performClick()
    composeRule.waitForIdle()

    listOf("nav_tab_explorar", "nav_tab_logros", "nav_tab_semana", "nav_tab_hoy").forEach { tabTag ->
      composeRule.onNodeWithTag(tabTag).performClick()
      composeRule.waitForIdle()
    }
    composeRule.onNodeWithTag("hoy_static_hexagon_card").assertIsDisplayed()
  }
}
