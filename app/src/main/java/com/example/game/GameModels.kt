package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

object GameConstants {
  const val CAPACITY = 4
  const val TOTAL_LEVELS = 100
  const val MAX_TUBES = 14
  const val LEVEL_WIN_COINS = 25
  const val TOOL_BUNDLE_PRICE = 100
  const val TOURNAMENT_PRIZE_POOL = 5_000
  const val LEADERBOARD_MAX_PLAYERS = 50
  val DAILY_REWARDS = listOf(10, 20, 35, 50, 75, 100, 150)

  const val ADMOB_APP_ID = "ca-app-pub-6686907987632310~8351621826"
  const val DEFAULT_BANNER_ID = "ca-app-pub-6686907987632310/7563310455"
  const val DEFAULT_INTERSTITIAL_ID = "ca-app-pub-6686907987632310/4729263558"
  const val DEFAULT_REWARDED_ID = "ca-app-pub-6686907987632310/9761419762"
  const val DEFAULT_ONESIGNAL_APP_ID = "c4028b6e-6036-4e89-b368-ba85ce21aeca"

  // Official Google AdMob test unit IDs — used ONLY when Admin enables Test Ads for Admin device
  const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
  const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
  const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

  val LIQUID_COLORS =
    listOf(
      Color(0xFFEF4444), // Red
      Color(0xFF0EA5E9), // Sky Blue
      Color(0xFF10B981), // Emerald
      Color(0xFFF59E0B), // Amber
      Color(0xFFA855F7), // Purple
      Color(0xFFF97316), // Orange
      Color(0xFF14B8A6), // Teal
      Color(0xFFEC4899), // Pink
      Color(0xFF84CC16), // Lime
      Color(0xFF6366F1), // Indigo
    )

  private val NAME_PREFIXES =
    listOf("Lumi", "Aqua", "Prism", "Spark", "Nova", "Coral", "Breeze", "Star", "Crystal", "Berry")
  private val NAME_SUFFIXES =
    listOf("Drop", "Wave", "Glow", "Fox", "Mint", "Gem", "Cloud", "Sky", "Pearl", "Beam")

  fun generateRandomPlayerName(): String {
    val prefix = NAME_PREFIXES[Random.nextInt(NAME_PREFIXES.size)]
    val suffix = NAME_SUFFIXES[Random.nextInt(NAME_SUFFIXES.size)]
    val num = Random.nextInt(100, 999)
    return "$prefix$suffix$num"
  }

  fun randomAvatar(): PlayerAvatar {
    val all = PlayerAvatar.entries
    return all[Random.nextInt(all.size)]
  }

  fun prizeForRank(rank: Int): Int =
    when {
      rank == 1 -> 1500
      rank == 2 -> 1250
      rank == 3 -> 1000
      rank in 4..10 -> 100 // 7 * 100 = 700
      rank in 11..20 -> 25 // 10 * 25 = 250
      rank in 21..50 -> 10 // 30 * 10 = 300 (Total = 5,000)
      else -> 0
    }

  const val OWNER_ADMIN_EMAIL = "sarkarlepika888@gmail.com"
  const val DEFAULT_UPDATE_PAGE_URL = "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/"
}

enum class PlayerAvatar(
  val id: String,
  val displayName: String,
  val drawableRes: Int,
  val accentColor: Color,
) {
  PANDA("panda", "Panda", com.example.R.drawable.avatar_panda, Color(0xFF38BDF8)),
  CAT("cat", "Kitty", com.example.R.drawable.avatar_cat, Color(0xFFF97316)),
  RABBIT("rabbit", "Bunny", com.example.R.drawable.avatar_rabbit, Color(0xFFEC4899)),
  BEAR("bear", "Teddy", com.example.R.drawable.avatar_bear, Color(0xFFD97706)),
  FOX("fox", "Foxy", com.example.R.drawable.avatar_fox, Color(0xFFEA580C));

  companion object {
    fun fromId(id: String): PlayerAvatar = entries.firstOrNull { it.id == id } ?: PANDA
  }
}

