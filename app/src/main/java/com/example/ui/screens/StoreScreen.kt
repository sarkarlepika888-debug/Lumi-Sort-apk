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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.game.BgTheme
import com.example.game.GlassDesign
import com.example.game.SavedProgress
import com.example.game.TubeState
import com.example.ui.components.CoinPill
import com.example.ui.components.GlassTubeView
import com.example.ui.components.HudIconButton
import com.example.ui.components.StylishCoinIcon
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.SkyAccent

@Composable
fun StoreScreen(
  progress: SavedProgress,
  onBack: () -> Unit,
  onOpenCoins: () -> Unit,
  onSelectOrBuyGlass: (GlassDesign) -> Unit,
  onSelectOrBuyTheme: (BgTheme) -> Unit,
) {
  BackHandler(onBack = onBack)

  val discountPercent = progress.adminConfig.storeDiscountPercent.coerceIn(0, 90)
  fun discountedPrice(basePrice: Int): Int =
    if (basePrice <= 0 || discountPercent <= 0) basePrice
    else ((basePrice * (100 - discountPercent)) / 100.0).toInt().coerceAtLeast(1)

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
          testTag = "store_back_button",
        )
        Text(
          text = stringResource(R.string.store_title),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
        )
        if (discountPercent > 0) {
          Text(
            text = "$discountPercent% OFF",
            color = Color(0xFF052E16),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(GoldAccent)
                .padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
      CoinPill(coins = progress.coins, onClick = onOpenCoins)
    }

    LazyColumn(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
    ) {
      item {
        SectionHeader(
          title = stringResource(R.string.store_glasses_title),
          subtitle = stringResource(R.string.store_glasses_sub),
          subtitleColor = GoldAccent,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          GlassDesign.entries.chunked(2).forEach { rowItems ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              rowItems.forEach { design ->
                val owned = design.id in progress.unlockedShapes
                val active = progress.activeShape == design
                StoreItemCard(
                  title = design.displayName,
                  active = active,
                  owned = owned,
                  price = discountedPrice(design.price),
                  testTag = "store_glass_${design.id}",
                  onClick = { onSelectOrBuyGlass(design) },
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(78.dp),
                  ) {
                    GlassTubeView(
                      tube = TubeState(listOf(1, 0)),
                      design = design,
                      isSelected = false,
                      isPouringSource = false,
                      pourTiltDirection = 0f,
                      interactive = false,
                      modifier = Modifier.scale(0.56f),
                    )
                  }
                }
              }
              if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      item {
        SectionHeader(
          title = stringResource(R.string.store_themes_title),
          subtitle = stringResource(R.string.store_themes_sub),
          subtitleColor = SkyAccent,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          BgTheme.entries.chunked(2).forEach { rowItems ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              rowItems.forEach { theme ->
                val owned = theme.id in progress.unlockedThemes
                val active = progress.activeTheme == theme
                StoreItemCard(
                  title = theme.displayName,
                  active = active,
                  owned = owned,
                  price = discountedPrice(theme.price),
                  testTag = "store_theme_${theme.id}",
                  onClick = { onSelectOrBuyTheme(theme) },
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                          Brush.linearGradient(listOf(theme.midColor, theme.topColor))
                        )
                        .border(
                          1.dp,
                          Color.White.copy(alpha = 0.24f),
                          RoundedCornerShape(12.dp),
                        ),
                  ) {
                    Text(
                      text = theme.displayName,
                      color = Color.White,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.ExtraBold,
                    )
                  }
                }
              }
              if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, subtitleColor: Color) {
  Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.ExtraBold,
      color = Color(0xFFE2E8F0),
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = subtitleColor,
    )
  }
}

@Composable
private fun StoreItemCard(
  title: String,
  active: Boolean,
  owned: Boolean,
  price: Int,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  preview: @Composable () -> Unit,
) {
  val cardShape = RoundedCornerShape(20.dp)
  val borderColor = if (active) EmeraldAccent else PanelBorder
  val bgBrush =
    if (active) {
      Brush.verticalGradient(
        listOf(EmeraldAccent.copy(alpha = 0.2f), EmeraldAccent.copy(alpha = 0.08f))
      )
    } else {
      Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.03f))
      )
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier =
      modifier
        .clip(cardShape)
        .background(bgBrush)
        .border(1.dp, borderColor, cardShape)
        .padding(12.dp),
  ) {
    preview()
    Text(
      text = title,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White,
    )
    val btnLabel =
      when {
        active -> "Equipped"
        owned -> "Select"
        else -> "Buy ($price)"
      }
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.testTag(testTag)
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            if (active) Brush.horizontalGradient(listOf(EmeraldAccent, EmeraldAccent))
            else Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5)))
          )
          .clickable(enabled = !active, onClick = onClick)
          .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
    if (!active && !owned) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Buy",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
        )
        StylishCoinIcon(size = 16.dp)
        Text(
          text = "$price",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color(0xFFFEF08A),
        )
      }
    } else {
      Text(
        text = btnLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.ExtraBold,
        color = if (active) Color(0xFF052E16) else Color.White,
      )
    }
    }
  }
}
