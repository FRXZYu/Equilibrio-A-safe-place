package com.equilibrio.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.equilibrio.R
import com.equilibrio.model.AssessmentReport
import com.equilibrio.model.BalanceMission
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.GamificationStats
import com.equilibrio.model.LifeDimension
import com.equilibrio.ui.components.EquilibrioCardSkeleton
import com.equilibrio.ui.components.MorphCheckBadge
import com.equilibrio.ui.components.StaggeredEntrance
import com.equilibrio.ui.components.WeeklyChallengeCard
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.equilibrioSpring
import com.equilibrio.ui.components.equilibrioTween
import com.equilibrio.ui.components.rememberAnimatorDurationScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Pestaña Explorar (v2):
 * - Hero colapsable con blur: solo título y botón Crear.
 * - Buscador sticky con blur (Haze) + chips de filtro.
 * - Reto semanal destacado.
 * - Raíl horizontal "Enfoque prioritario" con snap y asomo al 85%.
 * - Rejilla 2x3 de dimensiones: cada tile abre ModalBottomSheet con sus misiones.
 * - Fila Guardadas / Creadas que abre sheet respectivo.
 * - Sin resumen de EXP/racha ni completadas duplicadas.
 * - Presupuesto <= 1.3 pantallas; detalle en sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionsSection(
  report: AssessmentReport,
  missions: List<BalanceMission>,
  gamificationStats: GamificationStats,
  onViewMissionDetails: (BalanceMission) -> Unit,
  onOpenReport: () -> Unit,
  onOpenCreateMission: () -> Unit,
  weeklyChallenge: BalanceMission? = null,
  isWeeklyChallengeAccepted: Boolean = false,
  onAcceptWeeklyChallenge: (BalanceMission) -> Unit = {},
  onScrolledChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val animScale = rememberAnimatorDurationScale()
  val eqColors = MaterialTheme.equilibrioColors
  val density = LocalDensity.current
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategoryIndex by remember { mutableIntStateOf(0) }
  var acceptChallengeTapped by remember(weeklyChallenge?.id, isWeeklyChallengeAccepted) {
    mutableStateOf(false)
  }

  // Estado para el ModalBottomSheet de dimensión o colección
  var selectedDimensionForSheet by remember { mutableStateOf<LifeDimension?>(null) }
  var selectedCollectionTitle by remember { mutableStateOf<String?>(null) }
  var selectedCollectionMissions by remember { mutableStateOf<List<BalanceMission>>(emptyList()) }

  val dimensions = DimensionsProvider.dimensions
  val weakDimensions = remember(report.scores) {
    report.scores.entries
      .sortedBy { it.value }
      .take(2)
      .map { it.key }
      .toSet()
  }

  val categories = remember {
    listOf(
      "Todas",
      "1.5x",
      "Guardadas",
      "Creadas"
    )
  }
  val safeCategoryIndex = selectedCategoryIndex.coerceIn(0, categories.lastIndex)

  // Misiones filtradas por búsqueda o chip
  val isSearching = searchQuery.isNotBlank()
  val searchFilteredMissions = remember(searchQuery, missions) {
    if (searchQuery.isBlank()) emptyList() else {
      val q = searchQuery.trim()
      missions.filter {
        it.title.contains(q, ignoreCase = true) ||
          it.summary.contains(q, ignoreCase = true) ||
          it.dimensionTitle.contains(q, ignoreCase = true)
      }
    }
  }

  // Raíl prioritario (enfoque 1.5x o dimensiones débiles sin completar)
  val priorityGroup = remember(missions, weakDimensions) {
    missions
      .filter { !it.isCompleted && (it.hasMultiplier || it.isWeaknessFocus || it.dimensionIndex in weakDimensions) }
      .distinctBy { it.id }
      .take(6)
  }

  val savedMissions = remember(missions) { missions.filter { it.isSavedForLater } }
  val customMissions = remember(missions) { missions.filter { it.isCustom || it.isHabit } }

  val listState = rememberLazyListState()
  val heroHazeState = rememberHazeState()
  val searchHazeState = rememberHazeState()

  val expandedHeroHeight = 84.dp
  val compactHeroHeight = 56.dp
  val collapseRangePx = with(density) { 88.dp.toPx() }.coerceAtLeast(1f)

  val rawCollapse by remember(collapseRangePx) {
    derivedStateOf {
      if (listState.firstVisibleItemIndex > 0) {
        1f
      } else {
        (listState.firstVisibleItemScrollOffset / collapseRangePx).coerceIn(0f, 1f)
      }
    }
  }
  val collapseProgress by animateFloatAsState(
    targetValue = rawCollapse,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.78f, stiffness = 420f),
    label = "explorar_hero_collapse"
  )
  val p = collapseProgress.coerceIn(0f, 1f)
  val subtitleAlpha = (1f - p * 2.4f).coerceIn(0f, 1f)

  val isScrolled by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
  }
  LaunchedEffect(isScrolled) {
    onScrolledChanged(isScrolled)
  }

  val createBtnInteraction = rememberBounceInteractionSource()

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val screenMaxWidth = maxWidth
    val railCardWidth = (screenMaxWidth * 0.84f).coerceIn(260.dp, 360.dp)

    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .padding(horizontal = 20.dp)
        .testTag("missions_lazy_list"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 124.dp)
    ) {
      // 1. Espacio reservado para el hero colapsable
      item(key = "missions_header") {
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(expandedHeroHeight)
        )
      }

      // 2. Buscador sticky / superior con chips y blur Haze
      item(key = "missions_search_and_chips") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          // Campo de búsqueda con estilo M3 editorial
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .then(
                if (supportsNativeBlur) {
                  Modifier.hazeEffect(
                    state = searchHazeState,
                    style = HazeStyle(
                      backgroundColor = eqColors.surfaceCard.copy(alpha = 0.78f),
                      tint = HazeTint(eqColors.surfaceCard.copy(alpha = 0.65f)),
                      blurRadius = 18.dp
                    )
                  )
                } else Modifier
              )
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Buscar",
                tint = eqColors.textTertiary,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                  Text(
                    text = "Buscar acciones o hábitos...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = eqColors.textTertiary
                  )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                  focusedTextColor = eqColors.textPrimary,
                  unfocusedTextColor = eqColors.textPrimary,
                  cursorColor = eqColors.accentPrimary
                ),
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    val clearSearchInteraction = rememberBounceInteractionSource()
                    IconButton(
                      onClick = { searchQuery = "" },
                      interactionSource = clearSearchInteraction,
                      modifier = Modifier.bouncyScale(clearSearchInteraction, scaleDown = 0.88f)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = eqColors.textTertiary,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("input_search_missions")
              )
            }
          }

          // Chips de filtro rápido
          LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            itemsIndexed(categories) { index, catName ->
              val isSelected = !isSearching && safeCategoryIndex == index
              val chipInteraction = rememberBounceInteractionSource()
              val chipBg by animateColorAsState(
                targetValue = if (isSelected) eqColors.ctaPill else eqColors.surfaceCard,
                animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
                label = "chip_bg_$index"
              )
              val chipTextColor by animateColorAsState(
                targetValue = if (isSelected) eqColors.onCtaPill else eqColors.textSecondary,
                animationSpec = equilibrioTween(160, animScale),
                label = "chip_txt_$index"
              )

              Surface(
                onClick = {
                  searchQuery = ""
                  selectedCategoryIndex = index
                },
                interactionSource = chipInteraction,
                shape = RoundedCornerShape(50),
                color = chipBg,
                border = BorderStroke(0.8.dp, if (isSelected) eqColors.ctaPill else eqColors.hairlineBorder),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(chipInteraction, scaleDown = 0.96f)
                  .testTag("mission_category_$index")
              ) {
                Text(
                  text = catName,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                  ),
                  color = chipTextColor,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
              }
            }
          }
        }
      }

      // 3. Si hay búsqueda activa o chip de filtro directo, muestra la lista correspondiente
      if (isSearching) {
        item(key = "search_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Resultados de búsqueda",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = eqColors.textPrimary
            )
            Text(
              text = "${searchFilteredMissions.size} encontradas",
              style = MaterialTheme.typography.labelSmall,
              color = eqColors.textTertiary
            )
          }
        }

        if (searchFilteredMissions.isEmpty()) {
          item(key = "search_empty") {
            EmptyExploreNote("No se encontraron acciones con «$searchQuery». Intenta otra palabra clave o explora por dimensión.")
          }
        } else {
          itemsIndexed(searchFilteredMissions, key = { idx, it -> "search_${idx}_${it.id}" }) { _, mission ->
            CompactMissionCard(
              mission = mission,
              onContinue = { onViewMissionDetails(mission) }
            )
          }
        }
      } else if (safeCategoryIndex == 1) {
        // Vista 1.5x Enfoque prioritario
        item(key = "cat_prio_header") {
          Text(
            text = "Acciones con 1.5x EXP en áreas de enfoque",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
        }
        itemsIndexed(priorityGroup, key = { idx, it -> "cat_prio_${idx}_${it.id}" }) { _, mission ->
          CompactMissionCard(
            mission = mission,
            onContinue = { onViewMissionDetails(mission) }
          )
        }
      } else if (safeCategoryIndex == 2) {
        // Vista Guardadas
        item(key = "cat_saved_header") {
          Text(
            text = "Misiones guardadas para más tarde",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
        }
        if (savedMissions.isEmpty()) {
          item(key = "saved_empty") {
            EmptyExploreNote("No tienes misiones guardadas. Abre cualquier tarjeta y pulsa 'Guardar para más tarde'.")
          }
        } else {
          itemsIndexed(savedMissions, key = { idx, it -> "cat_saved_${idx}_${it.id}" }) { _, mission ->
            CompactMissionCard(
              mission = mission,
              onContinue = { onViewMissionDetails(mission) }
            )
          }
        }
      } else if (safeCategoryIndex == 3) {
        // Vista Creadas
        item(key = "cat_custom_header") {
          Text(
            text = "Tus propias acciones y hábitos",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
        }
        if (customMissions.isEmpty()) {
          item(key = "custom_empty") {
            EmptyExploreNote("Aún no has creado acciones propias. Pulsa 'Crear' en la barra superior.")
          }
        } else {
          itemsIndexed(customMissions, key = { idx, it -> "cat_custom_${idx}_${it.id}" }) { _, mission ->
            CompactMissionCard(
              mission = mission,
              onContinue = { onViewMissionDetails(mission) }
            )
          }
        }
      } else {
        // 4. Vista general catálogo: Reto semanal + Raíl prioritario + Rejilla 2x3 de dimensiones + Guardadas/Creadas

        if (missions.isEmpty()) {
          item(key = "explore_empty_library") {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = eqColors.surfaceCard,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(
                  text = "Tu biblioteca está vacía",
                  style = MaterialTheme.typography.titleLarge,
                  color = eqColors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Crea tus propias misiones y elige a qué área pertenece cada una.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = eqColors.textSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                val emptyCreateInteraction = rememberBounceInteractionSource()
                Button(
                  onClick = onOpenCreateMission,
                  interactionSource = emptyCreateInteraction,
                  shape = RoundedCornerShape(50),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = eqColors.accentPrimary,
                    contentColor = eqColors.onAccentPrimary
                  ),
                  elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                  modifier = Modifier.bouncyScale(emptyCreateInteraction, scaleDown = 0.96f)
                ) {
                  Text(
                    text = "Crear mi primera misión",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                  )
                }
              }
            }
          }
        }

        // (a) Reto de la semana
        if (weeklyChallenge != null) {
          item(key = "weekly_challenge_featured") {
            StaggeredEntrance(index = 0) {
              WeeklyChallengeCard(
                challenge = weeklyChallenge,
                isAccepted = isWeeklyChallengeAccepted,
                isCompleted = weeklyChallenge.isCompleted,
                onAcceptChallenge = {
                  if (!acceptChallengeTapped && !isWeeklyChallengeAccepted) {
                    acceptChallengeTapped = true
                    onAcceptWeeklyChallenge(weeklyChallenge)
                  }
                },
                onViewDetails = { onViewMissionDetails(weeklyChallenge) }
              )
            }
          }
        }

        // (b) Raíl horizontal "Enfoque prioritario" con snap y asomo de tarjeta al 85%
        if (priorityGroup.isNotEmpty()) {
          item(key = "priority_rail_section") {
            val railState = rememberLazyListState()
            val snapBehavior = rememberSnapFlingBehavior(lazyListState = railState)

            StaggeredEntrance(index = 1) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Enfoque prioritario",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = "${priorityGroup.size} sugeridas",
                    style = MaterialTheme.typography.labelSmall,
                    color = eqColors.textTertiary
                  )
                }

                LazyRow(
                  state = railState,
                  flingBehavior = snapBehavior,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  itemsIndexed(priorityGroup, key = { idx, it -> "rail_${idx}_${it.id}" }) { _, mission ->
                    Box(modifier = Modifier.width(railCardWidth)) {
                      CompactMissionCard(
                        mission = mission,
                        onContinue = { onViewMissionDetails(mission) }
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // (c) Rejilla 2x3 de Dimensiones: cada tile abre ModalBottomSheet con sus misiones
        item(key = "dimensions_grid_section") {
          StaggeredEntrance(index = 2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Dimensiones de equilibrio",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
                Text(
                  text = "Toca para explorar",
                  style = MaterialTheme.typography.labelSmall,
                  color = eqColors.textTertiary
                )
              }

              // 3 filas x 2 columnas = 6 dimensiones
              dimensions.chunked(2).forEach { pair ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  pair.forEach { dim ->
                    val dimCount = missions.count { it.dimensionIndex == dim.index && !it.isCompleted }
                    DimensionCatalogTile(
                      dimension = dim,
                      count = dimCount,
                      modifier = Modifier.weight(1f),
                      onClick = { selectedDimensionForSheet = dim }
                    )
                  }
                  if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        // (d) Fila Guardadas / Creadas
        item(key = "collections_row_section") {
          StaggeredEntrance(index = 3) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Tus listas",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textPrimary
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                CollectionSummaryTile(
                  title = "Guardadas",
                  count = savedMissions.size,
                  icon = Icons.Outlined.BookmarkBorder,
                  accentColor = eqColors.accentPrimary,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("collection_saved"),
                  onClick = {
                    selectedCollectionTitle = "Misiones guardadas"
                    selectedCollectionMissions = savedMissions
                  }
                )

                CollectionSummaryTile(
                  title = "Tus creaciones",
                  count = customMissions.size,
                  icon = Icons.Outlined.AutoAwesome,
                  accentColor = eqColors.accentPrimary,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("collection_custom"),
                  onClick = {
                    selectedCollectionTitle = "Tus creaciones"
                    selectedCollectionMissions = customMissions
                  }
                )
              }
            }
          }
        }
      }

      item(key = "bottom_space") {
        Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
      }
    }

    // Hero colapsable de árbol único (SOLO título y botón Crear) con blur Haze
    val animatedHeroHeight = lerp(expandedHeroHeight, compactHeroHeight, p)
    val heroBlurStyle = HazeStyle(
      backgroundColor = eqColors.canvasBackground.copy(alpha = 0.78f * p),
      tint = HazeTint(eqColors.canvasBackground.copy(alpha = 0.64f * p)),
      blurRadius = 22.dp
    )

    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .scrollable(
          state = listState,
          orientation = Orientation.Vertical,
          reverseDirection = true
        ),
      contentAlignment = Alignment.TopCenter
    ) {
      if (p > 0.01f) {
        Box(
          modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = p }
            .then(
              if (supportsNativeBlur) {
                Modifier.hazeEffect(state = heroHazeState, style = heroBlurStyle)
              } else {
                Modifier.background(eqColors.canvasBackground.copy(alpha = 0.94f))
              }
            )
        ) {
          HorizontalDivider(
            thickness = 0.8.dp,
            color = eqColors.hairlineBorder.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomCenter)
          )
        }
      }

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .statusBarsPadding()
          .padding(horizontal = 20.dp)
          .height(animatedHeroHeight)
      ) {
        val maxTitleWidth = (maxWidth - 104.dp).coerceAtLeast(160.dp)
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .widthIn(max = maxTitleWidth)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              val titleScale = lerp(1f, 0.66f, p)
              scaleX = titleScale
              scaleY = titleScale
              translationY = with(density) { lerp(10.dp.toPx(), 15.dp.toPx(), p) }
            }
        ) {
          Text(
            text = "Explorar",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("explorar_hero_title")
          )
          if (subtitleAlpha > 0.01f) {
            Text(
              text = "Catálogo por dimensión y enfoque diario",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )
          }
        }

        Surface(
          onClick = onOpenCreateMission,
          interactionSource = createBtnInteraction,
          color = eqColors.ctaPill,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .graphicsLayer {
              transformOrigin = TransformOrigin(1f, 0f)
              val btnScale = lerp(1f, 0.90f, p)
              scaleX = btnScale
              scaleY = btnScale
              translationY = with(density) { lerp(12.dp.toPx(), 8.dp.toPx(), p) }
            }
            .minimumInteractiveComponentSize()
            .bouncyScale(createBtnInteraction, scaleDown = 0.96f)
            .testTag("btn_missions_create")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              tint = eqColors.onCtaPill,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Crear",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = eqColors.onCtaPill
            )
          }
        }
      }
    }

    // ModalBottomSheet para ver el catálogo de una Dimensión
    selectedDimensionForSheet?.let { dim ->
      val dimMissions = remember(missions, dim.index) {
        missions.filter { it.dimensionIndex == dim.index }
      }
      ModalBottomSheet(
        onDismissRequest = { selectedDimensionForSheet = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = eqColors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = eqColors.hairlineBorder) }
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(eqColors.dimensionColor(dim.index).copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = dim.icon,
                  contentDescription = null,
                  tint = eqColors.dimensionColor(dim.index),
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = dim.title,
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
                Text(
                  text = "${dimMissions.size} acciones disponibles",
                  style = MaterialTheme.typography.labelSmall,
                  color = eqColors.textSecondary
                )
              }
            }

            val closeDimSheetInteraction = rememberBounceInteractionSource()
            IconButton(
              onClick = { selectedDimensionForSheet = null },
              interactionSource = closeDimSheetInteraction,
              modifier = Modifier.bouncyScale(closeDimSheetInteraction, scaleDown = 0.88f)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cerrar",
                tint = eqColors.textSecondary
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            itemsIndexed(dimMissions, key = { idx, it -> "dim_sheet_${dim.index}_${idx}_${it.id}" }) { _, mission ->
              CompactMissionCard(
                mission = mission,
                onContinue = {
                  selectedDimensionForSheet = null
                  onViewMissionDetails(mission)
                }
              )
            }
          }
        }
      }
    }

    // ModalBottomSheet para ver Guardadas o Creadas
    selectedCollectionTitle?.let { title ->
      ModalBottomSheet(
        onDismissRequest = {
          selectedCollectionTitle = null
          selectedCollectionMissions = emptyList()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = eqColors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = eqColors.hairlineBorder) }
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = eqColors.textPrimary
            )
            val closeCollectionInteraction = rememberBounceInteractionSource()
            IconButton(
              modifier = Modifier.bouncyScale(closeCollectionInteraction, scaleDown = 0.88f),
              interactionSource = closeCollectionInteraction,
              onClick = {
                selectedCollectionTitle = null
                selectedCollectionMissions = emptyList()
              }
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cerrar",
                tint = eqColors.textSecondary
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          if (selectedCollectionMissions.isEmpty()) {
            EmptyExploreNote("No hay acciones en esta lista.")
          } else {
            LazyColumn(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              itemsIndexed(selectedCollectionMissions, key = { idx, it -> "coll_sheet_${idx}_${it.id}" }) { _, mission ->
                CompactMissionCard(
                  mission = mission,
                  onContinue = {
                    selectedCollectionTitle = null
                    selectedCollectionMissions = emptyList()
                    onViewMissionDetails(mission)
                  }
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Tile de dimensión para la rejilla 2x3 de Explorar.
 */
@Composable
private fun DimensionCatalogTile(
  dimension: LifeDimension,
  count: Int,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  val dimColor = eqColors.dimensionColor(dimension.index)

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(20.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, dimColor.copy(alpha = 0.24f)),
    modifier = modifier
      .bouncyScale(interaction, scaleDown = 0.96f)
      .testTag("dim_tile_${dimension.index}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(dimColor.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = dimension.icon,
            contentDescription = null,
            tint = dimColor,
            modifier = Modifier.size(18.dp)
          )
        }

        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = eqColors.textTertiary,
          modifier = Modifier.size(14.dp)
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = dimension.title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = eqColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = "$count acciones",
        style = MaterialTheme.typography.labelSmall,
        color = eqColors.textSecondary
      )
    }
  }
}

/**
 * Tile para Guardadas / Creadas
 */
@Composable
private fun CollectionSummaryTile(
  title: String,
  count: Int,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(20.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier.bouncyScale(interaction, scaleDown = 0.96f)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(eqColors.surfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = eqColors.textPrimary,
            maxLines = 1
          )
          Text(
            text = "$count misiones",
            style = MaterialTheme.typography.labelSmall,
            color = eqColors.textSecondary
          )
        }
      }

      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        tint = eqColors.textTertiary,
        modifier = Modifier.size(13.dp)
      )
    }
  }
}