enum class PlayerBanner(
  val id: String,
  val displayName: String,
  val startColor: Color,
  val endColor: Color,
  val accentColor: Color,
) {
  RAINBOW_BUBBLES(
    id = "rainbow_bubbles",
    displayName = "Rainbow Bubbles",
    startColor = Color(0xFFEC4899),
    endColor = Color(0xFF6366F1),
    accentColor = Color(0xFFFDE047),
  ),
  STARRY_CLOUD(
    id = "starry_cloud",
    displayName = "Starry Cloud",
    startColor = Color(0xFF312E81),
    endColor = Color(0xFF0F172A),
    accentColor = Color(0xFFFACC15),
  ),
  SUNNY_OCEAN(
    id = "sunny_ocean",
    displayName = "Sunny Ocean",
    startColor = Color(0xFF0284C7),
    endColor = Color(0xFF0D9488),
    accentColor = Color(0xFFBAE6FD),
  ),
  SAKURA_BLOSSOM(
    id = "sakura_blossom",
    displayName = "Sakura Pop",
    startColor = Color(0xFFF472B6),
    endColor = Color(0xFF9D174D),
    accentColor = Color(0xFFFCE7F3),
  ),
  GOLDEN_CROWN(
    id = "golden_crown",
    displayName = "Golden Crown",
    startColor = Color(0xFFD97706),
    endColor = Color(0xFF78350F),
    accentColor = Color(0xFFFEF08A),
  );

  companion object {
    fun fromId(id: String): PlayerBanner = entries.firstOrNull { it.id == id } ?: RAINBOW_BUBBLES
  }
}

enum class GlassDesign(
  val id: String,
  val displayName: String,
  val price: Int,
  val accentColor: Color,
  val subtitle: String,
) {
  CLASSIC("classic", "Classic Tube", 0, Color(0xFFE2E8F0), "Starter Glass"),
  SQUARE_BOTTLE("square_bottle", "Cube Bottle", 2500, Color(0xFF38BDF8), "Beveled Square"),
  ROUND_FLASK("round_flask", "Bubble Flask", 2500, Color(0xFFF472B6), "Round Belly"),
  MILK_BOTTLE("milk_bottle", "Milk Bottle", 5000, Color(0xFF34D399), "Tapered Tall"),
  HONEY_JAR("honey_jar", "Honey Jar", 5000, Color(0xFFFBBF24), "Wide Mouth"),
  CRYSTAL_VIAL("crystal_vial", "Crystal Vial", 10000, Color(0xFFC084FC), "Royal Rare");

  companion object {
    fun fromId(id: String): GlassDesign = entries.firstOrNull { it.id == id } ?: CLASSIC
  }
}

enum class BgTheme(
  val id: String,
  val displayName: String,
  val price: Int,
  val topColor: Color,
  val midColor: Color,
  val bottomColor: Color,
  val drawableRes: Int? = null,
  val scrimAlpha: Float = 0.28f,
) {
  MIDNIGHT(
    id = "midnight",
    displayName = "Classic Night",
    price = 0,
    topColor = Color(0xFF111827),
    midColor = Color(0xFF1F2937),
    bottomColor = Color(0xFF090D16),
    drawableRes = null,
    scrimAlpha = 0f,
  ),
  NEON_GALAXY(
    id = "neon_galaxy",
    displayName = "Neon Galaxy",
    price = 2500,
    topColor = Color(0xFF1E1B4B),
    midColor = Color(0xFF311042),
    bottomColor = Color(0xFF090514),
    drawableRes = com.example.R.drawable.theme_neon_galaxy,
    scrimAlpha = 0.24f,
  ),
  SUNSET_OCEAN(
    id = "sunset_ocean",
    displayName = "Sunset Ocean",
    price = 2500,
    topColor = Color(0xFF7C2D12),
    midColor = Color(0xFF9D174D),
    bottomColor = Color(0xFF0C4A6E),
    drawableRes = com.example.R.drawable.theme_sunset_ocean,
    scrimAlpha = 0.34f,
  ),
  EMERALD_FOREST(
    id = "emerald_forest",
    displayName = "Emerald Forest",
    price = 5000,
    topColor = Color(0xFF064E3B),
    midColor = Color(0xFF065F46),
    bottomColor = Color(0xFF022C22),
    drawableRes = com.example.R.drawable.theme_emerald_forest,
    scrimAlpha = 0.34f,
  ),
  CANDY_PASTEL(
    id = "candy_pastel",
    displayName = "Candy Pastel",
    price = 5000,
    topColor = Color(0xFF9D174D),
    midColor = Color(0xFF7E22CE),
    bottomColor = Color(0xFF1D4ED8),
    drawableRes = com.example.R.drawable.theme_candy_pastel,
    scrimAlpha = 0.38f,
  ),
  ROYAL_GOLD(
    id = "royal_gold",
    displayName = "Royal Gold",
    price = 10000,
    topColor = Color(0xFF451A03),
    midColor = Color(0xFF78350F),
    bottomColor = Color(0xFF1C0A04),
    drawableRes = com.example.R.drawable.theme_royal_gold,
    scrimAlpha = 0.28f,
  );

  companion object {
    fun fromId(id: String): BgTheme = entries.firstOrNull { it.id == id } ?: MIDNIGHT
  }
}

