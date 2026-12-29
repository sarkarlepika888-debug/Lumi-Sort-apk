package com.lumisort.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAnalyticsHelpersTest {

  @Test
  fun aggregateDownloads_deduplicatesDeviceHashAndExcludesDeveloperDevices() {
    val installs =
      listOf(
        AppInstallRow("hash_a", "2026-12-28", "Referral", "1.0.13", isDeveloperDevice = false),
        // Duplicate reopen / re-log from same device must NOT double-count
        AppInstallRow("hash_a", "2026-12-28", "Referral", "1.0.13", isDeveloperDevice = false),
        AppInstallRow("HASH_A", "2026-12-27", "Website", "1.0.13", isDeveloperDevice = false),
        // Yesterday real install with unknown source
        AppInstallRow("hash_b", "2026-12-27", "Unknown", "1.0.13", isDeveloperDevice = false),
        // Older than 7 days (day -8): drops out of 7-day table, MUST stay in Total
        AppInstallRow("hash_old", "2026-12-18", "Direct APK", "1.0.12", isDeveloperDevice = false),
        // Developer test device: excluded from real counts & shown separately
        AppInstallRow("hash_dev", "2026-12-28", "Unknown", "1.0.13", isDeveloperDevice = true),
      )

    val stats =
      AdminAnalyticsHelpers.aggregateDownloads(
        installs = installs,
        websiteDownloadClickDayKeys = listOf("2026-12-28", "2026-12-27", "2026-12-18"),
        websiteDownloadClickSources = listOf("Referral", "Website", "Website"),
        todayIso = "2026-12-28",
      )

    assertEquals(1, stats.installsToday)
    assertEquals(1, stats.installsYesterday)
    assertEquals(3, stats.installsTotal)
    assertEquals(1, stats.developerTestInstalls)

    assertEquals(1, stats.websiteClicksToday)
    assertEquals(1, stats.websiteClicksYesterday)
    assertEquals(3, stats.websiteClicksTotal)

    assertEquals(7, stats.last7Days.size)
    assertEquals(1, stats.last7Days[0].uniqueInstalls)
    assertEquals(1, stats.last7Days[1].uniqueInstalls)
    assertEquals(2, stats.last7Days.sumOf { it.uniqueInstalls }) // day -8 rolled off, Total stays 3

    val unknownRow = stats.sourceBreakdown.firstOrNull { it.source == "Unknown" }
    assertTrue(unknownRow != null && unknownRow.installs == 1)
  }

  @Test
  fun aggregateReferrals_deduplicatesBlocksSelfReferralAndKeepsTotalAfter7Days() {
    val rows =
      listOf(
        ReferralAdminRow(
          inviteeUid = "u2",
          inviteeName = "Riya",
          inviterUid = "u1",
          inviterName = "Lepika",
          referralCode = "LMABC123",
          dayKey = "2026-12-28",
          joinedAtMs = 3000L,
        ),
        // Duplicate inviteeUid must NOT double-count
        ReferralAdminRow(
          inviteeUid = "u2",
          inviteeName = "Riya",
          inviterUid = "u1",
          inviterName = "Lepika",
          referralCode = "LMABC123",
          dayKey = "2026-12-28",
          joinedAtMs = 2000L,
        ),
        // Self-referral must be ignored
        ReferralAdminRow(
          inviteeUid = "u1",
          inviteeName = "Lepika",
          inviterUid = "u1",
          inviterName = "Lepika",
          referralCode = "LMABC123",
          dayKey = "2026-12-28",
          joinedAtMs = 1500L,
        ),
        // Older than 7 days: must drop from 7-day list, keep in Total
        ReferralAdminRow(
          inviteeUid = "u3",
          inviteeName = "Arjun",
          inviterUid = "u1",
          inviterName = "Lepika",
          referralCode = "LMABC123",
          dayKey = "2026-12-10",
          joinedAtMs = 1000L,
        ),
      )

    val stats = AdminAnalyticsHelpers.aggregateReferrals(rows, todayIso = "2026-12-28")
    assertEquals(1, stats.referralsToday)
    assertEquals(2, stats.referralsTotal)
    assertEquals(7, stats.last7Days.size)
    assertEquals(1, stats.last7Days.sumOf { it.count }) // old day moved out of 7-day list

    val byInvitee = AdminAnalyticsHelpers.filterReferrals(stats.records, "riy")
    assertEquals(1, byInvitee.size)
    assertEquals("Riya", byInvitee.first().inviteeName)

    val byInviter = AdminAnalyticsHelpers.filterReferrals(stats.records, "lepika")
    assertEquals(2, byInviter.size)

    val byCode = AdminAnalyticsHelpers.filterReferrals(stats.records, "lmabc123")
    assertEquals(2, byCode.size)
  }
}
