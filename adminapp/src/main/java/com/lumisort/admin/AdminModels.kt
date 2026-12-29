package com.lumisort.admin

enum class AdminDoor {
  AUTH_GATE,
  PASSWORD_GATE,
  FORGOT_RESET_GATE,
  ADMIN_PANEL,
}

data class WebsiteControlsState(
  val websiteOn: Boolean = true,
  val downloadButtonOn: Boolean = true,
  val websiteAdsOn: Boolean = true,
  val maintenanceMessage: String = "Website is under maintenance",
  val visitorsToday: Int = 0,
  val totalVisitors: Int = 0,
  val downloadClicks: Int = 0,
  val existsInDb: Boolean = false,
)

data class WebsiteCountryRow(
  val countryCode: String,
  val countryName: String,
  val count: Int,
)

data class NotificationItemRow(
  val id: String,
  val title: String,
  val message: String,
  val target: String,
  val fcmStatus: String,
  val fcmError: String,
  val pushProvider: String = "",
  val pushStatus: String = "",
  val pushError: String = "",
  val expiresAtMs: Long,
  val createdAtMs: Long = 0L,
)

data class OneSignalConfigState(
  val appId: String = "",
  val restApiKey: String = "",
  val enabled: Boolean = false,
  val existsInDb: Boolean = false,
)

data class AdFormatStats(
  val requested: Int = 0,
  val loaded: Int = 0,
  val failed: Int = 0,
  val watched: Int = 0,
)

data class DailyAdReportRow(
  val dayKey: String,
  val label: String,
  val requested: Int,
  val loaded: Int,
  val failed: Int,
  val watched: Int,
)

data class CountryBreakdown(
  val countryName: String,
  val count: Int,
  val cities: List<Pair<String, Int>>,
)

data class MostViewedItem(
  val label: String,
  val count: Int,
  val badge: String? = null,
)

data class PlayerRow(
  val uid: String,
  val playerName: String,
  val level: Int,
  val unlockedLevel: Int,
  val coins: Long,
  val online: Boolean,
  val countryName: String,
  val city: String,
  val region: String,
  val banned: Boolean,
  val adminCoinSyncId: Long,
)

data class GameAdControlsState(
  val adsOn: Boolean = true,
  val bannerAdsOn: Boolean = true,
  val interstitialAdsOn: Boolean = true,
  val rewardedAdsOn: Boolean = true,
  val admobEnabled: Boolean = true,
  val monetagEnabled: Boolean = false,
  val adsterraEnabled: Boolean = false,
  val bannerAdUnitId: String = "ca-app-pub-6686907987632310/7563310455",
  val interstitialAdUnitId: String = "ca-app-pub-6686907987632310/4729263558",
  val rewardedAdUnitId: String = "ca-app-pub-6686907987632310/9761419762",
  val monetagZoneId: String = "",
  val adsterraKey: String = "",
  val interstitialAfterLevel: Int = 3,
  val levelWinCoins: Int = 25,
  val dailyBonusCoins: Int = 10,
  val doubleCoinMultiplier: Int = 2,
  val specialOfferCoins: Int = 100,
  val freeCoinsBonus: Int = 25,
  val tournamentPrizePool: Int = 5000,
  val storeDiscountPercent: Int = 0,
  val dailyBonusEnabled: Boolean = true,
  val storeEnabled: Boolean = true,
  val leaderboardEnabled: Boolean = true,
  val specialOfferEnabled: Boolean = true,
  val hintsEnabled: Boolean = true,
  val extraGlassEnabled: Boolean = true,
  val skipLevelEnabled: Boolean = true,
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "LumiSort is updating with exciting new features. Back soon!",
  val homeNoticeEnabled: Boolean = false,
  val homeNoticeBanner: String = "",
  val testAdsEnabled: Boolean = false,
  val testAdsDeviceId: String = "",
  val newUpdateEnabled: Boolean = false,
  val updateVersion: String = "1.0.8",
  val updateMessage: String = "",
  val updateLink: String = "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/",
  val oneSignalAppId: String = "",
  val existsInDb: Boolean = false,
)

data class AdEarningsState(
  val rewardedRevenueUsd: Double = 0.0,
  val interstitialRevenueUsd: Double = 0.0,
  val bannerRevenueUsd: Double = 0.0,
  val admobRevenueUsd: Double = 0.0,
  val admobImpressions: Long = 0,
  val monetagRevenueUsd: Double = 0.0,
  val monetagImpressions: Long = 0,
  val adsterraRevenueUsd: Double = 0.0,
  val adsterraImpressions: Long = 0,
  val usdToInrRate: Double = 85.0,
  val convertedInrText: String = "",
  val existsInDb: Boolean = false,
) {
  val totalUsd: Double
    get() {
      val byFormat = rewardedRevenueUsd + interstitialRevenueUsd + bannerRevenueUsd
      return if (byFormat > 0.0) byFormat else admobRevenueUsd + monetagRevenueUsd + adsterraRevenueUsd
    }
}