enum class ScreenRoute {
  SPLASH,
  HOME,
  STORE,
  LEVELS,
  GAME,
}

enum class RewardType {
  FREE_25_COINS,
  WATCH_AD_100_COINS,
  DOUBLE_COINS,
  UNLOCK_GLASS,
  ADD_EMPTY_GLASS,
  REFILL_ONE_TOOL,
  DAILY_BONUS_2X,
  SKIP_LEVEL,
}

enum class AdPromptState {
  NONE,
  NO_INTERNET,
  SLOW_INTERNET_RETRY,
  AD_LOADING,
}

data class TubeState(val layers: List<Int>, val locked: Boolean = false)

data class PourAnimationState(
  val fromIdx: Int,
  val toIdx: Int,
  val liquidColor: Color,
  val showStream: Boolean,
)

data class PendingReward(
  val type: RewardType,
  val param: String? = null,
  val title: String,
  val description: String,
)

data class AdminConfig(
  val adsEnabled: Boolean = true,
  val bannerEnabled: Boolean = true,
  val interstitialEnabled: Boolean = true,
  val rewardedEnabled: Boolean = true,
  val admobEnabled: Boolean = true,
  val monetagEnabled: Boolean = false,
  val adsterraEnabled: Boolean = false,
  val bannerAdUnitId: String = GameConstants.DEFAULT_BANNER_ID,
  val interstitialAdUnitId: String = GameConstants.DEFAULT_INTERSTITIAL_ID,
  val rewardedAdUnitId: String = GameConstants.DEFAULT_REWARDED_ID,
  val monetagZoneId: String = "",
  val adsterraKey: String = "",
  val testAdsEnabled: Boolean = false,
  val testAdsDeviceId: String = "",
  val interstitialFrequency: Int = 3,
  val levelWinCoins: Int = GameConstants.LEVEL_WIN_COINS,
  val dailyBonusCoins: Int = 10,
  val doubleCoinMultiplier: Int = 2,
  val specialOfferCoins: Int = 100,
  val freeCoinsBonus: Int = 25,
  val tournamentPrizePool: Int = GameConstants.TOURNAMENT_PRIZE_POOL,
  val storeDiscountPercent: Int = 0,
  val dailyBonusMultiplier: Int = 1,
  val dailyBonusEnabled: Boolean = true,
  val storeEnabled: Boolean = true,
  val leaderboardEnabled: Boolean = true,
  val specialOfferEnabled: Boolean = true,
  val hintsEnabled: Boolean = true,
  val extraGlassEnabled: Boolean = true,
  val skipLevelEnabled: Boolean = true,
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "LumiSort is updating with exciting new features. Back soon!",
  val announcementEnabled: Boolean = false,
  val announcementText: String = "",
  val newUpdateEnabled: Boolean = false,
  val updateVersion: String = "",
  val updateMessage: String = "",
  val updateLink: String = "",
  val oneSignalAppId: String = GameConstants.DEFAULT_ONESIGNAL_APP_ID,
)

data class CloudLeaderboardPlayer(
  val userId: String,
  val playerName: String,
  val avatar: PlayerAvatar,
  val currentLevel: Int,
  val dailyCoinsEarned: Int,
  val isCurrentUser: Boolean,
)

