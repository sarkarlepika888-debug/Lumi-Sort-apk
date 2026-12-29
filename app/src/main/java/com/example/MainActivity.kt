package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloud.LumiSortMessagingService
import com.example.cloud.OneSignalPushManager
import com.example.cloud.PushSubscriptionStatus
import com.example.cloud.attemptSilentSignIn
import com.example.cloud.authStateFlow
import com.example.cloud.onGoogleSignInClicked
import com.example.cloud.signOutGoogle
import com.example.game.AdPromptState
import com.example.game.CloudSaveMerger
import com.example.game.GameConstants
import com.example.game.GameViewModel
import com.example.game.NetworkStatus
import com.example.game.RewardType
import com.example.game.ScreenRoute
import com.example.ui.components.AdLoadingModal
import com.example.ui.components.AuthFeedbackModal
import com.example.ui.components.BonusCongratsModal
import com.example.ui.components.CoinModal
import com.example.ui.components.DailyBonusModal
import com.example.ui.components.InviteFriendModal
import com.example.ui.components.LeaderboardModal
import com.example.ui.components.NewUpdateModal
import com.example.ui.components.NoInternetModal
import com.example.ui.components.SettingsModal
import com.example.ui.components.SlowInternetRetryModal
import com.example.ui.components.SpecialOfferModal
import com.example.ui.components.ToolRefillModal
import com.example.ui.components.WinModal
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LumiSortTheme
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.TextMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
  @Volatile private var lastRewardedErrorCode: Int? = null
  @Volatile private var lastRewardedErrorMessage: String = ""
  @Volatile private var rewardedLoadFailed = false
  @Volatile private var interstitialAllowed = true
  @Volatile private var rewardedAllowed = true
  private var adTelemetryCallback:
    ((adType: String, status: String, errorCode: Int?, errorMessage: String) -> Unit)? = null
  private val pendingDeepLinkRefState = mutableStateOf<String?>(null)

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractDeepLinkRef(intent)?.let { pendingDeepLinkRefState.value = it }
  }

  private fun extractDeepLinkRef(intent: Intent?): String? {
    val uri = intent?.data ?: return null
    if (!uri.scheme.equals("lumisort", ignoreCase = true)) return null
    if (!uri.host.equals("invite", ignoreCase = true)) return null
    return uri.getQueryParameter("ref")?.trim()?.takeIf { it.isNotEmpty() }
  }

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
          }
        }
      }.onFailure { err ->
        Log.w(TAG, "MobileAds initialization failed: ${err.message}")
      }
    }

    extractDeepLinkRef(intent)?.let { pendingDeepLinkRefState.value = it }

    setContent {
      val isSdkReady by sdkInitializedState
      val incomingRef by pendingDeepLinkRefState
      LumiSortTheme {
        LumiSortApp(
          activity = this,
          isSdkReady = isSdkReady,
          incomingReferralCode = incomingRef,
          onIncomingReferralConsumed = { pendingDeepLinkRefState.value = null },
          isRewardedReady = { rewardedAd != null },
          getRewardedLoadFailure = {
            if (rewardedLoadFailed) (lastRewardedErrorCode to lastRewardedErrorMessage) else null
          },
          onSetAdTelemetry = { cb -> adTelemetryCallback = cb },
          onReloadAllAds = { interId, rewId, shouldLoadInter, shouldLoadRew ->
            interstitialAllowed = shouldLoadInter
            rewardedAllowed = shouldLoadRew
            if (currentInterstitialId != interId) {
              currentInterstitialId = interId
              interstitialAd = null
            }
            if (currentRewardedId != rewId) {
              currentRewardedId = rewId
              rewardedAd = null
              rewardedLoadFailed = false
              lastRewardedErrorCode = null
              lastRewardedErrorMessage = ""
            }
            if (shouldLoadInter) loadInterstitialAd(interId) else interstitialAd = null
            if (shouldLoadRew) loadRewardedAd(rewId) else rewardedAd = null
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
    if (!interstitialAllowed || !sdkInitializedState.value || interstitialAd != null || isLoadingInterstitial || adUnitId.isBlank()) {
      return
    }
    isLoadingInterstitial = true
    adTelemetryCallback?.invoke("interstitial", "request", null, "")
    val adRequest = AdRequest.Builder(adUnitId).build()
    InterstitialAd.load(
      adRequest,
      object : AdLoadCallback<InterstitialAd> {
        override fun onAdLoaded(ad: InterstitialAd) {
          isLoadingInterstitial = false
          interstitialAd = ad
          adTelemetryCallback?.invoke("interstitial", "loaded", null, "")
          ad.adEventCallback =
            object : InterstitialAdEventCallback {
              override fun onAdDismissedFullScreenContent() {
                runOnUiThread {
                  interstitialAd = null
                  if (interstitialAllowed) loadInterstitialAd(currentInterstitialId)
                }
              }

              override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                Log.w(TAG, "Interstitial failed to show: $fullScreenContentError")
                runOnUiThread {
                  interstitialAd = null
                  if (interstitialAllowed) loadInterstitialAd(currentInterstitialId)
                }
              }
            }
        }

        override fun onAdFailedToLoad(adError: LoadAdError) {
          isLoadingInterstitial = false
          val code = adError.code.value
          val msg = adError.message
          Log.w(TAG, "Interstitial failed to load (code=$code): $msg")
          adTelemetryCallback?.invoke("interstitial", "failed", code, msg)
          interstitialAd = null
        }
      },
    )
  }

  private fun showInterstitialAd(adUnitId: String) {
    val ad = interstitialAd
    if (ad != null) {
      interstitialAd = null
      adTelemetryCallback?.invoke("interstitial", "watched", null, "")
      ad.show(this)
    } else if (interstitialAllowed) {
      loadInterstitialAd(adUnitId)
    }
  }

  private fun loadRewardedAd(adUnitId: String) {
    if (!rewardedAllowed || !sdkInitializedState.value || rewardedAd != null || isLoadingRewarded || adUnitId.isBlank()) {
      return
    }
    isLoadingRewarded = true
    rewardedLoadFailed = false
    lastRewardedErrorCode = null
    lastRewardedErrorMessage = ""
    adTelemetryCallback?.invoke("rewarded", "request", null, "")
    val adRequest = AdRequest.Builder(adUnitId).build()
    RewardedAd.load(
      adRequest,
      object : AdLoadCallback<RewardedAd> {
        override fun onAdLoaded(ad: RewardedAd) {
          isLoadingRewarded = false
          rewardedLoadFailed = false
          lastRewardedErrorCode = null
          lastRewardedErrorMessage = ""
          rewardedAd = ad
          adTelemetryCallback?.invoke("rewarded", "loaded", null, "")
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
                  if (rewardedAllowed) loadRewardedAd(currentRewardedId)
                }
              }

              override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                Log.w(TAG, "Rewarded failed to show: $fullScreenContentError")
                runOnUiThread {
                  if (!rewardedEarnedThisShow) {
                    onRewardedDismissedCallback?.invoke()
                  }
                  onRewardedDismissedCallback = null
                  rewardedEarnedThisShow = false
                  rewardedAd = null
                  if (rewardedAllowed) loadRewardedAd(currentRewardedId)
                }
              }
            }
        }

        override fun onAdFailedToLoad(adError: LoadAdError) {
          isLoadingRewarded = false
          val code = adError.code.value
          val msg = adError.message
          lastRewardedErrorCode = code
          lastRewardedErrorMessage = msg
          rewardedLoadFailed = true
          Log.w(TAG, "Rewarded failed to load (code=$code): $msg")
          adTelemetryCallback?.invoke("rewarded", "failed", code, msg)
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
          adTelemetryCallback?.invoke("rewarded", "watched", null, "")
          onEarned()
        }
      }
      true
    } else {
      if (rewardedAllowed) loadRewardedAd(adUnitId)
      false
    }
  }
}

