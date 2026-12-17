package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

@Composable
fun GlassTubeView(
  tube: TubeState,
  design: GlassDesign,
  isSelected: Boolean,
  isPouringSource: Boolean,
  pourTiltDirection: Float,
  pourTranslation: Offset = Offset.Zero,
  modifier: Modifier = Modifier,
  tubeWidth: Dp = 46.dp,
  tubeHeight: Dp = 122.dp,
  interactive: Boolean = true,
  testTag: String? = null,
  onClick: (() -> Unit)? = null,
) {
  val completed = LevelGenerator.isTubeCompleted(tube)
  val liftOffset by
    animateDpAsState(
      targetValue = if (isSelected && !isPouringSource) (-18).dp else 0.dp,
      animationSpec = spring(stiffness = 780f, dampingRatio = 0.78f),
      label = "tubeLift",
    )
  val scaleAnim by
    animateFloatAsState(
      targetValue = if (isSelected && !isPouringSource) 1.07f else 1f,
      animationSpec = spring(stiffness = 780f),
      label = "tubeScale",
    )
  val rotationAnim by
    animateFloatAsState(
      targetValue = if (isPouringSource) pourTiltDirection * 48f else 0f,
      animationSpec = tween(durationMillis = 115),
      label = "tubeTilt",
    )
  val transXAnim by
    animateFloatAsState(
      targetValue = if (isPouringSource) pourTranslation.x else 0f,
      animationSpec = tween(durationMillis = 115),
      label = "tubeTransX",
    )
  val transYAnim by
    animateFloatAsState(
      targetValue = if (isPouringSource) pourTranslation.y else 0f,
      animationSpec = tween(durationMillis = 115),
      label = "tubeTransY",
    )

  val (effectiveWidth, borderColor, bodyShape) =
    when (design) {
      GlassDesign.CLASSIC ->
        Triple(
          tubeWidth,
          Color.White.copy(alpha = 0.55f),
          RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
        )
      GlassDesign.BOTTLE ->
        Triple(
          tubeWidth + 2.dp,
          Color(0xFFBAE6FD).copy(alpha = 0.78f),
          RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        )
      GlassDesign.LEVEL ->
        Triple(
          tubeWidth + 4.dp,
          Color(0xFFA7F3D0).copy(alpha = 0.78f),
          RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp),
        )
      GlassDesign.FLASK ->
        Triple(
          tubeWidth + 6.dp,
          Color(0xFFF472B6).copy(alpha = 0.78f),
          RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
        )
      GlassDesign.DIAMOND ->
        Triple(
          tubeWidth + 4.dp,
          GoldAccent.copy(alpha = 0.85f),
          RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
        )
      GlassDesign.PRISM ->
        Triple(
          tubeWidth + 4.dp,
          Color(0xFF67E8F9).copy(alpha = 0.88f),
          RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
        )
      GlassDesign.BEAKER ->
        Triple(
          tubeWidth + 7.dp,
          Color(0xFF38BDF8).copy(alpha = 0.85f),
          RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
        )
      GlassDesign.GOBLET ->
        Triple(
          tubeWidth + 6.dp,
          Color(0xFFFDE047).copy(alpha = 0.90f),
          RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp),
        )
    }

  val activeBorderColor =
    when {
      isSelected -> SkyAccent
      tube.locked -> GoldAccent.copy(alpha = 0.8f)
      else -> borderColor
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

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .offset(y = liftOffset)
        .graphicsLayer {
          translationX = transXAnim
          translationY = transYAnim
          rotationZ = rotationAnim
        }
        .scale(scaleAnim)
        .then(clickModifier)
        .padding(horizontal = 2.dp, vertical = 4.dp),
  ) {
    // Cork cap when tube is completed
    Box(modifier = Modifier.height(8.dp), contentAlignment = Alignment.BottomCenter) {
      if (completed) {
        Box(
          modifier =
            Modifier.width(effectiveWidth * 0.76f)
              .height(8.dp)
              .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
              .background(Brush.verticalGradient(listOf(GoldAccent, Color(0xFFB45309))))
        )
      }
    }

    // 3D Glass Rim
    Box(
      modifier =
        Modifier.width(effectiveWidth + 6.dp)
          .height(6.dp)
          .shadow(4.dp, RoundedCornerShape(999.dp))
          .clip(RoundedCornerShape(999.dp))
          .background(
            Brush.horizontalGradient(
              listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.92f),
                Color.White.copy(alpha = 0.35f),
              )
            )
          )
    )

    // Tube Body
    Box(
      modifier =
        Modifier.offset(y = (-1).dp)
          .width(effectiveWidth)
          .height(tubeHeight)
          .shadow(
            elevation = if (isSelected) 16.dp else 10.dp,
            shape = bodyShape,
            ambientColor = if (isSelected) SkyAccent else Color.Black,
            spotColor = if (isSelected) SkyAccent else Color.Black,
          )
          .clip(bodyShape)
          .background(
            if (tube.locked) {
              Brush.verticalGradient(
                listOf(GoldAccent.copy(alpha = 0.16f), Color(0xFF0F172A).copy(alpha = 0.75f))
              )
            } else {
              Brush.horizontalGradient(
                listOf(
                  Color.White.copy(alpha = 0.22f),
                  Color.White.copy(alpha = 0.05f),
                  Color.Black.copy(alpha = 0.26f),
                  Color.White.copy(alpha = 0.14f),
                )
              )
            }
          )
          .border(width = if (isSelected) 2.5.dp else 2.dp, color = activeBorderColor, shape = bodyShape)
    ) {
      if (tube.locked) {
        Column(
          modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A).copy(alpha = 0.48f)),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Locked glass",
            tint = GoldAccent,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.tag_ad),
            color = Color(0xFF111827),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            modifier =
              Modifier.padding(top = 4.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(GoldAccent)
                .padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
      } else {
        // Liquid Layers + Specular 3D Glass Highlight
        Canvas(modifier = Modifier.fillMaxSize()) {
          val slotHeight = size.height / GameConstants.CAPACITY
          tube.layers.forEachIndexed { layerIdx, colorCode ->
            val liquidColor =
              GameConstants.LIQUID_COLORS[colorCode % GameConstants.LIQUID_COLORS.size]
            val topY = size.height - (layerIdx + 1) * slotHeight
            drawRect(
              brush =
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      liquidColor,
                      liquidColor.copy(alpha = 0.88f),
                      liquidColor.copy(alpha = 0.72f),
                    )
                ),
              topLeft = Offset(0f, topY),
              size = Size(size.width, slotHeight + 1f),
            )

            // Meniscus highlight on the top layer
            if (layerIdx == tube.layers.lastIndex) {
              drawOval(
                brush =
                  Brush.horizontalGradient(
                    listOf(
                      Color.White.copy(alpha = 0.2f),
                      Color.White.copy(alpha = 0.75f),
                      Color.White.copy(alpha = 0.2f),
                    )
                  ),
                topLeft = Offset(2f, topY),
                size = Size(size.width - 4f, 6.dp.toPx()),
              )
            }
          }

          // Vertical glass reflection sheen (clipped cleanly by Box clip(bodyShape))
          drawRect(
            brush =
              Brush.horizontalGradient(
                listOf(
                  Color.White.copy(alpha = 0.30f),
                  Color.White.copy(alpha = 0.05f),
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.26f),
                  Color.White.copy(alpha = 0.14f),
                )
              ),
            topLeft = Offset.Zero,
            size = size,
          )
        }

        if (completed) {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(R.string.badge_done),
              color = Color(0xFF052E16),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Black,
              modifier =
                Modifier.rotate(-12f)
                  .clip(RoundedCornerShape(999.dp))
                  .background(EmeraldAccent.copy(alpha = 0.96f))
                  .padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  }
}
