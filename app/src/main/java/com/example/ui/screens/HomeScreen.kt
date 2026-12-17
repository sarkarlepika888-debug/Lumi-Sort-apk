package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AdminConfig
import com.example.ui.components.CoinPill
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.SkyAccent
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
  coins: Int,
  currentLevel: Int,
  soundOn: Boolean,
  adminConfig: AdminConfig = AdminConfig(),
  signedInEmail: String? = null,
  isLoadingAuth: Boolean = false,
  onGoogleSignIn: () -> Unit = {},
  onPlayClick: () -> Unit,
  onOpenCoins: () -> Unit,
  onOpenSpecialOffer: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleSound: () -> Unit,
  onOpenDailyBonus: () -> Unit,
  onOpenStore: () -> Unit,
  onOpenLevels: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.22f),
                radius = size.maxDimension * 0.55f,
              ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.5f, size.height * 0.22f),
          )
        }
        .safeDrawingPadding(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
      // Top Bar: Cloud Sign-In status on left, CoinPill on right
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (signedInEmail == null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier =
              Modifier.testTag("home_google_signin_button")
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, PanelBorder, RoundedCornerShape(999.dp))
                .clickable(enabled = !isLoadingAuth, role = Role.Button, onClick = onGoogleSignIn)
                .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            if (isLoadingAuth) {
              CircularProgressIndicator(
                color = SkyAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Signing in...",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = "Google Sign-In",
                tint = SkyAccent,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Sign in",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        } else {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier =
              Modifier.testTag("home_synced_button")
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(EmeraldAccent.copy(alpha = 0.16f))
                .border(1.dp, EmeraldAccent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onOpenSettings)
                .padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CloudDone,
              contentDescription = "Cloud Synced",
              tint = EmeraldAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Synced",
              color = Color(0xFFA7F3D0),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        CoinPill(coins = coins, onClick = onOpenCoins)
      }

      // Live Cloud Announcement Banner
      if (adminConfig.announcementEnabled && adminConfig.announcementText.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 520.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF0284C7).copy(alpha = 0.35f), Color(0xFF7C3AED).copy(alpha = 0.35f))
                )
              )
              .border(1.dp, SkyAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Campaign,
            contentDescription = "Announcement",
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = adminConfig.announcementText,
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Stylized Title
      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) { append("Lumi") }
            withStyle(SpanStyle(color = Color(0xFFFACC15))) { append("S") }
            withStyle(SpanStyle(color = Color.White)) { append("ort ") }
            withStyle(SpanStyle(color = SkyAccent)) { append("3D") }
          },
        style = MaterialTheme.typography.displayLarge,
        fontSize = 36.sp,
        fontWeight = FontWeight.Black,
      )

      // Crown Level Badge
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier.testTag("home_crown_badge")
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onOpenLevels)
            .padding(horizontal = 30.dp, vertical = 18.dp),
      ) {
        CrownVector(modifier = Modifier.size(width = 62.dp, height = 46.dp))
        Text(
          text = stringResource(R.string.level_label, currentLevel),
          color = Color(0xFFE2E8F0),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.sp,
        )
      }

      // Tactile 3D Green Play Button
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.testTag("home_play_button")
            .width(248.dp)
            .height(78.dp)
            .shadow(16.dp, RoundedCornerShape(20.dp), ambientColor = EmeraldAccent, spotColor = EmeraldAccent)
            .clip(RoundedCornerShape(20.dp))
            .background(EmeraldDark)
            .clickable(role = Role.Button, onClick = onPlayClick)
            .padding(bottom = 5.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxSize()
              .clip(RoundedCornerShape(18.dp))
              .background(Brush.verticalGradient(listOf(EmeraldAccent, Color(0xFF059669)))),
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Play Level $currentLevel",
            tint = Color.White,
            modifier = Modifier.size(48.dp),
          )
        }
      }

      // Compact Home Action Buttons (respecting Admin feature toggles)
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
      ) {
        HomeActionButton(
          icon = if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
          label = stringResource(R.string.action_sound),
          topColor = Color(0xFF9D5BD2),
          bottomColor = Color(0xFF7E3FB2),
          lipColor = Color(0xFF5B2985),
          testTag = "home_sound_button",
          onClick = onToggleSound,
        )
        if (adminConfig.dailyBonusEnabled) {
          HomeActionButton(
            icon = Icons.Filled.CardGiftcard,
            label = "Bonus",
            topColor = Color(0xFF7C5DFA),
            bottomColor = Color(0xFF5C3EE0),
            lipColor = Color(0xFF4229B0),
            testTag = "home_bonus_button",
            onClick = onOpenDailyBonus,
          )
        }
        if (adminConfig.storeEnabled) {
          HomeActionButton(
            icon = Icons.Filled.ShoppingBag,
            label = stringResource(R.string.action_store),
            topColor = Color(0xFF2596BE),
            bottomColor = Color(0xFF197496),
            lipColor = Color(0xFF105169),
            testTag = "home_store_button",
            onClick = onOpenStore,
          )
        }
        HomeActionButton(
          icon = Icons.AutoMirrored.Filled.FormatListBulleted,
          label = stringResource(R.string.action_levels),
          topColor = Color(0xFF169C78),
          bottomColor = Color(0xFF0F7A5D),
          lipColor = Color(0xFF095440),
          testTag = "home_levels_button",
          onClick = onOpenLevels,
        )
        HomeActionButton(
          icon = Icons.Filled.Settings,
          label = "Settings",
          topColor = Color(0xFF475569),
          bottomColor = Color(0xFF334155),
          lipColor = Color(0xFF1E293B),
          testTag = "home_settings_button",
          onClick = onOpenSettings,
        )
      }
    }

    // Floating Special Offer gift button on the right side (toggleable by Admin)
    if (adminConfig.specialOfferEnabled) {
      SpecialOfferBadge(
        onClick = onOpenSpecialOffer,
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .offset(y = (-42).dp)
            .padding(end = 10.dp),
      )
    }
  }
}

