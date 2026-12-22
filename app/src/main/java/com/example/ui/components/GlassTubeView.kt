package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameConstants
import com.example.game.GlassDesign
import com.example.game.LevelGenerator
import com.example.game.TubeState
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyAccent

private data class GlassMetrics(
  val neckHalfRatio: Float,
  val rimWidthRatio: Float,
  val liquidTopRatio: Float,
  val liquidBottomRatio: Float,
  val borderColor: Color,
  val tintTop: Color,
  val tintBottom: Color,
  val rimHighlight: Color,
  val outlineColor: Color,
  val sparkle: Boolean = false,
)

private fun metricsFor(design: GlassDesign): GlassMetrics =
  when (design) {
    GlassDesign.CLASSIC ->
      GlassMetrics(
        neckHalfRatio = 0.42f,
        rimWidthRatio = 0.96f,
        liquidTopRatio = 0.14f,
        liquidBottomRatio = 0.94f,
        borderColor = Color(0xFFF8FAFC),
        tintTop = Color(0x40E0F2FE),
        tintBottom = Color(0x24FFFFFF),
        rimHighlight = Color(0xFFBAE6FD),
        outlineColor = Color(0xFF334155),
      )
    GlassDesign.SQUARE_BOTTLE ->
      GlassMetrics(
        neckHalfRatio = 0.24f,
        rimWidthRatio = 0.62f,
        liquidTopRatio = 0.30f,
        liquidBottomRatio = 0.92f,
        borderColor = Color(0xFFE0F2FE),
        tintTop = Color(0x4D7DD3FC),
        tintBottom = Color(0x2E38BDF8),
        rimHighlight = Color(0xFF7DD3FC),
        outlineColor = Color(0xFF0C4A6E),
      )
    GlassDesign.ROUND_FLASK ->
      GlassMetrics(
        neckHalfRatio = 0.21f,
        rimWidthRatio = 0.56f,
        liquidTopRatio = 0.36f,
        liquidBottomRatio = 0.93f,
        borderColor = Color(0xFFFCE7F3),
        tintTop = Color(0x4DF9A8D4),
        tintBottom = Color(0x30F472B6),
        rimHighlight = Color(0xFFF9A8D4),
        outlineColor = Color(0xFF831843),
      )
    GlassDesign.MILK_BOTTLE ->
      GlassMetrics(
        neckHalfRatio = 0.22f,
        rimWidthRatio = 0.58f,
        liquidTopRatio = 0.28f,
        liquidBottomRatio = 0.93f,
        borderColor = Color(0xFFD1FAE5),
        tintTop = Color(0x4D6EE7B7),
        tintBottom = Color(0x2E34D399),
        rimHighlight = Color(0xFF6EE7B7),
        outlineColor = Color(0xFF064E3B),
      )
    GlassDesign.HONEY_JAR ->
      GlassMetrics(
        neckHalfRatio = 0.36f,
        rimWidthRatio = 0.84f,
        liquidTopRatio = 0.34f,
        liquidBottomRatio = 0.92f,
        borderColor = Color(0xFFFEF3C7),
        tintTop = Color(0x52FDE047),
        tintBottom = Color(0x30F59E0B),
        rimHighlight = Color(0xFFFDE047),
        outlineColor = Color(0xFF78350F),
      )
    GlassDesign.CRYSTAL_VIAL ->
      GlassMetrics(
        neckHalfRatio = 0.21f,
        rimWidthRatio = 0.56f,
        liquidTopRatio = 0.24f,
        liquidBottomRatio = 0.93f,
        borderColor = Color(0xFFF3E8FF),
        tintTop = Color(0x5CE9D5FF),
        tintBottom = Color(0x38C084FC),
        rimHighlight = Color(0xFFFDE047),
        outlineColor = Color(0xFF4C1D95),
        sparkle = true,
      )
  }

/**
 * Builds crisp, playful cartoon game-style bottle silhouettes matching the 5 store glasses
 * (Cube Bottle, Bubble Flask, Milk Bottle, Honey Jar, Crystal Vial) plus Classic Tube.
 */
