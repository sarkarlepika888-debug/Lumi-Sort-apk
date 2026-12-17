package com.example

import android.app.Activity
import android.media.AudioManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.AdPromptState
import com.example.game.GameConstants
import com.example.game.GameViewModel
import com.example.game.NetworkStatus
import com.example.game.RewardType
import com.example.game.ScreenRoute
import com.example.ui.components.AdLoadingModal
import com.example.ui.components.AdminPinModal
import com.example.ui.components.BonusCongratsModal
import com.example.ui.components.CoinModal
import com.example.ui.components.DailyBonusModal
import com.example.ui.components.LeaderboardModal
import com.example.ui.components.NoInternetModal
import com.example.ui.components.SettingsModal
import com.example.ui.components.SlowInternetRetryModal
import com.example.ui.components.SpecialOfferModal
import com.example.ui.components.ToolRefillModal
import com.example.ui.components.WinModal
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.LumiSortTheme
import com.example.ui.theme.PanelBorder
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "LumiSortAdMob"

class MainActivity : ComponentActivity() {
  @Volatile private var interstitialAd: InterstitialAd? = null
  @Volatile private var rewardedAd: RewardedAd? = null
  @Volatile private var isLoadingInterstitial = false
  @Volatile private var isLoadingRewarded = false
  private val sdkInitializedState = mutableStateOf(false)
  private var currentInterstitialId = GameConstants.DEFAULT_INTERSTITIAL_ID
  private var currentRewardedId = GameConstants.DEFAULT_REWARDED_ID
  private var rewardedEarnedThisShow = false
  private var onRewardedDismissedCallback: (() -> Unit)? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    // Route hardware Volume Up / Volume Down buttons directly to game audio stream
    volumeControlStream = AudioManager.STREAM_MUSIC

    lifecycleScope.launch(Dispatchers.IO) {
      runCatching {
        val config = InitializationConfig.Builder(GameConstants.ADMOB_APP_ID).build()
        MobileAds.initialize(applicationContext, config) {
          runOnUiThread {
            sdkInitializedState.value = true
            loadInterstitialAd(currentInterstitialId)
            loadRewardedAd(currentRewardedId)
          }
        }
      }.onFailure { err ->
        Log.w(TAG, "MobileAds initialization failed: ${err.message}")
      }
    }

