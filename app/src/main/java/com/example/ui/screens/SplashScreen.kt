package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GlassDesign
import com.example.game.TubeState
import com.example.ui.components.GlassTubeView
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SplashBgBottom
import com.example.ui.theme.SplashBgMid
import com.example.ui.theme.SplashBgTop
import com.example.ui.theme.TextMuted

@Composable
fun SplashScreen(progress: Float) {
  val infiniteTransition = rememberInfiniteTransition(label = "splashFloat")
  val floatY by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = -8f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "floatY",
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(SplashBgTop, SplashBgMid, SplashBgBottom),
            radius = 1400f,
          )
        )
        .safeDrawingPadding()
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.offset(y = floatY.dp),
      ) {
        GlassTubeView(
          tube = TubeState(listOf(0, 3, 2, 1)),
          design = GlassDesign.CLASSIC,
          isSelected = false,
          isPouringSource = false,
          pourTiltDirection = 0f,
          interactive = false,
          modifier = Modifier.scale(0.8f),
        )
        GlassTubeView(
          tube = TubeState(listOf(4, 7, 1, 2)),
          design = GlassDesign.CLASSIC,
          isSelected = false,
          isPouringSource = false,
          pourTiltDirection = 0f,
          interactive = false,
          modifier = Modifier.scale(0.92f),
        )
        GlassTubeView(
          tube = TubeState(listOf(5, 3, 9, 7)),
          design = GlassDesign.CLASSIC,
          isSelected = false,
          isPouringSource = false,
          pourTiltDirection = 0f,
          interactive = false,
          modifier = Modifier.scale(0.8f),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.displayLarge,
        fontSize = 34.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
        letterSpacing = 1.5.sp,
      )

      Spacer(modifier = Modifier.height(16.dp))

      // 5-second splash progress bar
      Box(
        modifier =
          Modifier.width(200.dp)
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.14f))
      ) {
        Box(
          modifier =
            Modifier.fillMaxHeight()
              .fillMaxWidth(progress.coerceIn(0f, 1f))
              .clip(RoundedCornerShape(999.dp))
              .background(
                Brush.horizontalGradient(listOf(EmeraldAccent, SkyAccent, GoldAccent))
              )
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Explicit English "Loading..." label below the 5-second splash bar
      Text(
        text = stringResource(R.string.splash_loading),
        style = MaterialTheme.typography.bodyMedium,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = TextMuted,
        modifier = Modifier.testTag("splash_loading_text"),
      )
    }
  }
}
