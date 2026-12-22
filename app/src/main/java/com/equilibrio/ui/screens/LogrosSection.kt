package com.equilibrio.ui.screens

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.equilibrio.data.RemoteContentRepository
import com.equilibrio.model.GamificationStats
import com.equilibrio.model.RemoteBadge
import com.equilibrio.model.UserProfile
import com.equilibrio.ui.components.MorphCheckBadge
import com.equilibrio.ui.components.StaggeredEntrance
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

private data class AchievementBadgeItem(
  val id: String,
  val title: String,
  val description: String,
  val icon: ImageVector,
  val unlocked: Boolean,
  val progressLabel: String,
  val progressFraction: Float = 0f
)

private fun buildAchievementBadges(
  completionsCount: Int,
  activeStreakDays: Int,
  customMissionsCount: Int,
  liveHarmonyPercentage: Int,
  realScores: Map<Int, Int>,
  remoteBadges: List<RemoteBadge> = emptyList()
): List<AchievementBadgeItem> {
  val safeCompletions = completionsCount.coerceAtLeast(0)
  val safeStreak = activeStreakDays.coerceAtLeast(0)
  val safeCustom = customMissionsCount.coerceAtLeast(0)
  val safeHarmony = liveHarmonyPercentage.coerceIn(0, 100)
  val allDimsActive = (0..5).all { (realScores[it] ?: 0) >= 3 }

  val localBadges = listOf(
    AchievementBadgeItem(
      id = "first_mission",
      title = "Primer Paso",
      description = "Completa tu primera misión en cualquier área",
      icon = Icons.Outlined.Flag,
      unlocked = safeCompletions >= 1,
      progressLabel = "${minOf(safeCompletions, 1)} / 1",
      progressFraction = (safeCompletions / 1f).coerceIn(0f, 1f)
    ),
    AchievementBadgeItem(
      id = "streak_3",
      title = "Ritmo Constante",
      description = "Mantén una racha activa de 3 días seguidos",
      icon = Icons.Outlined.LocalFireDepartment,
      unlocked = safeStreak >= 3,
      progressLabel = "${minOf(safeStreak, 3)} / 3 días",
      progressFraction = (safeStreak / 3f).coerceIn(0f, 1f)
    ),
    AchievementBadgeItem(
      id = "streak_7",
      title = "Semana Imparable",
      description = "Alcanza 7 días consecutivos cuidando tu equilibrio",
      icon = Icons.Outlined.DateRange,
      unlocked = safeStreak >= 7,
      progressLabel = "${minOf(safeStreak, 7)} / 7 días",
      progressFraction = (safeStreak / 7f).coerceIn(0f, 1f)
    ),
    AchievementBadgeItem(
      id = "custom_creator",
      title = "Arquitecto Personal",
      description = "Crea tu propia misión o hábito personalizado",
      icon = Icons.Outlined.AutoAwesome,
      unlocked = safeCustom >= 1,
      progressLabel = "${minOf(safeCustom, 1)} / 1",
      progressFraction = (safeCustom / 1f).coerceIn(0f, 1f)
    ),
    AchievementBadgeItem(
      id = "ten_missions",
      title = "Disciplina Activa",
      description = "Completa 10 misiones registradas en tu historial",
      icon = Icons.Outlined.EmojiEvents,
      unlocked = safeCompletions >= 10,
      progressLabel = "${minOf(safeCompletions, 10)} / 10",
      progressFraction = (safeCompletions / 10f).coerceIn(0f, 1f)
    ),
    AchievementBadgeItem(
      id = "balanced_hex",
      title = "Armonía Viva",
      description = "Llega a 75% de armonía o 3/10 real en las 6 áreas",
      icon = Icons.Outlined.Hexagon,
      unlocked = safeHarmony >= 75 || allDimsActive,
      progressLabel = "$safeHarmony%",
      progressFraction = (safeHarmony / 75f).coerceIn(0f, 1f)
    )
  )

  // Insignias configuradas desde Firestore: se calculan con las mismas
  // estadísticas locales y reemplazan a la local si comparten id.
  val remoteItems = remoteBadges.map { badge ->
    val value = when (badge.metric) {
      "streak" -> safeStreak
      "custom_missions" -> safeCustom
      "harmony" -> safeHarmony
      "dimension_score" -> realScores[badge.dimensionIndex] ?: 0
      else -> safeCompletions
    }.coerceAtLeast(0)
    val threshold = badge.threshold.coerceAtLeast(1)
    AchievementBadgeItem(
      id = badge.id,
      title = badge.title,
      description = badge.description,
      icon = remoteBadgeIcon(badge.iconKey),
      unlocked = value >= threshold,
      progressLabel = "${minOf(value, threshold)} / $threshold",
      progressFraction = (value / threshold.toFloat()).coerceIn(0f, 1f)
    )
  }
  val remoteById = remoteItems.associateBy { it.id }
  val localIds = localBadges.map { it.id }.toSet()
  return localBadges.map { remoteById[it.id] ?: it } + remoteItems.filter { it.id !in localIds }
}

