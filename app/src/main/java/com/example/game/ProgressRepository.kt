package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lumisort_prefs")

class ProgressRepository(private val context: Context) {

  private object Keys {
    val COINS = intPreferencesKey("coins")
    val PLAYER_NAME = stringPreferencesKey("player_name")
    val PLAYER_AVATAR = stringPreferencesKey("player_avatar")
    val PLAYER_BANNER = stringPreferencesKey("player_banner")
    val DAILY_TOURNAMENT_DAY_KEY = stringPreferencesKey("daily_tournament_day_key")
    val DAILY_COINS_EARNED = intPreferencesKey("daily_coins_earned")
    val LAST_CLAIMED_TOURNAMENT_DAY_KEY = stringPreferencesKey("last_claimed_tournament_day_key")
    val LAST_WINNER_NAME = stringPreferencesKey("last_winner_name")
    val LAST_WINNER_COINS = intPreferencesKey("last_winner_coins")
    val LAST_WINNER_PRIZE = intPreferencesKey("last_winner_prize")
    val LEADERBOARD_AD_COUNTER = intPreferencesKey("leaderboard_ad_counter")
    val CURRENT_LEVEL = intPreferencesKey("current_level")
    val UNLOCKED_LEVEL = intPreferencesKey("unlocked_level")
    val COMPLETED_LEVELS = stringSetPreferencesKey("completed_levels")
    val SKIPPED_LEVELS = stringSetPreferencesKey("skipped_levels")
    val SOUND_ON = booleanPreferencesKey("sound_on")
    val UNDOS = intPreferencesKey("undos")
    val HINTS = intPreferencesKey("hints")
    val EXTRA_GLASSES = intPreferencesKey("extra_glasses")
    val ACTIVE_SHAPE = stringPreferencesKey("active_shape")
    val UNLOCKED_SHAPES = stringSetPreferencesKey("unlocked_shapes")
    val ACTIVE_THEME = stringPreferencesKey("active_theme")
    val UNLOCKED_THEMES = stringSetPreferencesKey("unlocked_themes")
    val TUTORIAL_DONE = booleanPreferencesKey("tutorial_done")
    val BONUS_DAY_INDEX = intPreferencesKey("bonus_day_index")
    val LAST_BONUS_DAY_STR = stringPreferencesKey("last_bonus_day_str")
    val LAST_CLAIMED_DAY_INDEX = intPreferencesKey("last_claimed_day_index")

