package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.CloudLeaderboardPlayer
import com.example.game.GameConstants
import com.example.game.PlayerAvatar
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay

sealed class LeaderboardSlot(val rank: Int) {
  data class ActivePlayer(
    val playerRank: Int,
    val name: String,
    val avatar: PlayerAvatar,
    val level: Int,
    val dailyCoins: Int,
    val isCurrentUser: Boolean,
  ) : LeaderboardSlot(playerRank)

  data class OpenSlot(val slotRank: Int) : LeaderboardSlot(slotRank)
}

private data class TournamentClockParts(
  val isOpen: Boolean,
  val totalSeconds: Long,
  val headerLabel: String,
  val hrs: String,
  val min: String,
  val sec: String,
)

private fun computeTournamentClockParts(): TournamentClockParts {
  val now = Calendar.getInstance()
  val hour = now.get(Calendar.HOUR_OF_DAY)
  val target = Calendar.getInstance().apply {
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    if (hour in 6..23) {
      add(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
    } else {
      set(Calendar.HOUR_OF_DAY, 6)
      set(Calendar.MINUTE, 0)
    }
  }
  val diffSec = ((target.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
  val h = diffSec / 3600
  val m = (diffSec % 3600) / 60
  val s = diffSec % 60
  return TournamentClockParts(
    isOpen = hour in 6..23,
    totalSeconds = diffSec,
    headerLabel = if (hour in 6..23) "Ends In 👇" else "Starts In 👇",
    hrs = String.format(Locale.US, "%02d", h),
    min = String.format(Locale.US, "%02d", m),
    sec = String.format(Locale.US, "%02d", s),
  )
}

private fun formatCoins(value: Int): String = NumberFormat.getNumberInstance(Locale.US).format(value)

@Composable
fun LeaderboardModal(
  playerName: String,
  playerAvatar: PlayerAvatar,
  playerLevel: Int,
  dailyCoinsEarned: Int,
  totalCoins: Int,
  tournamentPrizePool: Int = GameConstants.TOURNAMENT_PRIZE_POOL,
  cloudPlayers: List<CloudLeaderboardPlayer> = emptyList(),
  isSignedIn: Boolean = false,
  onGoogleSignIn: () -> Unit = {},
  lastWinnerName: String,
  lastWinnerCoins: Int,
  lastWinnerPrize: Int,
  onTournamentEnded: () -> Unit = {},
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  var clockParts by remember { mutableStateOf(computeTournamentClockParts()) }
  var showLastWinnersDialog by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    onTournamentEnded()
    var prevOpen = clockParts.isOpen
    while (true) {
      delay(1000)
      val next = computeTournamentClockParts()
      if ((prevOpen && !next.isOpen) || next.totalSeconds == 0L) {
        onTournamentEnded()
      }
      prevOpen = next.isOpen
      clockParts = next
    }
  }

  // Real users only — synced from Cloud Firestore when signed in, plus current local player if active
  val realActivePlayers =
    remember(cloudPlayers, playerName, playerAvatar, playerLevel, dailyCoinsEarned) {
      val merged = cloudPlayers.toMutableList()
      if (dailyCoinsEarned > 0 && merged.none { it.isCurrentUser }) {
        merged.add(
          CloudLeaderboardPlayer(
            userId = "local_self",
            playerName = playerName,
            avatar = playerAvatar,
            currentLevel = playerLevel,
            dailyCoinsEarned = dailyCoinsEarned,
            isCurrentUser = true,
          )
        )
      }
      merged
        .filter { it.dailyCoinsEarned > 0 }
        .sortedByDescending { it.dailyCoinsEarned }
        .take(GameConstants.LEADERBOARD_MAX_PLAYERS)
        .mapIndexed { idx, p ->
          LeaderboardSlot.ActivePlayer(
            playerRank = idx + 1,
            name = p.playerName,
            avatar = p.avatar,
            level = p.currentLevel,
            dailyCoins = p.dailyCoinsEarned,
            isCurrentUser = p.isCurrentUser,
          )
        }
    }

  val allFiftySlots = remember(realActivePlayers) {
    (1..GameConstants.LEADERBOARD_MAX_PLAYERS).map { rank ->
      realActivePlayers.firstOrNull { it.playerRank == rank } ?: LeaderboardSlot.OpenSlot(rank)
    }
  }

  val playerRank = realActivePlayers.firstOrNull { it.isCurrentUser }?.playerRank

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFFEEEAFC), Color(0xFFF6F4FE), Color(0xFFE7E2FB))
            )
          )
          .safeDrawingPadding(),
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 520.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        // Top Header: "Leaderboard" + Coin Pill + Close Button
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Leaderboard",
            color = Color(0xFF1E1B4B),
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier =
                Modifier.shadow(4.dp, RoundedCornerShape(999.dp))
                  .clip(RoundedCornerShape(999.dp))
                  .background(Color.White)
                  .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
              StylishCoinIcon(size = 20.dp)
              Text(
                text = formatCoins(totalCoins),
                color = Color(0xFF1E1B4B),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.testTag("leaderboard_close_button")
                  .minimumInteractiveComponentSize()
                  .size(40.dp)
                  .shadow(4.dp, CircleShape)
                  .clip(CircleShape)
                  .background(Color.White)
                  .clickable(onClick = onDismiss),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close Leaderboard",
                tint = Color(0xFF334155),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Frosty Card: "Daily Leaderboard" + Edit + Last Winners + Ends In + Prize Pool 5,000
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x266366F1))
              .clip(RoundedCornerShape(20.dp))
              .background(
                Brush.verticalGradient(listOf(Color(0xFFFDFCFF), Color(0xFFF2EEFE)))
              )
              .border(1.dp, Color(0xFFE0D9FC), RoundedCornerShape(20.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            // Centered Title + Edit Pencil
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.align(Alignment.Center),
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "Daily Leaderboard",
                  color = Color(0xFF111827),
                  fontSize = 17.sp,
                  fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                  modifier =
                    Modifier.width(126.dp)
                      .height(2.dp)
                      .background(Color(0xFF38BDF8), RoundedCornerShape(999.dp))
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.testTag("leaderboard_edit_profile_button")
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD6E9FF))
                    .clickable(onClick = onOpenSettings),
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Customize Name and Avatar",
                  tint = Color(0xFF3B82F6),
                  modifier = Modifier.size(16.dp),
                )
              }
            }

            // Top-Right "Last Winners" Button
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.align(Alignment.CenterEnd)
                  .testTag("leaderboard_last_winners_button")
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { showLastWinnersDialog = true }
                  .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "Last Winners",
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Last Winners",
                color = Color(0xFF334155),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Countdown Boxes + Prize Pool 5,000
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column {
              Text(
                text = clockParts.headerLabel,
                color = Color(0xFF1E293B),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(5.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TimeUnitBox(value = clockParts.hrs, unit = "Hrs")
                TimeUnitBox(value = clockParts.min, unit = "Min")
                TimeUnitBox(value = clockParts.sec, unit = "Sec")
              }
            }

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Prize Pool 💵",
                color = Color(0xFF1E293B),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(5.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                StylishCoinIcon(size = 24.dp)
                Text(
                  text = formatCoins(tournamentPrizePool),
                  color = Color(0xFF0F172A),
                  fontSize = 21.sp,
                  fontWeight = FontWeight.Black,
                )
              }
            }
          }
        }

        if (!isSignedIn) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
              Modifier.testTag("leaderboard_google_signin_button")
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF4F46E5))
                .clickable(onClick = onGoogleSignIn)
                .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = "Google Sign-In",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Sign in with Google to join Live Leaderboard",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "Sign In",
              color = Color(0xFFFEF08A),
              fontSize = 12.sp,
              fontWeight = FontWeight.Black,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Smooth Scrollable List of 50 Slots (NO bots, NO empty gaps)
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(7.dp),
          contentPadding = PaddingValues(bottom = 6.dp),
          modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
          items(allFiftySlots, key = { "slot_${it.rank}" }) { slot ->
            when (slot) {
              is LeaderboardSlot.ActivePlayer -> ActiveLeaderboardRow(slot)
              is LeaderboardSlot.OpenSlot -> OpenLeaderboardRow(slot)
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Pinned User Row (matches Screenshot 1: Rank + Avatar + You + Coins)
        PinnedPlayerSummaryRow(
          playerRank = playerRank,
          playerName = playerName,
          playerAvatar = playerAvatar,
          dailyCoinsEarned = dailyCoinsEarned,
          onClickProfile = onOpenSettings,
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Callout Strip
        val calloutText =
          when {
            dailyCoinsEarned <= 0 -> "Collect at least 01 coin to join the Leaderboard"
            playerRank == null || playerRank > GameConstants.LEADERBOARD_MAX_PLAYERS ->
              "You are at #${playerRank ?: 51} — Collect more coins to enter the Top 50!"
            else ->
              "You are #$playerRank in Top 50 • Daily Prize: +${formatCoins(GameConstants.prizeForRank(playerRank))} Coins"
          }
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxWidth()
              .shadow(4.dp, RoundedCornerShape(14.dp))
              .clip(RoundedCornerShape(14.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Text(
            text = calloutText,
            color = Color(0xFF0F172A),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
          )
        }
      }

      if (showLastWinnersDialog) {
        LastWinnersPopup(
          winnerName = lastWinnerName,
          winnerCoins = lastWinnerCoins,
          winnerPrize = lastWinnerPrize,
          onDismiss = { showLastWinnersDialog = false },
        )
      }
    }
  }
}