@Composable
private fun SpecialOfferBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
  val infinite = rememberInfiniteTransition(label = "specialOfferPulse")
  val pulseScale by
    infinite.animateFloat(
      initialValue = 0.96f,
      targetValue = 1.05f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "offerScale",
    )

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .testTag("home_special_offer_button")
        .clip(RoundedCornerShape(16.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 6.dp, vertical = 6.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.size(72.dp).scale(pulseScale),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension / 2f

        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0x66FBBF24), Color(0x33F472B6), Color.Transparent),
              center = Offset(cx, cy),
              radius = maxR,
            ),
          radius = maxR,
          center = Offset(cx, cy),
        )

        val rayCount = 16
        for (i in 0 until rayCount) {
          val angle = (i * (360f / rayCount)) * (Math.PI / 180.0)
          val spread = 0.14
          val rayPath =
            Path().apply {
              moveTo(cx, cy)
              lineTo(
                cx + (cos(angle - spread) * maxR).toFloat(),
                cy + (sin(angle - spread) * maxR).toFloat(),
              )
              lineTo(
                cx + (cos(angle + spread) * maxR).toFloat(),
                cy + (sin(angle + spread) * maxR).toFloat(),
              )
              close()
            }
          drawPath(rayPath, color = Color.White.copy(alpha = 0.13f))
        }

        rotate(degrees = -12f, pivot = Offset(cx, cy)) {
          val boxW = size.width * 0.48f
          val boxH = size.height * 0.42f
          val bx = cx - boxW / 2f
          val by = cy - boxH / 2f + size.height * 0.06f

          drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C))),
            topLeft = Offset(bx, by),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(6f, 6f),
          )
          drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626))),
            topLeft = Offset(bx - boxW * 0.07f, by - boxH * 0.14f),
            size = Size(boxW * 1.14f, boxH * 0.28f),
            cornerRadius = CornerRadius(5f, 5f),
          )
          drawRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))),
            topLeft = Offset(cx - boxW * 0.11f, by - boxH * 0.14f),
            size = Size(boxW * 0.22f, boxH * 1.14f),
          )
          drawRect(
            color = Color(0xFFFBBF24),
            topLeft = Offset(bx, by + boxH * 0.42f),
            size = Size(boxW, boxH * 0.18f),
          )
          val bowY = by - boxH * 0.22f
          drawOval(
            color = Color(0xFFFACC15),
            topLeft = Offset(cx - boxW * 0.30f, bowY - boxH * 0.14f),
            size = Size(boxW * 0.28f, boxH * 0.24f),
            style = Stroke(width = 4.5f),
          )
          drawOval(
            color = Color(0xFFFACC15),
            topLeft = Offset(cx + boxW * 0.02f, bowY - boxH * 0.14f),
            size = Size(boxW * 0.28f, boxH * 0.24f),
            style = Stroke(width = 4.5f),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(1.dp))
    Text(
      text = "Special Offer",
      color = Color.White,
      fontSize = 11.sp,
      fontWeight = FontWeight.ExtraBold,
      letterSpacing = 0.2.sp,
    )
  }
}

@Composable
private fun HomeActionButton(
  icon: ImageVector,
  label: String,
  topColor: Color,
  bottomColor: Color,
  lipColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
    modifier =
      Modifier.width(56.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 2.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.testTag(testTag)
          .size(52.dp)
          .clip(RoundedCornerShape(15.dp))
          .background(lipColor)
          .padding(bottom = 4.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor))),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = Color.White,
          modifier = Modifier.size(26.dp),
        )
      }
    }
    Text(
      text = label,
      color = Color(0xFFE2E8F0),
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}

@Composable
private fun CrownVector(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val path =
      Path().apply {
        moveTo(w * 0.09f, h * 0.78f)
        lineTo(w * 0.17f, h * 0.25f)
        lineTo(w * 0.36f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.64f, h * 0.50f)
        lineTo(w * 0.83f, h * 0.25f)
        lineTo(w * 0.91f, h * 0.78f)
        close()
      }
    drawPath(path, color = Color(0xFFFACC15))
    drawPath(path, color = Color(0xFFCA8A04), style = Stroke(width = 3f, join = StrokeJoin.Round))
    drawRoundRect(
      color = Color(0xFFEAB308),
      topLeft = Offset(w * 0.11f, h * 0.80f),
      size = Size(w * 0.78f, h * 0.13f),
      cornerRadius = CornerRadius(6f, 6f),
    )
    val gem =
      Path().apply {
        moveTo(w * 0.50f, h * 0.48f)
        lineTo(w * 0.56f, h * 0.58f)
        lineTo(w * 0.50f, h * 0.68f)
        lineTo(w * 0.44f, h * 0.58f)
        close()
      }
    drawPath(gem, color = EmeraldAccent)
    drawCircle(color = Color(0xFFEF4444), radius = w * 0.04f, center = Offset(w * 0.22f, h * 0.64f))
    drawCircle(color = SkyAccent, radius = w * 0.04f, center = Offset(w * 0.78f, h * 0.64f))
  }
}