data class AdminUiState(
  val door: AdminDoor = AdminDoor.AUTH_GATE,
  val signedInEmail: String? = null,
  val signedInUid: String? = null,
  val isAuthorizedOwner: Boolean = false,
  val authError: String? = null,
  val isLoading: Boolean = false,
  val isSecurityConfigured: Boolean = false,
  val cloudSetupKnown: Boolean = false,
  val securityHint: String = "",
  val hasWrongAttempt: Boolean = false,
  val passwordError: String? = null,
  val statusMessage: String? = null,
  val website: WebsiteControlsState = WebsiteControlsState(),
  val websiteCountries: List<WebsiteCountryRow> = emptyList(),
  val totalWebsiteCountryVisitors: Int = 0,
  val adControls: GameAdControlsState = GameAdControlsState(),
  val adEarnings: AdEarningsState = AdEarningsState(),
  val notifications: List<NotificationItemRow> = emptyList(),
  val oneSignal: OneSignalConfigState = OneSignalConfigState(),
  val fcmDeviceCount: Int = 0,
  val adminCurrentLevel: Int = 1,
  val adminUnlockedLevel: Int = 1,
  val adminTargetLevel: Int = 1,
  val adminLevelPinnedActive: Boolean = false,
  val players: List<PlayerRow> = emptyList(),
  val totalUsers: Int = 0,
  val usersOnlineNow: Int = 0,
  val todayActiveUsers: Int = 0,
  val totalCoinsAllUsers: Long = 0,
  val adStatusBadge: String = "RUN ADS",
  val bannerStats: AdFormatStats = AdFormatStats(),
  val interstitialStats: AdFormatStats = AdFormatStats(),
  val rewardedStats: AdFormatStats = AdFormatStats(),
  val weeklyAdReport: List<DailyAdReportRow> = emptyList(),
  val countries: List<CountryBreakdown> = emptyList(),
  val totalCountryDownloads: Int = 0,
  val downloadLocations: List<Pair<String, Int>> = emptyList(),
  val mostWatchedAds: List<MostViewedItem> = emptyList(),
  val mostViewedScreens: List<MostViewedItem> = emptyList(),
  val downloadsStats: DownloadsStatsState = DownloadsStatsState(),
  val referralStats: ReferralStatsState = ReferralStatsState(),
)

data class AppInstallRow(
  val deviceHash: String,
  val dayKey: String,
  val source: String,
  val appVersion: String,
  val isDeveloperDevice: Boolean,
  val referralCode: String = "",
  val userId: String = "",
  val createdAtMs: Long = 0L,
)

data class DailyDownloadRow(
  val dayKey: String,
  val label: String,
  val uniqueInstalls: Int,
  val websiteClicks: Int,
)

data class SourceBreakdownRow(
  val source: String,
  val installs: Int,
  val websiteClicks: Int,
)

data class DownloadsStatsState(
  val installsToday: Int = 0,
  val installsYesterday: Int = 0,
  val installsTotal: Int = 0,
  val developerTestInstalls: Int = 0,
  val websiteClicksToday: Int = 0,
  val websiteClicksYesterday: Int = 0,
  val websiteClicksTotal: Int = 0,
  val last7Days: List<DailyDownloadRow> = emptyList(),
  val sourceBreakdown: List<SourceBreakdownRow> = emptyList(),
)

data class ReferralAdminRow(
  val inviteeUid: String,
  val inviteeName: String,
  val inviteeEmail: String = "",
  val inviterUid: String,
  val inviterName: String,
  val inviterEmail: String = "",
  val referralCode: String,
  val dayKey: String = "",
  val joinedAtMs: Long = 0L,
  val status: String = "joined",
  val level5Completed: Boolean = false,
  val rewardClaimed: Boolean = false,
)

data class DailyReferralRow(
  val dayKey: String,
  val label: String,
  val count: Int,
)

data class ReferralStatsState(
  val referralsToday: Int = 0,
  val referralsTotal: Int = 0,
  val last7Days: List<DailyReferralRow> = emptyList(),
  val records: List<ReferralAdminRow> = emptyList(),
)
