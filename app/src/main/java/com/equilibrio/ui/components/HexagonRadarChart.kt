package com.equilibrio.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilibrio.model.DimensionsProvider
import com.equilibrio.model.HexagonViewMode
import com.equilibrio.ui.theme.equilibrioColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Compact Hexagon Widget displayed in the top-right corner of the questionnaire.
 * Smoothly fills up wedge-by-wedge / axis-by-axis as questions are answered.
 */
@Composable
fun CompactHexagonProgress(
  scores: Map<Int, Int>,
  currentQuestionIndex: Int,
  modifier: Modifier = Modifier,
  sizeDp: Dp = 68.dp,
  onClick: (() -> Unit)? = null
) {
  val animScale = rememberAnimatorDurationScale()
  val animatedValues = (0..5).map { index ->
    val rawScore = scores[index]
    val targetVal = if (rawScore != null) {
      (rawScore / 10f).coerceIn(0.12f, 1f)
    } else if (index == currentQuestionIndex) {
      0.15f
    } else {
      0.06f
    }
    animateFloatAsState(
      targetValue = targetVal,
      animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
      label = "compact_hex_$index"
    ).value
  }

  val eqColors = MaterialTheme.equilibrioColors
  val hexagonTapInteraction = rememberBounceInteractionSource()
  Box(
    modifier = modifier
      .size(sizeDp)
      .bouncyScale(hexagonTapInteraction, scaleDown = 0.97f)
      .clip(RoundedCornerShape(18.dp))
      .background(eqColors.surfaceCard)
      .clickable(
        interactionSource = hexagonTapInteraction,
        indication = null,
        enabled = onClick != null
      ) { onClick?.invoke() }
      .padding(8.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val maxRadius = (size.minDimension / 2f) * 0.90f

      // Background grid hexagon
      drawHexagonPolygon(
        center = center,
        radius = maxRadius,
        strokeColor = eqColors.border.copy(alpha = 0.8f),
        strokeWidth = 1.2.dp.toPx()
      )

      // Radial spokes
      for (i in 0..5) {
        val angle = -PI / 2 + i * (PI / 3)
        val end = Offset(
          (center.x + maxRadius * cos(angle)).toFloat(),
          (center.y + maxRadius * sin(angle)).toFloat()
        )
        drawLine(
          color = eqColors.border.copy(alpha = 0.6f),
          start = center,
          end = end,
          strokeWidth = 1.dp.toPx()
        )
      }

      // Filled active polygon
      val path = Path()
      val points = (0..5).map { i ->
        val r = maxRadius * animatedValues[i]
        val angle = -PI / 2 + i * (PI / 3)
        Offset(
          (center.x + r * cos(angle)).toFloat(),
          (center.y + r * sin(angle)).toFloat()
        )
      }

      path.moveTo(points[0].x, points[0].y)
      for (i in 1 until points.size) {
        path.lineTo(points[i].x, points[i].y)
      }
      path.close()

      // Clean editorial tonal fill
      drawPath(
        path = path,
        color = eqColors.accentPrimary.copy(alpha = 0.14f),
        style = Fill
      )

      // Border stroke
      drawPath(
        path = path,
        color = eqColors.accentPrimary,
        style = Stroke(
          width = 2.dp.toPx(),
          join = StrokeJoin.Round,
          cap = StrokeCap.Round
        )
      )

      // Vertex dots for answered questions
      points.forEachIndexed { i, pt ->
        val isAnswered = scores.containsKey(i)
        val color = eqColors.dimensionColor(i)
        drawCircle(
          color = if (isAnswered) color else eqColors.border,
          radius = if (isAnswered) 2.5.dp.toPx() else 1.5.dp.toPx(),
          center = pt
        )
      }
    }
  }
}

