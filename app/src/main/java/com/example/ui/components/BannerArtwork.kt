package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayerBanner
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CuteBannerBackground(
  banner: PlayerBanner,
  isHighlighted: Boolean = false,
  cornerRadius: Dp = 14.dp,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(Brush.horizontalGradient(listOf(banner.startColor, banner.endColor)))
        .border(
          width = if (isHighlighted) 2.dp else 1.dp,
          color = if (isHighlighted) banner.accentColor else Color.White.copy(alpha = 0.25f),
          shape = shape,
        )
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height
      when (banner) {
        PlayerBanner.RAINBOW_BUBBLES -> {
          // Cute pastel rainbow arc + glossy bubbles on right
          val arcColors =
            listOf(Color(0xFFFDE047), Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFF472B6))
          arcColors.forEachIndexed { idx, col ->
            val pad = (idx + 1) * (h * 0.14f)
            drawArc(
              color = col.copy(alpha = 0.32f),
              startAngle = 180f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = Offset(w * 0.56f + pad * 0.35f, h * 0.15f + pad * 0.35f),
              size = Size(w * 0.42f - pad * 0.5f, h * 1.3f - pad * 0.5f),
              style = Stroke(width = (h * 0.10f).coerceAtLeast(3f), cap = StrokeCap.Round),
            )
          }
          drawCircle(Color.White.copy(alpha = 0.22f), radius = h * 0.16f, center = Offset(w * 0.18f, h * 0.24f))
          drawCircle(Color.White.copy(alpha = 0.32f), radius = h * 0.08f, center = Offset(w * 0.28f, h * 0.72f))
          drawCircle(Color.White.copy(alpha = 0.24f), radius = h * 0.11f, center = Offset(w * 0.88f, h * 0.26f))
        }

        PlayerBanner.STARRY_CLOUD -> {
          // Cute fluffy cloud + crescent moon + twinkling stars
          drawCircle(
            color = Color(0xFFFDE047).copy(alpha = 0.42f),
            radius = h * 0.22f,
            center = Offset(w * 0.84f, h * 0.32f),
          )
          drawCircle(
            color = banner.endColor,
            radius = h * 0.18f,
            center = Offset(w * 0.88f, h * 0.26f),
          )
          // Fluffy cloud
          val cloudColor = Color.White.copy(alpha = 0.20f)
          drawCircle(cloudColor, radius = h * 0.18f, center = Offset(w * 0.74f, h * 0.72f))
          drawCircle(cloudColor, radius = h * 0.22f, center = Offset(w * 0.82f, h * 0.66f))
          drawCircle(cloudColor, radius = h * 0.16f, center = Offset(w * 0.90f, h * 0.74f))
          // Tiny 4-point sparkle stars
          listOf(
            Offset(w * 0.14f, h * 0.24f),
            Offset(w * 0.44f, h * 0.20f),
            Offset(w * 0.64f, h * 0.34f),
          ).forEach { pt ->
            val r = h * 0.08f
            val star =
              Path().apply {
                moveTo(pt.x, pt.y - r)
                lineTo(pt.x + r * 0.3f, pt.y - r * 0.3f)
                lineTo(pt.x + r, pt.y)
                lineTo(pt.x + r * 0.3f, pt.y + r * 0.3f)
                lineTo(pt.x, pt.y + r)
                lineTo(pt.x - r * 0.3f, pt.y + r * 0.3f)
                lineTo(pt.x - r, pt.y)
                lineTo(pt.x - r * 0.3f, pt.y - r * 0.3f)
                close()
              }
            drawPath(star, Color(0xFFFEF08A).copy(alpha = 0.55f))
          }
        }

        PlayerBanner.SUNNY_OCEAN -> {
          // Glowing cute sun + layered smooth ocean waves
          drawCircle(
            color = Color(0xFFFDE047).copy(alpha = 0.38f),
            radius = h * 0.26f,
            center = Offset(w * 0.86f, h * 0.28f),
          )
          val wave1 =
            Path().apply {
              moveTo(0f, h * 0.66f)
              quadraticTo(w * 0.25f, h * 0.46f, w * 0.50f, h * 0.66f)
              quadraticTo(w * 0.75f, h * 0.86f, w, h * 0.62f)
              lineTo(w, h)
              lineTo(0f, h)
              close()
            }
          drawPath(wave1, Color.White.copy(alpha = 0.16f))
          val wave2 =
            Path().apply {
              moveTo(0f, h * 0.78f)
              quadraticTo(w * 0.30f, h * 0.94f, w * 0.62f, h * 0.74f)
              quadraticTo(w * 0.82f, h * 0.62f, w, h * 0.80f)
              lineTo(w, h)
              lineTo(0f, h)
              close()
            }
          drawPath(wave2, Color(0xFFBAE6FD).copy(alpha = 0.22f))
        }

        PlayerBanner.SAKURA_BLOSSOM -> {
          // Cute 5-petal sakura flowers + drifting petals
          listOf(
            Offset(w * 0.82f, h * 0.38f) to h * 0.16f,
            Offset(w * 0.66f, h * 0.74f) to h * 0.11f,
            Offset(w * 0.16f, h * 0.26f) to h * 0.09f,
          ).forEach { (center, petalDist) ->
            for (i in 0 until 5) {
              val ang = Math.toRadians((i * 72 - 90).toDouble())
              val px = center.x + (cos(ang) * petalDist).toFloat()
              val py = center.y + (sin(ang) * petalDist).toFloat()
              drawCircle(
                color = Color(0xFFFCE7F3).copy(alpha = 0.35f),
                radius = petalDist * 0.65f,
                center = Offset(px, py),
              )
            }
            drawCircle(
              color = Color(0xFFFDE047).copy(alpha = 0.65f),
              radius = petalDist * 0.42f,
              center = center,
            )
          }
        }

        PlayerBanner.GOLDEN_CROWN -> {
          // Diagonal shimmer + cute mini royal crown watermark on right
          drawRoundRect(
            color = Color(0xFFFEF08A).copy(alpha = 0.16f),
            topLeft = Offset(w * 0.08f, -h * 0.2f),
            size = Size(w * 0.22f, h * 1.4f),
            cornerRadius = CornerRadius(12f, 12f),
          )
          val cx = w * 0.83f
          val cy = h * 0.50f
          val cw = h * 0.58f
          val ch = h * 0.42f
          val crown =
            Path().apply {
              moveTo(cx - cw * 0.48f, cy + ch * 0.38f)
              lineTo(cx - cw * 0.40f, cy - ch * 0.30f)
              lineTo(cx - cw * 0.16f, cy + ch * 0.04f)
              lineTo(cx, cy - ch * 0.42f)
              lineTo(cx + cw * 0.16f, cy + ch * 0.04f)
              lineTo(cx + cw * 0.40f, cy - ch * 0.30f)
              lineTo(cx + cw * 0.48f, cy + ch * 0.38f)
              close()
            }
          drawPath(crown, Color(0xFFFEF08A).copy(alpha = 0.36f))
          drawPath(
            crown,
            Color.White.copy(alpha = 0.42f),
            style = Stroke(width = 2.5f, join = StrokeJoin.Round),
          )
        }
      }

      // Subtle dark readability scrim on left for crisp white text contrast
      drawRect(
        brush =
          Brush.horizontalGradient(
            listOf(Color.Black.copy(alpha = 0.34f), Color.Black.copy(alpha = 0.12f))
          ),
        size = size,
      )
    }
    content()
  }
}
