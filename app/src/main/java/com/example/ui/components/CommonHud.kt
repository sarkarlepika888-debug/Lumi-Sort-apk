package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.TextPrimary

@Composable
fun StylishCoinIcon(size: Dp = 24.dp, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val r = minOf(w, h) / 2f
    val center = Offset(w / 2f, h / 2f)

    // Warm outer gold rim shadow
    drawCircle(
      color = Color(0xFFB45309),
      radius = r * 0.98f,
      center = center,
    )

    // Vibrant golden coin face
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0xFFFDE047), Color(0xFFFBBF24), Color(0xFFF59E0B)),
          center = Offset(center.x - r * 0.22f, center.y - r * 0.22f),
          radius = r * 1.1f,
        ),
      radius = r * 0.90f,
      center = center,
    )

    // Subtle inner bevel ring
    drawCircle(
      color = Color(0xFFD97706).copy(alpha = 0.55f),
      radius = r * 0.87f,
      center = center,
      style = Stroke(width = (r * 0.08f).coerceAtLeast(1f)),
    )

    // Tilted test tube + liquid + rising bubbles (matching user's coin screenshot)
    val inkColor = Color(0xFF92400E)
    val strokeW = (r * 0.11f).coerceAtLeast(1.3f)

    rotate(degrees = 42f, pivot = center) {
      val tubeW = r * 0.44f
      val tubeH = r * 1.02f
      val left = center.x - tubeW / 2f
      val top = center.y - tubeH / 2f + r * 0.04f

      // Liquid fill inside bottom half of tilted tube
      val liqPath =
        Path().apply {
          val liqTop = top + tubeH * 0.46f
          val radius = tubeW / 2f
          moveTo(left + strokeW * 0.35f, liqTop)
          lineTo(left + tubeW - strokeW * 0.35f, liqTop)
          lineTo(left + tubeW - strokeW * 0.35f, top + tubeH - radius)
          arcTo(
            rect =
              androidx.compose.ui.geometry.Rect(
                left + strokeW * 0.35f,
                top + tubeH - tubeW,
                left + tubeW - strokeW * 0.35f,
                top + tubeH,
              ),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
          )
          close()
        }
      drawPath(liqPath, color = inkColor.copy(alpha = 0.38f))

      // Test tube body outline
      drawRoundRect(
        color = inkColor,
        topLeft = Offset(left, top),
        size = Size(tubeW, tubeH),
        cornerRadius = CornerRadius(tubeW / 2f, tubeW / 2f),
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      // Flared top rim
      drawLine(
        color = inkColor,
        start = Offset(left - tubeW * 0.22f, top),
        end = Offset(left + tubeW * 1.22f, top),
        strokeWidth = strokeW * 1.1f,
        cap = StrokeCap.Round,
      )

      // Three tiny rising bubbles above rim
      val dotR = (r * 0.058f).coerceAtLeast(0.9f)
      drawCircle(color = inkColor, radius = dotR, center = Offset(center.x - r * 0.10f, top - r * 0.16f))
      drawCircle(color = inkColor, radius = dotR * 0.85f, center = Offset(center.x + r * 0.12f, top - r * 0.22f))
      drawCircle(color = inkColor, radius = dotR * 0.72f, center = Offset(center.x + r * 0.01f, top - r * 0.32f))
    }
  }
}

@Composable
fun CoinPill(coins: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier =
      modifier
        .testTag("coin_pill_button")
        .heightIn(min = 48.dp)
        .shadow(8.dp, RoundedCornerShape(999.dp), ambientColor = Color.Black, spotColor = Color.Black)
        .clip(RoundedCornerShape(999.dp))
        .background(Color(0xFF131A26))
        .border(1.5.dp, Color(0xFF475569).copy(alpha = 0.75f), RoundedCornerShape(999.dp))
        .clickable(onClick = onClick)
        .padding(start = 10.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
  ) {
    StylishCoinIcon(size = 26.dp)
    Text(
      text = coins.toString(),
      color = Color.White,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Black,
    )
  }
}

@Composable
fun AdTvIcon(tint: Color = Color(0xFF2B1C06), modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(28.dp)) {
    val w = size.width
    val h = size.height
    val stroke = (w * 0.08f).coerceAtLeast(1.8f)

    // Antennas
    drawLine(
      color = tint,
      start = Offset(w * 0.38f, h * 0.14f),
      end = Offset(w * 0.50f, h * 0.30f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = tint,
      start = Offset(w * 0.66f, h * 0.12f),
      end = Offset(w * 0.50f, h * 0.30f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )

    // Outer TV frame
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.10f, h * 0.30f),
      size = Size(w * 0.80f, h * 0.56f),
      cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
      style = Stroke(width = stroke),
    )

    // Inner screen box
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.18f, h * 0.38f),
      size = Size(w * 0.50f, h * 0.40f),
      cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
      style = Stroke(width = stroke * 0.75f),
    )

    // Right side knobs
    drawCircle(color = tint, radius = stroke * 0.75f, center = Offset(w * 0.78f, h * 0.46f))
    drawCircle(color = tint, radius = stroke * 0.75f, center = Offset(w * 0.78f, h * 0.60f))
    drawCircle(color = tint, radius = stroke * 0.75f, center = Offset(w * 0.78f, h * 0.72f))

    // Play triangle inside TV screen
    val tri =
      Path().apply {
        moveTo(w * 0.37f, h * 0.47f)
        lineTo(w * 0.53f, h * 0.58f)
        lineTo(w * 0.37f, h * 0.69f)
        close()
      }
    drawPath(tri, color = tint)
  }
}

@Composable
fun WatchAd100CoinsPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .testTag("game_watch_ad_100_button")
        .shadow(10.dp, RoundedCornerShape(999.dp))
        .clip(RoundedCornerShape(999.dp))
        .background(Color(0xFF6B4411))
        .border(1.5.dp, Color(0xFFFDE68A).copy(alpha = 0.55f), RoundedCornerShape(999.dp))
        .padding(bottom = 4.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFFD6A85E), Color(0xFFB48036), Color(0xFF8C5E1B))
          )
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 7.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AdTvIcon(tint = Color(0xFF2B1C06), modifier = Modifier.size(24.dp))
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Watch Ad",
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          lineHeight = 13.sp,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "+100 Coins",
          color = Color(0xFFFEF08A),
          fontSize = 11.sp,
          fontWeight = FontWeight.Black,
          lineHeight = 13.sp,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun HudIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .minimumInteractiveComponentSize()
        .size(44.dp)
        .shadow(6.dp, RoundedCornerShape(13.dp))
        .clip(RoundedCornerShape(13.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
          )
        )
        .border(1.dp, PanelBorder, RoundedCornerShape(13.dp))
        .clickable(onClick = onClick),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = TextPrimary,
      modifier = Modifier.size(20.dp),
    )
  }
}
