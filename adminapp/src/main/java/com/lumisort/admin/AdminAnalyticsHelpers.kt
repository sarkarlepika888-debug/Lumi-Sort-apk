package com.lumisort.admin

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure, deterministic aggregation helpers for Downloads & Referral System metrics.
 * Guarantees:
 * - Duplicate deviceHash installs are counted strictly once.
 * - Developer/test installs are excluded from real counts and tracked separately.
 * - Rolling 7-day day-by-day buckets never reduce all-time Total counts.
 * - Referral records are deduplicated per inviteeUid and block self-referrals.
 * - Unknown install sources are shown as "Unknown" (never guessed).
 */
object AdminAnalyticsHelpers {
  private val KNOWN_SOURCES = listOf("Website", "Direct APK", "Share Link", "Referral", "Unknown")

  fun normalizeDayKey(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    val match = Regex("^(\\d{4}-\\d{2}-\\d{2})").find(clean)
    return match?.groupValues?.get(1) ?: ""
  }

  fun normalizeSource(raw: String?): String {
    return when (raw?.trim()?.lowercase(Locale.US).orEmpty()) {
      "website", "web" -> "Website"
      "direct apk", "direct_apk", "apk", "direct" -> "Direct APK"
      "share link", "share_link", "share" -> "Share Link"
      "referral", "invite" -> "Referral"
      else -> "Unknown"
    }
  }

  fun utcDayKey(timestampMs: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(timestampMs)
  }