/**
 * Full Expanded Hexagon Radar Chart for statistical diagnosis and reporting.
 * Allows comparing current answers against previous answers directly in the center!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandedHexagonRadarChart(
  scores: Map<Int, Int>,
  previousScores: Map<Int, Int>? = null,
  selectedDimensionIndex: Int?,
  onDimensionSelect: (Int) -> Unit,
  showDimensionChips: Boolean = true,
  modifier: Modifier = Modifier
) {
  val dimensions = DimensionsProvider.dimensions
  var viewMode by remember {
    mutableStateOf(if (previousScores != null) HexagonViewMode.OVERLAY else HexagonViewMode.CURRENT)
  }

  val animScale = rememberAnimatorDurationScale()
  // Animate current scores
  val animatedCurrentScores = (0..5).map { index ->
    val score = scores[index] ?: 5
    animateFloatAsState(
      targetValue = (score / 10f).coerceIn(0.12f, 1f),
      animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
      label = "current_score_$index"
    ).value
  }

  // Animate previous scores
  val animatedPreviousScores = (0..5).map { index ->
    val score = previousScores?.get(index) ?: 5
    animateFloatAsState(
      targetValue = (score / 10f).coerceIn(0.12f, 1f),
      animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
      label = "prev_score_$index"
    ).value
  }

  val eqColors = MaterialTheme.equilibrioColors
  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Mode Switcher if previous scores exist
    if (previousScores != null) {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(eqColors.surfaceVariant)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        ViewModeButton(
          title = "Superponer",
          isSelected = viewMode == HexagonViewMode.OVERLAY,
          onClick = { viewMode = HexagonViewMode.OVERLAY }
        )
        ViewModeButton(
          title = "Actual",
          isSelected = viewMode == HexagonViewMode.CURRENT,
          onClick = { viewMode = HexagonViewMode.CURRENT }
        )
        ViewModeButton(
          title = "Anterior",
          isSelected = viewMode == HexagonViewMode.PREVIOUS,
          onClick = { viewMode = HexagonViewMode.PREVIOUS }
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Visual Legend
      Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (viewMode == HexagonViewMode.OVERLAY || viewMode == HexagonViewMode.CURRENT) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(eqColors.accentPrimary)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Respuestas Actuales",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary
            )
          }
        }

        if (viewMode == HexagonViewMode.OVERLAY || viewMode == HexagonViewMode.PREVIOUS) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .width(16.dp)
                .height(3.dp)
                .background(eqColors.radarLegendDashed, shape = CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Respuestas Anteriores",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textSecondary
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }

    // Hexagonal Canvas Box
    BoxWithConstraints(
      modifier = Modifier
        .size(280.dp)
        .testTag("expanded_hexagon_chart"),
      contentAlignment = Alignment.Center
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(scores, previousScores, viewMode) {
            detectTapGestures { tapOffset ->
              if (size.width <= 0 || size.height <= 0) return@detectTapGestures
              val center = Offset(size.width / 2f, size.height / 2f)
              val minDim = kotlin.math.min(size.width, size.height)
              val maxRadius = (minDim / 2f) * 0.82f

              var closestIndex = 0
              var minDistance = Float.MAX_VALUE

              for (i in 0..5) {
                val score = animatedCurrentScores.getOrElse(i) { 0.5f }
                val r = maxRadius * score
                val angle = -PI / 2 + i * (PI / 3)
                val vx = (center.x + r * cos(angle)).toFloat()
                val vy = (center.y + r * sin(angle)).toFloat()
                val dist = hypot(tapOffset.x - vx, tapOffset.y - vy)
                if (dist < minDistance) {
                  minDistance = dist
                  closestIndex = i
                }
              }

              val angleFromCenter = Math.atan2(
                (tapOffset.y - center.y).toDouble(),
                (tapOffset.x - center.x).toDouble()
              )
              var normalized = angleFromCenter + PI / 2
              if (normalized < 0) normalized += 2 * PI
              val sectorIndex = ((normalized + PI / 6) / (PI / 3)).toInt() % 6

              val targetIndex = if (minDistance < 60f) closestIndex else sectorIndex
              onDimensionSelect(targetIndex.coerceIn(0, 5))
            }
          }
      ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = (size.minDimension / 2f) * 0.82f

        // Concentric level rings at 2.5, 5.0, 7.5, 10.0
        val levelSteps = listOf(0.25f, 0.50f, 0.75f, 1.0f)
        levelSteps.forEach { levelFrac ->
          drawHexagonPolygon(
            center = center,
            radius = maxRadius * levelFrac,
            strokeColor = if (levelFrac == 1.0f) eqColors.border else eqColors.border.copy(alpha = 0.5f),
            strokeWidth = if (levelFrac == 1.0f) 1.5.dp.toPx() else 1.dp.toPx()
          )
        }

        // Radial axis spokes
        for (i in 0..5) {
          val angle = -PI / 2 + i * (PI / 3)
          val end = Offset(
            (center.x + maxRadius * cos(angle)).toFloat(),
            (center.y + maxRadius * sin(angle)).toFloat()
          )
          drawLine(
            color = eqColors.border,
            start = center,
            end = end,
            strokeWidth = 1.dp.toPx()
          )
        }

        // 1. Draw PREVIOUS Hexagon if enabled
        val showPrevious = (viewMode == HexagonViewMode.OVERLAY || viewMode == HexagonViewMode.PREVIOUS) && previousScores != null
        if (showPrevious) {
          val prevPath = Path()
          val prevPoints = (0..5).map { i ->
            val r = maxRadius * animatedPreviousScores[i]
            val angle = -PI / 2 + i * (PI / 3)
            Offset(
              (center.x + r * cos(angle)).toFloat(),
              (center.y + r * sin(angle)).toFloat()
            )
          }

          prevPath.moveTo(prevPoints[0].x, prevPoints[0].y)
          for (i in 1 until prevPoints.size) {
            prevPath.lineTo(prevPoints[i].x, prevPoints[i].y)
          }
          prevPath.close()

          // Subtle translucent fill for previous
          drawPath(
            path = prevPath,
            color = eqColors.radarDashed.copy(alpha = if (viewMode == HexagonViewMode.PREVIOUS) 0.22f else 0.10f),
            style = Fill
          )

          // Dashed stroke for previous
          drawPath(
            path = prevPath,
            color = eqColors.radarDashed,
            style = Stroke(
              width = if (viewMode == HexagonViewMode.PREVIOUS) 2.5.dp.toPx() else 1.8.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
              join = StrokeJoin.Round,
              cap = StrokeCap.Round
            )
          )

          // Open circle dots on previous vertices
          prevPoints.forEach { pt ->
            drawCircle(
              color = eqColors.radarVertexRing,
              radius = 4.dp.toPx(),
              center = pt
            )
            drawCircle(
              color = eqColors.radarDashed,
              radius = 3.dp.toPx(),
              center = pt,
              style = Stroke(width = 1.5.dp.toPx())
            )
          }
        }

        // 2. Draw CURRENT Hexagon if enabled
        val showCurrent = viewMode == HexagonViewMode.OVERLAY || viewMode == HexagonViewMode.CURRENT
        if (showCurrent) {
          val currentPath = Path()
          val currentPoints = (0..5).map { i ->
            val r = maxRadius * animatedCurrentScores[i]
            val angle = -PI / 2 + i * (PI / 3)
            Offset(
              (center.x + r * cos(angle)).toFloat(),
              (center.y + r * sin(angle)).toFloat()
            )
          }

          currentPath.moveTo(currentPoints[0].x, currentPoints[0].y)
          for (i in 1 until currentPoints.size) {
            currentPath.lineTo(currentPoints[i].x, currentPoints[i].y)
          }
          currentPath.close()

          // Crisp tonal fill
          drawPath(
            path = currentPath,
            color = eqColors.accentPrimary.copy(alpha = 0.14f),
            style = Fill
          )

          // Border stroke
          drawPath(
            path = currentPath,
            color = eqColors.accentPrimary,
            style = Stroke(
              width = 2.6.dp.toPx(),
              join = StrokeJoin.Round,
              cap = StrokeCap.Round
            )
          )

          // Vertex Points & Crisp Selection Halo
          currentPoints.forEachIndexed { i, point ->
            val isSelected = (selectedDimensionIndex == i)
            val accentColor = eqColors.dimensionColor(i)

            if (isSelected) {
              drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = 13.dp.toPx(),
                center = point
              )
            }

            drawCircle(
              color = eqColors.radarVertexRing,
              radius = 6.dp.toPx(),
              center = point
            )
            drawCircle(
              color = accentColor,
              radius = 4.5.dp.toPx(),
              center = point
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Interactive category chips around the statistics with comparison deltas
    FlowRow(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      dimensions.take(if (showDimensionChips) dimensions.size else 0).forEach { dim ->
        val isSelected = selectedDimensionIndex == dim.index
        val dimColor = eqColors.dimensionColor(dim.index)
        val score = scores[dim.index] ?: 5
        val prevScore = previousScores?.get(dim.index)
        val delta = if (prevScore != null) score - prevScore else null

        val chipInteraction = rememberBounceInteractionSource()
        Surface(
          onClick = { onDimensionSelect(dim.index) },
          interactionSource = chipInteraction,
          shape = RoundedCornerShape(18.dp),
          color = if (isSelected) dimColor.copy(alpha = 0.22f) else eqColors.surfaceVariant,
          border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, dimColor) else null,
          modifier = Modifier.bouncyScale(chipInteraction, scaleDown = 0.96f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dimColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = dim.title,
              style = MaterialTheme.typography.labelLarge,
              color = if (isSelected) eqColors.textPrimary else eqColors.textPrimary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "$score",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = if (isSelected) dimColor else eqColors.textSecondary
            )

            // Delta badge (vs previous response)
            if (delta != null && delta != 0) {
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (delta > 0) "+$delta" else "$delta",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = when {
                  delta > 0 -> eqColors.successText
                  else -> eqColors.alertText
                }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ViewModeButton(
  title: String,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val interaction = rememberBounceInteractionSource()
  val bg by androidx.compose.animation.animateColorAsState(
    targetValue = if (isSelected) eqColors.accentPrimary else Color.Transparent,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
    label = "view_mode_bg_$title"
  )
  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = Modifier.bouncyScale(interaction, scaleDown = 0.96f)
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        ),
        color = if (isSelected) eqColors.onAccentPrimary else eqColors.textSecondary
      )
    }
  }
}

private fun DrawScope.drawHexagonPolygon(
  center: Offset,
  radius: Float,
  strokeColor: Color,
  strokeWidth: Float
) {
  val path = Path()
  for (i in 0..5) {
    val angle = -PI / 2 + i * (PI / 3)
    val x = (center.x + radius * cos(angle)).toFloat()
    val y = (center.y + radius * sin(angle)).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
  }
  path.close()
  drawPath(
    path = path,
    color = strokeColor,
    style = Stroke(width = strokeWidth)
  )
}

/**
 * Hexágono de dos capas para el tablero principal "Hoy":
 * - Capa PERCIBIDA (el cuestionario): contorno punteado (dashed stroke).
 * - Capa REAL (lo hecho en los últimos 14 días): relleno con transparencia y borde sólido.
 * - Día 1 sin datos reales: muestra SOLO el contorno percibido y el texto "Tu hexágono real se dibuja con lo que hagas esta semana".
 * - Animación: cuando cambia un puntaje real, el vértice crece o decrece con animateFloatAsState (~600 ms, easing suave).
 * - Tocar un vértice abre el detalle de esa dimensión.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualLayerHexagonRadarChart(
  perceivedScores: Map<Int, Int>,
  realScores: Map<Int, Float>,
  selectedDimensionIndex: Int? = null,
  onDimensionSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  chartSize: Dp = 280.dp,
  showLegend: Boolean = true,
  showChips: Boolean = true,
  showVertexLabels: Boolean = true,
  vertexLabelAlpha: Float = 1f
) {
  val dimensions = DimensionsProvider.dimensions
  val hasRealData = realScores.values.any { it > 0.05f }
  val animScale = rememberAnimatorDurationScale()
  val textMeasurer = rememberTextMeasurer()

  var strokeRevealed by remember { mutableStateOf(animScale <= 0f) }
  LaunchedEffect(animScale) {
    strokeRevealed = true
  }

  val strokeProgress by animateFloatAsState(
    targetValue = if (strokeRevealed) 1f else 0f,
    animationSpec = if (animScale <= 0f) {
      snap()
    } else {
      tween(
        durationMillis = (760 * animScale).toInt().coerceAtLeast(1),
        easing = FastOutSlowInEasing
      )
    },
    label = "dual_hex_progressive_stroke"
  )

  val animatedPerceived = (0..5).map { index ->
    val score = perceivedScores[index] ?: 5
    animateFloatAsState(
      targetValue = (score / 10f).coerceIn(0.12f, 1f),
      animationSpec = equilibrioTween(540, animScale),
      label = "dual_perceived_$index"
    ).value
  }

  val animatedReal = (0..5).map { index ->
    val score = realScores[index] ?: 0f
    animateFloatAsState(
      targetValue = (score / 10f).coerceIn(0.06f, 1f),
      animationSpec = equilibrioTween(540, animScale),
      label = "dual_real_$index"
    ).value
  }

  val eqColors = MaterialTheme.equilibrioColors
  val labelStyleBase = TextStyle(
    fontSize = 11.sp,
    fontWeight = FontWeight.Medium
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    if (showLegend) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (hasRealData) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .width(14.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(eqColors.accentPrimary)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Real",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = eqColors.textPrimary
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(3) {
              Box(
                modifier = Modifier
                  .width(4.dp)
                  .height(2.dp)
                  .clip(CircleShape)
                  .background(eqColors.radarLegendDashed)
              )
            }
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Percibido",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = eqColors.textSecondary
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }

    BoxWithConstraints(
      modifier = Modifier
        .size(chartSize)
        .testTag("dual_layer_hexagon_chart"),
      contentAlignment = Alignment.Center
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(perceivedScores, realScores, showVertexLabels) {
            detectTapGestures { tapOffset ->
              if (size.width <= 0 || size.height <= 0) return@detectTapGestures
              val center = Offset(size.width / 2f, size.height / 2f)
              val minDim = kotlin.math.min(size.width, size.height)
              val safeLabelAlpha = vertexLabelAlpha.coerceIn(0f, 1f)
              val radiusFactor = if (showVertexLabels) 0.62f + 0.24f * (1f - safeLabelAlpha) else 0.86f
              val maxRadius = (minDim / 2f) * radiusFactor

              var closestIndex = 0
              var minDistance = Float.MAX_VALUE

              for (i in 0..5) {
                val score = if (hasRealData) animatedReal.getOrElse(i) { 0f } else animatedPerceived.getOrElse(i) { 0.5f }
                val r = maxRadius * score
                val angle = -PI / 2 + i * (PI / 3)
                val vx = (center.x + r * cos(angle)).toFloat()
                val vy = (center.y + r * sin(angle)).toFloat()
                val dist = hypot(tapOffset.x - vx, tapOffset.y - vy)
                if (dist < minDistance) {
                  minDistance = dist
                  closestIndex = i
                }
              }

              val angleFromCenter = Math.atan2(
                (tapOffset.y - center.y).toDouble(),
                (tapOffset.x - center.x).toDouble()
              )
              var normalized = angleFromCenter + PI / 2
              if (normalized < 0) normalized += 2 * PI
              val sectorIndex = ((normalized + PI / 6) / (PI / 3)).toInt() % 6

              val targetIndex = if (minDistance < 64f) closestIndex else sectorIndex
              onDimensionSelect(targetIndex.coerceIn(0, 5))
            }
          }
      ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val safeLabelAlpha = vertexLabelAlpha.coerceIn(0f, 1f)
        val radiusFactor = if (showVertexLabels) 0.62f + 0.24f * (1f - safeLabelAlpha) else 0.86f
        val maxRadius = (size.minDimension / 2f) * radiusFactor

        // Anillos concéntricos sutiles (25%, 50%, 75%, 100%)
        val levelSteps = listOf(0.25f, 0.50f, 0.75f, 1.0f)
        levelSteps.forEach { levelFrac ->
          drawHexagonPolygon(
            center = center,
            radius = maxRadius * levelFrac,
            strokeColor = if (levelFrac == 1.0f) eqColors.hairlineBorder else eqColors.hairlineBorder.copy(alpha = 0.55f),
            strokeWidth = if (levelFrac == 1.0f) 1.2.dp.toPx() else 0.8.dp.toPx()
          )
        }

        // Ejes radiales
        for (i in 0..5) {
          val angle = -PI / 2 + i * (PI / 3)
          val end = Offset(
            (center.x + maxRadius * cos(angle)).toFloat(),
            (center.y + maxRadius * sin(angle)).toFloat()
          )
          drawLine(
            color = eqColors.hairlineBorder.copy(alpha = 0.75f),
            start = center,
            end = end,
            strokeWidth = 0.8.dp.toPx()
          )
        }

        // CAPA 1: PERCIBIDO (contorno punteado con trazo progresivo)
        val perceivedPath = Path()
        val perceivedPoints = (0..5).map { i ->
          val r = maxRadius * animatedPerceived[i]
          val angle = -PI / 2 + i * (PI / 3)
          Offset(
            (center.x + r * cos(angle)).toFloat(),
            (center.y + r * sin(angle)).toFloat()
          )
        }
        perceivedPath.moveTo(perceivedPoints[0].x, perceivedPoints[0].y)
        for (i in 1 until perceivedPoints.size) {
          perceivedPath.lineTo(perceivedPoints[i].x, perceivedPoints[i].y)
        }
        perceivedPath.close()

        val perceivedDrawPath = if (strokeProgress >= 0.995f) {
          perceivedPath
        } else {
          Path().also { partial ->
            val pm = PathMeasure().apply { setPath(perceivedPath, false) }
            pm.getSegment(0f, pm.length * strokeProgress.coerceIn(0f, 1f), partial, true)
          }
        }

        drawPath(
          path = perceivedDrawPath,
          color = eqColors.radarDashed,
          style = Stroke(
            width = 1.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f),
            join = StrokeJoin.Round,
            cap = StrokeCap.Round
          )
        )

        if (strokeProgress > 0.2f) {
          perceivedPoints.forEachIndexed { i, pt ->
            val isSelected = !hasRealData && selectedDimensionIndex == i
            val dimColor = eqColors.dimensionColor(i)
            if (isSelected) {
              drawCircle(
                color = dimColor.copy(alpha = 0.26f),
                radius = 11.dp.toPx(),
                center = pt
              )
            }
            drawCircle(
              color = eqColors.radarVertexRing,
              radius = if (isSelected) 4.8.dp.toPx() else 3.4.dp.toPx(),
              center = pt
            )
            drawCircle(
              color = if (hasRealData) dimColor.copy(alpha = 0.55f) else dimColor,
              radius = if (isSelected) 3.6.dp.toPx() else 2.4.dp.toPx(),
              center = pt,
              style = if (isSelected || !hasRealData) Fill else Stroke(width = 1.2.dp.toPx())
            )
          }
        }

        // CAPA 2: REAL (trazo sólido progresivo + relleno tonal suave)
        if (hasRealData) {
          val realPath = Path()
          val realPoints = (0..5).map { i ->
            val r = maxRadius * animatedReal[i]
            val angle = -PI / 2 + i * (PI / 3)
            Offset(
              (center.x + r * cos(angle)).toFloat(),
              (center.y + r * sin(angle)).toFloat()
            )
          }
          realPath.moveTo(realPoints[0].x, realPoints[0].y)
          for (i in 1 until realPoints.size) {
            realPath.lineTo(realPoints[i].x, realPoints[i].y)
          }
          realPath.close()

          drawPath(
            path = realPath,
            color = eqColors.accentPrimary.copy(alpha = 0.14f * strokeProgress),
            style = Fill
          )

          val realDrawPath = if (strokeProgress >= 0.995f) {
            realPath
          } else {
            Path().also { partial ->
              val pm = PathMeasure().apply { setPath(realPath, false) }
              pm.getSegment(0f, pm.length * strokeProgress.coerceIn(0f, 1f), partial, true)
            }
          }

          drawPath(
            path = realDrawPath,
            color = eqColors.accentPrimary,
            style = Stroke(
              width = 2.4.dp.toPx(),
              join = StrokeJoin.Round,
              cap = StrokeCap.Round
            )
          )

          if (strokeProgress > 0.25f) {
            realPoints.forEachIndexed { i, point ->
              val isSelected = selectedDimensionIndex == i
              val dimColor = eqColors.dimensionColor(i)

              if (isSelected) {
                drawCircle(
                  color = dimColor.copy(alpha = 0.26f),
                  radius = 12.dp.toPx(),
                  center = point
                )
              }
              drawCircle(
                color = eqColors.radarVertexRing,
                radius = 5.dp.toPx(),
                center = point
              )
              drawCircle(
                color = dimColor,
                radius = 3.8.dp.toPx(),
                center = point
              )
            }
          }
        }

        // Etiquetas de los 6 vértices alrededor del hexágono con matiz por dimensión
        if (showVertexLabels && safeLabelAlpha > 0.02f) {
          val labelRadius = maxRadius + 20.dp.toPx()
          dimensions.forEach { dim ->
            val i = dim.index
            val angle = -PI / 2 + i * (PI / 3)
            val isSelected = selectedDimensionIndex == i
            val dimColor = eqColors.dimensionColor(i)
            val scoreText = if (hasRealData) {
              "${(realScores[i] ?: 0f).toInt()}"
            } else {
              "${perceivedScores[i] ?: 5}"
            }
            val labelText = "${dim.title} · $scoreText"
            val baseColor = if (isSelected) dimColor else eqColors.textSecondary
            val measured = textMeasurer.measure(
              text = labelText,
              style = labelStyleBase.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = baseColor.copy(alpha = baseColor.alpha * safeLabelAlpha)
              )
            )
            val anchorX = (center.x + labelRadius * cos(angle)).toFloat()
            val anchorY = (center.y + labelRadius * sin(angle)).toFloat()

            // Ajuste horizontal según cuadrante para que las etiquetas laterales no invadan el hexágono
            val cosVal = cos(angle)
            val sinVal = sin(angle)
            val drawX = when {
              cosVal > 0.25 -> anchorX - measured.size.width * 0.22f
              cosVal < -0.25 -> anchorX - measured.size.width * 0.78f
              else -> anchorX - measured.size.width / 2f
            }.coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))

            val drawY = when {
              sinVal < -0.5 -> anchorY - measured.size.height * 0.85f
              sinVal > 0.5 -> anchorY - measured.size.height * 0.15f
              else -> anchorY - measured.size.height / 2f
            }.coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))

            val dotX = (drawX - 6.dp.toPx()).coerceAtLeast(3.dp.toPx())
            val dotY = drawY + measured.size.height / 2f
            if (drawX >= 8.dp.toPx()) {
              drawCircle(
                color = dimColor.copy(alpha = safeLabelAlpha),
                radius = 2.6.dp.toPx(),
                center = Offset(dotX, dotY)
              )
            }

            drawText(
              textLayoutResult = measured,
              topLeft = Offset(drawX, drawY)
            )
          }
        }
      }
    }

    if (!hasRealData && showChips) {
      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = eqColors.surfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp)
      ) {
        Text(
          text = "Tu hexágono real se dibuja con lo que hagas esta semana",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
          color = eqColors.textSecondary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
      }
    }

    if (showChips) {
      Spacer(modifier = Modifier.height(12.dp))

      FlowRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        dimensions.forEach { dim ->
          val isSelected = selectedDimensionIndex == dim.index
          val dimColor = eqColors.dimensionColor(dim.index)
          val perceived = perceivedScores[dim.index] ?: 5
          val real = (realScores[dim.index] ?: 0f).toInt()

          val dualChipInteraction = rememberBounceInteractionSource()
          Surface(
            onClick = { onDimensionSelect(dim.index) },
            interactionSource = dualChipInteraction,
            shape = RoundedCornerShape(12.dp),
            color = if (isSelected) dimColor.copy(alpha = 0.22f) else eqColors.surfaceVariant,
            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, dimColor) else null,
            modifier = Modifier.bouncyScale(dualChipInteraction, scaleDown = 0.96f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(dimColor)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = dim.title,
                style = MaterialTheme.typography.labelMedium,
                color = eqColors.textPrimary
              )
              Spacer(modifier = Modifier.width(6.dp))
              if (hasRealData) {
                Text(
                  text = "$real",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = dimColor
                )
                Text(
                  text = " / $perceived",
                  style = MaterialTheme.typography.labelSmall,
                  color = eqColors.textSecondary
                )
              } else {
                Text(
                  text = "$perceived",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = if (isSelected) dimColor else eqColors.textSecondary
                )
              }
            }
          }
        }
      }
    }
  }
}