@Composable
private fun TimeUnitBox(value: String, unit: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(width = 36.dp, height = 30.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(Color(0xFFE6E3FA)),
    ) {
      Text(
        text = value,
        color = Color(0xFF1E1B4B),
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = unit,
      color = Color(0xFF475569),
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun ActiveLeaderboardRow(entry: LeaderboardSlot.ActivePlayer) {
  val prize = GameConstants.prizeForRank(entry.playerRank)
  val isTopThree = entry.playerRank in 1..3
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier =
      Modifier.fillMaxWidth()
        .shadow(3.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x1A6366F1))
        .clip(RoundedCornerShape(14.dp))
        .background(if (entry.isCurrentUser) Color(0xFFFFFFFF) else Color(0xFFFDFCFF))
        .border(
          width = if (entry.isCurrentUser) 1.5.dp else 1.dp,
          color = if (entry.isCurrentUser) Color(0xFF60A5FA) else Color(0xFFEAE6FA),
          shape = RoundedCornerShape(14.dp),
        )
        .padding(horizontal = 12.dp, vertical = 9.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      RankBadge(rank = entry.playerRank)

      Box(contentAlignment = Alignment.TopEnd) {
        Image(
          painter = painterResource(id = entry.avatar.drawableRes),
          contentDescription = entry.avatar.displayName,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .border(1.5.dp, entry.avatar.accentColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
        )
        if (isTopThree) {
          val badgeBg =
            when (entry.playerRank) {
              1 -> Color(0xFFFACC15)
              2 -> Color(0xFF60A5FA)
              else -> Color(0xFFFB923C)
            }
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(16.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(1.dp, Color.White, CircleShape),
          ) {
            Icon(
              imageVector = Icons.Filled.WorkspacePremium,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(10.dp),
            )
          }
        }
      }

      Column {
        Text(
          text = if (entry.isCurrentUser) "${entry.name} (You)" else entry.name,
          color = Color(0xFF0F172A),
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Coins: ${formatCoins(entry.dailyCoins)}",
          color = Color(0xFF334155),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (isTopThree) {
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = null,
          tint = Color(0xFFF59E0B),
          modifier = Modifier.size(17.dp),
        )
      }
      StylishCoinIcon(size = 18.dp)
      Text(
        text = formatCoins(prize),
        color = Color(0xFF0F172A),
        fontSize = 15.sp,
        fontWeight = FontWeight.Black,
      )
    }
  }
}

@Composable
private fun OpenLeaderboardRow(slot: LeaderboardSlot.OpenSlot) {
  val prize = GameConstants.prizeForRank(slot.slotRank)
  val isTopThree = slot.slotRank in 1..3
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(Color(0xB3FFFFFF))
        .border(1.dp, Color(0xFFE6E2FA), RoundedCornerShape(14.dp))
        .padding(horizontal = 12.dp, vertical = 9.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      RankBadge(rank = slot.slotRank)

      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFEDE9FE)),
      ) {
        Icon(
          imageVector = Icons.Filled.PersonOutline,
          contentDescription = null,
          tint = Color(0xFF8B5CF6),
          modifier = Modifier.size(20.dp),
        )
      }

      Column {
        Text(
          text = "Rank #${slot.slotRank}",
          color = Color(0xFF334155),
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Open for real player",
          color = Color(0xFF64748B),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (isTopThree) {
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = null,
          tint = Color(0xFFF59E0B),
          modifier = Modifier.size(16.dp),
        )
      }
      StylishCoinIcon(size = 17.dp)
      Text(
        text = formatCoins(prize),
        color = Color(0xFF334155),
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
      )
    }
  }
}

