package com.example

import com.example.cloud.CloudPlayerSaveDoc
import com.example.game.BgTheme
import com.example.game.CloudSaveMerger
import com.example.game.GlassDesign
import com.example.game.PlayerAvatar
import com.example.game.PlayerBanner
import com.example.game.SavedProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSaveAndAdsTest {

  @Test
  fun freshInstallRestoresFullCloudSave() {
    val local = SavedProgress()
    val cloud =
      CloudPlayerSaveDoc(
        userId = "uid_player_1",
        playerName = "LumiChampion",
        playerAvatar = "fox",
        playerBanner = "golden_crown",
        coins = 4850L,
        currentLevel = 18L,
        unlockedLevel = 18L,
        completedLevels = (1L..16L).toList(),
        skippedLevels = listOf(17L),
        unlockedShapes = listOf("classic", "round_flask", "crystal_vial"),
        activeShape = "crystal_vial",
        unlockedThemes = listOf("midnight", "neon_galaxy"),
        activeTheme = "neon_galaxy",
        undos = 9L,
        hints = 7L,
        extraGlasses = 5L,
        soundOn = false,
        tutorialDone = true,
        bonusDayIndex = 3L,
        lastBonusClaimDayStr = "2026-12-26",
        lastClaimedDayIndex = 2L,
        dailyTournamentDayKey = "2026-12-26",
        dailyCoinsEarned = 420L,
        lastClaimedTournamentDayKey = "2026-12-25",
        lastWinnerName = "StarPlayer",
        lastWinnerCoins = 950L,
        lastWinnerPrize = 500L,
        leaderboardAdCounter = 4L,
      )

    val merged = CloudSaveMerger.merge(local, cloud, todayKey = "2026-12-26")

    assertEquals("LumiChampion", merged.playerName)
    assertEquals(PlayerAvatar.FOX, merged.playerAvatar)
    assertEquals(PlayerBanner.GOLDEN_CROWN, merged.playerBanner)
    assertEquals(4850, merged.coins)
    assertEquals(18, merged.unlockedLevel)
    assertEquals(18, merged.currentLevel)
    assertEquals((1..16).toSet(), merged.completedLevels)
    assertEquals(setOf(17), merged.skippedLevels)
    assertEquals(GlassDesign.CRYSTAL_VIAL, merged.activeShape)
    assertTrue(merged.unlockedShapes.containsAll(listOf("classic", "round_flask", "crystal_vial")))
    assertEquals(BgTheme.NEON_GALAXY, merged.activeTheme)
    assertTrue(merged.unlockedThemes.containsAll(listOf("midnight", "neon_galaxy")))
    assertEquals(9, merged.undos)
    assertEquals(7, merged.hints)
    assertEquals(5, merged.extraGlasses)
    assertFalse(merged.soundOn)
    assertTrue(merged.tutorialDone)
    assertEquals(3, merged.bonusDayIndex)
    assertEquals("2026-12-26", merged.lastBonusClaimDayStr)
    assertEquals(2, merged.lastClaimedDayIndex)
    assertEquals(420, merged.dailyCoinsEarned)
    assertEquals("2026-12-25", merged.lastClaimedTournamentDayKey)
    assertEquals("StarPlayer", merged.lastWinnerName)
    assertEquals(950, merged.lastWinnerCoins)
    assertEquals(500, merged.lastWinnerPrize)
    assertEquals(4, merged.leaderboardAdCounter)
  }

  @Test
  fun offlineProgressNewerThanCloudIsPreserved() {
    val local =
      SavedProgress(
        playerName = "OfflineHero",
        playerAvatar = PlayerAvatar.CAT,
        playerBanner = PlayerBanner.SUNNY_OCEAN,
        coins = 2500,
        currentLevel = 12,
        unlockedLevel = 12,
        completedLevels = (1..11).toSet(),
        skippedLevels = setOf(4),
        unlockedShapes = setOf("classic", "square_bottle"),
        activeShape = GlassDesign.SQUARE_BOTTLE,
        unlockedThemes = setOf("midnight", "sunset_ocean"),
        activeTheme = BgTheme.SUNSET_OCEAN,
        undos = 8,
        hints = 6,
        extraGlasses = 4,
        soundOn = false,
        tutorialDone = true,
        dailyTournamentDayKey = "2026-12-26",
        dailyCoinsEarned = 300,
      )
    val staleCloud =
      CloudPlayerSaveDoc(
        userId = "uid_player_2",
        playerName = "OldName",
        playerAvatar = "panda",
        playerBanner = "rainbow_bubbles",
        coins = 900L,
        currentLevel = 6L,
        unlockedLevel = 6L,
        completedLevels = (1L..5L).toList(),
        skippedLevels = listOf(4L),
        unlockedShapes = listOf("classic"),
        activeShape = "classic",
        unlockedThemes = listOf("midnight"),
        activeTheme = "midnight",
        undos = 2L,
        hints = 1L,
        extraGlasses = 1L,
        soundOn = true,
        tutorialDone = true,
        dailyTournamentDayKey = "2026-12-25",
        dailyCoinsEarned = 999L,
      )

    val merged = CloudSaveMerger.merge(local, staleCloud, todayKey = "2026-12-26")

    assertEquals("OfflineHero", merged.playerName)
    assertEquals(PlayerAvatar.CAT, merged.playerAvatar)
    assertEquals(PlayerBanner.SUNNY_OCEAN, merged.playerBanner)
    assertEquals(2500, merged.coins)
    assertEquals(12, merged.unlockedLevel)
    assertEquals(12, merged.currentLevel)
    assertEquals((1..11).toSet(), merged.completedLevels)
    // Level 4 is completed locally, so skipped set should drop it.
    assertTrue(merged.skippedLevels.isEmpty())
    assertEquals(GlassDesign.SQUARE_BOTTLE, merged.activeShape)
    assertEquals(BgTheme.SUNSET_OCEAN, merged.activeTheme)
    assertEquals(8, merged.undos)
    assertEquals(6, merged.hints)
    assertEquals(4, merged.extraGlasses)
    assertFalse(merged.soundOn)
    // Yesterday's cloud dailyTournamentDayKey must not pollute today's count.
    assertEquals(300, merged.dailyCoinsEarned)
  }

  @Test
  fun partialConflictMergesHigherProgressFromBothSides() {
    val local =
      SavedProgress(
        playerName = "DualDevice",
        coins = 3100,
        currentLevel = 5,
        unlockedLevel = 5,
        completedLevels = setOf(1, 2, 3, 4),
        unlockedShapes = setOf("classic", "milk_bottle"),
        activeShape = GlassDesign.CLASSIC,
        unlockedThemes = setOf("midnight"),
        activeTheme = BgTheme.MIDNIGHT,
        undos = 10,
        hints = 2,
        extraGlasses = 3,
      )
    val cloud =
      CloudPlayerSaveDoc(
        userId = "uid_player_3",
        playerName = "DualDevice",
        playerAvatar = "rabbit",
        playerBanner = "sakura_blossom",
        coins = 1200L,
        currentLevel = 9L,
        unlockedLevel = 9L,
        completedLevels = listOf(1L, 2L, 5L, 6L, 7L, 8L),
        unlockedShapes = listOf("classic", "honey_jar"),
        activeShape = "honey_jar",
        unlockedThemes = listOf("midnight", "neon_galaxy"),
        activeTheme = "neon_galaxy",
        undos = 4L,
        hints = 9L,
        extraGlasses = 1L,
      )

    val merged = CloudSaveMerger.merge(local, cloud, todayKey = "2026-12-26")

    assertEquals(3100, merged.coins)
    assertEquals(9, merged.unlockedLevel)
    assertEquals(9, merged.currentLevel)
    assertEquals((1..8).toSet(), merged.completedLevels)
    assertEquals(setOf("classic", "milk_bottle", "honey_jar"), merged.unlockedShapes)
    assertEquals(GlassDesign.HONEY_JAR, merged.activeShape)
    assertEquals(setOf("midnight", "neon_galaxy"), merged.unlockedThemes)
    assertEquals(BgTheme.NEON_GALAXY, merged.activeTheme)
    assertEquals(PlayerAvatar.RABBIT, merged.playerAvatar)
    assertEquals(PlayerBanner.SAKURA_BLOSSOM, merged.playerBanner)
    assertEquals(10, merged.undos)
    assertEquals(9, merged.hints)
    assertEquals(3, merged.extraGlasses)
  }

  @Test
  fun isSafeUpdateUrlAllowsHttpsOnly() {
    assertTrue(
      CloudSaveMerger.isSafeUpdateUrl(
        "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/release-apk/app-debug.apk"
      )
    )
    assertTrue(CloudSaveMerger.isSafeUpdateUrl("  HTTPS://example.com/update.apk  "))
    assertFalse(CloudSaveMerger.isSafeUpdateUrl("http://insecure.example.com/app.apk"))
    assertFalse(CloudSaveMerger.isSafeUpdateUrl("javascript:alert(1)"))
    assertFalse(CloudSaveMerger.isSafeUpdateUrl("https://a"))
    assertFalse(CloudSaveMerger.isSafeUpdateUrl(""))
    assertFalse(CloudSaveMerger.isSafeUpdateUrl("   "))
  }

  @Test
  fun notificationDeliveryGuardBlocksDeletedExpiredAndDuplicateIds() {
    val now = 1_800_000_000_000L

    assertTrue(
      com.example.cloud.NotificationDeliveryGuard.shouldDisplay(
        notifId = "notif_fresh_1",
        expiresAtMs = now + 60_000L,
        deletedIds = emptySet(),
        shownIds = emptySet(),
        nowMs = now,
      )
    )
    // Deleted notification must never display again
    assertFalse(
      com.example.cloud.NotificationDeliveryGuard.shouldDisplay(
        notifId = "notif_del_1",
        expiresAtMs = now + 60_000L,
        deletedIds = setOf("notif_del_1"),
        shownIds = emptySet(),
        nowMs = now,
      )
    )
    // Already-shown notification must not re-fire on app reopen
    assertFalse(
      com.example.cloud.NotificationDeliveryGuard.shouldDisplay(
        notifId = "notif_seen_1",
        expiresAtMs = now + 60_000L,
        deletedIds = emptySet(),
        shownIds = setOf("notif_seen_1"),
        nowMs = now,
      )
    )
    // Expired notification must be dropped
    assertFalse(
      com.example.cloud.NotificationDeliveryGuard.shouldDisplay(
        notifId = "notif_old_1",
        expiresAtMs = now - 1_000L,
        deletedIds = emptySet(),
        shownIds = emptySet(),
        nowMs = now,
      )
    )
    // No expiry (0L) is allowed when unseen and not deleted
    assertTrue(
      com.example.cloud.NotificationDeliveryGuard.shouldDisplay(
        notifId = "notif_perm_1",
        expiresAtMs = 0L,
        deletedIds = emptySet(),
        shownIds = emptySet(),
        nowMs = now,
      )
    )
    // Blank ID is rejected
    assertFalse(
      com.example.cloud.NotificationDeliveryGuard.shouldDisplay(
        notifId = "   ",
        expiresAtMs = 0L,
        deletedIds = emptySet(),
        shownIds = emptySet(),
        nowMs = now,
      )
    )

    val id1 = com.example.cloud.NotificationDeliveryGuard.tokenDocId("sample_fcm_token_abc")
    val id2 = com.example.cloud.NotificationDeliveryGuard.tokenDocId("sample_fcm_token_abc")
    val id3 = com.example.cloud.NotificationDeliveryGuard.tokenDocId("different_fcm_token_xyz")
    assertEquals(id1, id2)
    assertEquals(64, id1.length)
    assertTrue(id1.matches(Regex("^[a-f0-9]{64}$")))
    assertFalse(id1 == id3)
  }

  @Test
  fun isUpdateAvailableComparesVersionsNumerically() {
    assertTrue(CloudSaveMerger.isUpdateAvailable("1.0.5", "1.0.6"))
    assertTrue(CloudSaveMerger.isUpdateAvailable("1.0.9", "1.0.10"))
    assertTrue(CloudSaveMerger.isUpdateAvailable("1.0.5", "v1.0.6"))
    assertTrue(CloudSaveMerger.isUpdateAvailable("1.0", "1.0.1"))
    assertFalse(CloudSaveMerger.isUpdateAvailable("1.0.6", ""))
    assertFalse(CloudSaveMerger.isUpdateAvailable("1.0.6", "   "))
    assertFalse(CloudSaveMerger.isUpdateAvailable("1.0.6", "1.0.6"))
    assertFalse(CloudSaveMerger.isUpdateAvailable("1.0.6", "v1.0.6"))
    assertFalse(CloudSaveMerger.isUpdateAvailable("1.0.7", "1.0.6"))
    assertFalse(CloudSaveMerger.isUpdateAvailable("1.1.0", "1.0.9"))
    assertFalse(CloudSaveMerger.isUpdateAvailable("2.0", "1.9.9"))
  }

  @Test
  fun oneSignalAppIdValidationAcceptsValidUuidOnly() {
    assertTrue(com.example.cloud.OneSignalPushManager.isValidAppId(com.example.game.GameConstants.DEFAULT_ONESIGNAL_APP_ID))
    assertTrue(com.example.cloud.OneSignalPushManager.isValidAppId("12345678-1234-1234-1234-123456789abc"))
    assertTrue(com.example.cloud.OneSignalPushManager.isValidAppId("  ABCDEF01-2345-6789-abcd-EF0123456789  "))
    assertFalse(com.example.cloud.OneSignalPushManager.isValidAppId(""))
    assertFalse(com.example.cloud.OneSignalPushManager.isValidAppId(null))
    assertFalse(com.example.cloud.OneSignalPushManager.isValidAppId("not-a-uuid"))
    assertFalse(com.example.cloud.OneSignalPushManager.isValidAppId("12345678-1234-1234-1234-123456789ab"))
  }

  @Test
  fun oneSignalPayloadFilterDetectsCustomNotificationId() {
    assertTrue(com.example.cloud.OneSignalPushManager.isOneSignalPayload(mapOf("custom" to "{\"i\":\"abc-123\"}")))
    assertTrue(com.example.cloud.OneSignalPushManager.isOneSignalPayload(mapOf("custom" to "{\"i\" : \"abc-123\"}")))
    assertFalse(com.example.cloud.OneSignalPushManager.isOneSignalPayload(mapOf("title" to "Hi", "message" to "Hello")))
    assertFalse(com.example.cloud.OneSignalPushManager.isOneSignalPayload(mapOf("custom" to "plain-text")))
    assertFalse(com.example.cloud.OneSignalPushManager.isOneSignalPayload(emptyMap()))
  }

  @Test
  fun referralModelsEnforceLinkAdScheduleAndRewardRules() {
    val codeA = com.example.game.ReferralHelpers.generateReferralCode("uid_alice_123")
    val codeA2 = com.example.game.ReferralHelpers.generateReferralCode("uid_alice_123")
    val codeB = com.example.game.ReferralHelpers.generateReferralCode("uid_bob_456")
    assertEquals(codeA, codeA2)
    assertFalse(codeA == codeB)
    assertTrue(codeA.matches(Regex("^LM[A-Z0-9]{6}$")))

    val link = com.example.game.ReferralHelpers.buildReferralLink(codeA)
    assertEquals("https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/?ref=$codeA", link)

    assertEquals(codeA, com.example.game.ReferralHelpers.extractReferralCodeFromInput(link))
    assertEquals(codeA, com.example.game.ReferralHelpers.extractReferralCodeFromInput("lumisort://invite?ref=$codeA"))
    assertEquals(codeA, com.example.game.ReferralHelpers.extractReferralCodeFromInput("  ${codeA.lowercase()}  "))
    assertEquals(null, com.example.game.ReferralHelpers.extractReferralCodeFromInput("bad!"))

    // Alternating ad schedule: 1st click AD, 2nd NO AD, 3rd AD, 4th NO AD
    assertTrue(com.example.game.ReferralHelpers.shouldShowInviteFriendAd(0))
    assertFalse(com.example.game.ReferralHelpers.shouldShowInviteFriendAd(1))
    assertTrue(com.example.game.ReferralHelpers.shouldShowInviteFriendAd(2))
    assertFalse(com.example.game.ReferralHelpers.shouldShowInviteFriendAd(3))

    // Self-referral, duplicate user, and duplicate device are strictly rejected
    assertTrue(com.example.game.ReferralHelpers.canApplyReferral("inviter1", "invitee1", false, false))
    assertFalse(com.example.game.ReferralHelpers.canApplyReferral("sameUid", "sameUid", false, false))
    assertFalse(com.example.game.ReferralHelpers.canApplyReferral("inviter1", "invitee1", true, false))
    assertFalse(com.example.game.ReferralHelpers.canApplyReferral("inviter1", "invitee1", false, true))

    // Reward strictly gated on Level 5 completion and single claim
    assertFalse(com.example.game.ReferralHelpers.isEligibleForReward(false, false, false))
    assertTrue(com.example.game.ReferralHelpers.isEligibleForReward(true, false, false))
    assertFalse(com.example.game.ReferralHelpers.isEligibleForReward(true, true, false))
    assertFalse(com.example.game.ReferralHelpers.isEligibleForReward(true, false, true))

    val h1 = com.example.game.ReferralHelpers.buildDeviceHash("device_abc")
    val h2 = com.example.game.ReferralHelpers.buildDeviceHash("device_abc")
    val h3 = com.example.game.ReferralHelpers.buildDeviceHash("device_xyz")
    assertEquals(h1, h2)
    assertFalse(h1 == h3)
    assertEquals(64, h1.length)
  }
}
