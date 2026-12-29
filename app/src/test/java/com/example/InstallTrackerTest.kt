package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallTrackerTest {

  @Test
  fun resolveLaunchSource_neverGuessesUnknownWhenNoSignals() {
    assertEquals(
      InstallSources.UNKNOWN,
      InstallTrackerHelpers.resolveLaunchSource(
        hasReferralCode = false,
        hasDeepLink = false,
        explicitSource = null,
      ),
    )
  }

  @Test
  fun resolveLaunchSource_returnsReferralOrShareLinkWhenKnown() {
    assertEquals(
      InstallSources.REFERRAL,
      InstallTrackerHelpers.resolveLaunchSource(hasReferralCode = true, hasDeepLink = true),
    )
    assertEquals(
      InstallSources.SHARE_LINK,
      InstallTrackerHelpers.resolveLaunchSource(hasReferralCode = false, hasDeepLink = true),
    )
    assertEquals(
      InstallSources.WEBSITE,
      InstallTrackerHelpers.resolveLaunchSource(
        hasReferralCode = false,
        hasDeepLink = false,
        explicitSource = "Website",
      ),
    )
  }

  @Test
  fun normalizeSource_mapsUnknownValuesToUnknown() {
    assertEquals(InstallSources.WEBSITE, InstallTrackerHelpers.normalizeSource("website"))
    assertEquals(InstallSources.DIRECT_APK, InstallTrackerHelpers.normalizeSource("Direct APK"))
    assertEquals(InstallSources.SHARE_LINK, InstallTrackerHelpers.normalizeSource("share_link"))
    assertEquals(InstallSources.REFERRAL, InstallTrackerHelpers.normalizeSource("referral"))
    assertEquals(InstallSources.UNKNOWN, InstallTrackerHelpers.normalizeSource("something_random"))
    assertEquals(InstallSources.UNKNOWN, InstallTrackerHelpers.normalizeSource(null))
  }

  @Test
  fun isDeveloperDevice_detectsVerifiedOwnerAndConfiguredTestDeviceId() {
    assertTrue(
      InstallTrackerHelpers.isDeveloperDevice(
        signedInEmail = "sarkarlepika888@gmail.com",
        isEmailVerified = true,
        ownerEmail = "sarkarlepika888@gmail.com",
        configuredTestDeviceId = "",
        currentRawDeviceId = "abc",
        currentDeviceHash = "hash1",
      ),
    )
    assertFalse(
      InstallTrackerHelpers.isDeveloperDevice(
        signedInEmail = "sarkarlepika888@gmail.com",
        isEmailVerified = false,
        ownerEmail = "sarkarlepika888@gmail.com",
        configuredTestDeviceId = "",
        currentRawDeviceId = "abc",
        currentDeviceHash = "hash1",
      ),
    )
    assertTrue(
      InstallTrackerHelpers.isDeveloperDevice(
        signedInEmail = "player@example.com",
        isEmailVerified = true,
        ownerEmail = "sarkarlepika888@gmail.com",
        configuredTestDeviceId = "DEV123",
        currentRawDeviceId = "dev123",
        currentDeviceHash = "hash2",
      ),
    )
    assertFalse(
      InstallTrackerHelpers.isDeveloperDevice(
        signedInEmail = "player@example.com",
        isEmailVerified = true,
        ownerEmail = "sarkarlepika888@gmail.com",
        configuredTestDeviceId = "DEV123",
        currentRawDeviceId = "other",
        currentDeviceHash = "hash2",
      ),
    )
  }

  @Test
  fun dayKeyUtc_formatsIsoDate() {
    // 2026-12-28T12:00:00Z = 1798459200000L
    assertEquals("2026-12-28", InstallTrackerHelpers.dayKeyUtc(1798459200000L))
  }
}
