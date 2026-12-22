package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SplashBgBottom
import com.example.ui.theme.SplashBgMid
import com.example.ui.theme.SplashBgTop
import com.example.ui.theme.TextMuted

@Composable
fun SplashScreen(
  showLogoPhase: Boolean,
  progress: Float,
) {
  var revealed by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { revealed = true }

  val logoScale by
    animateFloatAsState(
      targetValue = if (revealed) 1f else 0.78f,
      animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
      label = "logoScale",
    )
  val logoAlpha by
    animateFloatAsState(
      targetValue = if (revealed) 1f else 0f,
      animationSpec = tween(durationMillis = 420),
      label = "logoAlpha",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "splashPulse")
  val floatY by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = -10f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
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
            radius = 1500f,
          )
        )
        .safeDrawingPadding()
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Crossfade(
      targetState = showLogoPhase,
      animationSpec = tween(durationMillis = 360),
      label = "splashPhaseCrossfade",
    ) { isLogoOnly ->
      if (isLogoOnly) {
        // Phase 1: Display real app logo clearly for ~2.4 seconds before loading screen
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier =
            Modifier.fillMaxSize()
              .graphicsLayer {
                scaleX = logoScale
                scaleY = logoScale
                alpha = logoAlpha
              },
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(164.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(
                  Brush.verticalGradient(
                    listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                  )
                )
                .border(
                  width = 2.dp,
                  brush = Brush.linearGradient(listOf(SkyAccent, GoldAccent, EmeraldAccent)),
                  shape = RoundedCornerShape(36.dp),
                )
                .padding(10.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_lumisort_foreground),
              contentDescription = stringResource(R.string.app_name),
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
            )
          }
          Spacer(modifier = Modifier.height(18.dp))
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            fontSize = 36.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            letterSpacing = 1.6.sp,
            modifier = Modifier.testTag("splash_logo_title"),
          )
        }
      } else {
        // Phase 2: Loading bar screen with real app logo before opening Home
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.fillMaxSize(),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(126.dp)
                .graphicsLayer { translationY = floatY }
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF0F172A))
                .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                .padding(8.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_lumisort_foreground),
              contentDescription = stringResource(R.string.app_name),
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)),
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            letterSpacing = 1.4.sp,
          )

          Spacer(modifier = Modifier.height(18.dp))

          Box(
            modifier =
              Modifier.width(216.dp)
                .height(8.dp)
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
  }
}