private fun buildCartoonGlassPath(design: GlassDesign, w: Float, h: Float): Path =
  Path().apply {
    val cx = w * 0.5f
    when (design) {
      GlassDesign.CLASSIC -> {
        val left = w * 0.10f
        val right = w * 0.90f
        val top = h * 0.08f
        val bottom = h * 0.96f
        val r = (right - left) * 0.48f
        moveTo(left, top)
        lineTo(left, bottom - r)
        cubicTo(left, bottom, right, bottom, right, bottom - r)
        lineTo(right, top)
        close()
      }

      GlassDesign.SQUARE_BOTTLE -> {
        // Thick rim, slim neck, beveled angled shoulders, sturdy rounded-square cartoon body
        val neckL = cx - w * 0.19f
        val neckR = cx + w * 0.19f
        val shoulderTop = h * 0.24f
        val shoulderBot = h * 0.34f
        val bodyL = w * 0.06f
        val bodyR = w * 0.94f
        val bottom = h * 0.95f
        moveTo(neckL, h * 0.09f)
        lineTo(neckL, shoulderTop)
        quadraticTo(neckL, shoulderTop + h * 0.03f, bodyL + w * 0.10f, shoulderTop + h * 0.045f)
        quadraticTo(bodyL, shoulderTop + h * 0.06f, bodyL, shoulderBot)
        lineTo(bodyL, bottom - h * 0.08f)
        quadraticTo(bodyL, bottom, bodyL + w * 0.14f, bottom)
        lineTo(bodyR - w * 0.14f, bottom)
        quadraticTo(bodyR, bottom, bodyR, bottom - h * 0.08f)
        lineTo(bodyR, shoulderBot)
        quadraticTo(bodyR, shoulderTop + h * 0.06f, bodyR - w * 0.10f, shoulderTop + h * 0.045f)
        quadraticTo(neckR, shoulderTop + h * 0.03f, neckR, shoulderTop)
        lineTo(neckR, h * 0.09f)
        close()
      }

      GlassDesign.ROUND_FLASK -> {
        // Flared narrow neck flowing smoothly into a plump spherical cartoon potion belly
        val neckL = cx - w * 0.17f
        val neckR = cx + w * 0.17f
        val neckBot = h * 0.34f
        val bottom = h * 0.95f
        moveTo(neckL, h * 0.14f)
        lineTo(neckL, neckBot)
        cubicTo(
          w * 0.02f, h * 0.42f,
          w * 0.00f, h * 0.84f,
          cx - w * 0.22f, bottom,
        )
        lineTo(cx + w * 0.22f, bottom)
        cubicTo(
          w * 1.00f, h * 0.84f,
          w * 0.98f, h * 0.42f,
          neckR, neckBot,
        )
        lineTo(neckR, h * 0.14f)
        close()
      }

      GlassDesign.MILK_BOTTLE -> {
        // Tall graceful tapered neck bottle with wide curved base
        val neckL = cx - w * 0.18f
        val neckR = cx + w * 0.18f
        val neckBot = h * 0.22f
        val bodyL = w * 0.10f
        val bodyR = w * 0.90f
        val shoulderBot = h * 0.46f
        val bottom = h * 0.95f
        moveTo(neckL, h * 0.08f)
        lineTo(neckL, neckBot)
        cubicTo(neckL, h * 0.31f, bodyL, h * 0.35f, bodyL, shoulderBot)
        lineTo(bodyL, bottom - h * 0.09f)
        quadraticTo(bodyL, bottom, bodyL + w * 0.16f, bottom)
        lineTo(bodyR - w * 0.16f, bottom)
        quadraticTo(bodyR, bottom, bodyR, bottom - h * 0.09f)
        lineTo(bodyR, shoulderBot)
        cubicTo(bodyR, h * 0.35f, neckR, h * 0.31f, neckR, neckBot)
        lineTo(neckR, h * 0.08f)
        close()
      }

      GlassDesign.HONEY_JAR -> {
        // Short chubby wide-mouth jar with puffed rounded shoulders and sturdy curved bottom
        val neckL = cx - w * 0.30f
        val neckR = cx + w * 0.30f
        val collarBot = h * 0.29f
        val bodyL = w * 0.04f
        val bodyR = w * 0.96f
        val bottom = h * 0.95f
        moveTo(neckL, h * 0.19f)
        lineTo(neckL, collarBot)
        cubicTo(bodyL, h * 0.31f, bodyL, h * 0.40f, bodyL, h * 0.48f)
        lineTo(bodyL, bottom - h * 0.12f)
        cubicTo(bodyL, bottom, bodyL + w * 0.18f, bottom, bodyL + w * 0.26f, bottom)
        lineTo(bodyR - w * 0.26f, bottom)
        cubicTo(bodyR - w * 0.18f, bottom, bodyR, bottom, bodyR, bottom - h * 0.12f)
        lineTo(bodyR, h * 0.48f)
        cubicTo(bodyR, h * 0.40f, bodyR, h * 0.31f, neckR, collarBot)
        lineTo(neckR, h * 0.19f)
        close()
      }

      GlassDesign.CRYSTAL_VIAL -> {
        // Tall royal slender vial with faceted shoulders and sleek glowing crystal silhouette
        val neckL = cx - w * 0.17f
        val neckR = cx + w * 0.17f
        val neckBot = h * 0.22f
        val bodyL = w * 0.14f
        val bodyR = w * 0.86f
        val bottom = h * 0.95f
        moveTo(neckL, h * 0.07f)
        lineTo(neckL, neckBot)
        lineTo(bodyL + w * 0.04f, h * 0.29f)
        lineTo(bodyL, h * 0.36f)
        lineTo(bodyL, bottom - h * 0.10f)
        lineTo(bodyL + w * 0.12f, bottom)
        lineTo(bodyR - w * 0.12f, bottom)
        lineTo(bodyR, bottom - h * 0.10f)
        lineTo(bodyR, h * 0.36f)
        lineTo(bodyR - w * 0.04f, h * 0.29f)
        lineTo(neckR, neckBot)
        lineTo(neckR, h * 0.07f)
        close()
      }
    }
  }

