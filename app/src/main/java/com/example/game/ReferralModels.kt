package com.example.game

import java.security.MessageDigest
import java.util.Locale

object ReferralConstants {
  const val BASE_SITE_URL = "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/"
  const val REWARD_POINTS = 100
  const val REQUIRED_LEVEL = 5
  const val DEEP_LINK_SCHEME = "lumisort"
  const val DEEP_LINK_HOST = "invite"
}

data class ReferralHistoryItem(
  val inviteeUid: String,
  val inviteeName: String,
  val joinedAtMs: Long = 0L,
  val level5Completed: Boolean = false,
  val rewardClaimed: Boolean = false,
  val rewardPoints: Int = ReferralConstants.REWARD_POINTS,
) {
  val statusLabel: String
    get() =
      when {
        rewardClaimed -> "${rewardPoints} Points Received"
        level5Completed -> "Level ${ReferralConstants.REQUIRED_LEVEL} Completed"
        inviteeUid.isNotBlank() -> "Joined"
        else -> "Pending"
      }
}

object ReferralHelpers {
  private val CODE_REGEX = Regex("^[A-Z0-9]{6,16}$")
  private val QUERY_REF_REGEX = Regex("[?&]ref=([A-Za-z0-9]{6,16})", RegexOption.IGNORE_CASE)

  /**
   * Produces a stable, short, uppercase alphanumeric referral code for a player ID.
   * For signed-out sessions, pass a stable local seed instead of an empty string.
   */
  fun generateReferralCode(seed: String): String {
    val clean = seed.trim().ifEmpty { "lumisort-guest" }
    val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val body = buildString(6) {
      for (i in 0 until 6) {
        val idx = (digest[i].toInt() and 0xFF) % alphabet.length
        append(alphabet[idx])
      }
    }
    return "LM$body"
  }

  fun normalizeCode(raw: String?): String? {
    val cleaned = raw?.trim()?.uppercase(Locale.US).orEmpty()
    return if (CODE_REGEX.matches(cleaned)) cleaned else null
  }

  fun buildReferralLink(code: String): String {
    val safeCode = normalizeCode(code) ?: return ReferralConstants.BASE_SITE_URL
    return "${ReferralConstants.BASE_SITE_URL}?ref=$safeCode"
  }

  fun buildShareMessage(code: String): String {
    val link = buildReferralLink(code)
    return "Play LumiSort with me! Download from my invite link and complete Level ${ReferralConstants.REQUIRED_LEVEL} so I can earn ${ReferralConstants.REWARD_POINTS} points:\n$link"
  }

  /**
   * Extracts a normalized referral code from a website link, deep link, or raw pasted code.
   */
  fun extractReferralCodeFromInput(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    QUERY_REF_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { matched ->
      return normalizeCode(matched)
    }
    return normalizeCode(trimmed)
  }

  /**
   * Strictly alternating ad schedule for Invite Friend button clicks:
   * Click 1 (counter=0): AD
   * Click 2 (counter=1): No AD
   * Click 3 (counter=2): AD
   * Click 4 (counter=3): No AD
   */
  fun shouldShowInviteFriendAd(counter: Int): Boolean =
    (counter.coerceAtLeast(0) % 2) == 0

  fun canApplyReferral(
    inviterUid: String,
    inviteeUid: String,
    alreadyReferred: Boolean,
    deviceAlreadyUsed: Boolean,
  ): Boolean {
    if (inviterUid.isBlank() || inviteeUid.isBlank()) return false
    if (inviterUid == inviteeUid) return false
    if (alreadyReferred) return false
    if (deviceAlreadyUsed) return false
    return true
  }

  fun isEligibleForReward(
    level5Completed: Boolean,
    rewardClaimed: Boolean,
    alreadyClaimedLocally: Boolean,
  ): Boolean = level5Completed && !rewardClaimed && !alreadyClaimedLocally

  fun buildDeviceHash(rawDeviceId: String): String {
    val clean = rawDeviceId.trim().ifEmpty { return "" }
    val bytes = MessageDigest.getInstance("SHA-256").digest("lumisort-ref:$clean".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(Locale.US, it) }
  }

  fun fallbackFriendName(uid: String): String {
    val prefixes = listOf("Lumi", "Aqua", "Prism", "Spark", "Nova", "Coral", "Breeze", "Star")
    val suffixes = listOf("Drop", "Wave", "Glow", "Fox", "Mint", "Gem", "Cloud", "Pearl")
    val digest = MessageDigest.getInstance("SHA-256").digest(uid.ifBlank { "friend" }.toByteArray(Charsets.UTF_8))
    val p = prefixes[(digest[0].toInt() and 0xFF) % prefixes.size]
    val s = suffixes[(digest[1].toInt() and 0xFF) % suffixes.size]
    val num = 100 + ((digest[2].toInt() and 0xFF) * 3) % 899
    return "$p$s$num"
  }
}