  fun last7DayKeys(todayIso: String): List<Pair<String, String>> {
    val parseFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    val labelFmt = SimpleDateFormat("MMM d", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    val parsed = runCatching { parseFmt.parse(normalizeDayKey(todayIso)) }.getOrNull()
    if (parsed != null) {
      cal.time = parsed
    }
    val result = mutableListOf<Pair<String, String>>()
    // Newest first (Today -> 6 days ago)
    for (offset in 0 until 7) {
      val dayCal = cal.clone() as Calendar
      dayCal.add(Calendar.DAY_OF_YEAR, -offset)
      val iso = parseFmt.format(dayCal.time)
      val lbl =
        when (offset) {
          0 -> "Today"
          1 -> "Yesterday"
          else -> labelFmt.format(dayCal.time)
        }
      result.add(iso to lbl)
    }
    return result
  }

  fun aggregateDownloads(
    installs: List<AppInstallRow>,
    websiteDownloadClickDayKeys: List<String>,
    websiteDownloadClickSources: List<String>,
    todayIso: String,
  ): DownloadsStatsState {
    val cleanToday = normalizeDayKey(todayIso).ifEmpty { utcDayKey(System.currentTimeMillis()) }
    val days = last7DayKeys(cleanToday)
    val yesterdayIso = days.getOrNull(1)?.first ?: cleanToday
    val dayIndex = days.mapIndexed { idx, p -> p.first to idx }.toMap()

    // Deduplicate strictly by deviceHash so reopening/re-logging never double-counts
    val uniqueByDevice = linkedMapOf<String, AppInstallRow>()
    for (row in installs) {
      val hash = row.deviceHash.trim().lowercase(Locale.US)
      if (hash.isEmpty()) continue
      if (!uniqueByDevice.containsKey(hash)) {
        uniqueByDevice[hash] = row
      }
    }

    var devCount = 0
    val realInstalls = mutableListOf<AppInstallRow>()
    for (row in uniqueByDevice.values) {
      if (row.isDeveloperDevice) {
        devCount++
      } else {
        realInstalls.add(row)
      }
    }

    val installDayCounts = IntArray(7)
    var installsToday = 0
    var installsYesterday = 0
    val installSources = linkedMapOf<String, Int>()
    KNOWN_SOURCES.forEach { installSources[it] = 0 }

    for (row in realInstalls) {
      val key = normalizeDayKey(row.dayKey).ifEmpty {
        if (row.createdAtMs > 0L) utcDayKey(row.createdAtMs) else ""
      }
      if (key == cleanToday) installsToday++
      if (key == yesterdayIso) installsYesterday++
      dayIndex[key]?.let { idx -> installDayCounts[idx]++ }
      val src = normalizeSource(row.source)
      installSources[src] = (installSources[src] ?: 0) + 1
    }

    val clickDayCounts = IntArray(7)
    var clicksToday = 0
    var clicksYesterday = 0
    val clickSources = linkedMapOf<String, Int>()
    KNOWN_SOURCES.forEach { clickSources[it] = 0 }

    websiteDownloadClickDayKeys.forEachIndexed { i, rawDay ->
      val key = normalizeDayKey(rawDay)
      if (key == cleanToday) clicksToday++
      if (key == yesterdayIso) clicksYesterday++
      dayIndex[key]?.let { idx -> clickDayCounts[idx]++ }
      val rawSrc = websiteDownloadClickSources.getOrNull(i)
      val src =
        if (rawSrc.isNullOrBlank()) "Website"
        else {
          val norm = normalizeSource(rawSrc)
          if (norm == "Unknown" && rawSrc.contains("direct", ignoreCase = true)) "Website" else norm
        }
      clickSources[src] = (clickSources[src] ?: 0) + 1
    }

    val dailyRows =
      days.mapIndexed { idx, (iso, lbl) ->
        DailyDownloadRow(
          dayKey = iso,
          label = lbl,
          uniqueInstalls = installDayCounts[idx],
          websiteClicks = clickDayCounts[idx],
        )
      }

    val sourceRows =
      KNOWN_SOURCES.mapNotNull { src ->
        val instCount = installSources[src] ?: 0
        val clkCount = clickSources[src] ?: 0
        if (src == "Unknown" || instCount > 0 || clkCount > 0) {
          SourceBreakdownRow(source = src, installs = instCount, websiteClicks = clkCount)
        } else null
      }

    return DownloadsStatsState(
      installsToday = installsToday,
      installsYesterday = installsYesterday,
      installsTotal = realInstalls.size,
      developerTestInstalls = devCount,
      websiteClicksToday = clicksToday,
      websiteClicksYesterday = clicksYesterday,
      websiteClicksTotal = websiteDownloadClickDayKeys.size,
      last7Days = dailyRows,
      sourceBreakdown = sourceRows,
    )
  }

  fun aggregateReferrals(
    rawReferrals: List<ReferralAdminRow>,
    todayIso: String,
  ): ReferralStatsState {
    val cleanToday = normalizeDayKey(todayIso).ifEmpty { utcDayKey(System.currentTimeMillis()) }
    val days = last7DayKeys(cleanToday)
    val dayIndex = days.mapIndexed { idx, p -> p.first to idx }.toMap()

    // Deduplicate strictly by inviteeUid and exclude self-referrals
    val uniqueByInvitee = linkedMapOf<String, ReferralAdminRow>()
    for (row in rawReferrals) {
      val invitee = row.inviteeUid.trim()
      val inviter = row.inviterUid.trim()
      if (invitee.isEmpty() || inviter.isEmpty() || invitee == inviter) continue
      if (!uniqueByInvitee.containsKey(invitee)) {
        uniqueByInvitee[invitee] = row
      }
    }

    val validList = uniqueByInvitee.values.sortedByDescending { it.joinedAtMs }
    val dayCounts = IntArray(7)
    var todayCount = 0

    for (row in validList) {
      val key = normalizeDayKey(row.dayKey).ifEmpty {
        if (row.joinedAtMs > 0L) utcDayKey(row.joinedAtMs) else ""
      }
      if (key == cleanToday) todayCount++
      dayIndex[key]?.let { idx -> dayCounts[idx]++ }
    }

    val dailyRows =
      days.mapIndexed { idx, (iso, lbl) ->
        DailyReferralRow(dayKey = iso, label = lbl, count = dayCounts[idx])
      }

    return ReferralStatsState(
      referralsToday = todayCount,
      referralsTotal = validList.size,
      last7Days = dailyRows,
      records = validList,
    )
  }

  fun filterReferrals(records: List<ReferralAdminRow>, query: String): List<ReferralAdminRow> {
    val q = query.trim().lowercase(Locale.US)
    if (q.isEmpty()) return records
    return records.filter { r ->
      r.inviteeName.lowercase(Locale.US).contains(q) ||
        r.inviterName.lowercase(Locale.US).contains(q) ||
        r.referralCode.lowercase(Locale.US).contains(q) ||
        r.inviteeEmail.lowercase(Locale.US).contains(q) ||
        r.inviterEmail.lowercase(Locale.US).contains(q)
    }
  }
}