@Composable
fun GlassTubeView(
  tube: TubeState,
  design: GlassDesign,
  isSelected: Boolean,
  isPouringSource: Boolean,
  pourTiltDirection: Float,
  pourTranslation: Offset = Offset.Zero,
  modifier: Modifier = Modifier,
  tubeWidth: Dp = 48.dp,
  tubeHeight: Dp = 122.dp,
  interactive: Boolean = true,
  testTag: String? = null,
  onClick: (() -> Unit)? = null,
) {
  val completed = remember(tube) { LevelGenerator.isTubeCompleted(tube) }
  val density = LocalDensity.current
  val liftTargetPx = remember(density) { with(density) { (-18).dp.toPx() } }
  val liftPx by
    animateFloatAsState(
      targetValue = if (isSelected && !isPouringSource) liftTargetPx else 0f,
      animationSpec = spring(stiffness = 720f, dampingRatio = 0.80f),
      label = "tubeLift",
    )
  val scaleAnim by
    animateFloatAsState(
      targetValue = if (isSelected && !isPouringSource) 1.06f else 1f,
      animationSpec = spring(stiffness = 720f, dampingRatio = 0.82f),
      label = "tubeScale",
    )
  val rotationAnim by
    animateFloatAsState(
      targetValue = if (isPouringSource) pourTiltDirection * 48f else 0f,
      animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing),
      label = "tubeTilt",
    )
  val transXAnim by
    animateFloatAsState(
      targetValue = if (isPouringSource) pourTranslation.x else 0f,
      animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing),
      label = "tubeTransX",
    )
  val transYAnim by
    animateFloatAsState(
      targetValue = if (isPouringSource) pourTranslation.y else 0f,
      animationSpec = tween(durationMillis = 125, easing = FastOutSlowInEasing),
      label = "tubeTransY",
    )

  val metrics = remember(design) { metricsFor(design) }
  val activeOutline =
    when {
      isSelected -> SkyAccent
      tube.locked -> GoldAccent
      else -> metrics.borderColor
    }

  val interactionSource = remember { MutableInteractionSource() }
  val clickModifier =
    if (interactive && onClick != null) {
      Modifier.clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
      )
    } else {
      Modifier
    }

  // Uniform bounding size per glass design so Store previews and Gameplay feel cohesive
  val widthBoost =
    when (design) {
      GlassDesign.HONEY_JAR -> 8.dp
      GlassDesign.ROUND_FLASK -> 6.dp
      GlassDesign.SQUARE_BOTTLE -> 4.dp
      GlassDesign.MILK_BOTTLE -> 2.dp
      GlassDesign.CRYSTAL_VIAL -> 2.dp
      GlassDesign.CLASSIC -> 0.dp
    }
  val effectiveWidth = tubeWidth + widthBoost

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .graphicsLayer {
          translationX = transXAnim
          translationY = transYAnim + liftPx
          scaleX = scaleAnim
          scaleY = scaleAnim
          rotationZ = rotationAnim
        }
        .then(clickModifier)
        .padding(horizontal = 1.dp, vertical = 4.dp)
        .width(effectiveWidth)
        .height(tubeHeight + 10.dp),
  ) {
    Spacer(
      modifier =
        Modifier.fillMaxSize().drawWithCache {
          val w = size.width
          val h = size.height
          val cx = w * 0.5f
          val glassPath = buildCartoonGlassPath(design, w, h)
          val highlightPath = buildCartoonHighlightPath(design, w, h)
          val floorTopLeft = Offset(w * 0.14f, h * 0.92f)
          val floorSize = Size(w * 0.72f, h * 0.065f)
          val selectedAura =
            Brush.radialGradient(
              colors = listOf(SkyAccent.copy(alpha = 0.28f), Color.Transparent),
              center = Offset(cx, h * 0.56f),
              radius = w * 0.72f,
            )
          val crystalAura =
            Brush.radialGradient(
              colors = listOf(Color(0xFFC084FC).copy(alpha = 0.28f), Color.Transparent),
              center = Offset(cx, h * 0.56f),
              radius = w * 0.72f,
            )
          val lockedFill =
            Brush.verticalGradient(
              listOf(GoldAccent.copy(alpha = 0.24f), Color(0xFF0F172A).copy(alpha = 0.78f))
            )
          val glassTint = Brush.verticalGradient(listOf(metrics.tintTop, metrics.tintBottom))
          val bottomShine =
            Brush.verticalGradient(
              listOf(Color.Transparent, Color.White.copy(alpha = 0.32f)),
              startY = h * 0.86f,
              endY = h * 0.97f,
            )
          val shadingBand =
            Brush.horizontalGradient(
              listOf(
                Color.White.copy(alpha = 0.24f),
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.12f),
              )
            )
          val contourStroke =
            Stroke(width = 4.2.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
          val rimStroke =
            Stroke(width = if (isSelected) 2.6.dp.toPx() else 2.dp.toPx(), join = StrokeJoin.Round)
          val highlightStroke =
            Stroke(width = (w * 0.065f).coerceIn(2.4f, 5.2f), cap = StrokeCap.Round)
          val dotPos =
            when (design) {
              GlassDesign.ROUND_FLASK -> Offset(w * 0.29f, h * 0.84f)
              else -> Offset(w * 0.24f, h * 0.85f)
            }
          val dotRadius = (w * 0.036f).coerceAtLeast(1.8f)

          onDrawBehind {
            // Subtle glow aura for selected tube or rare Crystal Vial
            if (isSelected || metrics.sparkle) {
              drawCircle(
                brush = if (isSelected) selectedAura else crystalAura,
                radius = w * 0.72f,
                center = Offset(cx, h * 0.56f),
              )
            }

            // Drop shadow floor oval beneath the glass
            drawOval(
              color = Color.Black.copy(alpha = 0.30f),
              topLeft = floorTopLeft,
              size = floorSize,
            )

            // Glass interior tint background
            drawPath(
              path = glassPath,
              brush = if (tube.locked) lockedFill else glassTint,
            )

      // Clipped liquids + cartoon highlights inside exact bottle silhouette
      if (!tube.locked) {
        clipPath(glassPath) {
          val liqTop = h * metrics.liquidTopRatio
          val liqBottom = h * metrics.liquidBottomRatio
          val slotHeight = (liqBottom - liqTop) / GameConstants.CAPACITY

          tube.layers.forEachIndexed { layerIdx, colorCode ->
            val liquidColor =
              GameConstants.LIQUID_COLORS[colorCode % GameConstants.LIQUID_COLORS.size]
            val topY = liqBottom - (layerIdx + 1) * slotHeight
            val bottomOverflow = if (layerIdx == 0) h - liqBottom + 4f else 2f
            drawRect(
              brush =
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      liquidColor.copy(alpha = 0.95f),
                      liquidColor,
                      liquidColor.copy(alpha = 0.78f),
                    )
                ),
              topLeft = Offset(0f, topY),
              size = Size(w, slotHeight + bottomOverflow),
            )

            // Playful bright cartoon meniscus highlight on top liquid surface
            if (layerIdx == tube.layers.lastIndex) {
              drawOval(
                color = Color.White.copy(alpha = 0.48f),
                topLeft = Offset(w * 0.08f, topY - 2.5f),
                size = Size(w * 0.84f, 6.dp.toPx().coerceAtMost(slotHeight * 0.34f)),
              )
            }
          }

          // Glossy thick bottom glass base shine
          drawRect(
            brush = bottomShine,
            topLeft = Offset(0f, h * 0.86f),
            size = Size(w, h * 0.12f),
          )

          // Vertical soft shading band for cartoon rounded depth
          drawRect(
            brush = shadingBand,
            topLeft = Offset.Zero,
            size = size,
          )
        }
      }

      // Outer dark cartoon contour stroke for crisp readability on every theme
      drawPath(
        path = glassPath,
        color = metrics.outlineColor.copy(alpha = 0.65f),
        style = contourStroke,
      )
      // Bright glossy cartoon glass rim stroke
      drawPath(
        path = glassPath,
        color = activeOutline.copy(alpha = 0.95f),
        style = rimStroke,
      )

      // Playful left-side white cartoon specular highlight streak
      if (!tube.locked) {
        drawPath(highlightPath, color = Color.White.copy(alpha = 0.62f), style = highlightStroke)
        drawCircle(color = Color.White.copy(alpha = 0.62f), radius = dotRadius, center = dotPos)
      }

      // Draw cartoon top lip/rim collar tailored per bottle shape
      drawBottleRimAndCap(
        design = design,
        metrics = metrics,
        w = w,
        h = h,
        completed = completed,
        isSelected = isSelected,
      )

      // Gold star sparkles on the most expensive Crystal Vial (10,000 coins)
      if (metrics.sparkle && !tube.locked) {
        drawSparkle(center = Offset(w * 0.86f, h * 0.24f), radius = w * 0.11f, color = GoldAccent)
        drawSparkle(center = Offset(w * 0.14f, h * 0.42f), radius = w * 0.07f, color = Color.White)
      }
          }
        }
    )

    if (tube.locked) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.offset(y = 12.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "Locked glass",
          tint = GoldAccent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = stringResource(R.string.tag_ad),
          color = Color(0xFF111827),
          fontSize = 8.sp,
          fontWeight = FontWeight.Black,
          modifier =
            Modifier.padding(top = 3.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(GoldAccent)
              .padding(horizontal = 5.dp, vertical = 1.dp),
        )
      }
    } else if (completed) {
      Text(
        text = stringResource(R.string.badge_done),
        color = Color(0xFF052E16),
        style = MaterialTheme.typography.labelSmall,
        fontSize = 9.sp,
        fontWeight = FontWeight.Black,
        modifier =
          Modifier.offset(y = 12.dp)
            .rotate(-12f)
            .clip(RoundedCornerShape(999.dp))
            .background(EmeraldAccent.copy(alpha = 0.96f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
      )
    }
  }
}