    setContent {
      val isSdkReady by sdkInitializedState
      LumiSortTheme {
        LumiSortApp(
          activity = this,
          isSdkReady = isSdkReady,
          isRewardedReady = { rewardedAd != null },
          onReloadAllAds = { interId, rewId ->
            if (currentInterstitialId != interId) {
              currentInterstitialId = interId
              interstitialAd = null
            }
            if (currentRewardedId != rewId) {
              currentRewardedId = rewId
              rewardedAd = null
            }
            loadInterstitialAd(interId)
            loadRewardedAd(rewId)
          },
          onShowInterstitial = { interId ->
            currentInterstitialId = interId
            showInterstitialAd(interId)
          },
          onShowRewarded = { rewId, onEarned, onDismissed ->
            currentRewardedId = rewId
            showRewardedAd(rewId, onEarned, onDismissed)
          },
        )
      }
    }
  }

  private fun loadInterstitialAd(adUnitId: String) {
    if (!sdkInitializedState.value || interstitialAd != null || isLoadingInterstitial || adUnitId.isBlank()) {
      return
    }
    isLoadingInterstitial = true
    val adRequest = AdRequest.Builder(adUnitId).build()
    InterstitialAd.load(
      adRequest,
      object : AdLoadCallback<InterstitialAd> {
        override fun onAdLoaded(ad: InterstitialAd) {
          isLoadingInterstitial = false
          interstitialAd = ad
          ad.adEventCallback =
            object : InterstitialAdEventCallback {
              override fun onAdDismissedFullScreenContent() {
                runOnUiThread {
                  interstitialAd = null
                  loadInterstitialAd(currentInterstitialId)
                }
              }

              override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                Log.w(TAG, "Interstitial failed to show: $error")
                runOnUiThread {
                  interstitialAd = null
                  loadInterstitialAd(currentInterstitialId)
                }
              }
            }
        }

        override fun onAdFailedToLoad(adError: LoadAdError) {
          isLoadingInterstitial = false
          Log.w(TAG, "Interstitial failed to load: $adError")
          interstitialAd = null
        }
      },
    )
  }

  private fun showInterstitialAd(adUnitId: String) {
    val ad = interstitialAd
    if (ad != null) {
      interstitialAd = null
      ad.show(this)
    } else {
      loadInterstitialAd(adUnitId)
    }
  }

  private fun loadRewardedAd(adUnitId: String) {
    if (!sdkInitializedState.value || rewardedAd != null || isLoadingRewarded || adUnitId.isBlank()) {
      return
    }
    isLoadingRewarded = true
    val adRequest = AdRequest.Builder(adUnitId).build()
    RewardedAd.load(
      adRequest,
      object : AdLoadCallback<RewardedAd> {
        override fun onAdLoaded(ad: RewardedAd) {
          isLoadingRewarded = false
          rewardedAd = ad
          ad.adEventCallback =
            object : RewardedAdEventCallback {
              override fun onAdDismissedFullScreenContent() {
                runOnUiThread {
                  if (!rewardedEarnedThisShow) {
                    onRewardedDismissedCallback?.invoke()
                  }
                  onRewardedDismissedCallback = null
                  rewardedEarnedThisShow = false
                  rewardedAd = null
                  loadRewardedAd(currentRewardedId)
                }
              }

              override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                Log.w(TAG, "Rewarded failed to show: $error")
                runOnUiThread {
                  if (!rewardedEarnedThisShow) {
                    onRewardedDismissedCallback?.invoke()
                  }
                  onRewardedDismissedCallback = null
                  rewardedEarnedThisShow = false
                  rewardedAd = null
                  loadRewardedAd(currentRewardedId)
                }
              }
            }
        }

        override fun onAdFailedToLoad(adError: LoadAdError) {
          isLoadingRewarded = false
          Log.w(TAG, "Rewarded failed to load: $adError")
          rewardedAd = null
        }
      },
    )
  }

  private fun showRewardedAd(
    adUnitId: String,
    onEarned: () -> Unit,
    onDismissed: () -> Unit,
  ): Boolean {
    val ad = rewardedAd
    return if (ad != null) {
      rewardedAd = null
      rewardedEarnedThisShow = false
      onRewardedDismissedCallback = onDismissed
      ad.show(this) {
        runOnUiThread {
          rewardedEarnedThisShow = true
          onEarned()
        }
      }
      true
    } else {
      loadRewardedAd(adUnitId)
      false
    }
  }
}

