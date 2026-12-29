package com.example.game

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object InstallSources {
  const val WEBSITE = "Website"
  const val DIRECT_APK = "Direct APK"
  const val SHARE_LINK = "Share Link"
  const val REFERRAL = "Referral"
  const val UNKNOWN = "Unknown"

  val ALL = setOf(WEBSITE, DIRECT_APK, SHARE_LINK, REFERRAL, UNKNOWN)
}

/**
 * Pure helper utilities for first-time install tracking and referral day keys.
 * Never guesses unknown install sources.
 */
object InstallTrackerHelpers {
  fun normalizeSource(raw: String?): String {
    val value = raw?.trim().orEmpty()
    return when (value.lowercase(Locale.US)) {
      "website", "web" -> InstallSources.WEBSITE
      "direct apk", "direct_apk", "apk", "direct" -> InstallSources.DIRECT_APK
      "share link", "share_link", "share" -> InstallSources.SHARE_LINK
      "referral", "invite" -> InstallSources.REFERRAL
      else -> InstallSources.UNKNOWN
    }
  }

  fun resolveLaunchSource(
    hasReferralCode: Boolean,
    hasDeepLink: Boolean,
    explicitSource: String? = null,
  ): String {
    if (!explicitSource.isNullOrBlank()) {
      val normalized = normalizeSource(explicitSource)
      if (normalized != InstallSources.UNKNOWN) return normalized
    }
    return when {
      hasReferralCode -> InstallSources.REFERRAL
      hasDeepLink -> InstallSources.SHARE_LINK
      else -> InstallSources.UNKNOWN
    }
  }

  fun dayKeyUtc(timestampMs: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(timestampMs))
  }

  fun isDeveloperDevice(
    signedInEmail: String?,
    isEmailVerified: Boolean,
    ownerEmail: String,
    configuredTestDeviceId: String?,
    currentRawDeviceId: String?,
    currentDeviceHash: String?,
  ): Boolean {
    if (isEmailVerified && !signedInEmail.isNullOrBlank() &&
        signedInEmail.equals(ownerEmail, ignoreCase = true)) {
      return true
    }
    val testId = configuredTestDeviceId?.trim().orEmpty()
    if (testId.isNotEmpty()) {
      if (!currentRawDeviceId.isNullOrBlank() && testId.equals(currentRawDeviceId.trim(), ignoreCase = true)) {
        return true
      }
      if (!currentDeviceHash.isNullOrBlank() && testId.equals(currentDeviceHash.trim(), ignoreCase = true)) {
        return true
      }
    }
    return false
  }
}