data class SavedProgress(
  val coins: Int = 120,
  val playerName: String = "",
  val playerAvatar: PlayerAvatar = PlayerAvatar.PANDA,
  val playerBanner: PlayerBanner = PlayerBanner.RAINBOW_BUBBLES,
  val dailyTournamentDayKey: String = "",
  val dailyCoinsEarned: Int = 0,
  val lastClaimedTournamentDayKey: String = "",
  val lastWinnerName: String = "",
  val lastWinnerCoins: Int = 0,
  val lastWinnerPrize: Int = 0,
  val leaderboardAdCounter: Int = 0,
  val inviteFriendAdCounter: Int = 0,
  val referralCode: String = "",
  val referredByCode: String = "",
  val referralTotalPointsEarned: Int = 0,
  val level5ReferralReported: Boolean = false,
  val currentLevel: Int = 1,
  val unlockedLevel: Int = 1,
  val completedLevels: Set<Int> = emptySet(),
  val skippedLevels: Set<Int> = emptySet(),
  val soundOn: Boolean = true,
  val undos: Int = 3,
  val hints: Int = 3,
  val extraGlasses: Int = 3,
  val activeShape: GlassDesign = GlassDesign.CLASSIC,
  val unlockedShapes: Set<String> = setOf(GlassDesign.CLASSIC.id),
  val activeTheme: BgTheme = BgTheme.MIDNIGHT,
  val unlockedThemes: Set<String> = setOf(BgTheme.MIDNIGHT.id),
  val tutorialDone: Boolean = false,
  val bonusDayIndex: Int = 0,
  val lastBonusClaimDayStr: String = "",
  val lastClaimedDayIndex: Int = -1,
  val adminCoinSyncId: Int = 0,
  val adminConfig: AdminConfig = AdminConfig(),
)

data class GameUiState(
  val screen: ScreenRoute = ScreenRoute.SPLASH,
  val showSplashLogo: Boolean = true,
  val splashProgress: Float = 0f,
  val networkStatus: NetworkStatus = NetworkStatus.ONLINE,
  val adPromptState: AdPromptState = AdPromptState.NONE,
  val lastAdErrorCode: Int? = null,
  val lastAdErrorMessage: String = "",
  val lastFailedReward: PendingReward? = null,
  val progress: SavedProgress = SavedProgress(),
  val tubes: List<TubeState> = emptyList(),
  val selectedTubeIdx: Int? = null,
  val canUndo: Boolean = false,
  val isPouring: Boolean = false,
  val pourAnimation: PourAnimationState? = null,
  val tutorialTargetIdx: Int? = null,
  val showWinModal: Boolean = false,
  val doubleCoinsClaimedThisWin: Boolean = false,
  val showCoinModal: Boolean = false,
  val refillModalTool: String? = null,
  val showBonusModal: Boolean = false,
  val showBonusCongratsModal: Boolean = false,
  val lastBonusBaseAmt: Int = 10,
  val bonusDoubleClaimed: Boolean = false,
  val showSpecialOfferModal: Boolean = false,
  val showLeaderboardModal: Boolean = false,
  val showInviteFriendModal: Boolean = false,
  val showSettingsModal: Boolean = false,
  val pendingReward: PendingReward? = null,
  val toastMessage: String? = null,
  val signedInUid: String? = null,
  val signedInEmail: String? = null,
  val cloudConfigError: String? = null,
  val isBanned: Boolean = false,
  val banReason: String = "",
  val cloudLeaderboardPlayers: List<CloudLeaderboardPlayer> = emptyList(),
  val inviteHistory: List<ReferralHistoryItem> = emptyList(),
  val inviteHistoryLoading: Boolean = false,
  val showUpdateModal: Boolean = false,
  val activeNotifications: List<InAppNotificationItem> = emptyList(),
  val pendingCloudSync: Boolean = false,
  val lastCloudSyncMs: Long = 0L,
  val isCloudSyncing: Boolean = false,
  val isAdminVerified: Boolean = false,
  val isAdminTestMode: Boolean = false,
  val ownerPinnedLevel: Int? = null,
)

data class InAppNotificationItem(
  val id: String,
  val title: String,
  val message: String,
  val createdAtMs: Long = 0L,
  val expiresAtMs: Long = 0L,
)
