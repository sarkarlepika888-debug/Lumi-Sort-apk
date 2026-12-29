package com.example

import com.example.game.GameConstants
import com.example.game.LevelGenerator
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorEmptyGlassesTest {
  @Test
  fun bigLevelsHaveExtraEmptyGlassesAndStayWithinMaxTubes() {
    for (level in listOf(9, 10, 14, 15, 25, 49, 50, 75, 100)) {
      val tubes = LevelGenerator.generateLevelTubes(level)
      val emptyCount = tubes.count { it.layers.isEmpty() }
      assertTrue(
        "Expected total tubes <= ${GameConstants.MAX_TUBES} on level $level, got ${tubes.size}",
        tubes.size <= GameConstants.MAX_TUBES,
      )
      assertTrue(
        "Expected at least 4 empty glasses on level $level, got $emptyCount",
        emptyCount >= 4,
      )
      if (level >= 50) {
        assertTrue(
          "Expected at least 5 empty glasses on level $level, got $emptyCount",
          emptyCount >= 5,
        )
      }
      assertTrue(
        "Expected level $level to be solvable",
        LevelGenerator.isSolvable(tubes),
      )
    }
  }
}
