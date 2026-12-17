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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AdminConfig
import com.example.game.GameUiState
import com.example.game.NetworkStatus
import com.example.ui.components.HudIconButton
import com.example.ui.components.StylishCoinIcon
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TextMuted

@Composable
fun AdminPanelScreen(
  uiState: GameUiState,
  onBack: () -> Unit,
  onReloadAds: () -> Unit,
  onAddCoins: (Int) -> Unit,
  onSetCoins: (Int) -> Unit,
  onSetTools: (undos: Int, hints: Int, extraGlasses: Int) -> Unit,
  onUnlockAllLevels: () -> Unit,
  onJumpToLevel: (Int) -> Unit,
  onUnlockAllStore: () -> Unit,
  onResetDailyBonus: () -> Unit,
  onResetTutorial: () -> Unit,
  onUpdateConfig: ((AdminConfig) -> AdminConfig) -> Unit,
  onResetAdIds: () -> Unit,
  onResetAllProgress: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val progress = uiState.progress
  val admin = progress.adminConfig

  var coinInput by remember(progress.coins) { mutableStateOf(progress.coins.toString()) }
  var jumpLevelInput by remember(progress.currentLevel) { mutableStateOf(progress.currentLevel.toString()) }
  var winCoinsInput by remember(admin.levelWinCoins) { mutableStateOf(admin.levelWinCoins.toString()) }
  var bannerIdInput by remember(admin.bannerAdUnitId) { mutableStateOf(admin.bannerAdUnitId) }
  var interstitialIdInput by remember(admin.interstitialAdUnitId) { mutableStateOf(admin.interstitialAdUnitId) }
  var rewardedIdInput by remember(admin.rewardedAdUnitId) { mutableStateOf(admin.rewardedAdUnitId) }
  var pinInput by remember(admin.adminPin) { mutableStateOf(admin.adminPin) }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
  ) {
    // Top Header
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).padding(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        HudIconButton(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          onClick = onBack,
          testTag = "admin_back_button",
        )
        Icon(
          imageVector = Icons.Filled.AdminPanelSettings,
          contentDescription = null,
          tint = GoldAccent,
          modifier = Modifier.size(24.dp),
        )
        Text(
          text = "Admin Panel",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Black,
          color = Color.White,
        )
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
    ) {
      // 1. Live Dashboard Overview
      item {
        AdminSectionCard(title = "Live Game & Network Status") {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            StatTile("Coins", "${progress.coins}", GoldAccent, Modifier.weight(1f))
            StatTile("Unlocked", "Lv ${progress.unlockedLevel}/100", EmeraldAccent, Modifier.weight(1f))
            StatTile("Cleared", "${progress.completedLevels.size}", SkyAccent, Modifier.weight(1f))
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            StatTile("Skipped", "${progress.skippedLevels.size}", Color(0xFFF97316), Modifier.weight(1f))
            StatTile(
              "Network",
              when (uiState.networkStatus) {
                NetworkStatus.ONLINE -> "Online"
                NetworkStatus.SLOW -> "Slow"
                NetworkStatus.OFFLINE -> "Offline"
              },
              when (uiState.networkStatus) {
                NetworkStatus.ONLINE -> EmeraldAccent
                NetworkStatus.SLOW -> GoldAccent
                NetworkStatus.OFFLINE -> Color(0xFFEF4444)
              },
              Modifier.weight(1f),
            )
            StatTile(
              "Ads Mode",
              if (admin.adsEnabled) "Active" else "Paused",
              if (admin.adsEnabled) EmeraldAccent else TextMuted,
              Modifier.weight(1f),
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          AdminActionButton(
            label = "Reload AdMob Ads Now",
            icon = Icons.Filled.Refresh,
            brush = Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5))),
            onClick = onReloadAds,
          )
        }
      }

      // 2. AdMob Controls & Unit IDs
      item {
        AdminSectionCard(title = "AdMob & Ad Unit Controls") {
          AdminToggleRow(
            label = "Master Ads Enabled",
            checked = admin.adsEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(adsEnabled = enabled) } },
          )
          AdminToggleRow(
            label = "Bottom Banner Ad",
            checked = admin.bannerEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(bannerEnabled = enabled) } },
          )
          AdminToggleRow(
            label = "Interstitial Ads (Level Win)",
            checked = admin.interstitialEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(interstitialEnabled = enabled) } },
          )
          AdminToggleRow(
            label = "Rewarded Video Ads",
            checked = admin.rewardedEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(rewardedEnabled = enabled) } },
          )

          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          ) {
            Text(
              text = "Interstitial Every ${admin.interstitialFrequency} Levels",
              color = Color.White,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MiniPillButton("-") {
                val next = (admin.interstitialFrequency - 1).coerceAtLeast(1)
                onUpdateConfig { it.copy(interstitialFrequency = next) }
              }
              MiniPillButton("+") {
                val next = (admin.interstitialFrequency + 1).coerceAtMost(10)
                onUpdateConfig { it.copy(interstitialFrequency = next) }
              }
            }
          }

          AdminTextField(
            value = bannerIdInput,
            onValueChange = { bannerIdInput = it },
            label = "Banner Ad Unit ID",
          )
          AdminTextField(
            value = interstitialIdInput,
            onValueChange = { interstitialIdInput = it },
            label = "Interstitial Ad Unit ID",
          )
          AdminTextField(
            value = rewardedIdInput,
            onValueChange = { rewardedIdInput = it },
            label = "Rewarded Ad Unit ID",
          )

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "Save Ad IDs",
                brush = Brush.horizontalGradient(listOf(EmeraldAccent, Color(0xFF059669))),
                onClick = {
                  onUpdateConfig {
                    it.copy(
                      bannerAdUnitId = bannerIdInput.trim(),
                      interstitialAdUnitId = interstitialIdInput.trim(),
                      rewardedAdUnitId = rewardedIdInput.trim(),
                    )
                  }
                  onReloadAds()
                },
              )
            }
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "Reset Test IDs",
                brush = Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF334155))),
                onClick = onResetAdIds,
              )
            }
          }
        }
      }

      // 3. Economy, Coins & Tools
      item {
        AdminSectionCard(title = "Coins, Rewards & Tools") {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            StylishCoinIcon(size = 24.dp)
            Text(
              text = "Quick Coin Controls:",
              color = Color.White,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "+100",
                brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706))),
                onClick = { onAddCoins(100) },
              )
            }
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "+500",
                brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706))),
                onClick = { onAddCoins(500) },
              )
            }
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "+5000",
                brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706))),
                onClick = { onAddCoins(5000) },
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              AdminTextField(
                value = coinInput,
                onValueChange = { coinInput = it.filter { ch -> ch.isDigit() } },
                label = "Set Exact Coins",
                numeric = true,
              )
            }
            Box(modifier = Modifier.widthIn(min = 96.dp)) {
              AdminActionButton(
                label = "Apply",
                brush = Brush.horizontalGradient(listOf(EmeraldAccent, Color(0xFF059669))),
                onClick = { coinInput.toIntOrNull()?.let(onSetCoins) },
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              AdminTextField(
                value = winCoinsInput,
                onValueChange = { winCoinsInput = it.filter { ch -> ch.isDigit() } },
                label = "Win Reward Coins",
                numeric = true,
              )
            }
            Box(modifier = Modifier.widthIn(min = 96.dp)) {
              AdminActionButton(
                label = "Save",
                brush = Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5))),
                onClick = {
                  val amt = (winCoinsInput.toIntOrNull() ?: 25).coerceIn(5, 1000)
                  onUpdateConfig { it.copy(levelWinCoins = amt) }
                },
              )
            }
          }

          // Tool counts
          ToolStepperRow("Undo Count", progress.undos) { newVal ->
            onSetTools(newVal, progress.hints, progress.extraGlasses)
          }
          ToolStepperRow("Hint Count", progress.hints) { newVal ->
            onSetTools(progress.undos, newVal, progress.extraGlasses)
          }
          ToolStepperRow("+Glass Count", progress.extraGlasses) { newVal ->
            onSetTools(progress.undos, progress.hints, newVal)
          }
        }
      }

      // 4. Levels, Store & Bonus Controls
      item {
        AdminSectionCard(title = "Levels, Store & Daily Bonus") {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              AdminTextField(
                value = jumpLevelInput,
                onValueChange = { jumpLevelInput = it.filter { ch -> ch.isDigit() } },
                label = "Jump to Level (1-100)",
                numeric = true,
              )
            }
            Box(modifier = Modifier.widthIn(min = 104.dp)) {
              AdminActionButton(
                label = "Play",
                icon = Icons.Filled.PlayArrow,
                brush = Brush.horizontalGradient(listOf(EmeraldAccent, Color(0xFF059669))),
                onClick = { onJumpToLevel(jumpLevelInput.toIntOrNull() ?: 1) },
              )
            }
          }

          AdminActionButton(
            label = "Unlock All 100 Levels",
            icon = Icons.Filled.LockOpen,
            brush = Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5))),
            onClick = onUnlockAllLevels,
          )
          AdminActionButton(
            label = "Unlock All Glasses & Themes",
            icon = Icons.Filled.LockOpen,
            brush = Brush.horizontalGradient(listOf(Color(0xFF9333EA), Color(0xFF7E22CE))),
            onClick = onUnlockAllStore,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "Reset Daily Bonus",
                brush = Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF0284C7))),
                onClick = onResetDailyBonus,
              )
            }
            Box(modifier = Modifier.weight(1f)) {
              AdminActionButton(
                label = "Reset Tutorial",
                brush = Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF0284C7))),
                onClick = onResetTutorial,
              )
            }
          }
        }
      }

      // 5. Security & Reset
      item {
        AdminSectionCard(title = "Admin PIN & Data Reset") {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              AdminTextField(
                value = pinInput,
                onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(8) },
                label = "Admin PIN",
                numeric = true,
              )
            }
            Box(modifier = Modifier.widthIn(min = 104.dp)) {
              AdminActionButton(
                label = "Update PIN",
                brush = Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF334155))),
                onClick = {
                  if (pinInput.length >= 4) {
                    onUpdateConfig { it.copy(adminPin = pinInput) }
                  }
                },
              )
            }
          }
          AdminActionButton(
            label = "Reset All Player Progress",
            icon = Icons.Filled.Restore,
            brush = Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C))),
            onClick = onResetAllProgress,
          )
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun AdminSectionCard(title: String, content: @Composable () -> Unit) {
  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(Color.White.copy(alpha = 0.07f))
        .border(1.dp, PanelBorder, RoundedCornerShape(20.dp))
        .padding(16.dp),
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Black,
      color = SkyAccent,
      letterSpacing = 0.7.sp,
    )
    content()
  }
}

