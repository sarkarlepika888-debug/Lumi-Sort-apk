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

  const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
  const val DEFAULT_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
  const val DEFAULT_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
  const val DEFAULT_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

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

enum class GlassDesign(val id: String, val displayName: String, val price: Int) {
  CLASSIC("classic", "Classic Glass", 0),
  BOTTLE("bottle", "Bottle Glass", 220),
  LEVEL("level", "Level Glass", 340),
  FLASK("flask", "Round Flask", 460),
  DIAMOND("diamond", "Diamond Vial", 620),
  PRISM("prism", "Crystal Prism", 760),
  BEAKER("beaker", "Neon Beaker", 880),
  GOBLET("goblet", "Royal Goblet", 1050);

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
) {
  MIDNIGHT("midnight", "Charcoal Slate", 0, Color(0xFF111827), Color(0xFF1F2937), Color(0xFF090D16)),
  AURORA("aurora", "Aurora Violet", 260, Color(0xFF1E1B4B), Color(0xFF311042), Color(0xFF090514)),
  EMERALD("emerald", "Emerald Deep", 420, Color(0xFF062E26), Color(0xFF083B32), Color(0xFF02120F)),
  CRIMSON("crimson", "Velvet Dusk", 580, Color(0xFF2D0C1E), Color(0xFF1B0A18), Color(0xFF090308)),
  OCEAN("ocean", "Ocean Abyss", 720, Color(0xFF082F49), Color(0xFF0C4A6E), Color(0xFF041524)),
  SUNSET("sunset", "Sunset Amber", 860, Color(0xFF451A03), Color(0xFF7C2D12), Color(0xFF1C0A04)),
  CYBER("cyber", "Cyber Mint", 980, Color(0xFF0F172A), Color(0xFF134E4A), Color(0xFF030712));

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
  val splashProgress: Float = 0f,
  val networkStatus: NetworkStatus = NetworkStatus.ONLINE,
  val adPromptState: AdPromptState = AdPromptState.NONE,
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
  val showSettingsModal: Boolean = false,
  val pendingReward: PendingReward? = null,
  val toastMessage: String? = null,
  val signedInUid: String? = null,
  val signedInEmail: String? = null,
  val cloudConfigError: String? = null,
  val isBanned: Boolean = false,
  val banReason: String = "",
  val cloudLeaderboardPlayers: List<CloudLeaderboardPlayer> = emptyList(),
)
