package com.example.game

import com.example.cloud.CloudPlayerSaveDoc

/**
 * Pure, deterministic cloud-save conflict resolver.
 * Guarantees that reinstalling or signing in on a fresh device ALWAYS restores
 * saved progress and offline progress is monotonically merged (never downgraded).
 */
object CloudSaveMerger {

  fun merge(
    local: SavedProgress,
    cloud: CloudPlayerSaveDoc,
    todayKey: String,
    localIsFreshInstall: Boolean = local.completedLevels.isEmpty() && local.skippedLevels.isEmpty() && local.unlockedLevel <= 1,
  ): SavedProgress {
    val mergedCompleted =
      local.completedLevels +
        cloud.completedLevels.map { it.toInt() }.filter { it in 1..GameConstants.TOTAL_LEVELS }
    val mergedSkipped =
      (local.skippedLevels +
        cloud.skippedLevels.map { it.toInt() }.filter { it in 1..GameConstants.TOTAL_LEVELS }) -
        mergedCompleted
    val nextFromCompleted =
      ((mergedCompleted + mergedSkipped).maxOrNull()?.plus(1) ?: 1)
        .coerceAtMost(GameConstants.TOTAL_LEVELS)
    val mergedUnlocked =
      maxOf(
        local.unlockedLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
        cloud.unlockedLevel.toInt().coerceIn(1, GameConstants.TOTAL_LEVELS),
        nextFromCompleted,
      )
    val mergedCurrent =
      maxOf(
        local.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
        cloud.currentLevel.toInt().coerceIn(1, GameConstants.TOTAL_LEVELS),
        mergedUnlocked,
      )

    val mergedShapes =
      (local.unlockedShapes + cloud.unlockedShapes.filter { it.isNotBlank() }) +
        GlassDesign.CLASSIC.id
    val mergedThemes =
      (local.unlockedThemes + cloud.unlockedThemes.filter { it.isNotBlank() }) +
        BgTheme.MIDNIGHT.id

    val localDaily =
      if (local.dailyTournamentDayKey == todayKey) local.dailyCoinsEarned.coerceAtLeast(0) else 0
    val cloudDaily =
      if (cloud.dailyTournamentDayKey == todayKey) cloud.dailyCoinsEarned.toInt().coerceAtLeast(0)
      else 0

    val cloudHasMoreProgress =
      cloud.completedLevels.size > local.completedLevels.size ||
        cloud.unlockedLevel.toInt() > local.unlockedLevel

    val mergedName =
      when {
        localIsFreshInstall && cloud.playerName.isNotBlank() -> cloud.playerName.trim().take(40)
        local.playerName.isBlank() && cloud.playerName.isNotBlank() -> cloud.playerName.trim().take(40)
        else -> local.playerName.trim().ifBlank { cloud.playerName.trim().take(40) }
      }

    val mergedAvatar =
      if ((localIsFreshInstall || cloudHasMoreProgress) && cloud.playerAvatar.isNotBlank()) {
        PlayerAvatar.fromId(cloud.playerAvatar)
      } else {
        local.playerAvatar
      }

    val mergedBanner =
      if ((localIsFreshInstall || cloudHasMoreProgress) && cloud.playerBanner.isNotBlank()) {
        PlayerBanner.fromId(cloud.playerBanner)
      } else {
        local.playerBanner
      }

    val mergedActiveShape =
      if (cloud.activeShape in mergedShapes &&
          (localIsFreshInstall || (local.activeShape == GlassDesign.CLASSIC && cloud.activeShape != GlassDesign.CLASSIC.id))) {
        GlassDesign.fromId(cloud.activeShape)
      } else {
        local.activeShape
      }

    val mergedActiveTheme =
      if (cloud.activeTheme in mergedThemes &&
          (localIsFreshInstall || (local.activeTheme == BgTheme.MIDNIGHT && cloud.activeTheme != BgTheme.MIDNIGHT.id))) {
        BgTheme.fromId(cloud.activeTheme)
      } else {
        local.activeTheme
      }

    val mergedSoundOn =
      if (localIsFreshInstall) cloud.soundOn else local.soundOn

    return local.copy(
      playerName = mergedName,
      playerAvatar = mergedAvatar,
      playerBanner = mergedBanner,
      coins = maxOf(local.coins.coerceIn(0, 10_000_000), cloud.coins.toInt().coerceIn(0, 10_000_000)),
      unlockedLevel = mergedUnlocked,
      currentLevel = mergedCurrent,
      completedLevels = mergedCompleted,
      skippedLevels = mergedSkipped,
      unlockedShapes = mergedShapes,
      activeShape = mergedActiveShape,
      unlockedThemes = mergedThemes,
      activeTheme = mergedActiveTheme,
      undos = maxOf(local.undos.coerceIn(0, 100_000), cloud.undos.toInt().coerceIn(0, 100_000)),
      hints = maxOf(local.hints.coerceIn(0, 100_000), cloud.hints.toInt().coerceIn(0, 100_000)),
      extraGlasses = maxOf(local.extraGlasses.coerceIn(0, 100_000), cloud.extraGlasses.toInt().coerceIn(0, 100_000)),
      soundOn = mergedSoundOn,
      tutorialDone = local.tutorialDone || cloud.tutorialDone,
      bonusDayIndex = maxOf(local.bonusDayIndex.coerceIn(0, 6), cloud.bonusDayIndex.toInt().coerceIn(0, 6)),
      lastBonusClaimDayStr =
        if (local.lastBonusClaimDayStr == todayKey || cloud.lastBonusClaimDayStr == todayKey) todayKey
        else local.lastBonusClaimDayStr.ifBlank { cloud.lastBonusClaimDayStr },
      lastClaimedDayIndex =
        maxOf(local.lastClaimedDayIndex.coerceIn(-1, 6), cloud.lastClaimedDayIndex.toInt().coerceIn(-1, 6)),
      dailyTournamentDayKey = todayKey,
      dailyCoinsEarned = maxOf(localDaily, cloudDaily),
      lastClaimedTournamentDayKey =
        local.lastClaimedTournamentDayKey.ifBlank { cloud.lastClaimedTournamentDayKey },
      lastWinnerName = local.lastWinnerName.ifBlank { cloud.lastWinnerName },
      lastWinnerCoins = maxOf(local.lastWinnerCoins.coerceAtLeast(0), cloud.lastWinnerCoins.toInt().coerceAtLeast(0)),
      lastWinnerPrize = maxOf(local.lastWinnerPrize.coerceAtLeast(0), cloud.lastWinnerPrize.toInt().coerceAtLeast(0)),
      leaderboardAdCounter =
        maxOf(local.leaderboardAdCounter.coerceAtLeast(0), cloud.leaderboardAdCounter.toInt().coerceAtLeast(0)),
    )
  }

