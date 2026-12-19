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
data class CloudAdminControlsDoc(
  @DocumentId val id: String = "",
  val ads_on: Boolean = true,
  val banner_ads_on: Boolean = true,
  val interstitial_ads_on: Boolean = true,
  val rewarded_ads_on: Boolean = true,
  val admob_enabled: Boolean = true,
  val monetag_enabled: Boolean = false,
  val adsterra_enabled: Boolean = false,
  val banner_ad_unit_id: String = GameConstants.DEFAULT_BANNER_ID,
  val interstitial_ad_unit_id: String = GameConstants.DEFAULT_INTERSTITIAL_ID,
  val rewarded_ad_unit_id: String = GameConstants.DEFAULT_REWARDED_ID,
  val monetag_zone_id: String = "",
  val adsterra_key: String = "",
  val interstitial_after_level: Long = 3L,
  val level_win_coins: Long = GameConstants.LEVEL_WIN_COINS.toLong(),
  val daily_bonus_coins: Long = 10L,
  val double_coin_multiplier: Long = 2L,
  val special_offer_coins: Long = 100L,
  val free_coins_bonus: Long = 25L,
  val tournament_prize_pool: Long = GameConstants.TOURNAMENT_PRIZE_POOL.toLong(),
  val store_discount_percent: Long = 0L,
  val daily_bonus_enabled: Boolean = true,
  val store_enabled: Boolean = true,
  val leaderboard_enabled: Boolean = true,
  val special_offer_enabled: Boolean = true,
  val hints_enabled: Boolean = true,
  val extra_glass_enabled: Boolean = true,
  val skip_level_enabled: Boolean = true,
  val maintenance_mode: Boolean = false,
  val maintenance_message: String = "LumiSort is updating with exciting new features. Back soon!",
  val home_notice_enabled: Boolean = false,
  val home_notice_banner: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toDomain(): AdminConfig =
    AdminConfig(
      adsEnabled = ads_on,
      bannerEnabled = banner_ads_on,
      interstitialEnabled = interstitial_ads_on,
      rewardedEnabled = rewarded_ads_on,
      admobEnabled = admob_enabled,
      monetagEnabled = monetag_enabled,
      adsterraEnabled = adsterra_enabled,
      bannerAdUnitId = banner_ad_unit_id.ifBlank { GameConstants.DEFAULT_BANNER_ID },
      interstitialAdUnitId =
        interstitial_ad_unit_id.ifBlank { GameConstants.DEFAULT_INTERSTITIAL_ID },
      rewardedAdUnitId = rewarded_ad_unit_id.ifBlank { GameConstants.DEFAULT_REWARDED_ID },
      monetagZoneId = monetag_zone_id.take(120),
      adsterraKey = adsterra_key.take(120),
      interstitialFrequency = interstitial_after_level.toInt().coerceIn(1, 20),
      levelWinCoins = level_win_coins.toInt().coerceIn(1, 5000),
      dailyBonusCoins = daily_bonus_coins.toInt().coerceIn(1, 5000),
      doubleCoinMultiplier = double_coin_multiplier.toInt().coerceIn(1, 10),
      specialOfferCoins = special_offer_coins.toInt().coerceIn(1, 5000),
      freeCoinsBonus = free_coins_bonus.toInt().coerceIn(1, 2000),
      tournamentPrizePool = tournament_prize_pool.toInt().coerceIn(100, 1_000_000),
      storeDiscountPercent = store_discount_percent.toInt().coerceIn(0, 90),
      dailyBonusMultiplier = 1,
      dailyBonusEnabled = daily_bonus_enabled,
      storeEnabled = store_enabled,
      leaderboardEnabled = leaderboard_enabled,
      specialOfferEnabled = special_offer_enabled,
      hintsEnabled = hints_enabled,
      extraGlassEnabled = extra_glass_enabled,
      skipLevelEnabled = skip_level_enabled,
      maintenanceMode = maintenance_mode,
      maintenanceMessage = maintenance_message.take(240),
      announcementEnabled = home_notice_enabled,
      announcementText = home_notice_banner.take(200),
    )
}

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
  val playerName: String = "",
  val level: Long = 1L,
  val unlockedLevel: Long = 1L,
  val coins: Long = 0L,
  val online: Boolean = false,
  val city: String = "Unknown",
  val countryCode: String = "ZZ",
  val countryName: String = "Unknown",
  val timeZoneRegion: String = "UTC",
  val installSource: String = "Unknown",
  val appVersion: String = "1.0",
  val activeDayKey: String = "",
  val firstActiveDayKey: String = "",
  val sessionsCount: Long = 1L,
  val cameBack: Boolean = false,
  val banned: Boolean = false,
  val banReason: String = "",
  val adminCoinBalance: Long = 0L,
  val adminCoinSyncId: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val lastActive: Timestamp? = null,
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
