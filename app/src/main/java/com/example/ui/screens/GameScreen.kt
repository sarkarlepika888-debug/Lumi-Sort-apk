package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.GameConstants
import com.example.game.GameUiState
import com.example.ui.components.CoinPill
import com.example.ui.components.GlassTubeView
import com.example.ui.components.HudIconButton
import com.example.ui.components.WatchAd100CoinsPill
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.SkyAccent
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun GameScreen(
  uiState: GameUiState,
  onHome: () -> Unit,
  onLevels: () -> Unit,
  onRestart: () -> Unit,
  onToggleSound: () -> Unit,
  onOpenCoins: () -> Unit,
  onWatchAd100Coins: () -> Unit,
  onTubeTap: (Int) -> Unit,
  onUndo: () -> Unit,
  onHint: () -> Unit,
  onAddGlass: () -> Unit,
  onSkipLevel: () -> Unit,
) {
  BackHandler(onBack = onHome)

  val progress = uiState.progress
  val tubes = uiState.tubes
  var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
  val tubeBoundsInBoard = remember { mutableStateMapOf<Int, Rect>() }
  val density = LocalDensity.current

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
  ) {
    // Top HUD
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
      modifier =
        Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HudIconButton(
          icon = Icons.Filled.Home,
          contentDescription = "Home",
          onClick = onHome,
          testTag = "game_home_button",
        )
        HudIconButton(
          icon = Icons.AutoMirrored.Filled.FormatListBulleted,
          contentDescription = "Levels",
          onClick = onLevels,
          testTag = "game_levels_button",
        )
        HudIconButton(
          icon = Icons.Filled.Refresh,
          contentDescription = "Restart level",
          onClick = onRestart,
          testTag = "game_restart_button",
        )
        HudIconButton(
          icon =
            if (progress.soundOn) Icons.AutoMirrored.Filled.VolumeUp
            else Icons.AutoMirrored.Filled.VolumeOff,
          contentDescription = "Toggle sound",
          onClick = onToggleSound,
          testTag = "game_sound_button",
        )
      }
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CoinPill(coins = progress.coins, onClick = onOpenCoins)
        WatchAd100CoinsPill(onClick = onWatchAd100Coins)
      }
    }

    // Level Pill (with Admin Test badge when previewing via Admin Level Manage)
    val isAdminTest = uiState.isAdminTestMode
    Box(
      modifier =
        Modifier.testTag(if (isAdminTest) "admin_test_level_pill" else "game_level_pill")
          .clip(RoundedCornerShape(999.dp))
          .background(
            if (isAdminTest) Color(0xFFD97706).copy(alpha = 0.28f)
            else Color.White.copy(alpha = 0.12f)
          )
          .border(
            1.dp,
            if (isAdminTest) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.25f),
            RoundedCornerShape(999.dp),
          )
          .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
      Text(
        text =
          if (isAdminTest) "ADMIN TEST • LV ${progress.currentLevel}"
          else stringResource(R.string.level_label, progress.currentLevel),
        style = MaterialTheme.typography.labelMedium,
        fontSize = 14.sp,
        fontWeight = FontWeight.Black,
        color = if (isAdminTest) Color(0xFFFDE68A) else Color.White,
        letterSpacing = 0.8.sp,
      )
    }

    // Board Area
    BoxWithConstraints(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .padding(horizontal = 10.dp)
          .onGloballyPositioned { coords ->
            val nextOrigin = coords.positionInRoot()
            if (kotlin.math.abs(nextOrigin.x - boardOriginInRoot.x) > 0.5f ||
                kotlin.math.abs(nextOrigin.y - boardOriginInRoot.y) > 0.5f) {
              boardOriginInRoot = nextOrigin
            }
          },
    ) {
      val maxPerRow = if (tubes.size <= 5) tubes.size else ceil(tubes.size / 2.0).toInt()
      val availablePerTube =
        ((maxWidth - 24.dp - (12.dp * (maxPerRow - 1).coerceAtLeast(0))) /
            maxPerRow.coerceAtLeast(1))
          .coerceIn(34.dp, 54.dp)
      val tubeHeight = (availablePerTube * 2.55f).coerceIn(92.dp, 134.dp)

      val mid = if (tubes.size <= 4) tubes.size else ceil(tubes.size / 2.0).toInt()
      val topRow = tubes.take(mid)
      val bottomRow = tubes.drop(mid)

      fun computePourTransform(globalIdx: Int): Pair<Float, Offset> {
        val pourState = uiState.pourAnimation ?: return 0f to Offset.Zero
        if (pourState.fromIdx != globalIdx) return 0f to Offset.Zero
        val srcRect = tubeBoundsInBoard[pourState.fromIdx]
        val dstRect = tubeBoundsInBoard[pourState.toIdx]
        if (srcRect == null || dstRect == null) return 0f to Offset.Zero
        val pourFromLeft = srcRect.center.x <= dstRect.center.x
        val tiltDir = if (pourFromLeft) 1f else -1f
        val targetCenterX =
          if (pourFromLeft) dstRect.center.x - srcRect.width * 0.65f
          else dstRect.center.x + srcRect.width * 0.65f
        val targetCenterY = dstRect.top - srcRect.height * 0.12f
        return tiltDir to Offset(targetCenterX - srcRect.center.x, targetCenterY - srcRect.center.y)
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (topRow.isNotEmpty()) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            topRow.forEachIndexed { localIdx, tube ->
              val globalIdx = localIdx
              val pourState = uiState.pourAnimation
              val isPourSource = pourState?.fromIdx == globalIdx
              val (tiltDir, pourOffset) = computePourTransform(globalIdx)

              GlassTubeView(
                tube = tube,
                design = progress.activeShape,
                isSelected = uiState.selectedTubeIdx == globalIdx,
                isPouringSource = isPourSource,
                pourTiltDirection = tiltDir,
                pourTranslation = pourOffset,
                tubeWidth = availablePerTube,
                tubeHeight = tubeHeight,
                testTag = "tube_$globalIdx",
                onClick = { onTubeTap(globalIdx) },
                modifier =
                  Modifier.zIndex(
                      if (isPourSource) 20f
                      else if (uiState.selectedTubeIdx == globalIdx) 10f else 1f
                    )
                    .onGloballyPositioned { coords ->
                      // Only capture stationary bounds when actually changed so pour stays butter-smooth
                      if (!isPourSource) {
                        val rootRect = coords.boundsInRoot()
                        val nextRect =
                          Rect(
                            left = rootRect.left - boardOriginInRoot.x,
                            top = rootRect.top - boardOriginInRoot.y,
                            right = rootRect.right - boardOriginInRoot.x,
                            bottom = rootRect.bottom - boardOriginInRoot.y,
                          )
                        val prev = tubeBoundsInBoard[globalIdx]
                        if (prev == null ||
                            kotlin.math.abs(prev.left - nextRect.left) > 0.5f ||
                            kotlin.math.abs(prev.top - nextRect.top) > 0.5f ||
                            kotlin.math.abs(prev.width - nextRect.width) > 0.5f ||
                            kotlin.math.abs(prev.height - nextRect.height) > 0.5f) {
                          tubeBoundsInBoard[globalIdx] = nextRect
                        }
                      }
                    },
              )
            }
          }
        }

        if (bottomRow.isNotEmpty()) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            bottomRow.forEachIndexed { localIdx, tube ->
              val globalIdx = mid + localIdx
              val pourState = uiState.pourAnimation
              val isPourSource = pourState?.fromIdx == globalIdx
              val (tiltDir, pourOffset) = computePourTransform(globalIdx)

              GlassTubeView(
                tube = tube,
                design = progress.activeShape,
                isSelected = uiState.selectedTubeIdx == globalIdx,
                isPouringSource = isPourSource,
                pourTiltDirection = tiltDir,
                pourTranslation = pourOffset,
                tubeWidth = availablePerTube,
                tubeHeight = tubeHeight,
                testTag = "tube_$globalIdx",
                onClick = { onTubeTap(globalIdx) },
                modifier =
                  Modifier.zIndex(
                      if (isPourSource) 20f
                      else if (uiState.selectedTubeIdx == globalIdx) 10f else 1f
                    )
                    .onGloballyPositioned { coords ->
                      if (!isPourSource) {
                        val rootRect = coords.boundsInRoot()
                        val nextRect =
                          Rect(
                            left = rootRect.left - boardOriginInRoot.x,
                            top = rootRect.top - boardOriginInRoot.y,
                            right = rootRect.right - boardOriginInRoot.x,
                            bottom = rootRect.bottom - boardOriginInRoot.y,
                          )
                        val prev = tubeBoundsInBoard[globalIdx]
                        if (prev == null ||
                            kotlin.math.abs(prev.left - nextRect.left) > 0.5f ||
                            kotlin.math.abs(prev.top - nextRect.top) > 0.5f ||
                            kotlin.math.abs(prev.width - nextRect.width) > 0.5f ||
                            kotlin.math.abs(prev.height - nextRect.height) > 0.5f) {
                          tubeBoundsInBoard[globalIdx] = nextRect
                        }
                      }
                    },
              )
            }
          }
        }
      }

      // Centered pouring liquid stream from tilted mouth into destination glass
      val pourAnim = uiState.pourAnimation
      if (pourAnim != null && pourAnim.showStream) {
        val dstRect = tubeBoundsInBoard[pourAnim.toIdx]
        val dstTube = tubes.getOrNull(pourAnim.toIdx)
        if (dstRect != null && dstTube != null) {
          val streamWidthDp = 7.dp
          val streamWidthPx = with(density) { streamWidthDp.toPx() }
          val fillFraction =
            (dstTube.layers.size.toFloat() / GameConstants.CAPACITY.toFloat()).coerceIn(0f, 0.9f)
          val rimOffsetPx = with(density) { 10.dp.toPx() }
          val bottomStopPx =
            dstRect.top + rimOffsetPx + (dstRect.height - rimOffsetPx) * (1f - fillFraction * 0.85f)
          val startTopPx = dstRect.top - with(density) { 10.dp.toPx() }
          val streamHeightDp = with(density) { (bottomStopPx - startTopPx).coerceAtLeast(24f).toDp() }
          val streamX = (dstRect.center.x - streamWidthPx / 2f).roundToInt()
          val streamY = startTopPx.roundToInt()

          Box(
            modifier =
              Modifier.align(Alignment.TopStart)
                .zIndex(15f)
                .offset { IntOffset(streamX, streamY) }
                .width(streamWidthDp)
                .height(streamHeightDp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                  Brush.verticalGradient(
                    listOf(
                      pourAnim.liquidColor,
                      pourAnim.liquidColor.copy(alpha = 0.9f),
                      pourAnim.liquidColor.copy(alpha = 0.65f),
                    )
                  )
                )
          )
        }
      }

      // Level 1 Tutorial Hand Guide — centered directly on the target glass with tap ripple
      val tutIdx = uiState.tutorialTargetIdx
      androidx.compose.animation.AnimatedVisibility(
        visible = tutIdx != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopStart).zIndex(30f),
      ) {
        if (tutIdx != null) {
          val tutRect = tubeBoundsInBoard[tutIdx]
          if (tutRect != null) {
            val infinite = rememberInfiniteTransition(label = "tutTapPulse")
            val tapProgress by
              infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                  infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                  ),
                label = "tapRipple",
              )
            val fingerBob by
              infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                  infiniteRepeatable(
                    animation = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                  ),
                label = "fingerTap",
              )

            val rippleSizePx = with(density) { 46.dp.toPx() }
            val tapCenterX = tutRect.center.x
            val tapCenterY = tutRect.center.y + with(density) { 8.dp.toPx() }
            val rippleOffsetX = (tapCenterX - rippleSizePx / 2f).roundToInt()
            val rippleOffsetY = (tapCenterY - rippleSizePx / 2f).roundToInt()

            // Glowing tap ripple right inside the target glass
            Canvas(
              modifier =
                Modifier.offset { IntOffset(rippleOffsetX, rippleOffsetY) }.size(46.dp)
            ) {
              val radius = (size.minDimension / 2f) * (0.32f + 0.68f * tapProgress)
              val alpha = (1f - tapProgress) * 0.85f
              drawCircle(
                color = GoldAccent.copy(alpha = alpha),
                radius = radius,
                style = Stroke(width = 3.dp.toPx()),
              )
              drawCircle(
                color = Color.White.copy(alpha = alpha * 0.45f),
                radius = radius * 0.55f,
              )
            }

            // Finger tapping straight onto the glass
            val handOffsetX = (tapCenterX - with(density) { 10.dp.toPx() }).roundToInt()
            val handOffsetY = (tapCenterY - with(density) { 4.dp.toPx() }).roundToInt()
            val tapScale = 1f - 0.14f * fingerBob
            val pressDownPx = with(density) { (fingerBob * 5f).dp.toPx() }

            Icon(
              imageVector = Icons.Filled.TouchApp,
              contentDescription = "Tap this glass",
              tint = Color(0xFFFFFBEB),
              modifier =
                Modifier.offset { IntOffset(handOffsetX, handOffsetY) }
                  .graphicsLayer {
                    translationY = pressDownPx
                    scaleX = tapScale
                    scaleY = tapScale
                  }
                  .size(40.dp),
            )
          }
        }
      }
    }

    // Bottom Tool Dock
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 560.dp)
          .padding(horizontal = 14.dp, vertical = 12.dp)
          .clip(RoundedCornerShape(22.dp))
          .background(Color.White.copy(alpha = 0.08f))
          .border(1.dp, PanelBorder, RoundedCornerShape(22.dp))
          .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
      ToolDockButton(
        icon = Icons.AutoMirrored.Filled.Undo,
        label = stringResource(R.string.tool_undo),
        badgeText = progress.undos.toString(),
        isAdBadge = false,
        testTag = "tool_undo_button",
        onClick = onUndo,
        modifier = Modifier.weight(1f),
      )
      if (progress.adminConfig.hintsEnabled) {
        ToolDockButton(
          icon = Icons.Filled.Lightbulb,
          label = stringResource(R.string.tool_hint),
          badgeText = progress.hints.toString(),
          isAdBadge = false,
          testTag = "tool_hint_button",
          onClick = onHint,
          modifier = Modifier.weight(1f),
        )
      }
      if (progress.adminConfig.extraGlassEnabled) {
        ToolDockButton(
          icon = Icons.Filled.AddCircleOutline,
          label = stringResource(R.string.tool_add_glass),
          badgeText =
            if (progress.extraGlasses > 0) progress.extraGlasses.toString()
            else stringResource(R.string.tag_ad),
          isAdBadge = progress.extraGlasses <= 0,
          testTag = "tool_add_glass_button",
          onClick = onAddGlass,
          modifier = Modifier.weight(1f),
        )
      }
      if (progress.adminConfig.skipLevelEnabled) {
        ToolDockButton(
          icon = Icons.Filled.SkipNext,
          label = stringResource(R.string.tool_skip),
          badgeText = stringResource(R.string.tag_ad),
          isAdBadge = true,
          testTag = "tool_skip_button",
          onClick = onSkipLevel,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun ToolDockButton(
  icon: ImageVector,
  label: String,
  badgeText: String,
  isAdBadge: Boolean,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.padding(top = 4.dp)) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
      modifier =
        Modifier.testTag(testTag)
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.verticalGradient(
              listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.03f))
            )
          )
          .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
          .clickable(onClick = onClick)
          .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
      )
    }

    Text(
      text = badgeText,
      color = if (isAdBadge) Color(0xFF111827) else Color.White,
      fontSize = 9.sp,
      fontWeight = FontWeight.Black,
      modifier =
        Modifier.align(Alignment.TopEnd)
          .offset(x = (-4).dp, y = (-6).dp)
          .clip(RoundedCornerShape(999.dp))
          .background(if (isAdBadge) GoldAccent else SkyAccent)
          .padding(horizontal = 6.dp, vertical = 1.dp),
    )
  }
}