    // Admin Config Keys
    val ADS_ENABLED = booleanPreferencesKey("admin_ads_enabled")
    val BANNER_ENABLED = booleanPreferencesKey("admin_banner_enabled")
    val INTERSTITIAL_ENABLED = booleanPreferencesKey("admin_interstitial_enabled")
    val REWARDED_ENABLED = booleanPreferencesKey("admin_rewarded_enabled")
    val BANNER_ID = stringPreferencesKey("admin_banner_id")
    val INTERSTITIAL_ID = stringPreferencesKey("admin_interstitial_id")
    val REWARDED_ID = stringPreferencesKey("admin_rewarded_id")
    val INTERSTITIAL_FREQ = intPreferencesKey("admin_interstitial_freq")
    val LEVEL_WIN_COINS = intPreferencesKey("admin_level_win_coins")
    val SPECIAL_OFFER_COINS = intPreferencesKey("admin_special_offer_coins")
    val FREE_COINS_BONUS = intPreferencesKey("admin_free_coins_bonus")
    val TOURNAMENT_PRIZE_POOL = intPreferencesKey("admin_tournament_prize_pool")
    val STORE_DISCOUNT_PERCENT = intPreferencesKey("admin_store_discount_percent")
    val DAILY_BONUS_MULTIPLIER = intPreferencesKey("admin_daily_bonus_multiplier")
    val DAILY_BONUS_ENABLED = booleanPreferencesKey("admin_daily_bonus_enabled")
    val STORE_ENABLED = booleanPreferencesKey("admin_store_enabled")
    val LEADERBOARD_ENABLED = booleanPreferencesKey("admin_leaderboard_enabled")
    val SPECIAL_OFFER_ENABLED = booleanPreferencesKey("admin_special_offer_enabled")
    val HINTS_ENABLED = booleanPreferencesKey("admin_hints_enabled")
    val EXTRA_GLASS_ENABLED = booleanPreferencesKey("admin_extra_glass_enabled")
    val SKIP_LEVEL_ENABLED = booleanPreferencesKey("admin_skip_level_enabled")
    val MAINTENANCE_MODE = booleanPreferencesKey("admin_maintenance_mode")
    val MAINTENANCE_MESSAGE = stringPreferencesKey("admin_maintenance_message")
    val ANNOUNCEMENT_ENABLED = booleanPreferencesKey("admin_announcement_enabled")
    val ANNOUNCEMENT_TEXT = stringPreferencesKey("admin_announcement_text")
    val DAILY_BONUS_COINS = intPreferencesKey("admin_daily_bonus_coins")
    val DOUBLE_COIN_MULTIPLIER = intPreferencesKey("admin_double_coin_multiplier")
    val ADMOB_ENABLED = booleanPreferencesKey("admin_admob_enabled")
    val MONETAG_ENABLED = booleanPreferencesKey("admin_monetag_enabled")
    val ADSTERRA_ENABLED = booleanPreferencesKey("admin_adsterra_enabled")
    val MONETAG_ZONE_ID = stringPreferencesKey("admin_monetag_zone_id")
    val ADSTERRA_KEY = stringPreferencesKey("admin_adsterra_key")
    val TEST_ADS_ENABLED = booleanPreferencesKey("admin_test_ads_enabled")
    val TEST_ADS_DEVICE_ID = stringPreferencesKey("admin_test_ads_device_id")
    val ADMIN_COIN_SYNC_ID = intPreferencesKey("admin_coin_sync_id")
    val NEW_UPDATE_ENABLED = booleanPreferencesKey("admin_new_update_enabled")
    val UPDATE_VERSION = stringPreferencesKey("admin_update_version")
    val UPDATE_MESSAGE = stringPreferencesKey("admin_update_message")
    val UPDATE_LINK = stringPreferencesKey("admin_update_link")
    val ONESIGNAL_APP_ID = stringPreferencesKey("admin_onesignal_app_id")
    val PENDING_CLOUD_SYNC = booleanPreferencesKey("pending_cloud_sync")
    val LAST_CLOUD_SYNC_MS = longPreferencesKey("last_cloud_sync_ms")
    val LAST_SEEN_NOTIF_ID = stringPreferencesKey("last_seen_notif_id")
    val DISMISSED_NOTIF_IDS = stringSetPreferencesKey("dismissed_notif_ids")
    val LAST_ADMIN_LEVEL_SYNC_ID = intPreferencesKey("last_admin_level_sync_id")
    val INVITE_FRIEND_AD_COUNTER = intPreferencesKey("invite_friend_ad_counter")
    val REFERRAL_CODE = stringPreferencesKey("referral_code")
    val REFERRED_BY_CODE = stringPreferencesKey("referred_by_code")
    val PENDING_DEEP_LINK_REF = stringPreferencesKey("pending_deep_link_ref")
    val CLAIMED_REFERRAL_IDS = stringSetPreferencesKey("claimed_referral_ids")
    val REFERRAL_TOTAL_POINTS_EARNED = intPreferencesKey("referral_total_points_earned")
    val LEVEL_5_REFERRAL_REPORTED = booleanPreferencesKey("level_5_referral_reported")
    val FIRST_INSTALL_LOGGED = booleanPreferencesKey("first_install_logged")
    val INSTALL_SOURCE = stringPreferencesKey("install_source")
  }