/** Icono de una insignia remota por clave; si no se reconoce, usa el trofeo. */
private fun remoteBadgeIcon(iconKey: String): ImageVector = when (iconKey.trim().lowercase()) {
  "flame", "fire", "fuego", "streak", "racha" -> Icons.Outlined.LocalFireDepartment
  "calendar", "calendario" -> Icons.Outlined.DateRange
  "sparkle", "sparkles", "destello" -> Icons.Outlined.AutoAwesome
  "hexagon", "hexagono", "hexágono" -> Icons.Outlined.Hexagon
  "flag", "bandera" -> Icons.Outlined.Flag
  "star", "estrella" -> Icons.Outlined.Star
  "check", "check_circle", "logro" -> Icons.Outlined.CheckCircle
  "crown", "corona", "premium" -> Icons.Outlined.WorkspacePremium
  else -> Icons.Outlined.EmojiEvents
}

/**
 * Apartado Logros (v2):
 * - Presupuesto <= 1.3 pantallas.
 * - Tarjeta de nivel con EXP y progreso animado.
 * - Franja "Siguiente insignia" con barra de progreso.
 * - Rejilla 2x3 de insignias (las bloqueadas en fantasma, desbloqueadas con barrido).
 * - ModalBottomSheet de detalle al pulsar una insignia.
 * - Hero colapsable con blur Haze: solo título "Logros".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogrosSection(
  userProfile: UserProfile,
  realScores: Map<Int, Int>,
  liveHarmonyPercentage: Int,
  completionsCount: Int,
  customMissionsCount: Int,
  weeklyReview: com.equilibrio.domain.WeeklyReviewSummary =
    com.equilibrio.domain.WeeklyReviewSummary(),
  longTermProgress: com.equilibrio.domain.LongTermProgressSummary =
    com.equilibrio.domain.LongTermProgressSummary(),
  onScrolledChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val animScale = rememberAnimatorDurationScale()
  val eqColors = MaterialTheme.equilibrioColors
  val density = LocalDensity.current
  val context = LocalContext.current
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

  val expPerLevel = GamificationStats.EXP_PER_LEVEL.coerceAtLeast(1)
  val safeTotalExp = userProfile.exp.coerceAtLeast(0)
  val expInCurrentLevel = safeTotalExp % expPerLevel
  val levelProgress = (expInCurrentLevel.toFloat() / expPerLevel.toFloat()).coerceIn(0f, 1f)

  val remoteBadges = remember(context) { RemoteContentRepository.cachedBadges(context) }

  val badges = remember(
    completionsCount,
    userProfile.activeStreakDays,
    customMissionsCount,
    liveHarmonyPercentage,
    realScores,
    remoteBadges
  ) {
    buildAchievementBadges(
      completionsCount = completionsCount,
      activeStreakDays = userProfile.activeStreakDays,
      customMissionsCount = customMissionsCount,
      liveHarmonyPercentage = liveHarmonyPercentage,
      realScores = realScores,
      remoteBadges = remoteBadges
    )
  }
  val unlockedCount = remember(badges) { badges.count { it.unlocked } }
  val nextBadge = remember(badges) { badges.firstOrNull { !it.unlocked } }

  var selectedBadgeForSheet by remember { mutableStateOf<AchievementBadgeItem?>(null) }

  val animatedLevelProgress by animateFloatAsState(
    targetValue = levelProgress,
    animationSpec = equilibrioTween(580, animScale),
    label = "logros_level_progress"
  )
  val animatedTotalExp by animateIntAsState(
    targetValue = safeTotalExp,
    animationSpec = equilibrioTween(520, animScale),
    label = "logros_total_exp"
  )

  val listState = rememberLazyListState()
  val heroHazeState = rememberHazeState()

  val expandedHeroHeight = 82.dp
  val compactHeroHeight = 54.dp
  val collapseRangePx = with(density) { 84.dp.toPx() }.coerceAtLeast(1f)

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
    label = "logros_hero_collapse"
  )
  val p = collapseProgress.coerceIn(0f, 1f)
  val subtitleAlpha = (1f - p * 2.4f).coerceIn(0f, 1f)

  val isScrolled by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
  }
  LaunchedEffect(isScrolled) {
    onScrolledChanged(isScrolled)
  }

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .padding(horizontal = 20.dp)
        .testTag("logros_lazy_list"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 124.dp)
    ) {
      // 1. Espacio para el hero superior expandido
      item(key = "logros_header") {
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(expandedHeroHeight)
        )
      }

      // 2. Tarjeta Hero de Nivel y EXP (M3 editorial oscura)
      item(key = "logros_level_hero") {
        StaggeredEntrance(index = 0) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("card_logros_level")
          ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(eqColors.surfaceVariant)
                    .border(0.8.dp, eqColors.hairlineBorder, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Outlined.WorkspacePremium,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(22.dp)
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Nivel ${userProfile.level.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.headlineSmall.copy(
                      fontWeight = FontWeight.Bold,
                      fontFeatureSettings = "tnum"
                    ),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = userProfile.rank,
                    style = MaterialTheme.typography.labelLarge,
                    color = eqColors.textSecondary
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(50),
                color = eqColors.surfaceVariant,
                border = BorderStroke(0.8.dp, eqColors.hairlineBorder)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Default.ElectricBolt,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "$animatedTotalExp EXP",
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = FontWeight.Bold,
                      fontFeatureSettings = "tnum"
                    ),
                    color = eqColors.textPrimary
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Progreso al Nivel ${userProfile.level.coerceAtLeast(1) + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = eqColors.textSecondary
              )
              Text(
                text = "$expInCurrentLevel / $expPerLevel EXP",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontFeatureSettings = "tnum"
                ),
                color = eqColors.textPrimary
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(eqColors.surfaceVariant)
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth(animatedLevelProgress)
                  .height(6.dp)
                  .clip(RoundedCornerShape(50))
                  .background(eqColors.accentPrimary)
              )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              LogrosMetricPill(
                label = "Completadas",
                value = "${completionsCount.coerceAtLeast(0)}",
                modifier = Modifier.weight(1f)
              )
              LogrosMetricPill(
                label = "Insignias",
                value = "$unlockedCount/${badges.size}",
                modifier = Modifier.weight(1f)
              )
              LogrosMetricPill(
                label = "Armonía",
                value = "${liveHarmonyPercentage.coerceIn(0, 100)}%",
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
        }
      }

      // 2.5 Revisión semanal y progreso a largo plazo
      item(key = "logros_weekly_review") {
        StaggeredEntrance(index = 1) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("card_weekly_review")
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Text(
                text = "Tu semana",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (weeklyReview.currentActions == 0) {
                  "Todavía no hay acciones esta semana. Un paso pequeño también cuenta."
                } else {
                  val delta = weeklyReview.deltaActions
                  val deltaText = when {
                    delta > 0 -> " · ${weeklyReview.currentActiveDays} días activos"
                    delta < 0 -> " · semana más tranquila, sin culpa"
                    else -> " · mismo ritmo que la semana pasada"
                  }
                  "${weeklyReview.currentActions} acciones esta semana$deltaText. " +
                    "La anterior fueron ${weeklyReview.previousActions}."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = eqColors.textSecondary
              )
              val bestLabel = weeklyReview.bestDimensionIndex?.let { idx ->
                com.equilibrio.model.DimensionsProvider.dimensions.getOrNull(idx)?.title
              }
              if (bestLabel != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Tu área más cuidada: $bestLabel" +
                    (weeklyReview.helpfulCount.takeIf { it > 0 }?.let { " · ${it} te ayudó" } ?: ""),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.dimensionColor(weeklyReview.bestDimensionIndex ?: 0)
                )
              }
            }
          }
        }
      }

      item(key = "logros_long_term_progress") {
        StaggeredEntrance(index = 1) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = eqColors.surfaceCard,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("card_long_term_progress")
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Text(
                text = "Tu progreso este mes",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Últimos 30 días frente a los 30 anteriores: " +
                  "${longTermProgress.currentTotal} acciones " +
                  "(${if (longTermProgress.deltaTotal >= 0) "+" else ""}${longTermProgress.deltaTotal}).",
                style = MaterialTheme.typography.bodyMedium,
                color = eqColors.textSecondary
              )
              Spacer(modifier = Modifier.height(12.dp))
              longTermProgress.dimensions.filter { it.currentActions > 0 || it.previousActions > 0 }
                .forEach { progress ->
                  val dim = com.equilibrio.model.DimensionsProvider.dimensions
                    .getOrNull(progress.dimensionIndex)
                  if (dim != null) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Box(
                        modifier = Modifier
                          .size(8.dp)
                          .clip(CircleShape)
                          .background(eqColors.dimensionColor(progress.dimensionIndex))
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = dim.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = eqColors.textPrimary,
                        modifier = Modifier.weight(1f)
                      )
                      Text(
                        text = if (progress.delta > 0) "+${progress.delta}" else "${progress.delta}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = when {
                          progress.delta > 0 -> eqColors.successText
                          progress.delta < 0 -> eqColors.alertText
                          else -> eqColors.textTertiary
                        }
                      )
                    }
                  }
                }
            }
          }
        }
      }

      // 3. Franja "Siguiente insignia" con barra de progreso
      item(key = "logros_next_badge_strip") {
        StaggeredEntrance(index = 1) {
          if (nextBadge != null) {
            val nextProgressAnim by animateFloatAsState(
              targetValue = nextBadge.progressFraction,
              animationSpec = equilibrioTween(500, animScale),
              label = "next_badge_progress"
            )
            val nextBadgeInteraction = rememberBounceInteractionSource()
            Surface(
              onClick = { selectedBadgeForSheet = nextBadge },
              interactionSource = nextBadgeInteraction,
              shape = RoundedCornerShape(20.dp),
              color = eqColors.surfaceCard,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier
                .fillMaxWidth()
                .bouncyScale(nextBadgeInteraction, scaleDown = 0.98f)
            ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = eqColors.surfaceVariant
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.WorkspacePremium,
                      contentDescription = null,
                      tint = eqColors.accentPrimary,
                      modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "SIGUIENTE INSIGNIA",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                      ),
                      color = eqColors.accentText
                    )
                  }
                }

                Text(
                  text = nextBadge.progressLabel,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.textPrimary
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(eqColors.surfaceVariant),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = nextBadge.icon,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(18.dp)
                  )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = nextBadge.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = eqColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = nextBadge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = eqColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                  text = "Ver más",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.accentText
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp)
                  .clip(RoundedCornerShape(50))
                  .background(eqColors.surfaceVariant)
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth(nextProgressAnim)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(eqColors.accentPrimary)
                )
              }
            }
          }
        } else {
          // Todas las insignias desbloqueadas
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = eqColors.successContainer,
            border = BorderStroke(0.8.dp, eqColors.successBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = eqColors.successText,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "¡Todas las insignias desbloqueadas!",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.successStrongText
                )
                Text(
                  text = "Has alcanzado todos los hitos de constancia y armonía.",
                  style = MaterialTheme.typography.bodySmall,
                  color = eqColors.successBodyText
                )
              }
            }
          }
          }
        }
      }

      // 4. Rejilla 2x3 de Insignias (bloqueadas en fantasma, desbloqueadas con barrido)
      item(key = "logros_badges_grid_header") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Tus 6 insignias",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
          Text(
            text = "$unlockedCount / ${badges.size} logradas",
            style = MaterialTheme.typography.labelSmall,
            color = eqColors.accentText
          )
        }
      }

      item(key = "logros_badges_grid_content") {
        StaggeredEntrance(index = 2) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            badges.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                pair.forEach { badge ->
                  BadgeGridCard(
                    badge = badge,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedBadgeForSheet = badge }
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

      item(key = "logros_bottom_space") {
        Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
      }
    }

    // Hero colapsable de árbol único (SOLO título "Logros") con blur Haze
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

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .statusBarsPadding()
          .padding(horizontal = 20.dp)
          .height(animatedHeroHeight)
      ) {
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              val titleScale = lerp(1f, 0.66f, p)
              scaleX = titleScale
              scaleY = titleScale
              translationY = with(density) { lerp(10.dp.toPx(), 14.dp.toPx(), p) }
            }
        ) {
          Text(
            text = "Logros",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("logros_hero_title")
          )
          if (subtitleAlpha > 0.01f) {
            Text(
              text = "Tus avances reales reflejados en nivel e insignias",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )
          }
        }
      }
    }

    // ModalBottomSheet para detalle de la insignia pulsada
    selectedBadgeForSheet?.let { badge ->
      ModalBottomSheet(
        onDismissRequest = { selectedBadgeForSheet = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = eqColors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = eqColors.hairlineBorder) }
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
          ) {
            val closeBadgeInteraction = rememberBounceInteractionSource()
            IconButton(
              onClick = { selectedBadgeForSheet = null },
              interactionSource = closeBadgeInteraction,
              modifier = Modifier.bouncyScale(closeBadgeInteraction, scaleDown = 0.88f)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cerrar",
                tint = eqColors.textSecondary
              )
            }
          }

          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(
                if (badge.unlocked) eqColors.accentPrimary else eqColors.surfaceVariant
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (badge.unlocked) badge.icon else Icons.Default.Lock,
              contentDescription = null,
              tint = if (badge.unlocked) eqColors.onAccentPrimary else eqColors.textTertiary,
              modifier = Modifier.size(32.dp)
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text = badge.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = badge.description,
            style = MaterialTheme.typography.bodyMedium,
            color = eqColors.textSecondary
          )

          Spacer(modifier = Modifier.height(16.dp))

          Surface(
            shape = RoundedCornerShape(50),
            color = if (badge.unlocked) eqColors.successBadge else eqColors.surfaceVariant
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (badge.unlocked) {
                MorphCheckBadge(
                  checked = true,
                  size = 16.dp,
                  checkedContainerColor = eqColors.accentPrimary,
                  checkedMarkColor = eqColors.onAccentPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
              }
              Text(
                text = if (badge.unlocked) "Insignia desbloqueada" else "En progreso: ${badge.progressLabel}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (badge.unlocked) eqColors.successText else eqColors.textSecondary
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Tarjeta individual de insignia para la rejilla 2x3.
 * Desbloqueada: borde suave, microanimación de barrido y check.
 * Bloqueada: estilo fantasma (alpha reducido, borde tenue, icono de candado).
 */