  /**
   * Returns true if a safe external HTTPS update URL is provided.
   */
  fun isSafeUpdateUrl(url: String): Boolean {
    val clean = url.trim()
    return clean.startsWith("https://", ignoreCase = true) && clean.length >= 10
  }

  /**
   * Compares installedVersion against targetVersion numerically by dot-separated segments.
   * Returns true if targetVersion is blank (admin forced notice without version) or strictly greater
   * than installedVersion; returns false once installedVersion >= targetVersion.
   */
  fun isUpdateAvailable(installedVersion: String, targetVersion: String): Boolean {
    val targetClean = targetVersion.trim().removePrefix("v").removePrefix("V").trim()
    if (targetClean.isEmpty()) return true
    val installedClean = installedVersion.trim().removePrefix("v").removePrefix("V").trim()
    val installedParts = parseVersionSegments(installedClean)
    val targetParts = parseVersionSegments(targetClean)
    if (targetParts.isEmpty()) return !installedClean.equals(targetClean, ignoreCase = true)
    val maxLen = maxOf(installedParts.size, targetParts.size)
    for (i in 0 until maxLen) {
      val instSeg = installedParts.getOrElse(i) { 0 }
      val targSeg = targetParts.getOrElse(i) { 0 }
      if (targSeg > instSeg) return true
      if (targSeg < instSeg) return false
    }
    return false
  }

  private fun parseVersionSegments(version: String): List<Int> {
    if (version.isEmpty()) return emptyList()
    return version
      .split('.', '-', '_')
      .takeWhile { seg -> seg.isNotEmpty() && seg.all { it.isDigit() } }
      .mapNotNull { it.toIntOrNull() }
  }
}
