package com.lumisort.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DownloadsTrackingSection(
  stats: DownloadsStatsState,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Unique First-Time App Installs",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color(0xFF0F172A),
        )
        Text(
          "1 device = 1 install. Reopening the app never increases this count.",
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFF64748B),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricTile("Today", "${stats.installsToday}", Color(0xFF2563EB), Modifier.weight(1f))
          MetricTile("Yesterday", "${stats.installsYesterday}", Color(0xFF0EA5E9), Modifier.weight(1f))
          MetricTile("Total", "${stats.installsTotal}", Color(0xFF059669), Modifier.weight(1f))
        }
        if (stats.developerTestInstalls > 0) {
          Text(
            "Developer/test installs excluded: ${stats.developerTestInstalls} (tracked separately)",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF64748B),
          )
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Website APK Download Clicks",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color(0xFF0F172A),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricTile("Today", "${stats.websiteClicksToday}", Color(0xFF7C3AED), Modifier.weight(1f))
          MetricTile("Yesterday", "${stats.websiteClicksYesterday}", Color(0xFF8B5CF6), Modifier.weight(1f))
          MetricTile("Total", "${stats.websiteClicksTotal}", Color(0xFF4F46E5), Modifier.weight(1f))
        }
      }
    }

    item {
      TrackingCard(
        title = "Last 7 Days (Day-by-Day)",
        subtitle = "Older days roll off this table; Total never decreases.",
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Date", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.weight(1.4f))
          Text("Installs", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF059669), modifier = Modifier.weight(0.8f))
          Text("Web Clicks", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5), modifier = Modifier.weight(0.8f))
        }
        HorizontalDivider(color = Color(0xFFE2E8F0))
        stats.last7Days.forEach { day ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1.4f)) {
              Text(day.dayKey, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
              Text(day.label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
            }
            Text("${day.uniqueInstalls}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF059669), modifier = Modifier.weight(0.8f))
            Text("${day.websiteClicks}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF4F46E5), modifier = Modifier.weight(0.8f))
          }
          HorizontalDivider(color = Color(0xFFF1F5F9))
        }
      }
    }

    item {
      TrackingCard(
        title = "Download Sources",
        subtitle = "Unknown sources are explicitly shown as \"Unknown\".",
      ) {
        if (stats.sourceBreakdown.isEmpty()) {
          Text("No download or install events recorded yet.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
        } else {
          stats.sourceBreakdown.forEach { row ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(row.source, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), modifier = Modifier.weight(1.4f))
              Text("${row.installs} inst.", style = MaterialTheme.typography.labelMedium, color = Color(0xFF059669), modifier = Modifier.weight(0.8f))
              Text("${row.websiteClicks} clk.", style = MaterialTheme.typography.labelMedium, color = Color(0xFF4F46E5), modifier = Modifier.weight(0.8f))
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))
          }
        }
      }
    }
  }
}

@Composable
fun ReferralSystemSection(
  stats: ReferralStatsState,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  val filtered =
    remember(stats.records, searchQuery) {
      AdminAnalyticsHelpers.filterReferrals(stats.records, searchQuery)
    }
  val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricTile("Today", "${stats.referralsToday}", Color(0xFF7C3AED), Modifier.weight(1f))
        MetricTile("Total Referrals", "${stats.referralsTotal}", Color(0xFF059669), Modifier.weight(1f))
      }
    }

    item {
      TrackingCard(
        title = "Last 7 Days (Day-by-Day)",
        subtitle = "Older days move out after 7 days; Total never decreases.",
      ) {
        stats.last7Days.forEach { day ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "${day.dayKey} (${day.label})",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF0F172A),
            )
            Text(
              "${day.count}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFF7C3AED),
            )
          }
          HorizontalDivider(color = Color(0xFFF1F5F9))
        }
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        label = { Text("Search by player name, email, or code") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search referrals") },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("referral_search_input"),
      )
    }

    item {
      Text(
        "Referral History (${filtered.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = Color(0xFF0F172A),
      )
    }

    if (filtered.isEmpty()) {
      item {
        TrackingCard(title = "No Referrals Found", subtitle = "Live updates appear automatically here.") {
          Text(
            if (searchQuery.isBlank()) "When a new player registers using a referral link or code, both names and the date/time will appear here."
            else "No referral records match \"$searchQuery\".",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B),
          )
        }
      }
    } else {
      itemsIndexed(filtered, key = { idx, r -> "${idx}_${r.inviteeUid}" }) { _, row ->
        Card(
          colors = CardDefaults.cardColors(containerColor = Color.White),
          shape = RoundedCornerShape(14.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                row.inviteeName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A),
              )
              val badgeColor =
                when {
                  row.rewardClaimed -> Color(0xFFDCFCE7)
                  row.level5Completed -> Color(0xFFFEF3C7)
                  else -> Color(0xFFEDE9FE)
                }
              val badgeTextColor =
                when {
                  row.rewardClaimed -> Color(0xFF166534)
                  row.level5Completed -> Color(0xFF92400E)
                  else -> Color(0xFF5B21B6)
                }
              val badgeLabel =
                when {
                  row.rewardClaimed -> "Rewarded"
                  row.level5Completed -> "Level 5 Done"
                  else -> "Joined"
                }
              Box(
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(badgeColor).padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Text(badgeLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = badgeTextColor)
              }
            }
            if (row.inviteeEmail.isNotBlank()) {
              Text(row.inviteeEmail, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
            }
            Spacer(Modifier.height(2.dp))
            Text(
              "Referred by: ${row.inviterName} (${row.referralCode})",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF334155),
            )
            val dateText =
              if (row.joinedAtMs > 0L) dateFmt.format(Date(row.joinedAtMs))
              else row.dayKey.ifBlank { "—" }
            Text("Joined: $dateText", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
          }
        }
      }
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = Color.White),
    shape = RoundedCornerShape(14.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
      Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = accent)
    }
  }
}

@Composable
private fun TrackingCard(
  title: String,
  subtitle: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = Color.White),
    shape = RoundedCornerShape(16.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
      Spacer(Modifier.height(4.dp))
      content()
    }
  }
}