@Composable
private fun BadgeGridCard(
  badge: AchievementBadgeItem,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()

  val borderColor = if (badge.unlocked) {
    eqColors.accentPrimary.copy(alpha = 0.45f)
  } else {
    eqColors.hairlineBorder.copy(alpha = 0.5f)
  }

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(20.dp),
    color = if (badge.unlocked) eqColors.surfaceCard else eqColors.offDayCard.copy(alpha = 0.45f),
    border = BorderStroke(0.8.dp, borderColor),
    modifier = modifier
      .alpha(if (badge.unlocked) 1f else 0.58f)
      .bouncyScale(interaction, scaleDown = 0.96f)
      .testTag("logros_badge_${badge.id}")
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
            .size(36.dp)
            .clip(CircleShape)
            .background(if (badge.unlocked) eqColors.accentPrimary else eqColors.surfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (badge.unlocked) badge.icon else Icons.Default.Lock,
            contentDescription = null,
            tint = if (badge.unlocked) eqColors.onAccentPrimary else eqColors.textTertiary,
            modifier = Modifier.size(18.dp)
          )
        }

        if (badge.unlocked) {
          Surface(
            shape = RoundedCornerShape(50),
            color = eqColors.successBadge
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              MorphCheckBadge(
                checked = true,
                size = 12.dp,
                checkedContainerColor = eqColors.accentPrimary,
                checkedMarkColor = eqColors.onAccentPrimary
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "Lograda",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = eqColors.successText
              )
            }
          }
        } else {
          Text(
            text = badge.progressLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.SemiBold,
              fontFeatureSettings = "tnum"
            ),
            color = eqColors.textTertiary
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = badge.title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = if (badge.unlocked) eqColors.textPrimary else eqColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = badge.description,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
        color = if (badge.unlocked) eqColors.textSecondary else eqColors.textTertiary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        lineHeight = 15.sp
      )
    }
  }
}

@Composable
private fun LogrosMetricPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = eqColors.surfaceVariant,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        color = eqColors.textPrimary
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = eqColors.textSecondary
      )
    }
  }
}
