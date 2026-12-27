package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import com.example.R
import com.example.game.GameConstants
import com.example.game.InAppNotificationItem
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ModalBgBottom
import com.example.ui.theme.ModalBgTop
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TextMuted
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ModalContainer(
  onDismiss: (() -> Unit)? = null,
  showCloseButton: Boolean = false,
  content: @Composable () -> Unit,
) {
  Dialog(
    onDismissRequest = { onDismiss?.invoke() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxSize().background(Color(0xD9040711)).padding(20.dp),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 360.dp)
            .shadow(24.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(ModalBgTop, ModalBgBottom)))
            .border(1.dp, PanelBorder, RoundedCornerShape(24.dp))
            .padding(22.dp)
      ) {
        if (showCloseButton && onDismiss != null) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.align(Alignment.TopEnd)
                .minimumInteractiveComponentSize()
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f))
                .border(1.dp, PanelBorder, CircleShape)
                .clickable(onClick = onDismiss),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          content()
        }
      }
    }
  }
}

@Composable
private fun ModalPrimaryButton(
  text: String,
  enabled: Boolean = true,
  testTag: String? = null,
  onClick: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .alpha(if (enabled) 1f else 0.52f)
        .clip(RoundedCornerShape(16.dp))
        .background(Brush.horizontalGradient(listOf(EmeraldAccent, Color(0xFF059669))))
        .clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 14.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White,
    )
  }
}

@Composable
private fun ModalGoldButton(
  text: String,
  enabled: Boolean = true,
  testTag: String? = null,
  onClick: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .alpha(if (enabled) 1f else 0.55f)
        .clip(RoundedCornerShape(16.dp))
        .background(Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFEA580C))))
        .clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 13.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White,
    )
  }
}

@Composable
private fun OutlinedGoldStar(size: Dp = 44.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val cx = this.size.width / 2f
    val cy = this.size.height / 2f
    val outerR = this.size.minDimension * 0.46f
    val innerR = outerR * 0.46f
    val path = Path()
    for (i in 0 until 10) {
      val r = if (i % 2 == 0) outerR else innerR
      val angle = Math.toRadians((-90 + i * 36).toDouble())
      val x = cx + (cos(angle) * r).toFloat()
      val y = cy + (sin(angle) * r).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
      path = path,
      brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFFACC15), Color(0xFFF59E0B))),
    )
    drawPath(
      path = path,
      color = Color.White,
      style = Stroke(width = (this.size.minDimension * 0.06f).coerceAtLeast(2f), join = StrokeJoin.Round),
    )
  }
}

