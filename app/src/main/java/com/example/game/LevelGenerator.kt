package com.example.game

import kotlin.math.min
import kotlin.random.Random

object LevelGenerator {

  fun isTubeCompleted(tube: TubeState): Boolean {
    return !tube.locked &&
      tube.layers.size == GameConstants.CAPACITY &&
      tube.layers.all { it == tube.layers[0] }
  }

  fun canPour(from: TubeState, to: TubeState): Boolean {
    if (from.locked || to.locked) return false
    if (from.layers.isEmpty() || isTubeCompleted(from)) return false
    if (to.layers.size >= GameConstants.CAPACITY) return false
    if (to.layers.isEmpty()) return true
    return from.layers.last() == to.layers.last()
  }

  fun isBoardSolved(tubes: List<TubeState>): Boolean {
    return tubes.all { it.layers.isEmpty() || isTubeCompleted(it) }
  }

  /**
   * Smart hint finder that avoids pointless back-and-forth moves (like pouring a monochrome
   * partial tube into an empty tube).
   */
  fun findBestMove(tubes: List<TubeState>): Pair<Int, Int>? {
    // Priority 1: Pour onto a non-empty matching tube (especially one that completes or consolidates)
    for (i in tubes.indices) {
      for (j in tubes.indices) {
        if (i != j && tubes[j].layers.isNotEmpty() && canPour(tubes[i], tubes[j])) {
          return i to j
        }
      }
    }
    // Priority 2: Pour a mixed tube into an empty tube (never pour a single-color tube into empty!)
    for (i in tubes.indices) {
      val src = tubes[i]
      if (src.layers.isEmpty()) continue
      val isMonochrome = src.layers.all { it == src.layers[0] }
      if (isMonochrome) continue
      for (j in tubes.indices) {
        if (i != j && tubes[j].layers.isEmpty() && canPour(src, tubes[j])) {
          return i to j
        }
      }
    }
    return null
  }

  fun generateLevelTubes(levelNum: Int): List<TubeState> {
    val (colorCount, emptyCount) =
      when (levelNum) {
        1,
        2 -> 2 to 1
        3 -> 3 to 2
        4,
        5 -> 4 to 2
        6 -> 5 to 3
        7 -> 6 to 3
        8 -> 7 to 3
        9 -> 8 to 4
        10 -> 9 to 4
        else -> {
          val colors = min(9, 5 + (levelNum % 5))
          val empties =
            when {
              levelNum >= 50 -> 5
              levelNum >= 15 -> if (colors >= 8) 5 else 4
              else -> 4
            }
          colors to min(empties, GameConstants.MAX_TUBES - colors)
        }
      }

    val rng = Random(levelNum * 7919L + 104729L)
    val shouldLockOne = levelNum >= 6 && (levelNum % 3 == 0)

    // Try up to 40 deterministic shuffles to find a well-mixed, non-trivial, guaranteed-solvable board
    for (attempt in 0 until 40) {
      val pool = mutableListOf<Int>()
      for (c in 0 until colorCount) {
        repeat(GameConstants.CAPACITY) { pool.add(c) }
      }
      pool.shuffle(rng)

      val rawTubes =
        (0 until colorCount).map { idx ->
          pool.subList(idx * GameConstants.CAPACITY, (idx + 1) * GameConstants.CAPACITY).toMutableList()
        }

      // Ensure no tube starts already solved
      for (i in 0 until colorCount) {
        if (rawTubes[i].all { it == rawTubes[i][0] }) {
          val j = (i + 1) % colorCount
          val a = rawTubes[i].removeAt(rawTubes[i].lastIndex)
          val b = rawTubes[j].removeAt(rawTubes[j].lastIndex)
          rawTubes[i].add(b)
          rawTubes[j].add(a)
        }
      }

      val candidates = mutableListOf<TubeState>()
      for (t in rawTubes) {
        candidates.add(TubeState(layers = t.toList(), locked = false))
      }
      for (e in 0 until emptyCount) {
        val isLocked = shouldLockOne && (e == emptyCount - 1)
        candidates.add(TubeState(layers = emptyList(), locked = isLocked))
      }

      // Verify solvability even without unlocking the locked tube (or with unlocked tubes)
      if (!isBoardSolved(candidates) && isSolvable(candidates)) {
        return candidates
      }
    }

    // Guaranteed-solvable fallback pattern if random shuffles didn't converge
    val fallback = mutableListOf<TubeState>()
    if (colorCount == 2) {
      fallback.add(TubeState(listOf(0, 0, 0, 1)))
      fallback.add(TubeState(listOf(1, 1, 1, 0)))
    } else {
      for (c in 0 until colorCount) {
        val next = (c + 1) % colorCount
        fallback.add(TubeState(listOf(c, c, next, c)))
      }
    }
    for (e in 0 until emptyCount) {
      val isLocked = shouldLockOne && (e == emptyCount - 1)
      fallback.add(TubeState(layers = emptyList(), locked = isLocked))
    }
    return fallback
  }

  /**
   * Bounded DFS solver using canonical state hashing so we guarantee every generated level
   * is solvable with the unlocked tubes.
   */
  fun isSolvable(initial: List<TubeState>, maxStates: Int = 8000): Boolean {
    val activeTubes = initial.filter { !it.locked }.map { it.layers }
    val visited = HashSet<String>(1024)
    val stack = ArrayDeque<List<List<Int>>>()
    stack.addLast(activeTubes)
    visited.add(canonicalKey(activeTubes))

    var explored = 0
    while (stack.isNotEmpty() && explored < maxStates) {
      val current = stack.removeLast()
      explored++

      if (current.all { it.isEmpty() || (it.size == GameConstants.CAPACITY && it.all { c -> c == it[0] }) }) {
        return true
      }

      for (i in current.indices) {
        val src = current[i]
        if (src.isEmpty()) continue
        if (src.size == GameConstants.CAPACITY && src.all { it == src[0] }) continue

        val topColor = src.last()
        var blockLen = 0
        for (k in src.lastIndex downTo 0) {
          if (src[k] == topColor) blockLen++ else break
        }
        val isSrcMonochrome = blockLen == src.size
        var usedEmptyTarget = false

        for (j in current.indices) {
          if (i == j) continue
          val dst = current[j]
          if (dst.size >= GameConstants.CAPACITY) continue
          if (dst.isEmpty()) {
            if (isSrcMonochrome || usedEmptyTarget) continue
            usedEmptyTarget = true
          } else if (dst.last() != topColor) {
            continue
          }

          val moveCount = min(blockLen, GameConstants.CAPACITY - dst.size)
          if (moveCount <= 0) continue

          val nextState =
            current.mapIndexed { idx, list ->
              when (idx) {
                i -> list.dropLast(moveCount)
                j -> list + List(moveCount) { topColor }
                else -> list
              }
            }

          val key = canonicalKey(nextState)
          if (visited.add(key)) {
            stack.addLast(nextState)
          }
        }
      }
    }
    return false
  }

  private fun canonicalKey(tubes: List<List<Int>>): String {
    return tubes
      .map { it.joinToString(",") }
      .sorted()
      .joinToString("|")
  }
}