  val progressFlow: Flow<SavedProgress> =
    context.dataStore.data.map { prefs ->
      val completedSet =
        prefs[Keys.COMPLETED_LEVELS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
      val skippedSet =
        prefs[Keys.SKIPPED_LEVELS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
      val maxCompletedNext =
        ((completedSet + skippedSet).maxOrNull()?.plus(1) ?: 1).coerceAtMost(GameConstants.TOTAL_LEVELS)
      val savedUnlocked = (prefs[Keys.UNLOCKED_LEVEL] ?: 1).coerceIn(1, GameConstants.TOTAL_LEVELS)
      val highestUnlocked = maxOf(savedUnlocked, maxCompletedNext)
      val savedCurrent = (prefs[Keys.CURRENT_LEVEL] ?: highestUnlocked).coerceIn(1, GameConstants.TOTAL_LEVELS)
      SavedProgress(
        coins = prefs[Keys.COINS] ?: 120,
        playerName = prefs[Keys.PLAYER_NAME] ?: "",
        playerAvatar = PlayerAvatar.fromId(prefs[Keys.PLAYER_AVATAR] ?: ""),
        playerBanner = PlayerBanner.fromId(prefs[Keys.PLAYER_BANNER] ?: PlayerBanner.RAINBOW_BUBBLES.id),
        dailyTournamentDayKey = prefs[Keys.DAILY_TOURNAMENT_DAY_KEY] ?: "",
        dailyCoinsEarned = prefs[Keys.DAILY_COINS_EARNED] ?: 0,
        lastClaimedTournamentDayKey = prefs[Keys.LAST_CLAIMED_TOURNAMENT_DAY_KEY] ?: "",
        lastWinnerName = prefs[Keys.LAST_WINNER_NAME] ?: "",
        lastWinnerCoins = prefs[Keys.LAST_WINNER_COINS] ?: 0,
        lastWinnerPrize = prefs[Keys.LAST_WINNER_PRIZE] ?: 0,
        leaderboardAdCounter = (prefs[Keys.LEADERBOARD_AD_COUNTER] ?: 0).coerceAtLeast(0),
        inviteFriendAdCounter = (prefs[Keys.INVITE_FRIEND_AD_COUNTER] ?: 0).coerceAtLeast(0),
        referralCode = prefs[Keys.REFERRAL_CODE] ?: "",
        referredByCode = prefs[Keys.REFERRED_BY_CODE] ?: "",
        referralTotalPointsEarned = (prefs[Keys.REFERRAL_TOTAL_POINTS_EARNED] ?: 0).coerceAtLeast(0),
        level5ReferralReported = prefs[Keys.LEVEL_5_REFERRAL_REPORTED] ?: false,
        currentLevel = maxOf(savedCurrent, highestUnlocked),
        unlockedLevel = highestUnlocked,
        completedLevels = completedSet,
        skippedLevels = skippedSet,
        soundOn = prefs[Keys.SOUND_ON] ?: true,
        undos = prefs[Keys.UNDOS] ?: 3,
        hints = prefs[Keys.HINTS] ?: 3,
        extraGlasses = prefs[Keys.EXTRA_GLASSES] ?: 3,
        activeShape = GlassDesign.fromId(prefs[Keys.ACTIVE_SHAPE] ?: GlassDesign.CLASSIC.id),
        unlockedShapes = prefs[Keys.UNLOCKED_SHAPES] ?: setOf(GlassDesign.CLASSIC.id),
        activeTheme = BgTheme.fromId(prefs[Keys.ACTIVE_THEME] ?: BgTheme.MIDNIGHT.id),
        unlockedThemes = prefs[Keys.UNLOCKED_THEMES] ?: setOf(BgTheme.MIDNIGHT.id),
        tutorialDone = prefs[Keys.TUTORIAL_DONE] ?: false,
        bonusDayIndex = prefs[Keys.BONUS_DAY_INDEX] ?: 0,
        lastBonusClaimDayStr = prefs[Keys.LAST_BONUS_DAY_STR] ?: "",
        lastClaimedDayIndex = prefs[Keys.LAST_CLAIMED_DAY_INDEX] ?: -1,
        adminCoinSyncId = prefs[Keys.ADMIN_COIN_SYNC_ID] ?: 0,
        adminConfig =
          AdminConfig(
            adsEnabled = prefs[Keys.ADS_ENABLED] ?: true,
            bannerEnabled = prefs[Keys.BANNER_ENABLED] ?: true,
            interstitialEnabled = prefs[Keys.INTERSTITIAL_ENABLED] ?: true,
            rewardedEnabled = prefs[Keys.REWARDED_ENABLED] ?: true,
            admobEnabled = prefs[Keys.ADMOB_ENABLED] ?: true,
            monetagEnabled = prefs[Keys.MONETAG_ENABLED] ?: false,
            adsterraEnabled = prefs[Keys.ADSTERRA_ENABLED] ?: false,
            bannerAdUnitId = prefs[Keys.BANNER_ID] ?: GameConstants.DEFAULT_BANNER_ID,
            interstitialAdUnitId = prefs[Keys.INTERSTITIAL_ID] ?: GameConstants.DEFAULT_INTERSTITIAL_ID,
            rewardedAdUnitId = prefs[Keys.REWARDED_ID] ?: GameConstants.DEFAULT_REWARDED_ID,
            monetagZoneId = prefs[Keys.MONETAG_ZONE_ID] ?: "",
            adsterraKey = prefs[Keys.ADSTERRA_KEY] ?: "",
            testAdsEnabled = prefs[Keys.TEST_ADS_ENABLED] ?: false,
            testAdsDeviceId = prefs[Keys.TEST_ADS_DEVICE_ID] ?: "",
            interstitialFrequency = prefs[Keys.INTERSTITIAL_FREQ] ?: 3,
            levelWinCoins = prefs[Keys.LEVEL_WIN_COINS] ?: GameConstants.LEVEL_WIN_COINS,
            dailyBonusCoins = prefs[Keys.DAILY_BONUS_COINS] ?: 10,
            doubleCoinMultiplier = prefs[Keys.DOUBLE_COIN_MULTIPLIER] ?: 2,
            specialOfferCoins = prefs[Keys.SPECIAL_OFFER_COINS] ?: 100,
            freeCoinsBonus = prefs[Keys.FREE_COINS_BONUS] ?: 25,
            tournamentPrizePool = prefs[Keys.TOURNAMENT_PRIZE_POOL] ?: GameConstants.TOURNAMENT_PRIZE_POOL,
            storeDiscountPercent = prefs[Keys.STORE_DISCOUNT_PERCENT] ?: 0,
            dailyBonusMultiplier = prefs[Keys.DAILY_BONUS_MULTIPLIER] ?: 1,
            dailyBonusEnabled = prefs[Keys.DAILY_BONUS_ENABLED] ?: true,
            storeEnabled = prefs[Keys.STORE_ENABLED] ?: true,
            leaderboardEnabled = prefs[Keys.LEADERBOARD_ENABLED] ?: true,
            specialOfferEnabled = prefs[Keys.SPECIAL_OFFER_ENABLED] ?: true,
            hintsEnabled = prefs[Keys.HINTS_ENABLED] ?: true,
            extraGlassEnabled = prefs[Keys.EXTRA_GLASS_ENABLED] ?: true,
            skipLevelEnabled = prefs[Keys.SKIP_LEVEL_ENABLED] ?: true,
            maintenanceMode = prefs[Keys.MAINTENANCE_MODE] ?: false,
            maintenanceMessage = prefs[Keys.MAINTENANCE_MESSAGE]
              ?: "LumiSort is updating with exciting new features. Back soon!",
            announcementEnabled = prefs[Keys.ANNOUNCEMENT_ENABLED] ?: false,
            announcementText = prefs[Keys.ANNOUNCEMENT_TEXT] ?: "",
            newUpdateEnabled = prefs[Keys.NEW_UPDATE_ENABLED] ?: false,
            updateVersion = prefs[Keys.UPDATE_VERSION] ?: "",
            updateMessage = prefs[Keys.UPDATE_MESSAGE] ?: "",
            updateLink = prefs[Keys.UPDATE_LINK] ?: "",
            oneSignalAppId = prefs[Keys.ONESIGNAL_APP_ID]?.trim().orEmpty().ifBlank { GameConstants.DEFAULT_ONESIGNAL_APP_ID },
          ),
      )
    }

  suspend fun getPendingCloudSync(): Boolean =
    context.dataStore.data.first()[Keys.PENDING_CLOUD_SYNC] ?: false

  suspend fun setPendingCloudSync(pending: Boolean, lastSyncMs: Long? = null) {
    context.dataStore.edit { prefs ->
      prefs[Keys.PENDING_CLOUD_SYNC] = pending
      if (lastSyncMs != null) {
        prefs[Keys.LAST_CLOUD_SYNC_MS] = lastSyncMs
      }
    }
  }

  suspend fun getLastCloudSyncMs(): Long =
    context.dataStore.data.first()[Keys.LAST_CLOUD_SYNC_MS] ?: 0L

  suspend fun getLastSeenNotifId(): String =
    context.dataStore.data.first()[Keys.LAST_SEEN_NOTIF_ID] ?: ""

  suspend fun setLastSeenNotifId(notifId: String) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_SEEN_NOTIF_ID] = notifId }
  }

  suspend fun getDismissedNotifIds(): Set<String> =
    context.dataStore.data.first()[Keys.DISMISSED_NOTIF_IDS]?.toSet() ?: emptySet()

  suspend fun addDismissedNotifId(notifId: String) {
    val clean = notifId.trim()
    if (clean.isEmpty()) return
    context.dataStore.edit { prefs ->
      val next = (prefs[Keys.DISMISSED_NOTIF_IDS]?.toMutableList() ?: mutableListOf())
      next.remove(clean)
      next.add(clean)
      while (next.size > 200) {
        next.removeAt(0)
      }
      prefs[Keys.DISMISSED_NOTIF_IDS] = next.toSet()
    }
  }

  suspend fun getLastAdminLevelSyncId(): Int =
    context.dataStore.data.first()[Keys.LAST_ADMIN_LEVEL_SYNC_ID] ?: 0

  suspend fun setLastAdminLevelSyncId(syncId: Int) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_ADMIN_LEVEL_SYNC_ID] = syncId }
  }

  suspend fun getPendingDeepLinkRef(): String =
    context.dataStore.data.first()[Keys.PENDING_DEEP_LINK_REF] ?: ""

  suspend fun setPendingDeepLinkRef(code: String) {
    context.dataStore.edit { prefs -> prefs[Keys.PENDING_DEEP_LINK_REF] = code.trim().uppercase() }
  }

  suspend fun getClaimedReferralIds(): Set<String> =
    context.dataStore.data.first()[Keys.CLAIMED_REFERRAL_IDS]?.toSet() ?: emptySet()

  suspend fun addClaimedReferralId(inviteeUid: String) {
    val clean = inviteeUid.trim()
    if (clean.isEmpty()) return
    context.dataStore.edit { prefs ->
      val next = (prefs[Keys.CLAIMED_REFERRAL_IDS]?.toMutableSet() ?: mutableSetOf())
      next.add(clean)
      prefs[Keys.CLAIMED_REFERRAL_IDS] = next
    }
  }

  suspend fun isFirstInstallLogged(): Boolean =
    context.dataStore.data.first()[Keys.FIRST_INSTALL_LOGGED] ?: false

  suspend fun setFirstInstallLogged(logged: Boolean, source: String? = null) {
    context.dataStore.edit { prefs ->
      prefs[Keys.FIRST_INSTALL_LOGGED] = logged
      if (!source.isNullOrBlank()) {
        prefs[Keys.INSTALL_SOURCE] = source.trim()
      }
    }
  }

  suspend fun getInstallSource(): String =
    context.dataStore.data.first()[Keys.INSTALL_SOURCE] ?: ""

  /**
   * Atomically guarantees that each installation receives ONE random name and ONE random avatar
   * on first launch, and never regenerates or overwrites them on subsequent launches.
   */
  suspend fun ensureStableProfile(): Pair<String, PlayerAvatar> {
    var finalName = ""
    var finalAvatar = PlayerAvatar.PANDA
    context.dataStore.edit { prefs ->
      val savedName = prefs[Keys.PLAYER_NAME]?.trim().orEmpty()
      val savedAvatarId = prefs[Keys.PLAYER_AVATAR]?.trim().orEmpty()

      finalName =
        if (savedName.isNotBlank()) {
          savedName
        } else {
          GameConstants.generateRandomPlayerName().also { prefs[Keys.PLAYER_NAME] = it }
        }

      finalAvatar =
        if (savedAvatarId.isNotBlank() && PlayerAvatar.entries.any { it.id == savedAvatarId }) {
          PlayerAvatar.fromId(savedAvatarId)
        } else {
          GameConstants.randomAvatar().also { prefs[Keys.PLAYER_AVATAR] = it.id }
        }
    }
    return finalName to finalAvatar
  }

  suspend fun saveProgress(progress: SavedProgress) {
    context.dataStore.edit { prefs ->
      prefs[Keys.COINS] = progress.coins
      val existingName = prefs[Keys.PLAYER_NAME]?.trim().orEmpty()
      val existingAvatar = prefs[Keys.PLAYER_AVATAR]?.trim().orEmpty()
      val incomingName = progress.playerName.trim()
      if (incomingName.isNotBlank()) {
        prefs[Keys.PLAYER_NAME] = incomingName
        prefs[Keys.PLAYER_AVATAR] = progress.playerAvatar.id
      } else if (existingName.isBlank()) {
        // Never persist an empty player name once initialized
        prefs[Keys.PLAYER_NAME] = GameConstants.generateRandomPlayerName()
        if (existingAvatar.isBlank()) {
          prefs[Keys.PLAYER_AVATAR] = GameConstants.randomAvatar().id
        }
      }
      prefs[Keys.PLAYER_BANNER] = progress.playerBanner.id
      prefs[Keys.DAILY_TOURNAMENT_DAY_KEY] = progress.dailyTournamentDayKey
      prefs[Keys.DAILY_COINS_EARNED] = progress.dailyCoinsEarned
      prefs[Keys.LAST_CLAIMED_TOURNAMENT_DAY_KEY] = progress.lastClaimedTournamentDayKey
      prefs[Keys.LAST_WINNER_NAME] = progress.lastWinnerName
      prefs[Keys.LAST_WINNER_COINS] = progress.lastWinnerCoins
      prefs[Keys.LAST_WINNER_PRIZE] = progress.lastWinnerPrize
      prefs[Keys.LEADERBOARD_AD_COUNTER] = progress.leaderboardAdCounter.coerceAtLeast(0)
      prefs[Keys.INVITE_FRIEND_AD_COUNTER] = progress.inviteFriendAdCounter.coerceAtLeast(0)
      if (progress.referralCode.isNotBlank()) {
        prefs[Keys.REFERRAL_CODE] = progress.referralCode.trim().uppercase()
      }
      if (progress.referredByCode.isNotBlank()) {
        prefs[Keys.REFERRED_BY_CODE] = progress.referredByCode.trim().uppercase()
      }
      prefs[Keys.REFERRAL_TOTAL_POINTS_EARNED] = progress.referralTotalPointsEarned.coerceAtLeast(0)
      prefs[Keys.LEVEL_5_REFERRAL_REPORTED] = progress.level5ReferralReported
      val existingUnlocked = (prefs[Keys.UNLOCKED_LEVEL] ?: 1).coerceIn(1, GameConstants.TOTAL_LEVELS)
      val completedNext =
        ((progress.completedLevels + progress.skippedLevels).maxOrNull()?.plus(1) ?: 1)
          .coerceAtMost(GameConstants.TOTAL_LEVELS)
      val monotonicUnlocked =
        maxOf(existingUnlocked, progress.unlockedLevel.coerceIn(1, GameConstants.TOTAL_LEVELS), completedNext)
      prefs[Keys.UNLOCKED_LEVEL] = monotonicUnlocked
      prefs[Keys.CURRENT_LEVEL] = maxOf(progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS), monotonicUnlocked)
      prefs[Keys.COMPLETED_LEVELS] = progress.completedLevels.map { it.toString() }.toSet()
      prefs[Keys.SKIPPED_LEVELS] = progress.skippedLevels.map { it.toString() }.toSet()
      prefs[Keys.SOUND_ON] = progress.soundOn
      prefs[Keys.UNDOS] = progress.undos
      prefs[Keys.HINTS] = progress.hints
      prefs[Keys.EXTRA_GLASSES] = progress.extraGlasses
      prefs[Keys.ACTIVE_SHAPE] = progress.activeShape.id
      prefs[Keys.UNLOCKED_SHAPES] = progress.unlockedShapes
      prefs[Keys.ACTIVE_THEME] = progress.activeTheme.id
      prefs[Keys.UNLOCKED_THEMES] = progress.unlockedThemes
      prefs[Keys.TUTORIAL_DONE] = progress.tutorialDone
      prefs[Keys.BONUS_DAY_INDEX] = progress.bonusDayIndex
      prefs[Keys.LAST_BONUS_DAY_STR] = progress.lastBonusClaimDayStr
      prefs[Keys.LAST_CLAIMED_DAY_INDEX] = progress.lastClaimedDayIndex
      prefs[Keys.ADMIN_COIN_SYNC_ID] = progress.adminCoinSyncId

      val admin = progress.adminConfig
      prefs[Keys.ADS_ENABLED] = admin.adsEnabled
      prefs[Keys.BANNER_ENABLED] = admin.bannerEnabled
      prefs[Keys.INTERSTITIAL_ENABLED] = admin.interstitialEnabled
      prefs[Keys.REWARDED_ENABLED] = admin.rewardedEnabled
      prefs[Keys.ADMOB_ENABLED] = admin.admobEnabled
      prefs[Keys.MONETAG_ENABLED] = admin.monetagEnabled
      prefs[Keys.ADSTERRA_ENABLED] = admin.adsterraEnabled
      prefs[Keys.BANNER_ID] = admin.bannerAdUnitId
      prefs[Keys.INTERSTITIAL_ID] = admin.interstitialAdUnitId
      prefs[Keys.REWARDED_ID] = admin.rewardedAdUnitId
      prefs[Keys.MONETAG_ZONE_ID] = admin.monetagZoneId
      prefs[Keys.ADSTERRA_KEY] = admin.adsterraKey
      prefs[Keys.TEST_ADS_ENABLED] = admin.testAdsEnabled
      prefs[Keys.TEST_ADS_DEVICE_ID] = admin.testAdsDeviceId
      prefs[Keys.INTERSTITIAL_FREQ] = admin.interstitialFrequency
      prefs[Keys.LEVEL_WIN_COINS] = admin.levelWinCoins
      prefs[Keys.DAILY_BONUS_COINS] = admin.dailyBonusCoins
      prefs[Keys.DOUBLE_COIN_MULTIPLIER] = admin.doubleCoinMultiplier
      prefs[Keys.SPECIAL_OFFER_COINS] = admin.specialOfferCoins
      prefs[Keys.FREE_COINS_BONUS] = admin.freeCoinsBonus
      prefs[Keys.TOURNAMENT_PRIZE_POOL] = admin.tournamentPrizePool
      prefs[Keys.STORE_DISCOUNT_PERCENT] = admin.storeDiscountPercent
      prefs[Keys.DAILY_BONUS_MULTIPLIER] = admin.dailyBonusMultiplier
      prefs[Keys.DAILY_BONUS_ENABLED] = admin.dailyBonusEnabled
      prefs[Keys.STORE_ENABLED] = admin.storeEnabled
      prefs[Keys.LEADERBOARD_ENABLED] = admin.leaderboardEnabled
      prefs[Keys.SPECIAL_OFFER_ENABLED] = admin.specialOfferEnabled
      prefs[Keys.HINTS_ENABLED] = admin.hintsEnabled
      prefs[Keys.EXTRA_GLASS_ENABLED] = admin.extraGlassEnabled
      prefs[Keys.SKIP_LEVEL_ENABLED] = admin.skipLevelEnabled
      prefs[Keys.MAINTENANCE_MODE] = admin.maintenanceMode
      prefs[Keys.MAINTENANCE_MESSAGE] = admin.maintenanceMessage
      prefs[Keys.ANNOUNCEMENT_ENABLED] = admin.announcementEnabled
      prefs[Keys.ANNOUNCEMENT_TEXT] = admin.announcementText
      prefs[Keys.NEW_UPDATE_ENABLED] = admin.newUpdateEnabled
      prefs[Keys.UPDATE_VERSION] = admin.updateVersion
      prefs[Keys.UPDATE_MESSAGE] = admin.updateMessage
      prefs[Keys.UPDATE_LINK] = admin.updateLink
      prefs[Keys.ONESIGNAL_APP_ID] = admin.oneSignalAppId
    }
  }
}
