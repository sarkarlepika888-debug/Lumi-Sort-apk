package com.example

import com.example.cloud.CloudAdminControlsDoc
import com.example.cloud.CloudAppConfigDoc
import com.example.game.AdminConfig
import com.example.game.GameConstants
import com.example.game.LevelGenerator
import com.example.game.ScreenRoute
import com.example.game.TubeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun generatedLevels1To100AreUnsolvedAndSolvable() {
    for (level in 1..100) {
      val tubes = LevelGenerator.generateLevelTubes(level)
      assertFalse("Level $level should not start solved", LevelGenerator.isBoardSolved(tubes))
      assertTrue("Level $level must be solvable", LevelGenerator.isSolvable(tubes))
    }
  }

  @Test
  fun findBestMoveAvoidsPointlessMonochromeLoop() {
    val tubes = listOf(TubeState(listOf(0, 0)), TubeState(emptyList()))
    assertNull(LevelGenerator.findBestMove(tubes))
  }

  @Test
  fun findBestMovePrefersMergingMatchingColors() {
    val tubes = listOf(TubeState(listOf(1, 0)), TubeState(listOf(0)), TubeState(emptyList()))
    val move = LevelGenerator.findBestMove(tubes)
    assertNotNull(move)
    assertEquals(0 to 1, move)
  }

  @Test
  fun tournamentPrizePoolTotals5000AcrossTop50() {
    val total = (1..GameConstants.LEADERBOARD_MAX_PLAYERS).sumOf { GameConstants.prizeForRank(it) }
    assertEquals(GameConstants.TOURNAMENT_PRIZE_POOL, total)
    assertEquals(1500, GameConstants.prizeForRank(1))
    assertEquals(1250, GameConstants.prizeForRank(2))
    assertEquals(1000, GameConstants.prizeForRank(3))
    assertEquals(100, GameConstants.prizeForRank(4))
    assertEquals(100, GameConstants.prizeForRank(10))
    assertEquals(0, GameConstants.prizeForRank(51))
  }

  @Test
  fun randomPlayerNameAndAvatarAreGenerated() {
    val name = GameConstants.generateRandomPlayerName()
    assertTrue(name.isNotBlank())
    assertTrue(name.length >= 6)
    val avatar = GameConstants.randomAvatar()
    assertNotNull(avatar)
  }

  @Test
  fun cloudConfigToDomainClampsBoundsAndKeepsDefaults() {
    val raw =
      CloudAppConfigDoc(
        interstitialFrequency = 99L,
        levelWinCoins = 0L,
        storeDiscountPercent = 120L,
        dailyBonusMultiplier = 50L,
        tournamentPrizePool = 5L,
        bannerAdUnitId = "",
      )
    val domain = raw.toDomain()
    assertEquals(20, domain.interstitialFrequency)
    assertEquals(1, domain.levelWinCoins)
    assertEquals(90, domain.storeDiscountPercent)
    assertEquals(10, domain.dailyBonusMultiplier)
    assertEquals(100, domain.tournamentPrizePool)
    assertEquals(GameConstants.DEFAULT_BANNER_ID, domain.bannerAdUnitId)
    assertFalse(AdminConfig().maintenanceMode)
    assertEquals(5, ScreenRoute.entries.size)
  }

  @Test
  fun cloudAdminControlsToDomainMapsLiveFieldsAndClampsBounds() {
    val raw =
      CloudAdminControlsDoc(
        ads_on = false,
        banner_ads_on = false,
        interstitial_ads_on = true,
        rewarded_ads_on = false,
        admob_enabled = true,
        monetag_enabled = true,
        adsterra_enabled = true,
        monetag_zone_id = "zone_123",
        adsterra_key = "key_abc",
        interstitial_after_level = 0L,
        level_win_coins = 9999L,
        daily_bonus_coins = 75L,
        double_coin_multiplier = 3L,
        maintenance_mode = true,
        home_notice_enabled = true,
        home_notice_banner = "Double coins weekend!",
      )
    val domain = raw.toDomain()
    assertFalse(domain.adsEnabled)
    assertFalse(domain.bannerEnabled)
    assertTrue(domain.interstitialEnabled)
    assertFalse(domain.rewardedEnabled)
    assertTrue(domain.monetagEnabled)
    assertTrue(domain.adsterraEnabled)
    assertEquals("zone_123", domain.monetagZoneId)
    assertEquals("key_abc", domain.adsterraKey)
    assertEquals(1, domain.interstitialFrequency)
    assertEquals(5000, domain.levelWinCoins)
    assertEquals(75, domain.dailyBonusCoins)
    assertEquals(3, domain.doubleCoinMultiplier)
    assertTrue(domain.maintenanceMode)
    assertTrue(domain.announcementEnabled)
    assertEquals("Double coins weekend!", domain.announcementText)
  }
}