@Composable
fun WinModal(
  totalCoins: Int,
  winCoins: Int,
  doubleMultiplier: Int = 2,
  doubleClaimed: Boolean,
  onHome: () -> Unit,
  onLevels: () -> Unit,
  onReplay: () -> Unit,
  onDoubleCoins: () -> Unit,
  onContinue: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF0A0F1D), Color(0xFF0C1428), Color(0xFF060A14))
            )
          )
          .safeDrawingPadding()
          .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
      // Top bar: Back circle on left, Coin Pill on right (matching Image 3)
      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.testTag("win_home_button")
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0xFF172135))
              .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
              .clickable(onClick = onHome),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Back Home",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
        CoinPill(coins = totalCoins, onClick = {})
      }

      // Centered Blue-Slate Level Complete Card (exact design from Image 3 with new coin icon)
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier.align(Alignment.Center)
            .fillMaxWidth()
            .widthIn(max = 350.dp)
            .shadow(28.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(
              Brush.verticalGradient(
                listOf(Color(0xFF2D436D), Color(0xFF223456), Color(0xFF1B2A47))
              )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
      ) {
        Text(
          text = "Level Complete",
          color = Color.White,
          style = MaterialTheme.typography.headlineMedium,
          fontSize = 26.sp,
          fontWeight = FontWeight.Black,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedGoldStar(size = 44.dp)
          OutlinedGoldStar(size = 48.dp)
          OutlinedGoldStar(size = 44.dp)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Reward amount row with our NEW golden test-tube Coin icon
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StylishCoinIcon(size = 28.dp)
          Text(
            text = "+${if (doubleClaimed) winCoins * doubleMultiplier.coerceIn(2, 10) else winCoins}",
            color = Color(0xFFFACC15),
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = "This is your reward — claim it!",
          color = Color(0xFFCBD5E1),
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 13.sp,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Levels & Replay circular slate buttons
        Row(
          horizontalArrangement = Arrangement.spacedBy(18.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("win_levels_button")
                .size(52.dp)
                .clip(CircleShape)
                .background(Color(0xFF394D73))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(onClick = onLevels),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
              contentDescription = "Levels",
              tint = Color.White,
              modifier = Modifier.size(22.dp),
            )
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("win_replay_button")
                .size(52.dp)
                .clip(CircleShape)
                .background(Color(0xFF394D73))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(onClick = onReplay),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Replay Level",
              tint = Color.White,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Watch Ad – 2X Reward orange pill
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.testTag("win_double_coins_button")
              .fillMaxWidth()
              .heightIn(min = 50.dp)
              .alpha(if (!doubleClaimed) 1f else 0.55f)
              .shadow(12.dp, RoundedCornerShape(999.dp), ambientColor = Color(0xFFF97316), spotColor = Color(0xFFF97316))
              .clip(RoundedCornerShape(999.dp))
              .background(
                Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFF97316), Color(0xFFEA580C)))
              )
              .clickable(enabled = !doubleClaimed, onClick = onDoubleCoins)
              .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
          AdTvIcon(tint = Color.White, modifier = Modifier.size(22.dp))
          Text(
            text = if (doubleClaimed) "${doubleMultiplier.coerceIn(2, 10)}X Reward Claimed" else "Watch Ad – ${doubleMultiplier.coerceIn(2, 10)}X Reward",
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Glowing green circular Play button to continue
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.testTag("win_continue_button")
              .size(68.dp)
              .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                ambientColor = Color(0xFF22C55E),
                spotColor = Color(0xFF22C55E),
              )
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF22C55E), Color(0xFF16A34A)))
              )
              .clickable(onClick = onContinue),
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Next Level",
            tint = Color.White,
            modifier = Modifier.size(34.dp),
          )
        }
      }
    }
  }
}

@Composable
fun SpecialOfferModal(
  currentLevel: Int,
  coins: Int,
  specialOfferCoins: Int = 100,
  leaderboardEnabled: Boolean = true,
  onDismiss: () -> Unit,
  onOpenLeaderboard: () -> Unit,
  onWatchAd100: () -> Unit,
) {
  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Icon(
      imageVector = Icons.Filled.CardGiftcard,
      contentDescription = "Special Offer",
      tint = Color(0xFFF87171),
      modifier = Modifier.size(44.dp),
    )
    Text(
      text = "Special Offer",
      color = GoldAccent,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Black,
    )
    Text(
      text =
        if (leaderboardEnabled) {
          "Check your ranking on the Leaderboard or watch an ad for +$specialOfferCoins bonus coins!"
        } else {
          "Watch a short ad to collect +$specialOfferCoins bonus coins!"
        },
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )

    Row(
      horizontalArrangement = Arrangement.SpaceEvenly,
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(Color.White.copy(alpha = 0.06f))
          .border(1.dp, PanelBorder, RoundedCornerShape(14.dp))
          .padding(vertical = 10.dp),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your Level", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text("Lv $currentLevel", color = SkyAccent, fontSize = 16.sp, fontWeight = FontWeight.Black)
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Your Coins", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          StylishCoinIcon(size = 16.dp)
          Text("$coins", color = GoldAccent, fontSize = 16.sp, fontWeight = FontWeight.Black)
        }
      }
    }

    if (leaderboardEnabled) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.testTag("special_offer_leaderboard_button")
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5))))
            .clickable(onClick = onOpenLeaderboard)
            .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = "Leaderboard",
          tint = GoldAccent,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = "Leaderboard",
          color = Color.White,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }

    ModalGoldButton(
      text = "Watch Ad (+$specialOfferCoins Coins)",
      testTag = "special_offer_100_coins_button",
      onClick = onWatchAd100,
    )
  }
}

