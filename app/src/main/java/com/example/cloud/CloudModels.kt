package com.example.cloud

import androidx.annotation.Keep
import com.example.game.AdminConfig
import com.example.game.GameConstants
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudAppConfigDoc(
  @DocumentId val id: String = "",
  val adsEnabled: Boolean = true,
  val bannerEnabled: Boolean = true,
  val interstitialEnabled: Boolean = true,
  val rewardedEnabled: Boolean = true,
  val bannerAdUnitId: String = GameConstants.DEFAULT_BANNER_ID,
  val interstitialAdUnitId: String = GameConstants.DEFAULT_INTERSTITIAL_ID,
  val rewardedAdUnitId: String = GameConstants.DEFAULT_REWARDED_ID,
  val interstitialFrequency: Long = 3L,
  val levelWinCoins: Long = GameConstants.LEVEL_WIN_COINS.toLong(),
  val specialOfferCoins: Long = 100L,
  val freeCoinsBonus: Long = 25L,
  val tournamentPrizePool: Long = GameConstants.TOURNAMENT_PRIZE_POOL.toLong(),
  val storeDiscountPercent: Long = 0L,
  val dailyBonusMultiplier: Long = 1L,
  val dailyBonusEnabled: Boolean = true,
  val storeEnabled: Boolean = true,
  val leaderboardEnabled: Boolean = true,
  val specialOfferEnabled: Boolean = true,
  val hintsEnabled: Boolean = true,
  val extraGlassEnabled: Boolean = true,
  val skipLevelEnabled: Boolean = true,
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "LumiSort is updating with exciting new features. Back soon!",
  val announcementEnabled: Boolean = false,
  val announcementText: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toDomain(): AdminConfig =
    AdminConfig(
      adsEnabled = adsEnabled,
      bannerEnabled = bannerEnabled,
      interstitialEnabled = interstitialEnabled,
      rewardedEnabled = rewardedEnabled,
      bannerAdUnitId = bannerAdUnitId.ifBlank { GameConstants.DEFAULT_BANNER_ID },
      interstitialAdUnitId = interstitialAdUnitId.ifBlank { GameConstants.DEFAULT_INTERSTITIAL_ID },
      rewardedAdUnitId = rewardedAdUnitId.ifBlank { GameConstants.DEFAULT_REWARDED_ID },
      interstitialFrequency = interstitialFrequency.toInt().coerceIn(1, 20),
      levelWinCoins = levelWinCoins.toInt().coerceIn(1, 5000),
      specialOfferCoins = specialOfferCoins.toInt().coerceIn(1, 5000),
      freeCoinsBonus = freeCoinsBonus.toInt().coerceIn(1, 2000),
      tournamentPrizePool = tournamentPrizePool.toInt().coerceIn(100, 1_000_000),
      storeDiscountPercent = storeDiscountPercent.toInt().coerceIn(0, 90),
      dailyBonusMultiplier = dailyBonusMultiplier.toInt().coerceIn(1, 10),
      dailyBonusEnabled = dailyBonusEnabled,
      storeEnabled = storeEnabled,
      leaderboardEnabled = leaderboardEnabled,
      specialOfferEnabled = specialOfferEnabled,
      hintsEnabled = hintsEnabled,
      extraGlassEnabled = extraGlassEnabled,
      skipLevelEnabled = skipLevelEnabled,
      maintenanceMode = maintenanceMode,
      maintenanceMessage = maintenanceMessage.take(240),
      announcementEnabled = announcementEnabled,
      announcementText = announcementText.take(200),
    )
}

@Keep
@IgnoreExtraProperties
data class CloudPlayerAnalyticsDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val countryCode: String = "ZZ",
  val countryName: String = "Unknown",
  val timeZoneRegion: String = "UTC",
  val appVersion: String = "1.0",
  val unlockedLevel: Long = 1L,
  val coins: Long = 0L,
  val activeDayKey: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val lastSeenAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudLeaderboardEntryDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val playerName: String = "Player",
  val avatarId: String = "panda",
  val currentLevel: Long = 1L,
  val dailyCoinsEarned: Long = 0L,
  val dayKey: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
