package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.LevelGenerator
import com.example.game.TubeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name and splash loading strings match`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("LumiSort", context.getString(R.string.app_name))
    assertEquals("Loading...", context.getString(R.string.splash_loading))
  }

  @Test
  fun `generated levels 1 to 100 are unsolved initially and solvable`() {
    for (level in 1..100) {
      val tubes = LevelGenerator.generateLevelTubes(level)
      assertFalse("Level $level should not start solved", LevelGenerator.isBoardSolved(tubes))
      assertTrue("Level $level must be solvable", LevelGenerator.isSolvable(tubes))
    }
  }

  @Test
  fun `findBestMove avoids pointless monochrome to empty loop`() {
    val tubes =
      listOf(
        TubeState(listOf(0, 0)),
        TubeState(emptyList()),
      )
    assertNull(LevelGenerator.findBestMove(tubes))
  }

  @Test
  fun `findBestMove prefers merging matching colors`() {
    val tubes =
      listOf(
        TubeState(listOf(1, 0)),
        TubeState(listOf(0)),
        TubeState(emptyList()),
      )
    val move = LevelGenerator.findBestMove(tubes)
    assertNotNull(move)
    assertEquals(0 to 1, move)
  }
}