@Composable
private fun EmptyExploreNote(message: String) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_empty_serenity))
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (composition != null) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(eqColors.surfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          LottieAnimation(
            composition = composition,
            isPlaying = animScale > 0f,
            iterations = 1,
            modifier = Modifier.size(36.dp)
          )
        }
      }
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = eqColors.textSecondary,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
internal fun CompactMissionCard(
  mission: BalanceMission,
  onContinue: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val dimColor = eqColors.dimensionColor(mission.dimensionIndex)
  val cardInteraction = rememberBounceInteractionSource()
  val btnInteraction = rememberBounceInteractionSource()

  val isOffDayHabit = mission.isHabit && !mission.isHabitScheduledToday && !mission.isCompleted

  val cardBg by animateColorAsState(
    targetValue = when {
      mission.isCompleted -> eqColors.completedCard
      isOffDayHabit -> eqColors.offDayCard
      else -> eqColors.surfaceCard
    },
    animationSpec = equilibrioTween(220, animScale),
    label = "card_bg_${mission.id}"
  )
  val borderColor by animateColorAsState(
    targetValue = if (mission.isCompleted) eqColors.completedBorder else eqColors.hairlineBorder,
    animationSpec = equilibrioTween(220, animScale),
    label = "card_border_${mission.id}"
  )

  Surface(
    onClick = onContinue,
    interactionSource = cardInteraction,
    shape = RoundedCornerShape(20.dp),
    color = cardBg,
    border = BorderStroke(0.8.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (isOffDayHabit) 0.64f else 1f)
      .bouncyScale(cardInteraction, scaleDown = 0.96f)
      .testTag("mission_card_${mission.id}")
  ) {
    // Vista previa: barra de acento + contenido + ojo circular.
    Row(modifier = Modifier.height(IntrinsicSize.Max)) {
      Box(
        modifier = Modifier
          .width(4.dp)
          .fillMaxHeight()
          .background(
            if (mission.isCompleted || isOffDayHabit) {
              eqColors.completedSubtitle.copy(alpha = 0.7f)
            } else {
              dimColor.copy(alpha = 0.9f)
            }
          )
      )
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (mission.isCompleted) {
            MorphCheckBadge(
              checked = true,
              size = 16.dp,
              checkedContainerColor = eqColors.completedBadge,
              checkedMarkColor = eqColors.completedTitle
            )
          } else {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isOffDayHabit) eqColors.completedSubtitle else dimColor)
            )
          }

          Text(
            text = mission.dimensionTitle.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            ),
            color = if (mission.isCompleted || isOffDayHabit) eqColors.completedSubtitle else dimColor
          )

          if (mission.isHabit || mission.isCustom) {
            Text(
              text = if (mission.isHabit) "· Hábito" else "· Propia",
              style = MaterialTheme.typography.labelSmall,
              color = eqColors.textTertiary
            )
          }

          if (mission.isSavedForLater && !mission.isCompleted) {
            Icon(
              imageVector = Icons.Default.Bookmark,
              contentDescription = "Guardada",
              tint = dimColor,
              modifier = Modifier.size(12.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = mission.title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = if (mission.isCompleted || isOffDayHabit) eqColors.completedTitle else eqColors.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = if (isOffDayHabit) Icons.Outlined.EventRepeat else Icons.Default.Timer,
            contentDescription = null,
            tint = eqColors.textTertiary,
            modifier = Modifier.size(12.dp)
          )
          Text(
            text = when {
              mission.isCompleted -> "Completada hoy"
              isOffDayHabit -> "Vuelve el ${mission.nextHabitDayLabel ?: "pronto"}"
              else -> "${mission.durationLabel} · +${mission.expReward} EXP" + if (mission.hasMultiplier) " (1.5x)" else ""
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (mission.isCompleted || isOffDayHabit) eqColors.completedSubtitle else eqColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      if (!mission.isCompleted && !isOffDayHabit) {
        // Vista previa: círculo con el ojo (antes era un botón de texto «Ver más»).
        Surface(
          onClick = onContinue,
          interactionSource = btnInteraction,
          shape = CircleShape,
          color = eqColors.surfaceVariant,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .size(38.dp)
            .minimumInteractiveComponentSize()
            .bouncyScale(btnInteraction, scaleDown = 0.92f)
            .testTag("btn_continue_mission_${mission.id}")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.Visibility,
              contentDescription = "Vista previa",
              tint = eqColors.textPrimary,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }
    }
  }
}