@Composable
fun LumiSortApp(
  activity: Activity,
  isSdkReady: Boolean,
  incomingReferralCode: String?,
  onIncomingReferralConsumed: () -> Unit,
  isRewardedReady: () -> Boolean,
  getRewardedLoadFailure: () -> Pair<Int?, String>?,
  onSetAdTelemetry: ((adType: String, status: String, errorCode: Int?, errorMessage: String) -> Unit) -> Unit,
  onReloadAllAds: (interstitialId: String, rewardedId: String, loadInterstitial: Boolean, loadRewarded: Boolean) -> Unit,
  onShowInterstitial: (interstitialId: String) -> Unit,
  onShowRewarded: (rewardedId: String, onEarned: () -> Unit, onDismissed: () -> Unit) -> Boolean,
  viewModel: GameViewModel = viewModel(),
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
  val authFlow =
    remember(firebaseAuth) {
      firebaseAuth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    }
  val currentUser by
    authFlow.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val activeTheme = uiState.progress.activeTheme
  val admin = uiState.progress.adminConfig
  var completedCount by remember { mutableIntStateOf(0) }
  var isLoadingAuth by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  var pushStatus by remember(context) { mutableStateOf(OneSignalPushManager.getStatus(context)) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      OneSignalPushManager.markNotificationPermissionRequested(context)
      if (granted || OneSignalPushManager.hasOsNotificationPermission(context)) {
        OneSignalPushManager.onNotificationPermissionGranted(context, uiState.signedInUid)
        viewModel.syncFcmToken()
        viewModel.showToast("Notifications enabled!")
      } else {
        viewModel.showToast("Notifications blocked. Tap Turn On Notifications in Settings to enable.")
      }
      pushStatus = OneSignalPushManager.getStatus(context)
    }

  fun openAppNotificationSettings() {
    runCatching {
      val intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
          }
        } else {
          Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
          }
        }
      context.startActivity(intent)
    }.onFailure {
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
          }
        )
      }
    }
  }

  fun triggerTurnOnNotifications() {
    OneSignalPushManager.initIfConfigured(
      context = context,
      appId = admin.oneSignalAppId,
      externalUserId = uiState.signedInUid,
      requestPermissionIfNeeded = false,
    )
    if (OneSignalPushManager.hasOsNotificationPermission(context)) {
      OneSignalPushManager.onNotificationPermissionGranted(context, uiState.signedInUid)
      viewModel.syncFcmToken()
      pushStatus = OneSignalPushManager.getStatus(context)
      viewModel.showToast(
        if (pushStatus.subscribed) "Notifications ON and subscribed!" else "Subscribing to notifications..."
      )
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val activity = context as? Activity
      val alreadyAsked = OneSignalPushManager.hasRequestedNotificationPermission(context)
      val runtimeGranted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      val shouldShowRationale =
        activity != null &&
          ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
      if (!runtimeGranted && (!alreadyAsked || shouldShowRationale)) {
        OneSignalPushManager.markNotificationPermissionRequested(context)
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else {
        openAppNotificationSettings()
      }
    } else {
      openAppNotificationSettings()
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, context) {
    val statusListener: (PushSubscriptionStatus) -> Unit = { updated ->
      pushStatus = updated
    }
    OneSignalPushManager.addStatusListener(statusListener)
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          viewModel.onAppForeground()
          OneSignalPushManager.onNotificationPermissionGranted(context, uiState.signedInUid)
          pushStatus = OneSignalPushManager.getStatus(context)
        }
        Lifecycle.Event.ON_STOP -> viewModel.onAppBackground()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      OneSignalPushManager.removeStatusListener(statusListener)
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val deviceId =
    remember(context) {
      runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
      }.getOrDefault("")
    }
  val isTestModeForDevice =
    admin.testAdsEnabled && viewModel.isTestAdsForThisDevice(deviceId)
  val effectiveBannerId = viewModel.resolveBannerAdId(deviceId)
  val effectiveInterstitialId = viewModel.resolveInterstitialAdId(deviceId)
  val effectiveRewardedId = viewModel.resolveRewardedAdId(deviceId)

  LaunchedEffect(viewModel, context, admin.oneSignalAppId, uiState.signedInUid) {
    LumiSortMessagingService.createPushNotificationChannel(context)
    OneSignalPushManager.initIfConfigured(
      context = context,
      appId = admin.oneSignalAppId,
      externalUserId = uiState.signedInUid,
      requestPermissionIfNeeded = false,
    )
    pushStatus = OneSignalPushManager.getStatus(context)
  }

  // Explicitly request Android 13+ POST_NOTIFICATIONS runtime permission on first open once UI is visible.
  LaunchedEffect(uiState.screen, context) {
    if (uiState.screen == ScreenRoute.SPLASH) return@LaunchedEffect
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val runtimeGranted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!runtimeGranted && !OneSignalPushManager.hasRequestedNotificationPermission(context)) {
        OneSignalPushManager.markNotificationPermissionRequested(context)
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else if (OneSignalPushManager.hasOsNotificationPermission(context)) {
        OneSignalPushManager.onNotificationPermissionGranted(context, uiState.signedInUid)
        viewModel.syncFcmToken()
      }
    } else if (OneSignalPushManager.hasOsNotificationPermission(context)) {
      OneSignalPushManager.onNotificationPermissionGranted(context, uiState.signedInUid)
      viewModel.syncFcmToken()
    }
    pushStatus = OneSignalPushManager.getStatus(context)
  }

  LaunchedEffect(viewModel, deviceId) {
    viewModel.setDeviceIdentifier(deviceId)
  }

  LaunchedEffect(incomingReferralCode) {
    val ref = incomingReferralCode?.trim().orEmpty()
    if (ref.isNotEmpty()) {
      viewModel.onDeepLinkReferralReceived(ref)
      onIncomingReferralConsumed()
    }
  }

  LaunchedEffect(viewModel, deviceId, isTestModeForDevice) {
    onSetAdTelemetry { adType, status, errorCode, errorMessage ->
      viewModel.logAdEvent(adType, status, errorCode, errorMessage, isTestModeForDevice, deviceId)
    }
  }

  LaunchedEffect(currentUser?.uid, currentUser?.email) {
    viewModel.onAuthUserChanged(currentUser)
  }

  // Silently restore previously authorized Google account after reinstall so cloud progress never resets
  LaunchedEffect(Unit) {
    if (firebaseAuth?.currentUser == null) {
      attemptSilentSignIn(
        context = context,
        credentialManager = credentialManager,
        scope = scope,
        onAuthRestored = { viewModel.onAuthUserChanged(firebaseAuth?.currentUser) },
      )
    }
  }

  fun triggerGoogleSignIn() {
    isLoadingAuth = true
    authError = null
    onGoogleSignInClicked(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isLoadingAuth = false
        authError = null
        viewModel.onAuthUserChanged(firebaseAuth?.currentUser)
        viewModel.showToast("Signed in with Google!")
      },
      onAuthError = { msg ->
        isLoadingAuth = false
        authError = msg
        viewModel.showToast(msg)
      },
      onAuthCancelled = {
        isLoadingAuth = false
        authError = null
      },
      scope = scope,
    )
  }

  fun triggerSignOut() {
    viewModel.prepareSignOut {
      signOutGoogle(
        credentialManager = credentialManager,
        scope = scope,
        onSignOutComplete = {
          viewModel.showToast("Signed out")
        },
      )
    }
  }

  LaunchedEffect(
    isSdkReady,
    uiState.networkStatus,
    admin.adsEnabled,
    admin.admobEnabled,
    admin.interstitialEnabled,
    admin.rewardedEnabled,
    effectiveInterstitialId,
    effectiveRewardedId,
  ) {
    if (isSdkReady && uiState.networkStatus != NetworkStatus.OFFLINE && admin.adsEnabled && admin.admobEnabled) {
      onReloadAllAds(
        effectiveInterstitialId,
        effectiveRewardedId,
        admin.interstitialEnabled,
        admin.rewardedEnabled,
      )
    } else if (isSdkReady) {
      onReloadAllAds(effectiveInterstitialId, effectiveRewardedId, false, false)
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
            effectiveRewardedId,
            { viewModel.completePendingReward() },
            { viewModel.cancelPendingReward() },
          )) {
        return@LaunchedEffect
      }

      viewModel.markAdLoading()
      var shown = false
      var failureInfo: Pair<Int?, String>? = null
      for (attempt in 0 until 25) {
        delay(200)
        if (viewModel.refreshNetworkStatus() == NetworkStatus.OFFLINE) {
          viewModel.markNoInternetPrompt()
          return@LaunchedEffect
        }
        val latestFailure = getRewardedLoadFailure()
        if (latestFailure != null) {
          failureInfo = latestFailure
          break
        }
        if (isRewardedReady()) {
          // Dismiss the Compose loading dialog before opening AdActivity to avoid window sync lag
          viewModel.hideAdLoading()
          delay(48)
          if (onShowRewarded(
                effectiveRewardedId,
                { viewModel.completePendingReward() },
                { viewModel.cancelPendingReward() },
              )) {
            shown = true
            break
          }
        }
      }
      if (!shown) {
        viewModel.markSlowInternetRetry(
          errorCode = failureInfo?.first,
          errorMessage = failureInfo?.second.orEmpty(),
        )
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    if (activeTheme.drawableRes != null) {
      Image(
        painter = painterResource(id = activeTheme.drawableRes),
        contentDescription = activeTheme.displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color(0xFF070B18).copy(alpha = activeTheme.scrimAlpha))
      )
    } else {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(activeTheme.midColor, activeTheme.topColor, activeTheme.bottomColor)
              )
            )
      )
    }

    Column(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Crossfade(
          targetState = uiState.screen,
          animationSpec = tween(durationMillis = 140),
          label = "screenCrossfade",
        ) { screen ->
          when (screen) {
            ScreenRoute.SPLASH -> {
              SplashScreen(
                showLogoPhase = uiState.showSplashLogo,
                progress = uiState.splashProgress,
              )
            }
            ScreenRoute.HOME -> {
              HomeScreen(
                coins = uiState.progress.coins,
                currentLevel = uiState.progress.unlockedLevel,
                soundOn = uiState.progress.soundOn,
                adminConfig = admin,
                signedInEmail = uiState.signedInEmail,
                isLoadingAuth = isLoadingAuth,
                onGoogleSignIn = { triggerGoogleSignIn() },
                onPlayClick = { viewModel.openGame(uiState.progress.unlockedLevel) },
                onOpenCoins = { viewModel.openCoinModal() },
                onOpenSpecialOffer = { viewModel.openSpecialOfferModal() },
                onOpenSettings = { viewModel.openSettingsModal() },
                onToggleSound = { viewModel.toggleSound() },
                onOpenDailyBonus = { viewModel.openDailyBonusModal() },
                onOpenStore = { viewModel.navigateTo(ScreenRoute.STORE) },
                onOpenLevels = { viewModel.navigateTo(ScreenRoute.LEVELS) },
                ownerPinnedLevel = uiState.ownerPinnedLevel,
                onPlayOwnerPinnedLevel = { viewModel.playOwnerPinnedLevel() },
              )
            }
          ScreenRoute.STORE -> {
            StoreScreen(
              progress = uiState.progress,
              onBack = { viewModel.navigateTo(ScreenRoute.HOME) },
              onOpenCoins = { viewModel.openCoinModal() },
              onSelectOrBuyGlass = { viewModel.selectOrBuyGlass(it) },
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
        }
      }

      // Maintenance Mode or Account Suspension Gate (controlled remotely via Admin Portal)
      if (uiState.isBanned && uiState.screen != ScreenRoute.SPLASH) {
        MaintenanceOverlay(
          title = "Account Suspended",
          message = uiState.banReason.ifBlank {
            "Your account has been suspended by the LumiSort Administrator."
          },
        )
      } else if (admin.maintenanceMode && uiState.screen != ScreenRoute.SPLASH) {
        MaintenanceOverlay(
          message = admin.maintenanceMessage.ifBlank {
            "LumiSort is updating with exciting new features. Back soon!"
          },
        )
      }

      // Modals
      if (uiState.showWinModal) {
        WinModal(
          totalCoins = uiState.progress.coins,
          winCoins = admin.levelWinCoins,
          doubleMultiplier = admin.doubleCoinMultiplier,
          doubleClaimed = uiState.doubleCoinsClaimedThisWin,
          onHome = { viewModel.navigateTo(ScreenRoute.HOME) },
          onLevels = { viewModel.navigateTo(ScreenRoute.LEVELS) },
          onReplay = { viewModel.restartLevel() },
          onDoubleCoins = { viewModel.requestReward(RewardType.DOUBLE_COINS) },
          onContinue = {
            if (!uiState.isAdminTestMode) {
              completedCount++
              val freq = admin.interstitialFrequency.coerceAtLeast(1)
              if (admin.adsEnabled &&
                  admin.admobEnabled &&
                  admin.interstitialEnabled &&
                  uiState.networkStatus != NetworkStatus.OFFLINE &&
                  completedCount % freq == 0) {
                onShowInterstitial(effectiveInterstitialId)
              }
            }
            viewModel.nextLevel()
          },
        )
      }

      if (uiState.showSpecialOfferModal) {
        SpecialOfferModal(
          currentLevel = uiState.progress.currentLevel,
          coins = uiState.progress.coins,
          specialOfferCoins = admin.specialOfferCoins,
          leaderboardEnabled = admin.leaderboardEnabled,
          onDismiss = { viewModel.closeSpecialOfferModal() },
          onOpenLeaderboard = {
            if (viewModel.openLeaderboardFromOffer()) {
              val shouldShowAd = viewModel.consumeLeaderboardOfferAdSlot()
              // Exact repeating pattern persisted across restarts: 1 Ad, 2 No Ad, 1 Ad, 2 No Ad...
              if (shouldShowAd &&
                  admin.adsEnabled &&
                  admin.admobEnabled &&
                  admin.interstitialEnabled &&
                  uiState.networkStatus != NetworkStatus.OFFLINE) {
                onShowInterstitial(effectiveInterstitialId)
              }
            }
          },
          onOpenInviteFriend = {
            val shouldShowAd = viewModel.consumeInviteFriendAdSlot()
            viewModel.openInviteFriendFromOffer()
            // Strictly alternating: 1st click AD, 2nd click No AD, 3rd click AD, 4th click No AD
            if (shouldShowAd &&
                admin.adsEnabled &&
                admin.admobEnabled &&
                admin.interstitialEnabled &&
                uiState.networkStatus != NetworkStatus.OFFLINE) {
              onShowInterstitial(effectiveInterstitialId)
            }
          },
          onWatchAd100 = {
            viewModel.closeSpecialOfferModal()
            viewModel.requestReward(RewardType.WATCH_AD_100_COINS)
          },
        )
      }

      if (uiState.showInviteFriendModal) {
        InviteFriendModal(
          referralCode = uiState.progress.referralCode.ifBlank {
            com.example.game.ReferralHelpers.generateReferralCode(
              uiState.signedInUid ?: uiState.progress.playerName.ifBlank { "guest" }
            )
          },
          referredByCode = uiState.progress.referredByCode,
          inviteHistory = uiState.inviteHistory,
          totalPointsEarned = uiState.progress.referralTotalPointsEarned,
          isLoadingHistory = uiState.inviteHistoryLoading,
          isSignedIn = uiState.signedInUid != null,
          onApplyReferralCode = { raw -> viewModel.applyReferralCodeFromInput(raw) },
          onGoogleSignIn = { triggerGoogleSignIn() },
          onToast = { msg -> viewModel.showToast(msg) },
          onDismiss = { viewModel.closeInviteFriendModal() },
        )
      }

      if (uiState.showLeaderboardModal) {
        LeaderboardModal(
          playerName = uiState.progress.playerName.ifBlank { "Player" },
          playerAvatar = uiState.progress.playerAvatar,
          playerLevel = uiState.progress.unlockedLevel,
          dailyCoinsEarned = uiState.progress.dailyCoinsEarned,
          totalCoins = uiState.progress.coins,
          tournamentPrizePool = admin.tournamentPrizePool,
          cloudPlayers = uiState.cloudLeaderboardPlayers,
          lastWinnerName = uiState.progress.lastWinnerName,
          lastWinnerCoins = uiState.progress.lastWinnerCoins,
          lastWinnerPrize = uiState.progress.lastWinnerPrize,
          onTournamentEnded = { viewModel.checkAndSettleTournament() },
          onOpenSettings = { viewModel.openSettingsModal() },
          onDismiss = { viewModel.closeLeaderboardModal() },
        )
      }

      if (uiState.showSettingsModal) {
        SettingsModal(
          currentName = uiState.progress.playerName.ifBlank { "Player" },
          currentAvatar = uiState.progress.playerAvatar,
          soundOn = uiState.progress.soundOn,
          notificationsOn = pushStatus.notificationsOn,
          notificationsSubscribed = pushStatus.subscribed,
          signedInEmail = uiState.signedInEmail,
          pendingCloudSync = uiState.pendingCloudSync,
          isCloudSyncing = uiState.isCloudSyncing,
          isAdminVerified = uiState.isAdminVerified,
          currentLevel = uiState.progress.currentLevel,
          ownerPinnedLevel = uiState.ownerPinnedLevel,
          onSaveProfile = { name, avatar ->
            viewModel.updatePlayerProfile(name, avatar)
          },
          onToggleSound = { viewModel.toggleSound() },
          onTurnOnNotifications = { triggerTurnOnNotifications() },
          onGoogleSignIn = { triggerGoogleSignIn() },
          onSignOut = { triggerSignOut() },
          onSyncNow = { viewModel.manualCloudSyncNow() },
          onOpenInviteFriend = { viewModel.openInviteFriendFromProfile() },
          onApplyOwnerLevel = { level -> viewModel.applyOwnerLevelFromGame(level) },
          onPlayOwnerPinnedLevel = { viewModel.playOwnerPinnedLevel() },
          onDismiss = { viewModel.closeSettingsModal() },
        )
      }

      if (uiState.showCoinModal) {
        CoinModal(
          coins = uiState.progress.coins,
          freeCoinsBonus = admin.freeCoinsBonus,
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
          dailyBonusCoins = admin.dailyBonusCoins,
          dailyBonusMultiplier = admin.dailyBonusMultiplier,
          onDismiss = { viewModel.closeDailyBonusModal() },
          onClaim = { viewModel.claimDailyBonus() },
        )
      }

      if (uiState.showBonusCongratsModal) {
        BonusCongratsModal(
          baseAmt = uiState.lastBonusBaseAmt,
          doubleMultiplier = admin.doubleCoinMultiplier,
          doubleClaimed = uiState.bonusDoubleClaimed,
          onDoubleReward = { viewModel.requestReward(RewardType.DAILY_BONUS_2X) },
          onContinue = { viewModel.closeBonusCongratsModal() },
        )
      }

      val currentAuthError = authError
      if (currentAuthError != null) {
        AuthFeedbackModal(
          message = currentAuthError,
          onRetry = {
            authError = null
            triggerGoogleSignIn()
          },
          onDismiss = { authError = null },
        )
      }

      if (uiState.showUpdateModal) {
        val rawUrl = admin.updateLink.trim()
        val pointsToRawApk =
          rawUrl.endsWith(".apk", ignoreCase = true) ||
            rawUrl.contains("/release-apk/", ignoreCase = true)
        val targetUrl =
          if (CloudSaveMerger.isSafeUpdateUrl(rawUrl) && !pointsToRawApk) rawUrl
          else GameConstants.DEFAULT_UPDATE_PAGE_URL
        NewUpdateModal(
          versionLabel = admin.updateVersion,
          message = admin.updateMessage,
          canOpenLink = true,
          onUpdateNow = {
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
            }
            viewModel.dismissUpdateModal()
          },
          onDismiss = { viewModel.dismissUpdateModal() },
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
            errorCode = uiState.lastAdErrorCode,
            errorMessage = uiState.lastAdErrorMessage,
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

    // Anchored Bottom Banner Ad (shown when SDK is ready, online, and enabled in Admin Portal)
    if (isSdkReady &&
        uiState.screen != ScreenRoute.SPLASH &&
        admin.adsEnabled &&
        admin.admobEnabled &&
        admin.bannerEnabled &&
        uiState.networkStatus != NetworkStatus.OFFLINE) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.fillMaxWidth()
            .background(Color(0xFF050811))
            .navigationBarsPadding(),
      ) {
        androidx.compose.runtime.key(effectiveBannerId) {
          AndroidView(
            factory = { ctx ->
              AdView(ctx).apply {
                runCatching {
                  val adSize =
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, 360)
                  val request = BannerAdRequest.Builder(effectiveBannerId, adSize).build()
                  viewModel.logAdEvent("banner", "request", isTestAd = isTestModeForDevice, deviceId = deviceId)
                  loadAd(
                    request,
                    object : AdLoadCallback<BannerAd> {
                      override fun onAdLoaded(ad: BannerAd) {
                        Log.d(TAG, "Banner ad loaded.")
                        viewModel.logAdEvent("banner", "loaded", isTestAd = isTestModeForDevice, deviceId = deviceId)
                        viewModel.logAdEvent("banner", "watched", isTestAd = isTestModeForDevice, deviceId = deviceId)
                      }

                      override fun onAdFailedToLoad(adError: LoadAdError) {
                        val code = adError.code.value
                        val msg = adError.message
                        Log.w(TAG, "Banner ad failed to load (code=$code): $msg")
                        viewModel.logAdEvent("banner", "failed", code, msg, isTestModeForDevice, deviceId)
                      }
                    },
                  )
                }
              }
            },
            onRelease = { adView ->
              runCatching { adView.destroy() }
            },
          )
        }
      }
    }
    }
  }
}

@Composable
private fun MaintenanceOverlay(
  message: String,
  title: String = "Maintenance in Progress",
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xEB050814))
        .safeDrawingPadding()
        .padding(24.dp),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 380.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(Color(0xFF111827))
          .border(1.dp, PanelBorder, RoundedCornerShape(24.dp))
          .padding(24.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Build,
        contentDescription = title,
        tint = GoldAccent,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = title,
        color = Color.White,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
      )
      Text(
        text = message,
        color = TextMuted,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
      )
    }
  }
}