@Composable
fun CoinModal(
  coins: Int,
  freeCoinsBonus: Int = 25,
  onDismiss: () -> Unit,
  onWatchBonus: () -> Unit,
) {
  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Text(
      text = stringResource(R.string.free_coins_title),
      color = GoldAccent,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.ExtraBold,
    )
    Text(
      text = "Watch a short ad to receive +$freeCoinsBonus Coins.",
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StylishCoinIcon(size = 30.dp)
      Text(
        text = "$coins",
        color = Color(0xFFFEF08A),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
      )
    }
    ModalGoldButton(
      text = "Watch Ad (+$freeCoinsBonus Coins)",
      testTag = "coin_modal_claim_button",
      onClick = onWatchBonus,
    )
  }
}

@Composable
fun ToolRefillModal(
  toolKey: String,
  onDismiss: () -> Unit,
  onBuyThree: () -> Unit,
  onClaimOne: () -> Unit,
) {
  val title = if (toolKey == "undo") "Out of Undo" else "Out of Hints"
  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Text(
      text = title,
      color = SkyAccent,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.ExtraBold,
    )
    Text(
      text = "Buy 3x with 100 Coins (offline-ready), or watch an ad to get +1.",
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
    ModalPrimaryButton(
      text = "Buy 3x (100 Coins)",
      testTag = "tool_buy_bundle_button",
      onClick = onBuyThree,
    )
    ModalGoldButton(
      text = "Watch Ad (Get +1)",
      testTag = "tool_claim_one_button",
      onClick = onClaimOne,
    )
  }
}

@Composable
fun DailyBonusModal(
  bonusDayIndex: Int,
  lastClaimedDayIndex: Int,
  alreadyClaimedToday: Boolean,
  dailyBonusCoins: Int = 10,
  dailyBonusMultiplier: Int = 1,
  onDismiss: () -> Unit,
  onClaim: () -> Unit,
) {
  val multiplier = dailyBonusMultiplier.coerceIn(1, 10)
  val baseCoin = dailyBonusCoins.coerceIn(1, 5000)
  val displayDayIdx =
    if (alreadyClaimedToday && lastClaimedDayIndex in 0..6) lastClaimedDayIndex
    else bonusDayIndex % 7
  fun rewardForDay(d: Int): Int = ((GameConstants.DAILY_REWARDS[d] * baseCoin) / 10).coerceAtLeast(1) * multiplier
  val todayCoins = rewardForDay(displayDayIdx)

  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Text(
      text = stringResource(R.string.daily_bonus_title),
      color = GoldAccent,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.ExtraBold,
    )
    Text(
      text =
        if (multiplier > 1) "Day ${displayDayIdx + 1} Reward: $todayCoins Coins (${multiplier}x Event!)"
        else "Day ${displayDayIdx + 1} Reward: $todayCoins Coins",
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      val days = (0..6).toList()
      days.chunked(4).forEach { rowDays ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          rowDays.forEach { d ->
            val isClaimed =
              if (alreadyClaimedToday) d <= displayDayIdx else d < displayDayIdx
            val isToday = !alreadyClaimedToday && d == displayDayIdx
            val borderColor =
              when {
                isToday -> GoldAccent
                isClaimed -> EmeraldAccent.copy(alpha = 0.6f)
                else -> PanelBorder
              }
            val bgColor =
              when {
                isToday -> GoldAccent.copy(alpha = 0.2f)
                isClaimed -> EmeraldAccent.copy(alpha = 0.2f)
                else -> Color.White.copy(alpha = 0.06f)
              }
            val textColor =
              when {
                isToday -> GoldAccent
                isClaimed -> Color(0xFF6EE7B7)
                else -> Color.White
              }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(bgColor)
                  .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                  .padding(vertical = 8.dp, horizontal = 4.dp),
            ) {
              Text(
                text = "Day ${d + 1}",
                fontSize = 11.sp,
                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
              )
              Text(
                text = "+${rewardForDay(d)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = textColor,
              )
            }
          }
          if (rowDays.size == 3) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }

    ModalPrimaryButton(
      text = if (alreadyClaimedToday) "Claimed Today" else "Claim",
      enabled = !alreadyClaimedToday,
      testTag = "daily_bonus_claim_button",
      onClick = onClaim,
    )
  }
}