@Composable
private fun PinnedPlayerSummaryRow(
  playerRank: Int?,
  playerName: String,
  playerAvatar: PlayerAvatar,
  dailyCoinsEarned: Int,
  onClickProfile: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier =
      Modifier.fillMaxWidth()
        .shadow(3.dp, RoundedCornerShape(14.dp))
        .clip(RoundedCornerShape(14.dp))
        .background(Color(0xFFF8F7FF))
        .border(1.5.dp, Color(0xFFC4B5FD), RoundedCornerShape(14.dp))
        .clickable(onClick = onClickProfile)
        .padding(horizontal = 12.dp, vertical = 9.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = if (playerRank != null) "#$playerRank" else "--",
        color = Color(0xFF1E1B4B),
        fontSize = 15.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(34.dp),
      )
      Image(
        painter = painterResource(id = playerAvatar.drawableRes),
        contentDescription = playerAvatar.displayName,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color(0xFFA78BFA), CircleShape),
      )
      Column {
        Text(
          text = "$playerName (You)",
          color = Color(0xFF0F172A),
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = "Coins: ${formatCoins(dailyCoinsEarned)}",
          color = Color(0xFF475569),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    Icon(
      imageVector = Icons.Filled.Edit,
      contentDescription = "Edit Avatar & Name",
      tint = Color(0xFF6366F1),
      modifier = Modifier.size(18.dp),
    )
  }
}

