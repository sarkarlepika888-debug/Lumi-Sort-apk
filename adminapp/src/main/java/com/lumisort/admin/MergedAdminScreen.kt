package com.lumisort.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WEBSITE_DOWNLOAD_PAGE_URL =
  "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/"

@Composable
fun MergedAdminScreen(
  state: AdminUiState,
  onSaveWebsite: (WebsiteControlsState) -> Unit,
  onSaveAdControls: (GameAdControlsState) -> Unit,
  onPublishNewUpdate: (enabled: Boolean, version: String, message: String, link: String) -> Unit,
  onSendNotification: (title: String, message: String, target: String, expiryHours: Int) -> Unit,
  onDeleteNotification: (notifId: String) -> Unit,
  onSaveOneSignalConfig: (appId: String, restApiKey: String, enabled: Boolean) -> Unit,
  onSetAdminLevel: (Int) -> Unit,
  onRemoveAdminLevel: () -> Unit,
  onUpdateCoins: (PlayerRow, Long) -> Unit,
  onToggleBan: (PlayerRow) -> Unit,
  onConvertToRupees: () -> Unit,
  onSaveEarnings: (rewarded: Double, interstitial: Double, banner: Double, rate: Double) -> Unit,
  onUpdatePassword: (adminPw: String) -> Unit,
  onUpdateHint: (hint: String) -> Unit,
  onLock: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onLock() }
  var selectedSection by remember { mutableIntStateOf(0) }
  var editPlayer by remember { mutableStateOf<PlayerRow?>(null) }
  var editCoinsText by remember { mutableStateOf("") }

  Column(
    modifier = modifier.fillMaxSize().background(Color(0xFFF5F7FB))
  ) {
    // Top Header
    Surface(color = Color.White, shadowElevation = 2.dp) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "A.N Lumi Sort",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFF0F172A),
            )
            Text(
              "Website + App Panel (v1.4.1)",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFF64748B),
            )
          }
          IconButton(onClick = onLock, modifier = Modifier.testTag("admin_lock_button")) {
            Icon(Icons.Default.Lock, contentDescription = "Lock Admin Panel", tint = Color(0xFF334155))
          }
          IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_signout_button")) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = Color(0xFFEF4444))
          }
        }

        if (!state.statusMessage.isNullOrBlank()) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(Color(0xFFDCFCE7))
                .padding(horizontal = 16.dp, vertical = 8.dp)
          ) {
            Text(
              state.statusMessage,
              color = Color(0xFF166534),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        ScrollableTabRow(selectedTabIndex = selectedSection, containerColor = Color.White, edgePadding = 8.dp) {
          Tab(
            selected = selectedSection == 0,
            onClick = { selectedSection = 0 },
            text = { Text("Website", fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("tab_website_admin"),
          )
          Tab(
            selected = selectedSection == 1,
            onClick = { selectedSection = 1 },
            text = { Text("App Admin", fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("tab_app_admin"),
          )
          Tab(
            selected = selectedSection == 2,
            onClick = { selectedSection = 2 },
            text = { Text("Downloads", fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("tab_downloads"),
          )
          Tab(
            selected = selectedSection == 3,
            onClick = { selectedSection = 3 },
            text = { Text("Referral System", fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("tab_referral_system"),
          )
        }
      }
    }

    when (selectedSection) {
      0 ->
        WebsiteAdminSection(
          website = state.website,
          websiteCountries = state.websiteCountries,
          totalWebsiteCountryVisitors = state.totalWebsiteCountryVisitors,
          onSave = onSaveWebsite,
        )
      1 ->
        AppAdminSection(
          state = state,
          onSaveAdControls = onSaveAdControls,
          onPublishNewUpdate = onPublishNewUpdate,
          onSendNotification = onSendNotification,
          onDeleteNotification = onDeleteNotification,
          onSaveOneSignalConfig = onSaveOneSignalConfig,
          onSetAdminLevel = onSetAdminLevel,
          onRemoveAdminLevel = onRemoveAdminLevel,
          onConvertToRupees = onConvertToRupees,
          onSaveEarnings = onSaveEarnings,
          onEditCoinsClick = { p ->
            editPlayer = p
            editCoinsText = p.coins.toString()
          },
          onToggleBan = onToggleBan,
          onUpdatePassword = onUpdatePassword,
          onUpdateHint = onUpdateHint,
        )
      2 ->
        DownloadsTrackingSection(stats = state.downloadsStats)
      else ->
        ReferralSystemSection(stats = state.referralStats)
    }
  }

  val p = editPlayer
  if (p != null) {
    AlertDialog(
      onDismissRequest = { editPlayer = null },
      title = { Text("Edit Coins — ${p.playerName}") },
      text = {
        OutlinedTextField(
          value = editCoinsText,
          onValueChange = { editCoinsText = it.filter(Char::isDigit) },
          label = { Text("Exact New Coin Balance") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
      },
      confirmButton = {
        Button(onClick = {
          onUpdateCoins(p, editCoinsText.toLongOrNull() ?: p.coins)
          editPlayer = null
        }) { Text("Save Live") }
      },
      dismissButton = { TextButton(onClick = { editPlayer = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun WebsiteAdminSection(
  website: WebsiteControlsState,
  websiteCountries: List<WebsiteCountryRow>,
  totalWebsiteCountryVisitors: Int,
  onSave: (WebsiteControlsState) -> Unit,
) {
  var websiteOn by remember(website.websiteOn) { mutableStateOf(website.websiteOn) }
  var downloadOn by remember(website.downloadButtonOn) { mutableStateOf(website.downloadButtonOn) }
  var adsOn by remember(website.websiteAdsOn) { mutableStateOf(website.websiteAdsOn) }
  var maintenanceMsg by remember(website.maintenanceMessage) { mutableStateOf(website.maintenanceMessage) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiCard("Visitors Today", "${website.visitorsToday}", "Website visits today", Modifier.weight(1f))
        KpiCard("Total Visitors", "${website.totalVisitors}", "All-time website visits", Modifier.weight(1f))
      }
    }
    item {
      KpiCard("Download Button Clicks", "${website.downloadClicks}", "APK download taps from website", Modifier.fillMaxWidth())
    }
    item {
      SectionCard(title = "Website Controls", subtitle = "Live control synced directly with your website") {
        ToggleRow("Website ON / OFF", "When OFF shows \"Website is under maintenance\"", websiteOn) {
          websiteOn = it
          onSave(website.copy(websiteOn = it, downloadButtonOn = downloadOn, websiteAdsOn = adsOn, maintenanceMessage = maintenanceMsg))
        }
        HorizontalDivider(color = Color(0xFFE5EAF2))
        ToggleRow("Download Button ON / OFF", "When OFF hides Download APK button", downloadOn) {
          downloadOn = it
          onSave(website.copy(websiteOn = websiteOn, downloadButtonOn = it, websiteAdsOn = adsOn, maintenanceMessage = maintenanceMsg))
        }
        HorizontalDivider(color = Color(0xFFE5EAF2))
        ToggleRow("Website Ads ON / OFF", "Shows or hides live banner ad on Website immediately", adsOn) {
          adsOn = it
          onSave(website.copy(websiteOn = websiteOn, downloadButtonOn = downloadOn, websiteAdsOn = it, maintenanceMessage = maintenanceMsg))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = maintenanceMsg,
          onValueChange = { maintenanceMsg = it },
          label = { Text("Maintenance Message") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Button(
          onClick = {
            onSave(
              website.copy(
                websiteOn = websiteOn,
                downloadButtonOn = downloadOn,
                websiteAdsOn = adsOn,
                maintenanceMessage = maintenanceMsg,
              )
            )
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_website_button"),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Save Website Settings Live", fontWeight = FontWeight.Bold)
        }
      }
    }
    item {
      SectionCard(
        title = "Website Visitors by Country",
        subtitle = "Real visitor countries only • TOTAL: $totalWebsiteCountryVisitors",
      ) {
        if (websiteCountries.isEmpty()) {
          Text("No real country visitor records yet.", color = Color(0xFF64748B), style = MaterialTheme.typography.bodySmall)
        } else {
          websiteCountries.forEachIndexed { idx, row ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                StatusBadge("Rank ${idx + 1}", if (idx == 0) Color(0xFF059669) else Color(0xFF2563EB))
                Spacer(Modifier.width(8.dp))
                Text(row.countryName, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
              }
              Text("${row.count} visitors", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppAdminSection(
  state: AdminUiState,
  onSaveAdControls: (GameAdControlsState) -> Unit,
  onPublishNewUpdate: (Boolean, String, String, String) -> Unit,
  onSendNotification: (String, String, String, Int) -> Unit,
  onDeleteNotification: (String) -> Unit,
  onSaveOneSignalConfig: (String, String, Boolean) -> Unit,
  onSetAdminLevel: (Int) -> Unit,
  onRemoveAdminLevel: () -> Unit,
  onConvertToRupees: () -> Unit,
  onSaveEarnings: (Double, Double, Double, Double) -> Unit,
  onEditCoinsClick: (PlayerRow) -> Unit,
  onToggleBan: (PlayerRow) -> Unit,
  onUpdatePassword: (String) -> Unit,
  onUpdateHint: (String) -> Unit,
) {
  var ctrl by remember(state.adControls) { mutableStateOf(state.adControls) }
  var updEnabled by remember(state.adControls.newUpdateEnabled) { mutableStateOf(state.adControls.newUpdateEnabled) }
  var updVersion by remember(state.adControls.updateVersion) { mutableStateOf(state.adControls.updateVersion) }
  var updMessage by remember(state.adControls.updateMessage) { mutableStateOf(state.adControls.updateMessage) }
  var updLink by remember(state.adControls.updateLink) { mutableStateOf(state.adControls.updateLink) }
  var notifTitle by remember { mutableStateOf("") }
  var notifMessage by remember { mutableStateOf("") }
  var notifExpiryHours by remember { mutableStateOf("24") }
  var osAppId by remember(state.oneSignal.appId) { mutableStateOf(state.oneSignal.appId) }
  var osRestKey by remember(state.oneSignal.restApiKey) { mutableStateOf(state.oneSignal.restApiKey) }
  var osEnabled by remember(state.oneSignal.enabled) { mutableStateOf(state.oneSignal.enabled) }
  var adminLevelText by remember(state.adminTargetLevel) { mutableStateOf(state.adminTargetLevel.toString()) }
  var rewText by remember(state.adEarnings.rewardedRevenueUsd) { mutableStateOf(String.format(Locale.US, "%.2f", state.adEarnings.rewardedRevenueUsd)) }
  var intText by remember(state.adEarnings.interstitialRevenueUsd) { mutableStateOf(String.format(Locale.US, "%.2f", state.adEarnings.interstitialRevenueUsd)) }
  var banText by remember(state.adEarnings.bannerRevenueUsd) { mutableStateOf(String.format(Locale.US, "%.2f", state.adEarnings.bannerRevenueUsd)) }
  var rateText by remember(state.adEarnings.usdToInrRate) { mutableStateOf(String.format(Locale.US, "%.2f", state.adEarnings.usdToInrRate)) }
  var newAdminPw by remember { mutableStateOf("") }
  var newHint by remember { mutableStateOf("") }

  LaunchedEffect(state.adEarnings.usdToInrRate) {
    rateText = String.format(Locale.US, "%.2f", state.adEarnings.usdToInrRate)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // KPI Overview
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiCard("Total Users / Downloads", "${state.totalUsers}", "People who joined LumiSort", Modifier.weight(1f))
        KpiCard("Users Online Now", "${state.usersOnlineNow}", "Playing right now", Modifier.weight(1f))
      }
    }
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiCard("Today Active Users", "${state.todayActiveUsers}", "Active today", Modifier.weight(1f))
        KpiCard("Total Coins Earned", "${state.totalCoinsAllUsers}", "Coins held by all users", Modifier.weight(1f))
      }
    }

    // Dedicated New Update Popup Card (prominent at top)
    item {
      SectionCard(
        title = "New Update Popup",
        subtitle = "Shows on every app entry until user installs this version or you turn it OFF",
      ) {
        StatusBadge(
          if (updEnabled) "ON — LIVE" else "OFF — HIDDEN",
          if (updEnabled) Color(0xFF059669) else Color(0xFF64748B),
        )
        ToggleRow("Enable Update Popup", "Also sends a phone bar notification when published", updEnabled) {
          updEnabled = it
        }
        OutlinedTextField(
          value = updVersion,
          onValueChange = { updVersion = it },
          label = { Text("Update Version (e.g. 1.0.8)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("update_version_input"),
        )
        OutlinedTextField(
          value = updMessage,
          onValueChange = { updMessage = it },
          label = { Text("Update Message") },
          modifier = Modifier.fillMaxWidth().testTag("update_message_input"),
        )
        OutlinedTextField(
          value = updLink,
          onValueChange = { updLink = it },
          label = { Text("Update Link (https://...)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("update_link_input"),
        )
        OutlinedButton(
          onClick = {
            updLink = WEBSITE_DOWNLOAD_PAGE_URL
            if (updVersion.isBlank()) updVersion = "1.0.8"
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("Use Website Download Page Link") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onPublishNewUpdate(true, updVersion, updMessage, updLink) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("publish_update_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          ) { Text("Send / Publish Update", fontWeight = FontWeight.Bold) }
          OutlinedButton(
            onClick = {
              updEnabled = false
              onPublishNewUpdate(false, updVersion, updMessage, updLink)
            },
            modifier = Modifier.weight(1f).height(48.dp).testTag("turn_off_update_button"),
          ) { Text("Turn OFF", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444)) }
        }
      }
    }

    // Notifications (Free Closed-App Push via OneSignal)
    item {
      SectionCard(
        title = "OneSignal Free Push Setup (No Blaze Plan)",
        subtitle = "Delivers phone tray notifications even when the game is fully closed",
      ) {
        val osReady = osEnabled && osAppId.isNotBlank() && osRestKey.isNotBlank()
        StatusBadge(
          if (osReady) "CONNECTED" else "SETUP NEEDED",
          if (osReady) Color(0xFF059669) else Color(0xFFD97706),
        )
        Text(
          "1. Create a free account at onesignal.com and add an Android app.\n" +
            "2. Upload your Firebase Service Account JSON inside OneSignal → Android (FCM).\n" +
            "3. Paste App ID & REST API Key below (stored strictly admin-only).",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF475569),
        )
        ToggleRow("Enable OneSignal Closed-App Push", "Sends directly from this Admin App without CORS limits", osEnabled) {
          osEnabled = it
        }
        OutlinedTextField(
          value = osAppId,
          onValueChange = { osAppId = it.trim() },
          label = { Text("OneSignal App ID (UUID)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("onesignal_app_id_input"),
        )
        OutlinedTextField(
          value = osRestKey,
          onValueChange = { osRestKey = it.trim() },
          label = { Text("OneSignal REST API Key (Admin-Only)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("onesignal_rest_key_input"),
        )
        Button(
          onClick = { onSaveOneSignalConfig(osAppId, osRestKey, osEnabled) },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_onesignal_button"),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
        ) { Text("Save OneSignal Setup", fontWeight = FontWeight.Bold) }
      }
    }

    item {
      SectionCard(
        title = "Notifications (Phone Push)",
        subtitle = "Active devices registered: ${state.fcmDeviceCount}",
      ) {
        OutlinedTextField(
          value = notifTitle,
          onValueChange = { notifTitle = it.take(80) },
          label = { Text("Notification Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("notif_title_input"),
        )
        OutlinedTextField(
          value = notifMessage,
          onValueChange = { notifMessage = it.take(240) },
          label = { Text("Notification Message") },
          modifier = Modifier.fillMaxWidth().testTag("notif_message_input"),
        )
        OutlinedTextField(
          value = notifExpiryHours,
          onValueChange = { notifExpiryHours = it.filter(Char::isDigit).take(4) },
          label = { Text("Expire after hours (0 = never)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            onSendNotification(notifTitle, notifMessage, "all", notifExpiryHours.toIntOrNull() ?: 24)
            notifTitle = ""
            notifMessage = ""
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_notif_button"),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
        ) { Text("Send Push Notification", fontWeight = FontWeight.Bold) }
        if (state.notifications.isNotEmpty()) {
          Spacer(Modifier.height(6.dp))
          HorizontalDivider(color = Color(0xFFE5EAF2))
          Text("Sent History", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
          state.notifications.take(12).forEach { n ->
            val expLabel =
              if (n.expiresAtMs > 0L) {
                "Exp: ${SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(n.expiresAtMs))}"
              } else {
                "No expiry"
              }
            val effectiveStatus = n.pushStatus.ifBlank { n.fcmStatus }.uppercase(Locale.ROOT)
            val statusColor =
              when (effectiveStatus) {
                "SENT" -> Color(0xFF059669)
                "FAILED" -> Color(0xFFDC2626)
                "NOT_CONFIGURED" -> Color(0xFFD97706)
                else -> Color(0xFF64748B)
              }
            val providerLabel = if (n.pushProvider.isNotBlank()) " via ${n.pushProvider.uppercase(Locale.ROOT)}" else ""
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(Modifier.weight(1f)) {
                Text(n.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                Text(n.message, style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                Text(
                  "Push: $effectiveStatus$providerLabel • $expLabel",
                  style = MaterialTheme.typography.labelSmall,
                  color = statusColor,
                )
                if (n.pushError.isNotBlank()) {
                  Text(n.pushError, style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                }
              }
              IconButton(onClick = { onDeleteNotification(n.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Notification", tint = Color(0xFFEF4444))
              }
            }
          }
        }
      }
    }

    // Level Manage (Owner-Only Pinned Level — stays until Cancel/Remove)
    item {
      @OptIn(ExperimentalLayoutApi::class)
      SectionCard(
        title = "Level Management",
        subtitle = "Choose a level & tap Continue to send it ONLY to your own game (Home + Menu). Stays until you tap Cancel / Remove.",
      ) {
        val currentPick = (adminLevelText.toIntOrNull() ?: 1).coerceIn(1, 100)
        Text(
          text =
            if (state.adminLevelPinnedActive) "Pinned on My Game: Level ${state.adminTargetLevel} (playable again and again)"
            else "No level pinned on your game right now",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (state.adminLevelPinnedActive) Color(0xFF6D28D9) else Color(0xFF64748B),
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
          value = adminLevelText,
          onValueChange = { adminLevelText = it.filter(Char::isDigit).take(3) },
          label = { Text("Select Level (1–100)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_level_input"),
        )
        Slider(
          value = currentPick.toFloat(),
          onValueChange = { adminLevelText = it.toInt().coerceIn(1, 100).toString() },
          valueRange = 1f..100f,
          modifier = Modifier.fillMaxWidth().testTag("admin_level_slider"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          listOf(1, 5, 10, 25, 50, 75, 100).forEach { preset ->
            FilterChip(
              selected = currentPick == preset,
              onClick = { adminLevelText = preset.toString() },
              label = { Text("Lv $preset") },
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onSetAdminLevel((adminLevelText.toIntOrNull() ?: 1).coerceIn(1, 100)) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("apply_admin_level_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
          ) { Text("Continue", fontWeight = FontWeight.Bold) }
          if (state.adminLevelPinnedActive) {
            OutlinedButton(
              onClick = onRemoveAdminLevel,
              modifier = Modifier.weight(1f).height(48.dp).testTag("remove_admin_level_button"),
            ) { Text("Cancel / Remove", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) }
          }
        }
      }
    }

    // Ad Status & Live Counts (Today Only — Real Ads Only)
    item {
      val badgeColor =
        when (state.adStatusBadge) {
          "RUN ADS" -> Color(0xFF10B981)
          "LIMIT" -> Color(0xFFEF4444)
          "AD PROBLEM" -> Color(0xFFF59E0B)
          else -> Color(0xFF64748B)
        }
      SectionCard(title = "Live Ad Status (Today Only)", subtitle = "Real ads only — test ad requests excluded") {
        StatusBadge(state.adStatusBadge, badgeColor)
        Spacer(Modifier.height(10.dp))
        FormatCountRow("Banner Ad", state.bannerStats)
        FormatCountRow("Interstitial Ad", state.interstitialStats)
        FormatCountRow("Rewarded Ad", state.rewardedStats)
      }
    }

    // Ad Control Toggles (including device-specific Test Ads ON/OFF)
    item {
      SectionCard(title = "Ad Control", subtitle = "Test Ads show ONLY on Admin device") {
        ToggleRow("Master Ads ON / OFF", "Turn all game ads ON or OFF", ctrl.adsOn) { ctrl = ctrl.copy(adsOn = it) }
        ToggleRow("Test Ads ON / OFF", "When ON, ONLY Admin phone shows Test Ads; others get Real Ads", ctrl.testAdsEnabled) {
          val updated = ctrl.copy(testAdsEnabled = it)
          ctrl = updated
          onSaveAdControls(updated)
        }
        OutlinedTextField(
          value = ctrl.testAdsDeviceId,
          onValueChange = { ctrl = ctrl.copy(testAdsDeviceId = it) },
          label = { Text("Admin Test Device ID") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        ToggleRow("Banner Ad ON / OFF", "", ctrl.bannerAdsOn) { ctrl = ctrl.copy(bannerAdsOn = it) }
        ToggleRow("Interstitial Ad ON / OFF", "", ctrl.interstitialAdsOn) { ctrl = ctrl.copy(interstitialAdsOn = it) }
        ToggleRow("Rewarded Ad ON / OFF", "", ctrl.rewardedAdsOn) { ctrl = ctrl.copy(rewardedAdsOn = it) }
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = { onSaveAdControls(ctrl) },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_ad_controls_button"),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
          shape = RoundedCornerShape(12.dp),
        ) { Text("Save Ad Controls Live", fontWeight = FontWeight.Bold) }
      }
    }

    // Rolling 7-Day Ad Report (Real Ads Only)
    item {
      SectionCard(title = "Last 7 Days Ad Report (Real Only)", subtitle = "Resets fresh daily • 8th day removes oldest automatically") {
        state.weeklyAdReport.forEach { d ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(d.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
            Text(
              "Req ${d.requested} • Load ${d.loaded} • Fail ${d.failed} • Watch ${d.watched}",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF475569),
            )
          }
        }
      }
    }

    // Earnings + Convert to Rupees
    item {
      SectionCard(title = "Earnings (USD)", subtitle = "Total: $${String.format(Locale.US, "%.2f", state.adEarnings.totalUsd)}") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(rewText, { rewText = it }, label = { Text("Rewarded $") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(intText, { intText = it }, label = { Text("Interstitial $") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(banText, { banText = it }, label = { Text("Banner $") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(rateText, { rateText = it }, label = { Text("USD → INR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onConvertToRupees,
            modifier = Modifier.weight(1f).height(48.dp).testTag("convert_rupees_button"),
          ) { Text("Convert to Rupees", fontWeight = FontWeight.Bold) }
          Button(
            onClick = {
              onSaveEarnings(
                rewText.toDoubleOrNull() ?: 0.0,
                intText.toDoubleOrNull() ?: 0.0,
                banText.toDoubleOrNull() ?: 0.0,
                rateText.toDoubleOrNull() ?: 85.0,
              )
            },
            modifier = Modifier.weight(1f).height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          ) { Text("Save Earnings", fontWeight = FontWeight.Bold) }
        }
        if (state.adEarnings.convertedInrText.isNotBlank()) {
          Spacer(Modifier.height(8.dp))
          Text(
            state.adEarnings.convertedInrText,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF047857),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    // Download By Country (Real Only + Ranked)
    item {
      SectionCard(
        title = "Downloads by Country",
        subtitle = "Real countries only • TOTAL: ${state.totalCountryDownloads}",
      ) {
        if (state.countries.isEmpty()) {
          Text("No real country downloads recorded yet.", color = Color(0xFF64748B), style = MaterialTheme.typography.bodySmall)
        } else {
          state.countries.forEachIndexed { idx, c ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                StatusBadge("Rank ${idx + 1}", if (idx == 0) Color(0xFF059669) else Color(0xFF2563EB))
                Spacer(Modifier.width(8.dp))
                Text(c.countryName, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
              }
              Text("${c.count} downloads", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }
            c.cities.forEach { (place, cnt) ->
              Text("   ${c.countryName} > $place — $cnt Downloads", style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
            }
            Spacer(Modifier.height(4.dp))
          }
        }
      }
    }

    // Most Viewed Report
    item {
      SectionCard(title = "Most Viewed Report", subtitle = "Most Watched Real Ads & Most Opened Screens") {
        Text("Most Watched Ads", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        state.mostWatchedAds.forEach { item ->
          BadgeRow(item.label, "${item.count} times watched", item.badge, Color(0xFFEC4899))
        }
        Spacer(Modifier.height(8.dp))
        Text("Most Viewed Screens", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        if (state.mostViewedScreens.isEmpty()) {
          Text("No screen views yet.", color = Color(0xFF64748B), style = MaterialTheme.typography.bodySmall)
        } else {
          state.mostViewedScreens.forEach { item ->
            BadgeRow(item.label, "${item.count} times opened", item.badge, Color(0xFF2563EB))
          }
        }
      }
    }

    // Download Locations
    item {
      SectionCard(title = "Download Locations", subtitle = "Top verified cities & places") {
        if (state.downloadLocations.isEmpty()) {
          Text("No verified locations yet.", color = Color(0xFF64748B), style = MaterialTheme.typography.bodySmall)
        } else {
          state.downloadLocations.take(15).forEach { (loc, cnt) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(loc, style = MaterialTheme.typography.bodySmall)
              Text("$cnt", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }

    // Players list
    itemsIndexed(state.players.take(25), key = { idx, p -> "${idx}_${p.uid}" }) { _, player ->
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "${player.playerName} ${if (player.banned) "(BANNED)" else ""}",
              fontWeight = FontWeight.Bold,
              color = if (player.banned) Color(0xFFB91C1C) else Color(0xFF0F172A),
            )
            Text(
              "Level ${player.level} • ${player.coins} coins • ${player.city}",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF64748B),
            )
          }
          TextButton(onClick = { onEditCoinsClick(player) }) { Text("Coins") }
          TextButton(onClick = { onToggleBan(player) }) {
            Text(if (player.banned) "Unban" else "Ban", color = if (player.banned) Color(0xFF10B981) else Color(0xFFEF4444))
          }
        }
      }
    }

    // Profile — Change Admin Password & Change Hint Password separately
    item {
      SectionCard(
        title = "Profile — Change Admin Password",
        subtitle = "Saved in Firestore cloud (${state.signedInEmail ?: AdminFirebase.OWNER_EMAIL})",
      ) {
        OutlinedTextField(
          newAdminPw,
          { newAdminPw = it },
          label = { Text("New Admin Password") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Text,
              capitalization = KeyboardCapitalization.None,
              autoCorrectEnabled = false,
            ),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_new_admin_pw"),
        )
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            onUpdatePassword(newAdminPw)
            newAdminPw = ""
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_admin_pw"),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
        ) { Text("Change Admin Password", fontWeight = FontWeight.Bold) }
      }
    }

    item {
      SectionCard(
        title = "Profile — Change Hint Password",
        subtitle = "Backup unlock password synced live with Firestore cloud",
      ) {
        OutlinedTextField(
          newHint,
          { newHint = it },
          label = { Text("New Hint Password") },
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Text,
              capitalization = KeyboardCapitalization.None,
              autoCorrectEnabled = false,
            ),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("profile_new_hint_pw"),
        )
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            onUpdateHint(newHint)
            newHint = ""
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_hint_pw"),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
        ) { Text("Change Hint Password", fontWeight = FontWeight.Bold) }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
private fun KpiCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    modifier = modifier,
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
      Text(value, style = MaterialTheme.typography.headlineSmall, color = Color(0xFF0F172A), fontWeight = FontWeight.ExtraBold)
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
    }
  }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable () -> Unit) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
      Spacer(Modifier.height(4.dp))
      content()
    }
  }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF0F172A))
      if (subtitle.isNotBlank()) {
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
      }
    }
    Spacer(Modifier.width(8.dp))
    Switch(checked = checked, onCheckedChange = onChange)
  }
}

@Composable
private fun FormatCountRow(name: String, stats: AdFormatStats) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
    Text("Req ${stats.requested} • Load ${stats.loaded} • Fail ${stats.failed}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155))
  }
}

@Composable
private fun StatusBadge(text: String, color: Color) {
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(999.dp))
        .background(color.copy(alpha = 0.16f))
        .padding(horizontal = 12.dp, vertical = 5.dp)
  ) {
    Text(text, color = color, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun BadgeRow(label: String, detail: String, badge: String?, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(Modifier.weight(1f)) {
      Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
      Text(detail, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
    }
    if (!badge.isNullOrBlank()) StatusBadge(badge, color)
  }
}