@Composable
fun LumiSortApp(
  activity: Activity,
  isSdkReady: Boolean,
  isRewardedReady: () -> Boolean,
  onReloadAllAds: (interstitialId: String, rewardedId: String) -> Unit,
  onShowInterstitial: (interstitialId: String) -> Unit,
  onShowRewarded: (rewardedId: String, onEarned: () -> Unit, onDismissed: () -> Unit) -> Boolean,
  viewModel: GameViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val activeTheme = uiState.progress.activeTheme
  val admin = uiState.progress.adminConfig
  var completedCount by remember { mutableIntStateOf(0) }
  var leaderboardOpenCount by remember { mutableIntStateOf(0) }

  LaunchedEffect(isSdkReady, uiState.networkStatus, admin.adsEnabled) {
    if (isSdkReady && uiState.networkStatus != NetworkStatus.OFFLINE && admin.adsEnabled) {
      onReloadAllAds(admin.interstitialAdUnitId, admin.rewardedAdUnitId)
    }
  }

  val pendingReward = uiState.pendingReward
  LaunchedEffect(pendingReward) {
    if (pendingReward != null) {
      val net = viewModel.refreshNetworkStatus()
      if (net == NetworkStatus.OFFLINE) {
        viewModel.markNoInternetPrompt()
        return@LaunchedEffect
      }

      if (onShowRewarded(
            admin.rewardedAdUnitId,
            { viewModel.completePendingReward() },
            { viewModel.cancelPendingReward() },
          )) {
        return@LaunchedEffect
      }

      viewModel.markAdLoading()
      var shown = false
      for (attempt in 0 until 15) {
        delay(160)
        if (viewModel.refreshNetworkStatus() == NetworkStatus.OFFLINE) {
          viewModel.markNoInternetPrompt()
          return@LaunchedEffect
        }
        if (isRewardedReady()) {
          // Dismiss the Compose loading dialog before opening AdActivity to avoid window sync lag
          viewModel.hideAdLoading()
          delay(48)
          if (onShowRewarded(
                admin.rewardedAdUnitId,
                { viewModel.completePendingReward() },
                { viewModel.cancelPendingReward() },
              )) {
            shown = true
            break
          }
        }
      }
      if (!shown) {
        viewModel.markSlowInternetRetry()
      }
    }
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(activeTheme.midColor, activeTheme.topColor, activeTheme.bottomColor)
          )
        )
  ) {
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      Crossfade(
        targetState = uiState.screen,
        animationSpec = tween(durationMillis = 140),
        label = "screenCrossfade",
      ) { screen ->
        when (screen) {
          ScreenRoute.SPLASH -> {
            SplashScreen(progress = uiState.splashProgress)
          }
          ScreenRoute.HOME -> {
            HomeScreen(
              coins = uiState.progress.coins,
              currentLevel = uiState.progress.currentLevel,
              soundOn = uiState.progress.soundOn,
              onPlayClick = { viewModel.openGame(uiState.progress.currentLevel) },
              onOpenCoins = { viewModel.openCoinModal() },
              onOpenAdmin = { viewModel.openAdminPinModal() },
              onOpenSpecialOffer = { viewModel.openSpecialOfferModal() },
              onOpenSettings = { viewModel.openSettingsModal() },
              onToggleSound = { viewModel.toggleSound() },
              onOpenDailyBonus = { viewModel.openDailyBonusModal() },
              onOpenStore = { viewModel.navigateTo(ScreenRoute.STORE) },
              onOpenLevels = { viewModel.navigateTo(ScreenRoute.LEVELS) },
            )
          }
          ScreenRoute.STORE -> {
            StoreScreen(
              progress = uiState.progress,
              onBack = { viewModel.navigateTo(ScreenRoute.HOME) },
              onOpenCoins = { viewModel.openCoinModal() },
              onSelectOrBuyGlass = { viewModel.selectOrBuyGlass(it) },
              onSelectOrBuyTheme = { viewModel.selectOrBuyTheme(it) },
            )
          }
          ScreenRoute.LEVELS -> {
            LevelSelectScreen(
              progress = uiState.progress,
              onBack = { viewModel.navigateTo(ScreenRoute.HOME) },
              onOpenCoins = { viewModel.openCoinModal() },
              onSelectLevel = { viewModel.openGame(it) },
              onLockedTap = { viewModel.showToast("Finish previous levels first") },
            )
          }
          ScreenRoute.GAME -> {
            GameScreen(
              uiState = uiState,
              onHome = { viewModel.navigateTo(ScreenRoute.HOME) },
              onLevels = { viewModel.navigateTo(ScreenRoute.LEVELS) },
              onRestart = { viewModel.restartLevel() },
              onToggleSound = { viewModel.toggleSound() },
              onOpenCoins = { viewModel.openCoinModal() },
              onWatchAd100Coins = { viewModel.requestReward(RewardType.WATCH_AD_100_COINS) },
              onTubeTap = { viewModel.onTubeTapped(it) },
              onUndo = { viewModel.handleUndo() },
              onHint = { viewModel.handleHint() },
              onAddGlass = { viewModel.handleAddEmptyGlass() },
              onSkipLevel = { viewModel.requestReward(RewardType.SKIP_LEVEL) },
            )
          }
          ScreenRoute.ADMIN -> {
            AdminPanelScreen(
              uiState = uiState,
              onBack = { viewModel.navigateTo(ScreenRoute.HOME) },
              onReloadAds = {
                if (viewModel.refreshNetworkStatus() == NetworkStatus.OFFLINE) {
                  viewModel.showToast("Offline — turn on internet to load ads")
                } else {
                  onReloadAllAds(admin.interstitialAdUnitId, admin.rewardedAdUnitId)
                  viewModel.showToast("Reloading AdMob ads...")
                }
              },
              onAddCoins = { viewModel.adminAddCoins(it) },
              onSetCoins = { viewModel.adminSetCoins(it) },
              onSetTools = { u, h, g -> viewModel.adminSetTools(u, h, g) },
              onUnlockAllLevels = { viewModel.adminUnlockAllLevels() },
              onJumpToLevel = { viewModel.adminJumpToLevel(it) },
              onUnlockAllStore = { viewModel.adminUnlockAllStoreItems() },
              onResetDailyBonus = { viewModel.adminResetDailyBonus() },
              onResetTutorial = { viewModel.adminResetTutorial() },
              onUpdateConfig = { viewModel.adminUpdateConfig(it) },
              onResetAdIds = { viewModel.adminResetAdUnitIds() },
              onResetAllProgress = { viewModel.adminResetAllProgress() },
            )
          }
        }
      }

      // Modals
      if (uiState.showWinModal) {
        WinModal(
          totalCoins = uiState.progress.coins,
          winCoins = admin.levelWinCoins,
          doubleClaimed = uiState.doubleCoinsClaimedThisWin,
          onHome = { viewModel.navigateTo(ScreenRoute.HOME) },
          onLevels = { viewModel.navigateTo(ScreenRoute.LEVELS) },
          onReplay = { viewModel.restartLevel() },
          onDoubleCoins = { viewModel.requestReward(RewardType.DOUBLE_COINS) },
          onContinue = {
            completedCount++
            val freq = admin.interstitialFrequency.coerceAtLeast(1)
            if (admin.adsEnabled &&
                admin.interstitialEnabled &&
                uiState.networkStatus != NetworkStatus.OFFLINE &&
                completedCount % freq == 0) {
              onShowInterstitial(admin.interstitialAdUnitId)
            }
            viewModel.nextLevel()
          },
        )
      }

      if (uiState.showSpecialOfferModal) {
        SpecialOfferModal(
          currentLevel = uiState.progress.currentLevel,
          coins = uiState.progress.coins,
          onDismiss = { viewModel.closeSpecialOfferModal() },
          onOpenLeaderboard = {
            if (viewModel.openLeaderboardFromOffer()) {
              leaderboardOpenCount++
              // Show a brief ad occasionally (every 3rd Leaderboard visit) when online
              if (admin.adsEnabled &&
                  admin.interstitialEnabled &&
                  leaderboardOpenCount % 3 == 1) {
                onShowInterstitial(admin.interstitialAdUnitId)
              }
            }
          },
          onWatchAd100 = {
            viewModel.closeSpecialOfferModal()
            viewModel.requestReward(RewardType.WATCH_AD_100_COINS)
          },
        )
      }

      if (uiState.showLeaderboardModal) {
        LeaderboardModal(
          playerName = uiState.progress.playerName.ifBlank { "Player" },
          playerAvatar = uiState.progress.playerAvatar,
          playerLevel = uiState.progress.currentLevel,
          dailyCoinsEarned = uiState.progress.dailyCoinsEarned,
          totalCoins = uiState.progress.coins,
          lastWinnerName = uiState.progress.lastWinnerName,
          lastWinnerCoins = uiState.progress.lastWinnerCoins,
          lastWinnerPrize = uiState.progress.lastWinnerPrize,
          onOpenSettings = { viewModel.openSettingsModal() },
          onDismiss = { viewModel.closeLeaderboardModal() },
        )
      }

      if (uiState.showSettingsModal) {
        SettingsModal(
          currentName = uiState.progress.playerName.ifBlank { "Player" },
          currentAvatar = uiState.progress.playerAvatar,
          soundOn = uiState.progress.soundOn,
          onSaveProfile = { name, avatar -> viewModel.updatePlayerProfile(name, avatar) },
          onToggleSound = { viewModel.toggleSound() },
          onDismiss = { viewModel.closeSettingsModal() },
        )
      }

      if (uiState.showCoinModal) {
        CoinModal(
          coins = uiState.progress.coins,
          onDismiss = { viewModel.closeCoinModal() },
          onWatchBonus = { viewModel.requestReward(RewardType.FREE_25_COINS) },
        )
      }

      val refillTool = uiState.refillModalTool
      if (refillTool != null) {
        ToolRefillModal(
          toolKey = refillTool,
          onDismiss = { viewModel.closeRefillModal() },
          onBuyThree = { viewModel.buyToolBundleWithCoins() },
          onClaimOne = { viewModel.requestReward(RewardType.REFILL_ONE_TOOL, param = refillTool) },
        )
      }

      if (uiState.showBonusModal) {
        DailyBonusModal(
          bonusDayIndex = uiState.progress.bonusDayIndex,
          lastClaimedDayIndex = uiState.progress.lastClaimedDayIndex,
          alreadyClaimedToday = viewModel.isDailyBonusClaimedToday(),
          onDismiss = { viewModel.closeDailyBonusModal() },
          onClaim = { viewModel.claimDailyBonus() },
        )
      }

      if (uiState.showBonusCongratsModal) {
        BonusCongratsModal(
          baseAmt = uiState.lastBonusBaseAmt,
          doubleClaimed = uiState.bonusDoubleClaimed,
          onDoubleReward = { viewModel.requestReward(RewardType.DAILY_BONUS_2X) },
          onContinue = { viewModel.closeBonusCongratsModal() },
        )
      }

      if (uiState.showAdminPinModal) {
        AdminPinModal(
          onVerify = { entered -> viewModel.verifyAdminPinAndOpen(entered) },
          onDismiss = { viewModel.closeAdminPinModal() },
        )
      }

      when (uiState.adPromptState) {
        AdPromptState.NO_INTERNET -> {
          NoInternetModal(
            onRetry = { viewModel.retryFailedReward() },
            onDismiss = { viewModel.dismissAdPrompt() },
          )
        }
        AdPromptState.SLOW_INTERNET_RETRY -> {
          SlowInternetRetryModal(
            onRetry = { viewModel.retryFailedReward() },
            onDismiss = { viewModel.dismissAdPrompt() },
          )
        }
        AdPromptState.AD_LOADING -> {
          AdLoadingModal(onCancel = { viewModel.cancelPendingReward() })
        }
        AdPromptState.NONE -> Unit
      }

      // Floating Toast Banner
      androidx.compose.animation.AnimatedVisibility(
        visible = uiState.toastMessage != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
      ) {
        val message = uiState.toastMessage
        if (message != null) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(Color(0xF50F172A))
                .border(1.dp, PanelBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 18.dp, vertical = 10.dp)
          ) {
            Text(
              text = message,
              color = Color.White,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // Anchored Bottom Banner Ad (shown when SDK is ready, online, and enabled in Admin Panel)
    if (isSdkReady &&
        uiState.screen != ScreenRoute.SPLASH &&
        uiState.screen != ScreenRoute.ADMIN &&
        admin.adsEnabled &&
        admin.bannerEnabled &&
        uiState.networkStatus != NetworkStatus.OFFLINE) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.fillMaxWidth()
            .background(Color(0xFF050811))
            .navigationBarsPadding(),
      ) {
        androidx.compose.runtime.key(admin.bannerAdUnitId) {
          AndroidView(
            factory = { ctx ->
              AdView(ctx).apply {
                runCatching {
                  val adSize =
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, 360)
                  val request = BannerAdRequest.Builder(admin.bannerAdUnitId, adSize).build()
                  loadAd(
                    request,
                    object : AdLoadCallback<BannerAd> {
                      override fun onAdLoaded(ad: BannerAd) {
                        Log.d(TAG, "Banner ad loaded.")
                      }

                      override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.w(TAG, "Banner ad failed to load: $adError")
                      }
                    },
                  )
                }
              }
            }
          )
        }
      }
    }
  }
}