@Composable
fun BonusCongratsModal(
  baseAmt: Int,
  doubleMultiplier: Int = 2,
  doubleClaimed: Boolean,
  onDoubleReward: () -> Unit,
  onContinue: () -> Unit,
) {
  val mult = doubleMultiplier.coerceIn(2, 10)
  val displayed = if (doubleClaimed) baseAmt * mult else baseAmt
  ModalContainer {
    Text(
      text = stringResource(R.string.congratulations),
      color = Color(0xFF34D399),
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Black,
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StylishCoinIcon(size = 28.dp)
      Text(
        text = "+$displayed",
        color = Color(0xFFFEF08A),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
      )
    }
    Text(
      text = "Daily bonus added to your balance!",
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
    )
    ModalGoldButton(
      text = if (doubleClaimed) "${mult}x Reward Claimed" else "Watch Ad for ${mult}x Reward",
      enabled = !doubleClaimed,
      testTag = "bonus_2x_button",
      onClick = onDoubleReward,
    )
    ModalPrimaryButton(
      text = "Continue",
      testTag = "bonus_continue_button",
      onClick = onContinue,
    )
  }
}

@Composable
fun NoInternetModal(
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Icon(
      imageVector = Icons.Filled.SignalWifiOff,
      contentDescription = "Internet connection off",
      tint = Color(0xFFEF4444),
      modifier = Modifier.size(48.dp),
    )
    Text(
      text = "Internet Connection Off",
      color = Color(0xFFFCA5A5),
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Black,
      textAlign = TextAlign.Center,
    )
    Text(
      text =
        "Turn on your internet connection to view the Leaderboard or load ads for rewards. You can still play levels offline!",
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
    ModalGoldButton(
      text = "Retry Connection",
      testTag = "no_internet_retry_button",
      onClick = onRetry,
    )
    ModalPrimaryButton(
      text = "Continue Offline",
      testTag = "no_internet_dismiss_button",
      onClick = onDismiss,
    )
  }
}

@Composable
fun SlowInternetRetryModal(
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
  errorCode: Int? = null,
  errorMessage: String = "",
) {
  val isNetworkOrTimeout = errorCode == null || errorCode == 2
  val titleText =
    if (isNetworkOrTimeout) "Slow Internet Connection"
    else "Ad Failed to Load (Code $errorCode)"
  val bodyText =
    when {
      isNetworkOrTimeout ->
        "The ad could not finish loading due to a slow network. Please try again."
      errorCode == 3 ->
        "AdMob returned No Fill (Code 3). Real ads may not fill while your app is under review. Enable Test Ads for your device ID in Admin to verify."
      errorCode == 1 ->
        "AdMob returned Invalid Request (Code 1). Check that the Ad Unit ID matches the ad format."
      errorCode == 0 ->
        "AdMob returned Internal Error (Code 0). ${errorMessage.ifBlank { "Please try again shortly." }}"
      errorCode == 8 ->
        "AdMob App ID is missing or invalid (Code 8)."
      else ->
        errorMessage.ifBlank { "AdMob error code $errorCode. Please try again later." }
    }

  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Icon(
      imageVector = if (isNetworkOrTimeout) Icons.Filled.Speed else Icons.Filled.CloudOff,
      contentDescription = titleText,
      tint = GoldAccent,
      modifier = Modifier.size(48.dp),
    )
    Text(
      text = titleText,
      color = GoldAccent,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Black,
      textAlign = TextAlign.Center,
    )
    Text(
      text = bodyText,
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
    ModalGoldButton(
      text = "Retry Ad",
      testTag = "slow_internet_retry_button",
      onClick = onRetry,
    )
    ModalPrimaryButton(
      text = "Cancel",
      testTag = "slow_internet_cancel_button",
      onClick = onDismiss,
    )
  }
}

