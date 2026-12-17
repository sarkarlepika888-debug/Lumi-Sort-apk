package com.example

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
}
