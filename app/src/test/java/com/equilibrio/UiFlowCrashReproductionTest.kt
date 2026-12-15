package com.equilibrio

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.equilibrio.analysis.LifeAnalysisEngine
import com.equilibrio.data.CloudSyncHelper
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.screens.DimensionDetailDialog
import com.equilibrio.ui.screens.MainHomeScreen
import com.equilibrio.ui.screens.NameInputScreen
import com.equilibrio.ui.theme.MyApplicationTheme
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class UiFlowCrashReproductionTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val sampleProfile = UserProfile(
    name = "Andrea",
    zodiacSign = "",
    zodiacSymbol = "",
    monthlyGoal = "Dormir 8 horas y cuidar mi calma",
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
  }

  private fun setHomeContent(
    onGoalSaved: (String, String) -> Unit = { _, _ -> },
    onIdentitySaved: (String, String, String) -> Unit = { _, _, _ -> },
    onSignOut: (() -> Unit)? = null,
    dismissDailyPopup: Boolean = true
  ) {
    composeRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        MainHomeScreen(
          userProfile = sampleProfile,
          report = sampleReport,
          onOpenReport = {},
          onUpdateGoal = { goal -> onGoalSaved(goal, "") },
          onUpdateGoalWithReason = onGoalSaved,
          onUpdateProfileIdentity = onIdentitySaved,
          onSignOut = onSignOut
        )
      }
    }
    composeRule.waitForIdle()
    if (dismissDailyPopup &&
      composeRule.onAllNodesWithTag("btn_dismiss_daily_message").fetchSemanticsNodes().isNotEmpty()
    ) {
      composeRule.onNodeWithTag("btn_dismiss_daily_message").performClick()
      composeRule.waitForIdle()
    }
  }

  @Test
  fun flow1_ver_detalle_in_hoy_and_explorar_opens_modal_and_interacts() {
    setHomeContent()
    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("btn_daily_details_0").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("hoy_scroll_container").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_daily_details_0").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mission_detail_modal").assertIsDisplayed()

    composeRule.onNodeWithTag("btn_complete_mission_detail").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("rating_helpful").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_save_reflection_detail").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("nav_tab_explorar").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("missions_lazy_list")
      .performScrollToNode(hasTestTag("btn_details_weekly_challenge"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_details_weekly_challenge").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mission_detail_modal").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_save_for_later_mission_detail").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun flow2_crear_habito_from_semana_empty_state_saves_cleanly() {
    setHomeContent()
    composeRule.onNodeWithTag("nav_tab_semana").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("plan_lazy_list")
      .performScrollToNode(hasTestTag("btn_plan_empty_create"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_plan_empty_create").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("input_mission_title").performTextInput("Meditar 10 min")
    composeRule.onNodeWithTag("habit_yes_chip").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("habit_cartel_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("habit_end_rule_En 30 días").performScrollTo().performClick()
    composeRule.onNodeWithTag("btn_confirm_habit_cartel").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("btn_submit_create_mission").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun flow3_perfil_updates_name_and_hides_goal_and_zodiac() {
    var savedName = ""
    setHomeContent(
      onIdentitySaved = { name, _, _ ->
        savedName = name
      }
    )
    composeRule.onNodeWithTag("btn_hoy_settings").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_screen_root").assertIsDisplayed()

    composeRule.waitUntil(5000) {
      composeRule.onAllNodesWithTag("settings_section_profile").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("settings_section_profile").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertTrue(composeRule.onAllNodesWithTag("btn_settings_edit_monthly_goal").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithText("Signo zodiacal").fetchSemanticsNodes().isEmpty())

    composeRule.onNodeWithTag("input_settings_profile_name").performTextClearance()
    composeRule.onNodeWithTag("input_settings_profile_name").performTextInput("Andrea G.")
    composeRule.onNodeWithTag("btn_save_profile_identity").performClick()
    composeRule.waitForIdle()
    assertEquals("Andrea G.", savedName)
  }

  @Test
  fun flow4_fab_hides_goal_and_settings_subscreens_and_sheets_match_spec() {
    setHomeContent(onSignOut = {})

    // FAB ya no muestra "Nueva meta del mes"
    composeRule.onNodeWithTag("fab_add_mission").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fab_mission_pill").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("fab_new_monthly_goal_pill").fetchSemanticsNodes().isEmpty())

    // Abrir Ajustes
    composeRule.onNodeWithTag("btn_hoy_settings").performClick()
    composeRule.waitForIdle()

    // Abrir hoja modal de Apariencia
    composeRule.onNodeWithTag("settings_section_appearance").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_appearance").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_theme_dark").performClick()
    composeRule.waitForIdle()
    composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    composeRule.waitForIdle()

    // Abrir hoja modal de Actualizaciones
    composeRule.onNodeWithTag("settings_section_updates").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_updates").assertIsDisplayed()
    composeRule.onNodeWithTag("card_about_updater").assertIsDisplayed()
    composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    composeRule.waitForIdle()

    // Abrir hoja modal de Acerca de
    composeRule.onNodeWithTag("settings_section_about").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_about").assertIsDisplayed()
    composeRule.onNodeWithTag("card_about_dedication").assertIsDisplayed()
    composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    composeRule.waitForIdle()

    // Sincronización en modo local: ofrece Guardar en la nube con Google o Correo, sin duplicar campo email
    composeRule.onNodeWithTag("settings_section_sync").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sync_single_account_email").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_sync_connect_google").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("btn_sync_connect_email").performScrollTo().assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("input_sync_email").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("btn_sign_out").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("btn_settings_back").performClick()
    composeRule.waitForIdle()

    // Tienda EXP: muestra saldo y cosméticos
    composeRule.onNodeWithTag("settings_section_shop").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_exp_balance").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_settings_back").performClick()
    composeRule.waitForIdle()

    // Notificaciones: sin opción de congelar racha
    composeRule.onNodeWithTag("settings_section_notifications").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("switch_daily_reminder").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_daily_reminder_time").assertIsDisplayed()
    composeRule.onNodeWithTag("switch_streak_guardian").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("btn_freeze_streak_guardian").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun hoy_hero_collapses_only_title_harmony_streak_avatar_while_hexagon_stays_static() {
    setHomeContent()
    composeRule.onNodeWithTag("hoy_hero_title").assertIsDisplayed()
    composeRule.onNodeWithTag("hoy_hero_harmony").assertIsDisplayed()
    composeRule.onNodeWithTag("hoy_hero_streak").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_hoy_settings").assertIsDisplayed()
    composeRule.onNodeWithTag("hoy_static_hexagon_card").assertIsDisplayed()

    val hexBoundsBefore = composeRule.onNodeWithTag("hoy_static_hexagon_card").getUnclippedBoundsInRoot()
    val hexWidthBefore = hexBoundsBefore.right - hexBoundsBefore.left
    val hexHeightBefore = hexBoundsBefore.bottom - hexBoundsBefore.top
    val harmonyBefore = composeRule.onNodeWithTag("hoy_hero_harmony").getUnclippedBoundsInRoot()

    // Desplazar hacia abajo para colapsar el hero de Hoy
    composeRule.onNodeWithTag("hoy_scroll_container").performTouchInput { swipeUp() }
    composeRule.waitForIdle()

    // Título, %, racha y avatar permanecen visibles en la barra compacta; % subió a la barra superior
    composeRule.onNodeWithTag("hoy_hero_title").assertIsDisplayed()
    composeRule.onNodeWithTag("hoy_hero_harmony").assertIsDisplayed()
    composeRule.onNodeWithTag("hoy_hero_streak").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_hoy_settings").assertIsDisplayed()
    val harmonyCollapsed = composeRule.onNodeWithTag("hoy_hero_harmony").getUnclippedBoundsInRoot()
    assertTrue(
      "Harmony % should move up into the compact top bar",
      harmonyCollapsed.top < harmonyBefore.top
    )

    // El hexágono NO se encoge ni escala: conserva su tamaño intacto y simplemente sigue el scroll
    val hexBoundsAfter = composeRule.onNodeWithTag("hoy_static_hexagon_card").getUnclippedBoundsInRoot()
    val hexWidthAfter = hexBoundsAfter.right - hexBoundsAfter.left
    val hexHeightAfter = hexBoundsAfter.bottom - hexBoundsAfter.top
    assertTrue(
      "Hexagon card width must stay fixed (before=$hexWidthBefore after=$hexWidthAfter)",
      abs((hexWidthAfter - hexWidthBefore).value) < 1f
    )
    assertTrue(
      "Hexagon card height must stay fixed (before=$hexHeightBefore after=$hexHeightAfter)",
      abs((hexHeightAfter - hexHeightBefore).value) < 1f
    )

    // Volver arriba: todo regresa a su lugar original
    composeRule.onNodeWithTag("hoy_scroll_container").performTouchInput { swipeDown() }
    composeRule.waitForIdle()
    val harmonyRestored = composeRule.onNodeWithTag("hoy_hero_harmony").getUnclippedBoundsInRoot()
    assertTrue(
      "Harmony % should return down on scroll back up",
      abs((harmonyRestored.top - harmonyBefore.top).value) < 2f
    )
  }

  @Test
  fun explorar_logros_semana_heroes_collapse_and_restore_on_scroll() {
    setHomeContent()

    // Explorar: título + Crear
    composeRule.onNodeWithTag("nav_tab_explorar").performClick()
    composeRule.waitForIdle()
    val explorarTitleBefore = composeRule.onNodeWithTag("explorar_hero_title").getUnclippedBoundsInRoot()
    composeRule.onNodeWithTag("missions_lazy_list").performScrollToIndex(5)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("explorar_hero_title").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_missions_create").assertIsDisplayed()
    composeRule.onNodeWithTag("missions_lazy_list").performScrollToIndex(0)
    composeRule.waitForIdle()
    val explorarTitleRestored = composeRule.onNodeWithTag("explorar_hero_title").getUnclippedBoundsInRoot()
    assertTrue(abs((explorarTitleRestored.top - explorarTitleBefore.top).value) < 2f)

    // Logros: solo título
    composeRule.onNodeWithTag("nav_tab_logros").performClick()
    composeRule.waitForIdle()
    val logrosTitleBefore = composeRule.onNodeWithTag("logros_hero_title").getUnclippedBoundsInRoot()
    composeRule.onNodeWithTag("logros_lazy_list").performScrollToIndex(4)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("logros_hero_title").assertIsDisplayed()
    composeRule.onNodeWithTag("logros_lazy_list").performScrollToIndex(0)
    composeRule.waitForIdle()
    val logrosTitleRestored = composeRule.onNodeWithTag("logros_hero_title").getUnclippedBoundsInRoot()
    assertTrue(abs((logrosTitleRestored.top - logrosTitleBefore.top).value) < 2f)

    // Semana: título + Nuevo
    composeRule.onNodeWithTag("nav_tab_semana").performClick()
    composeRule.waitForIdle()
    val semanaTitleBefore = composeRule.onNodeWithTag("semana_hero_title").getUnclippedBoundsInRoot()
    composeRule.onNodeWithTag("plan_lazy_list").performScrollToIndex(5)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("semana_hero_title").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_plan_create_mission").assertIsDisplayed()
    composeRule.onNodeWithTag("plan_lazy_list").performScrollToIndex(0)
    composeRule.waitForIdle()
    val semanaTitleRestored = composeRule.onNodeWithTag("semana_hero_title").getUnclippedBoundsInRoot()
    assertTrue(abs((semanaTitleRestored.top - semanaTitleBefore.top).value) < 2f)
  }

  @Test
  fun out_of_range_dimension_detail_dismisses_safely() {
    var dismissed = false
    composeRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        DimensionDetailDialog(
          dimensionIndex = 99,
          report = sampleReport,
          onDismiss = { dismissed = true }
        )
      }
    }
    composeRule.waitForIdle()
    assertTrue(dismissed)
  }

  @Test
  fun nav_pill_bidirectional_tab_transitions_work_cleanly() {
    Settings.Global.putFloat(
      composeRule.activity.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1.0f
    )
    setHomeContent()

    composeRule.onNodeWithTag("nav_tab_hoy").assertIsSelected()
    composeRule.onNodeWithTag("nav_tab_explorar").assertIsNotSelected()

    // Avance por índice: Hoy -> Explorar -> Logros -> Semana
    composeRule.onNodeWithTag("nav_tab_explorar").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nav_tab_explorar").assertIsSelected()
    composeRule.onNodeWithTag("explorar_hero_title").assertIsDisplayed()

    composeRule.onNodeWithTag("nav_tab_logros").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nav_tab_logros").assertIsSelected()
    composeRule.onNodeWithTag("logros_hero_title").assertIsDisplayed()

    composeRule.onNodeWithTag("nav_tab_semana").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nav_tab_semana").assertIsSelected()
    composeRule.onNodeWithTag("semana_hero_title").assertIsDisplayed()

    // Retroceso de índice: Semana -> Hoy
    composeRule.onNodeWithTag("nav_tab_hoy").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("nav_tab_hoy").assertIsSelected()
    composeRule.onNodeWithTag("nav_tab_semana").assertIsNotSelected()
    composeRule.onNodeWithTag("hoy_static_hexagon_card").assertIsDisplayed()
  }

  @Test
  fun nav_pill_respects_zero_animator_duration_scale() {
    Settings.Global.putFloat(
      composeRule.activity.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      0f
    )
    setHomeContent()
    try {
      composeRule.onNodeWithTag("nav_tab_explorar").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("nav_tab_explorar").assertIsSelected()
      composeRule.onNodeWithTag("explorar_hero_title").assertIsDisplayed()

      composeRule.onNodeWithTag("nav_tab_hoy").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("nav_tab_hoy").assertIsSelected()
      composeRule.onNodeWithTag("hoy_static_hexagon_card").assertIsDisplayed()
    } finally {
      Settings.Global.putFloat(
        composeRule.activity.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f
      )
    }
  }

  @Test
  fun profile_panel_displays_4_by_5_card_and_grouped_sections_without_duplicates() {
    var signedOut = false
    setHomeContent(onSignOut = { signedOut = true })

    composeRule.onNodeWithTag("btn_hoy_settings").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("settings_screen_root").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_hero_card").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_card_name").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("profile_card_goal_chip").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("btn_profile_card_edit").assertIsDisplayed()

    val cardBounds = composeRule.onNodeWithTag("profile_hero_card").getUnclippedBoundsInRoot()
    val cardW = (cardBounds.right - cardBounds.left).value
    val cardH = (cardBounds.bottom - cardBounds.top).value
    val ratio = cardH / cardW
    assertTrue("Expected 4:5 (1.25) profile card aspect ratio, got $ratio", abs(ratio - 1.25f) < 0.05f)

    assertTrue(composeRule.onAllNodesWithTag("quick_action_edit_profile").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("quick_action_goal").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("quick_action_appearance").fetchSemanticsNodes().isEmpty())

    composeRule.onNodeWithTag("card_save_in_cloud").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_profile").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_shop").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_sync").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_appearance").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_notifications").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_habits").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_updates").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_section_about").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("btn_sign_out").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(signedOut)
  }

  @Test
  fun profile_card_inline_edit_cancel_restores_and_save_persists() {
    var savedName = ""
    setHomeContent(
      onIdentitySaved = { name, _, _ -> savedName = name }
    )

    composeRule.onNodeWithTag("btn_hoy_settings").performClick()
    composeRule.waitForIdle()

    // Cancelar restaura sin persistir
    composeRule.onNodeWithTag("btn_profile_card_edit").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("input_profile_card_name").performTextClearance()
    composeRule.onNodeWithTag("input_profile_card_name").performTextInput("Temporal")
    composeRule.onNodeWithTag("btn_profile_card_cancel").performClick()
    composeRule.waitForIdle()
    assertEquals("", savedName)
    composeRule.onNodeWithTag("profile_card_name").assertIsDisplayed()

    // Guardar persiste nombre y vuelve a la vista normal
    composeRule.onNodeWithTag("btn_profile_card_edit").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("input_profile_card_name").performTextClearance()
    composeRule.onNodeWithTag("input_profile_card_name").performTextInput("Andrea Sol")
    assertTrue(composeRule.onAllNodesWithTag("input_profile_card_goal").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("btn_profile_card_save").performClick()
    composeRule.waitForIdle()

    assertEquals("Andrea Sol", savedName)
    composeRule.onNodeWithTag("profile_card_name").assertIsDisplayed()
  }

  @Test
  fun profile_card_scroll_collapses_into_compact_circle_and_restores_on_tap() {
    setHomeContent(onSignOut = {})

    composeRule.onNodeWithTag("btn_hoy_settings").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_card_name").assertIsDisplayed()

    // Deslizar hacia abajo colapsa la tarjeta al círculo centrado del hero compacto
    composeRule.onNodeWithTag("settings_screen_root").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_profile_collapsed_avatar").assertIsDisplayed()

    // Tocar el avatar compacto restaura la tarjeta expandida
    composeRule.onNodeWithTag("btn_profile_collapsed_avatar").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_card_name").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_profile_card_edit").assertIsDisplayed()
  }

  @Test
  fun profile_card_fills_width_uses_icon_only_edit_and_returns_cleanly_to_hoy() {
    setHomeContent(onSignOut = {})
    val avatarBoundsBefore = composeRule.onNodeWithTag("btn_hoy_settings").getUnclippedBoundsInRoot()

    composeRule.onNodeWithTag("btn_hoy_settings").performClick()
    composeRule.waitForIdle()

    val cardBounds = composeRule.onNodeWithTag("profile_hero_card").getUnclippedBoundsInRoot()
    val cardW = (cardBounds.right - cardBounds.left).value
    val cardH = (cardBounds.bottom - cardBounds.top).value
    assertTrue("Expected full-width card >= 340dp on w411dp, got $cardW", cardW >= 340f)
    assertTrue("Expected 4:5 aspect ratio, got ${cardH / cardW}", abs((cardH / cardW) - 1.25f) < 0.05f)

    // Botón editar solo icono (sin texto "Editar" ni "Editando" en píldora)
    val editBounds = composeRule.onNodeWithTag("btn_profile_card_edit").getUnclippedBoundsInRoot()
    val editW = (editBounds.right - editBounds.left).value
    val editH = (editBounds.bottom - editBounds.top).value
    assertTrue("Edit button should be compact square/circle <= 52dp, got ${editW}x$editH", editW <= 52f && editH <= 52f)
    assertTrue(composeRule.onAllNodesWithText("Editar").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithText("Editando").fetchSemanticsNodes().isEmpty())

    // Nombre en la esquina inferior izquierda dentro de la tarjeta (sin chip de meta)
    val nameBounds = composeRule.onNodeWithTag("profile_card_name").getUnclippedBoundsInRoot()
    assertTrue(nameBounds.top.value > cardBounds.top.value + (cardH * 0.45f))
    assertTrue(nameBounds.bottom.value <= cardBounds.bottom.value)
    assertTrue(abs((nameBounds.left - cardBounds.left).value) <= 28f)
    assertTrue(composeRule.onAllNodesWithTag("profile_card_goal_chip").fetchSemanticsNodes().isEmpty())

    // Regresar a Hoy deja el avatar exactamente en su posición de origen
    composeRule.onNodeWithTag("btn_settings_back").performClick()
    composeRule.waitForIdle()
    val avatarBoundsAfter = composeRule.onNodeWithTag("btn_hoy_settings").getUnclippedBoundsInRoot()
    assertTrue(
      "Avatar left shifted after return: before=${avatarBoundsBefore.left} after=${avatarBoundsAfter.left}",
      abs((avatarBoundsAfter.left - avatarBoundsBefore.left).value) < 1f
    )
    assertTrue(
      "Avatar top shifted after return: before=${avatarBoundsBefore.top} after=${avatarBoundsAfter.top}",
      abs((avatarBoundsAfter.top - avatarBoundsBefore.top).value) < 1f
    )
  }

  @Test
  fun daily_message_shows_as_centered_popup_and_keeps_calm_phrase_inline() {
    setHomeContent(dismissDailyPopup = false)

    composeRule.onNodeWithTag("daily_message_dialog").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("daily_message_banner").fetchSemanticsNodes().isEmpty())

    composeRule.onNodeWithTag("btn_dismiss_daily_message").performClick()
    composeRule.waitForIdle()

    assertTrue(composeRule.onAllNodesWithTag("daily_message_dialog").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("hoy_scroll_container").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_hoy_next_phrase").assertIsDisplayed()
  }

  @Test
  fun name_input_uses_neutral_placeholder_and_disables_continue_when_blank() {
    var submittedName = ""
    composeRule.setContent {
      MyApplicationTheme(darkTheme = true) {
        NameInputScreen(
          initialName = "",
          onNameSubmitted = { submittedName = it }
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Escribe tu nombre").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_continue_name").assertIsNotEnabled()

    composeRule.onNodeWithTag("input_user_name").performTextInput("   ")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_continue_name").assertIsNotEnabled()

    composeRule.onNodeWithTag("input_user_name").performTextClearance()
    composeRule.onNodeWithTag("input_user_name").performTextInput("  Andrea  ")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_continue_name").assertIsEnabled().performClick()
    composeRule.waitForIdle()
    assertEquals("Andrea", submittedName)
  }
}