private fun buildCartoonHighlightPath(design: GlassDesign, w: Float, h: Float): Path =
  when (design) {
    GlassDesign.CLASSIC ->
      Path().apply {
        moveTo(w * 0.24f, h * 0.18f)
        lineTo(w * 0.24f, h * 0.72f)
      }
    GlassDesign.SQUARE_BOTTLE ->
      Path().apply {
        moveTo(w * 0.20f, h * 0.37f)
        lineTo(w * 0.20f, h * 0.79f)
      }
    GlassDesign.ROUND_FLASK ->
      Path().apply {
        moveTo(w * 0.24f, h * 0.48f)
        quadraticTo(w * 0.14f, h * 0.62f, w * 0.22f, h * 0.76f)
      }
    GlassDesign.MILK_BOTTLE ->
      Path().apply {
        moveTo(w * 0.24f, h * 0.48f)
        lineTo(w * 0.24f, h * 0.80f)
      }
    GlassDesign.HONEY_JAR ->
      Path().apply {
        moveTo(w * 0.20f, h * 0.46f)
        lineTo(w * 0.20f, h * 0.77f)
      }
    GlassDesign.CRYSTAL_VIAL ->
      Path().apply {
        moveTo(w * 0.26f, h * 0.38f)
        lineTo(w * 0.26f, h * 0.80f)
      }
  }

