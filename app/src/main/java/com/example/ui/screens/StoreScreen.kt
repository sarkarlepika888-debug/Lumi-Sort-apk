package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.text.NumberFormat
import java.util.Locale

private fun formatStorePrice(price: Int): String =
  NumberFormat.getNumberInstance(Locale.US).format(price)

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
    ) {
      item(key = "hdr_glasses", contentType = "header") {
        SectionHeader(
          title = stringResource(R.string.store_glasses_title),
          subtitle = stringResource(R.string.store_glasses_sub),
          subtitleColor = GoldAccent,
        )
      }

      // Single-column vertical list of glasses (one after another)
      items(GlassDesign.entries, key = { "glass_${it.id}" }, contentType = { "glass" }) { design ->
        val owned = design.id in progress.unlockedShapes
        val active = progress.activeShape == design
        GlassStoreRowCard(
          design = design,
          active = active,
          owned = owned,
          price = discountedPrice(design.price),
          onClick = { onSelectOrBuyGlass(design) },
        )
      }

      item(key = "hdr_themes", contentType = "header") {
        Spacer(modifier = Modifier.height(10.dp))
        SectionHeader(
          title = stringResource(R.string.store_themes_title),
          subtitle = stringResource(R.string.store_themes_sub),
          subtitleColor = SkyAccent,
        )
      }

      // Themes section directly below glasses with crisp cropped background artwork
      items(BgTheme.entries, key = { "theme_${it.id}" }, contentType = { "theme" }) { theme ->
        val owned = theme.id in progress.unlockedThemes
        val active = progress.activeTheme == theme
        ThemeStoreRowCard(
          theme = theme,
          active = active,
          owned = owned,
          price = discountedPrice(theme.price),
          onClick = { onSelectOrBuyTheme(theme) },
        )
      }

      item(key = "footer_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(18.dp)) }
    }
  }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, subtitleColor: Color) {
  Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.ExtraBold,
      color = Color(0xFFF1F5F9),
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
private fun GlassStoreRowCard(
  design: GlassDesign,
  active: Boolean,
  owned: Boolean,
  price: Int,
  onClick: () -> Unit,
) {
  val cardShape = RoundedCornerShape(22.dp)
  val borderColor =
    when {
      active -> EmeraldAccent
      design == GlassDesign.CRYSTAL_VIAL -> GoldAccent.copy(alpha = 0.72f)
      else -> PanelBorder
    }
  val bgBrush =
    if (active) {
      Brush.horizontalGradient(
        listOf(EmeraldAccent.copy(alpha = 0.24f), Color(0x990F172A))
      )
    } else {
      Brush.horizontalGradient(
        listOf(Color(0xC01E293B), Color(0xB30F172A))
      )
    }

  val previewColors =
    when (design) {
      GlassDesign.CLASSIC -> listOf(1, 0, 2)
      GlassDesign.SQUARE_BOTTLE -> listOf(1, 7, 3)
      GlassDesign.ROUND_FLASK -> listOf(7, 4, 1)
      GlassDesign.MILK_BOTTLE -> listOf(2, 6, 3)
      GlassDesign.HONEY_JAR -> listOf(3, 5, 3)
      GlassDesign.CRYSTAL_VIAL -> listOf(4, 7, 1)
    }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(cardShape)
        .background(bgBrush)
        .border(if (active) 2.dp else 1.dp, borderColor, cardShape)
        .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    // Consistent cartoon glass preview frame
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(width = 76.dp, height = 86.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.radialGradient(
              listOf(design.accentColor.copy(alpha = 0.26f), Color(0x660B1120))
            )
          )
          .border(1.dp, design.accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
    ) {
      GlassTubeView(
        tube = TubeState(previewColors),
        design = design,
        isSelected = false,
        isPouringSource = false,
        pourTiltDirection = 0f,
        tubeWidth = 42.dp,
        tubeHeight = 68.dp,
        interactive = false,
      )
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.weight(1f),
    ) {
      Text(
        text = design.displayName,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = design.subtitle,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = design.accentColor,
        maxLines = 1,
      )
      if (!owned && price > 0) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          StylishCoinIcon(size = 15.dp)
          Text(
            text = "${formatStorePrice(price)} Coins",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFFEF08A),
          )
        }
      } else {
        Text(
          text = if (active) "Active in Game" else "Unlocked",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = if (active) EmeraldAccent else Color(0xFFCBD5E1),
        )
      }
    }

    StoreActionPill(
      active = active,
      owned = owned,
      price = price,
      testTag = "store_glass_${design.id}",
      onClick = onClick,
    )
  }
}

@Composable
private fun ThemeStoreRowCard(
  theme: BgTheme,
  active: Boolean,
  owned: Boolean,
  price: Int,
  onClick: () -> Unit,
) {
  val cardShape = RoundedCornerShape(22.dp)
  val borderColor =
    when {
      active -> EmeraldAccent
      theme == BgTheme.ROYAL_GOLD -> GoldAccent.copy(alpha = 0.78f)
      else -> PanelBorder
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(104.dp)
        .clip(cardShape)
        .border(if (active) 2.dp else 1.dp, borderColor, cardShape),
  ) {
    if (theme.drawableRes != null) {
      Image(
        painter = painterResource(id = theme.drawableRes),
        contentDescription = theme.displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.linearGradient(listOf(theme.midColor, theme.topColor, theme.bottomColor))
            )
      )
    }

    // Contrast scrim so title, price, and button stay crisp on bright artwork
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.horizontalGradient(
              listOf(
                Color(0xB8070B18),
                Color(0x70070B18),
                Color(0x99070B18),
              )
            )
          )
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.weight(1f),
      ) {
        Text(
          text = theme.displayName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Black,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!owned && price > 0) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            StylishCoinIcon(size = 15.dp)
            Text(
              text = "${formatStorePrice(price)} Coins",
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFFFEF08A),
            )
          }
        } else {
          Text(
            text = if (active) "Applied on Home & Game" else "Unlocked Theme",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) EmeraldAccent else Color(0xFFE2E8F0),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      StoreActionPill(
        active = active,
        owned = owned,
        price = price,
        testTag = "store_theme_${theme.id}",
        onClick = onClick,
      )
    }
  }
}

@Composable
private fun StoreActionPill(
  active: Boolean,
  owned: Boolean,
  price: Int,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.testTag(testTag)
        .widthIn(min = 98.dp)
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          if (active) Brush.horizontalGradient(listOf(EmeraldAccent, EmeraldAccent))
          else Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5)))
        )
        .clickable(enabled = !active, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    if (!active && !owned) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        StylishCoinIcon(size = 15.dp)
        Text(
          text = formatStorePrice(price),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Black,
          color = Color(0xFFFEF08A),
        )
      }
    } else {
      Text(
        text = if (active) "Equipped" else "Equip",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Black,
        color = if (active) Color(0xFF052E16) else Color.White,
      )
    }
  }
}