@Composable
private fun StatTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(Color.Black.copy(alpha = 0.25f))
        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
        .padding(vertical = 10.dp, horizontal = 6.dp),
  ) {
    Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    Text(text = value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
  }
}

@Composable
private fun AdminToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = label,
      color = Color.White,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = EmeraldAccent,
        ),
    )
  }
}

@Composable
private fun ToolStepperRow(label: String, count: Int, onChange: (Int) -> Unit) {
  Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = "$label: $count",
      color = Color.White,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      MiniPillButton("-1") { onChange((count - 1).coerceAtLeast(0)) }
      MiniPillButton("+3") { onChange(count + 3) }
      MiniPillButton("+10") { onChange(count + 10) }
    }
  }
}

@Composable
private fun MiniPillButton(text: String, onClick: () -> Unit) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.heightIn(min = 38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Color.White.copy(alpha = 0.12f))
        .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    Text(text = text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
  }
}

@Composable
private fun AdminTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  numeric: Boolean = false,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = true,
    label = { Text(label, fontSize = 12.sp) },
    keyboardOptions =
      if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = SkyAccent,
        unfocusedBorderColor = PanelBorder,
        focusedLabelColor = SkyAccent,
        unfocusedLabelColor = TextMuted,
      ),
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
private fun AdminActionButton(
  label: String,
  brush: Brush,
  onClick: () -> Unit,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(brush)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
    }
    Text(
      text = label,
      color = Color.White,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.ExtraBold,
      maxLines = 1,
    )
  }
}