private fun DrawScope.drawBottleRimAndCap(
  design: GlassDesign,
  metrics: GlassMetrics,
  w: Float,
  h: Float,
  completed: Boolean,
  isSelected: Boolean,
) {
  val cx = w * 0.5f
  val rimY =
    when (design) {
      GlassDesign.CLASSIC -> h * 0.065f
      GlassDesign.SQUARE_BOTTLE -> h * 0.07f
      GlassDesign.ROUND_FLASK -> h * 0.12f
      GlassDesign.MILK_BOTTLE -> h * 0.065f
      GlassDesign.HONEY_JAR -> h * 0.165f
      GlassDesign.CRYSTAL_VIAL -> h * 0.055f
    }
  val rimW = w * metrics.rimWidthRatio
  val rimH = (h * 0.065f).coerceIn(5.dp.toPx(), 10.dp.toPx())
  val rimLeft = cx - rimW / 2f

  // Optional gold cork cap when glass is sorted complete
  if (completed) {
    val capW = rimW * 0.66f
    val capH = (h * 0.068f).coerceAtLeast(6.dp.toPx())
    drawRoundRect(
      brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))),
      topLeft = Offset(cx - capW / 2f, rimY - capH + 2f),
      size = Size(capW, capH),
      cornerRadius = CornerRadius(capH * 0.35f, capH * 0.35f),
    )
    drawRoundRect(
      color = Color(0xFF78350F),
      topLeft = Offset(cx - capW / 2f, rimY - capH + 2f),
      size = Size(capW, capH),
      cornerRadius = CornerRadius(capH * 0.35f, capH * 0.35f),
      style = Stroke(width = 1.4.dp.toPx()),
    )
  }

  // Secondary ring collar on Honey Jar & Crystal Vial for rich cartoon silhouette
  if (design == GlassDesign.HONEY_JAR || design == GlassDesign.CRYSTAL_VIAL) {
    val collarW = rimW * 0.90f
    val collarH = rimH * 0.65f
    drawRoundRect(
      brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.7f), metrics.rimHighlight, Color.White)),
      topLeft = Offset(cx - collarW / 2f, rimY + rimH * 0.85f),
      size = Size(collarW, collarH),
      cornerRadius = CornerRadius(collarH, collarH),
    )
  }

  // Main glossy rim lip
  val rimFill =
    if (design == GlassDesign.CRYSTAL_VIAL) {
      Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFFFFFFF), Color(0xFFF59E0B)))
    } else {
      Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White, metrics.rimHighlight))
    }
  drawRoundRect(
    brush = rimFill,
    topLeft = Offset(rimLeft, rimY),
    size = Size(rimW, rimH),
    cornerRadius = CornerRadius(rimH, rimH),
  )
  drawRoundRect(
    color = if (isSelected) SkyAccent else metrics.outlineColor.copy(alpha = 0.6f),
    topLeft = Offset(rimLeft, rimY),
    size = Size(rimW, rimH),
    cornerRadius = CornerRadius(rimH, rimH),
    style = Stroke(width = 1.5.dp.toPx()),
  )
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
  val path =
    Path().apply {
      moveTo(center.x, center.y - radius)
      quadraticTo(center.x, center.y, center.x + radius, center.y)
      quadraticTo(center.x, center.y, center.x, center.y + radius)
      quadraticTo(center.x, center.y, center.x - radius, center.y)
      quadraticTo(center.x, center.y, center.x, center.y - radius)
      close()
    }
  drawPath(path, color = color)
}
