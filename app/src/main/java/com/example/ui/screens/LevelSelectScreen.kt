package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameConstants
import com.example.game.SavedProgress
import com.example.ui.components.CoinPill
import com.example.ui.components.HudIconButton
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent

@Composable
fun LevelSelectScreen(
  progress: SavedProgress,
  onBack: () -> Unit,
  onOpenCoins: () -> Unit,
  onSelectLevel: (Int) -> Unit,
  onLockedTap: () -> Unit,
) {
  BackHandler(onBack = onBack)

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
  ) {
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HudIconButton(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          onClick = onBack,
          testTag = "levels_back_button",
        )
        Text(
          text = stringResource(R.string.levels_title),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Black,
          color = Color.White,
        )
      }
      CoinPill(coins = progress.coins, onClick = onOpenCoins)
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 76.dp),
      contentPadding = PaddingValues(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
    ) {
      items(
        count = GameConstants.TOTAL_LEVELS,
        key = { index -> index + 1 },
        contentType = { "level_tile" },
      ) { index ->
        val lvl = index + 1
        val unlocked = lvl <= progress.unlockedLevel
        val completed = lvl in progress.completedLevels
        val shape = RoundedCornerShape(18.dp)

        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.testTag("level_card_$lvl")
              .aspectRatio(1f)
              .alpha(if (unlocked) 1f else 0.48f)
              .clip(shape)
              .background(
                Brush.linearGradient(
                  listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))
                )
              )
              .border(
                width = if (lvl == progress.unlockedLevel) 2.dp else 1.dp,
                color =
                  when {
                    lvl == progress.unlockedLevel -> GoldAccent
                    unlocked -> EmeraldAccent.copy(alpha = 0.55f)
                    else -> Color.White.copy(alpha = 0.2f)
                  },
                shape = shape,
              )
              .clickable {
                if (unlocked) onSelectLevel(lvl) else onLockedTap()
              },
        ) {
          if (unlocked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = lvl.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
              )
              if (completed) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = "Completed",
                  tint = EmeraldAccent,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          } else {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Locked",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = lvl.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}