@Composable
fun AdLoadingModal(onCancel: () -> Unit) {
  ModalContainer(onDismiss = onCancel, showCloseButton = true) {
    CircularProgressIndicator(color = SkyAccent, modifier = Modifier.size(42.dp))
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Loading Ad...",
      color = Color.White,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "Internet is connected. Preparing your rewarded ad.",
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
fun AuthFeedbackModal(
  message: String,
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Icon(
      imageVector = Icons.Filled.CloudOff,
      contentDescription = "Google Sign-In Status",
      tint = GoldAccent,
      modifier = Modifier.size(44.dp),
    )
    Text(
      text = "Google Cloud Sync",
      color = Color.White,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Black,
      textAlign = TextAlign.Center,
    )
    Text(
      text = message,
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
    ModalGoldButton(
      text = "Try Sign In Again",
      testTag = "auth_feedback_retry_button",
      onClick = onRetry,
    )
    ModalPrimaryButton(
      text = "Continue Offline",
      testTag = "auth_feedback_dismiss_button",
      onClick = onDismiss,
    )
  }
}

@Composable
fun NewUpdateModal(
  versionLabel: String,
  message: String,
  canOpenLink: Boolean,
  onUpdateNow: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalContainer(onDismiss = onDismiss, showCloseButton = true) {
    Icon(
      imageVector = Icons.Filled.SystemUpdate,
      contentDescription = "New Update Available",
      tint = EmeraldAccent,
      modifier = Modifier.size(48.dp),
    )
    Text(
      text = "New Update Available",
      color = Color.White,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Black,
      textAlign = TextAlign.Center,
    )
    if (versionLabel.isNotBlank()) {
      Text(
        text = "Version $versionLabel",
        color = GoldAccent,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
      )
    }
    Text(
      text = message.ifBlank { "A newer version of LumiSort is ready with improvements and fixes." },
      color = TextMuted,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
    if (canOpenLink) {
      ModalPrimaryButton(
        text = "Get It",
        testTag = "update_now_button",
        onClick = onUpdateNow,
      )
    }
    ModalGoldButton(
      text = if (canOpenLink) "Later" else "Got It",
      testTag = "update_dismiss_button",
      onClick = onDismiss,
    )
  }
}

@Composable
fun NotificationBannerStack(
  notifications: List<InAppNotificationItem>,
  onDismiss: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (notifications.isEmpty()) return
  Column(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .heightIn(max = 220.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    notifications.forEach { notif ->
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
          Modifier.testTag("in_app_notif_banner_${notif.id}")
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xF5111B33), Color(0xF50B1224))
              )
            )
            .border(1.dp, SkyAccent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.NotificationsActive,
          contentDescription = "Notification",
          tint = GoldAccent,
          modifier = Modifier.padding(top = 2.dp).size(22.dp),
        )
        Column(
          verticalArrangement = Arrangement.spacedBy(2.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = notif.title.ifBlank { "LumiSort" },
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
          )
          if (notif.message.isNotBlank()) {
            Text(
              text = notif.message,
              color = TextMuted,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 12.sp,
            )
          }
        }
        IconButton(
          onClick = { onDismiss(notif.id) },
          modifier = Modifier.testTag("in_app_notif_close_${notif.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close notification",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}