@Composable
private fun RankBadge(rank: Int) {
  if (rank in 1..3) {
    val medalColor =
      when (rank) {
        1 -> Color(0xFFFBBF24)
        2 -> Color(0xFF94A3B8)
        else -> Color(0xFFD97706)
      }
    val ribbonColor =
      when (rank) {
        1 -> Color(0xFF38BDF8)
        2 -> Color(0xFF60A5FA)
        else -> Color(0xFFFB7185)
      }
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.size(34.dp),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val r = size.width * 0.34f
        val cy = size.height * 0.38f
        val leftRibbon = Path().apply {
          moveTo(cx - r * 0.5f, cy + r * 0.6f)
          lineTo(cx - r * 0.9f, size.height * 0.96f)
          lineTo(cx - r * 0.2f, size.height * 0.85f)
          close()
        }
        val rightRibbon = Path().apply {
          moveTo(cx + r * 0.5f, cy + r * 0.6f)
          lineTo(cx + r * 0.9f, size.height * 0.96f)
          lineTo(cx + r * 0.2f, size.height * 0.85f)
          close()
        }
        drawPath(leftRibbon, ribbonColor)
        drawPath(rightRibbon, ribbonColor)
        drawCircle(color = medalColor, radius = r, center = Offset(cx, cy))
        drawCircle(
          color = Color.White.copy(alpha = 0.6f),
          radius = r * 0.78f,
          center = Offset(cx, cy),
        )
        drawCircle(color = medalColor, radius = r * 0.7f, center = Offset(cx, cy))
      }
      Text(
        text = "$rank",
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(bottom = 7.dp),
      )
    }
  } else {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.width(34.dp),
    ) {
      Text(
        text = "$rank",
        color = Color(0xFF1E293B),
        fontSize = 14.sp,
        fontWeight = FontWeight.Black,
      )
    }
  }
}

@Composable
private fun LastWinnersPopup(
  winnerName: String,
  winnerCoins: Int,
  winnerPrize: Int,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(Color.White)
          .border(1.5.dp, Color(0xFFDDD6FE), RoundedCornerShape(22.dp))
          .padding(20.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.EmojiEvents,
        contentDescription = "Last Winner",
        tint = Color(0xFFF59E0B),
        modifier = Modifier.size(36.dp),
      )
      Text(
        text = "Last Tournament Winner",
        color = Color(0xFF1E1B4B),
        fontSize = 18.sp,
        fontWeight = FontWeight.Black,
      )
      if (winnerName.isNotBlank()) {
        Text(
          text = winnerName,
          color = Color(0xFF4F46E5),
          fontSize = 16.sp,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = "Collected ${formatCoins(winnerCoins)} coins • Won +${formatCoins(winnerPrize)} prize",
          color = Color(0xFF475569),
          fontSize = 13.sp,
          textAlign = TextAlign.Center,
        )
      } else {
        Text(
          text = "No completed tournament winner yet. Collect coins between 6:00 AM and 12:00 AM to win today's 5,000-coin prize pool!",
          color = Color(0xFF475569),
          fontSize = 13.sp,
          textAlign = TextAlign.Center,
        )
      }
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF60A5FA), Color(0xFF8B5CF6))))
            .clickable(onClick = onDismiss)
            .padding(vertical = 11.dp),
      ) {
        Text(
          text = "Got It",
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }
  }
}
