package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.cloud.CloudFirebaseRepository
import com.example.cloud.LumiSortMessagingService
import com.example.cloud.OneSignalPushManager
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ProgressRepository(application.applicationContext)
  private val cloudRepo: CloudFirebaseRepository? by lazy {
    runCatching { CloudFirebaseRepository(application.applicationContext) }.getOrNull()
  }
  private val networkMonitor = NetworkMonitor(application.applicationContext)
  private val soundEffects = SoundEffects()

  private val _uiState = MutableStateFlow(GameUiState(networkStatus = networkMonitor.status.value))
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private val historyStack = ArrayDeque<List<TubeState>>()
  private var toastJob: Job? = null
  private var pourJob: Job? = null
  private var cloudConfigJob: Job? = null
  private var cloudLeaderboardJob: Job? = null
  private var heartbeatJob: Job? = null
  private var selfPlayerJob: Job? = null
  private var cloudSyncPlayerJob: Job? = null
  private var tournamentWatcherJob: Job? = null
  private var adminLevelJob: Job? = null
  private var inviteHistoryJob: Job? = null
  @Volatile private var isProgressLoaded = false
  @Volatile private var currentUserEmailVerified = false
  @Volatile private var hasRestoredCloudSaveForUid: String? = null
  @Volatile private var updatePopupDismissedForEntry: Boolean = false
  @Volatile private var lastAppliedAdminLevelSyncId: Int = 0
  @Volatile private var pendingAdminLevelToLoad: Int? = null
  @Volatile private var adminReturnLevel: Int? = null
  @Volatile private var claimedReferralIds: Set<String> = emptySet()
  @Volatile private var currentDeviceHash: String = ""
  @Volatile private var currentRawDeviceId: String = ""
  @Volatile private var pendingDeepLinkRef: String = ""
  @Volatile private var firstInstallLogged: Boolean = false
  @Volatile private var firstInstallAttempted: Boolean = false

  init {
    viewModelScope.launch {
      val (stableName, stableAvatar) =
        runCatching { repository.ensureStableProfile() }
          .getOrElse { GameConstants.generateRandomPlayerName() to GameConstants.randomAvatar() }
      var initialProgress =
        runCatching { repository.progressFlow.first() }.getOrElse { SavedProgress() }
      initialProgress =
        initialProgress.copy(
          playerName = stableName,
          playerAvatar = stableAvatar,
        )
      var needsSave = false
      val settled = settleExpiredTournamentIfNeeded(initialProgress)
      if (settled.second != null || settled.first != initialProgress) {
        initialProgress = settled.first
        needsSave = true
      }
      val persistedPending = runCatching { repository.getPendingCloudSync() }.getOrDefault(false)
      val persistedSyncMs = runCatching { repository.getLastCloudSyncMs() }.getOrDefault(0L)
      lastAppliedAdminLevelSyncId = runCatching { repository.getLastAdminLevelSyncId() }.getOrDefault(0)
      claimedReferralIds = runCatching { repository.getClaimedReferralIds() }.getOrDefault(emptySet())
      pendingDeepLinkRef = runCatching { repository.getPendingDeepLinkRef() }.getOrDefault("")
      if (initialProgress.referralCode.isBlank()) {
        initialProgress =
          initialProgress.copy(referralCode = ReferralHelpers.generateReferralCode(stableName))
        needsSave = true
      }
      isProgressLoaded = true
      if (needsSave) {
        runCatching { repository.saveProgress(initialProgress) }
      }
      _uiState.update {
        it.copy(
          progress = initialProgress,
          pendingCloudSync = persistedPending,
          lastCloudSyncMs = persistedSyncMs,
        )
      }
      settled.second?.let { showToast(it) }
      startAppConfigSync()
      firstInstallLogged = runCatching { repository.isFirstInstallLogged() }.getOrDefault(false)
      syncFcmToken()
      startTournamentEndWatcher()
      startSplashSequence()
      tryRecordFirstAppInstall()
    }
    viewModelScope.launch {
      var previousStatus = networkMonitor.status.value
      networkMonitor.status.collect { netStatus ->
        _uiState.update { it.copy(networkStatus = netStatus) }
        if (previousStatus == NetworkStatus.OFFLINE && netStatus != NetworkStatus.OFFLINE) {
          refreshRemoteConfigNow()
          if (cloudConfigJob?.isActive != true) {
            startAppConfigSync()
          }
          syncAndMergeCloudNow()
        }
        previousStatus = netStatus
      }
    }
  }

  private fun startTournamentEndWatcher() {
    tournamentWatcherJob?.cancel()
    tournamentWatcherJob =
      viewModelScope.launch {
        while (true) {
          delay(5_000L)
          checkAndSettleTournament()
        }
      }
  }

  fun checkAndSettleTournament() {
    if (!isProgressLoaded) return
    val current = _uiState.value.progress
    val settled = settleExpiredTournamentIfNeeded(current)
    if (settled.second != null || settled.first != current) {
      saveProgress { settled.first }
      settled.second?.let { showToast(it) }
    }
  }

  private fun shouldShowUpdateModal(config: AdminConfig, screen: ScreenRoute): Boolean {
    if (screen == ScreenRoute.SPLASH) return false
    if (!config.newUpdateEnabled) return false
    if (!CloudSaveMerger.isUpdateAvailable(BuildConfig.VERSION_NAME, config.updateVersion)) {
      return false
    }
    return !updatePopupDismissedForEntry
  }

  private fun applyRemoteConfig(remoteConfig: AdminConfig) {
    var updatedToPersist: SavedProgress? = null
    _uiState.update { state ->
      val nextProgress = state.progress.copy(adminConfig = remoteConfig)
      if (isProgressLoaded) {
        updatedToPersist = nextProgress
      }
      state.copy(
        progress = nextProgress,
        cloudConfigError = null,
        showUpdateModal = shouldShowUpdateModal(remoteConfig, state.screen),
      )
    }
    updatedToPersist?.let { toSave ->
      viewModelScope.launch { runCatching { repository.saveProgress(toSave) } }
    }
    OneSignalPushManager.initIfConfigured(
      context = getApplication(),
      appId = remoteConfig.oneSignalAppId,
      externalUserId = _uiState.value.signedInUid,
      requestPermissionIfNeeded = false,
    )
  }

  private fun refreshRemoteConfigNow() {
    val repo = cloudRepo ?: return
    viewModelScope.launch {
      val fetched = repo.fetchAppConfigFromServer()
      if (fetched != null) {
        applyRemoteConfig(fetched)
      }
    }
  }

  private fun startAppConfigSync() {
    val repo = cloudRepo ?: return
    cloudConfigJob?.cancel()
    cloudConfigJob =
      viewModelScope.launch {
        while (true) {
          val fresh = runCatching { repo.fetchAppConfigFromServer() }.getOrNull()
          if (fresh != null) {
            applyRemoteConfig(fresh)
          }
          var shouldRetry = false
          repo
            .observeAppConfig()
            .catch { error ->
              val firestoreError =
                generateSequence(error) { it.cause }
                  .filterIsInstance<FirebaseFirestoreException>()
                  .firstOrNull()
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              _uiState.update {
                it.copy(cloudConfigError = rootError.message ?: "Cloud config sync error")
              }
              shouldRetry = true
            }
            .collect { remoteConfig ->
              if (remoteConfig != null) {
                applyRemoteConfig(remoteConfig)
              }
            }
          if (!shouldRetry) break
          delay(4_000L)
        }
      }
  }

  private fun stopUserCloudListeners() {
    cloudLeaderboardJob?.cancel()
    heartbeatJob?.cancel()
    selfPlayerJob?.cancel()
    cloudSyncPlayerJob?.cancel()
    adminLevelJob?.cancel()
    inviteHistoryJob?.cancel()
    cloudLeaderboardJob = null
    heartbeatJob = null
    selfPlayerJob = null
    cloudSyncPlayerJob = null
    adminLevelJob = null
    inviteHistoryJob = null
    hasRestoredCloudSaveForUid = null
  }

  fun syncFcmToken() {
    val repo = cloudRepo
    val oneSignalId = _uiState.value.progress.adminConfig.oneSignalAppId
    val uid = _uiState.value.signedInUid
    OneSignalPushManager.initIfConfigured(
      context = getApplication(),
      appId = oneSignalId,
      externalUserId = uid,
      requestPermissionIfNeeded = false,
    )
    viewModelScope.launch {
      runCatching {
        LumiSortMessagingService.subscribeAndSyncToken(
          context = getApplication(),
          cloudRepo = repo,
          appVersion = BuildConfig.VERSION_NAME,
        )
      }
    }
  }

  fun setDeviceIdentifier(rawDeviceId: String) {
    currentRawDeviceId = rawDeviceId.trim()
    val hashed = ReferralHelpers.buildDeviceHash(rawDeviceId)
    if (hashed.isNotEmpty()) {
      currentDeviceHash = hashed
      tryApplyPendingDeepLinkReferral()
      tryRecordFirstAppInstall()
    }
  }

  private fun tryRecordFirstAppInstall() {
    if (!isProgressLoaded || firstInstallLogged || firstInstallAttempted) return
    val deviceHash = currentDeviceHash
    val repo = cloudRepo ?: return
    if (deviceHash.length != 64) return
    firstInstallAttempted = true
    val state = _uiState.value
    val refCode = pendingDeepLinkRef.ifBlank { state.progress.referredByCode }.trim().ifBlank { null }
    val source =
      InstallTrackerHelpers.resolveLaunchSource(
        hasReferralCode = !refCode.isNullOrEmpty(),
        hasDeepLink = false,
      )
    val isDev =
      InstallTrackerHelpers.isDeveloperDevice(
        signedInEmail = state.signedInEmail,
        isEmailVerified = currentUserEmailVerified,
        ownerEmail = GameConstants.OWNER_ADMIN_EMAIL,
        configuredTestDeviceId = state.progress.adminConfig.testAdsDeviceId,
        currentRawDeviceId = currentRawDeviceId,
        currentDeviceHash = deviceHash,
      )
    viewModelScope.launch {
      val result =
        repo.recordFirstAppInstall(
          deviceHash = deviceHash,
          source = source,
          appVersion = BuildConfig.VERSION_NAME,
          isDeveloperDevice = isDev,
          referralCode = refCode,
          userId = state.signedInUid,
        )
      if (result.isSuccess) {
        firstInstallLogged = true
        runCatching { repository.setFirstInstallLogged(true, source) }
      } else {
        // Retry on next trigger/network reconnect if transient failure occurred
        firstInstallAttempted = false
      }
    }
  }

  fun onDeepLinkReferralReceived(rawLinkOrCode: String) {
    val code = ReferralHelpers.extractReferralCodeFromInput(rawLinkOrCode) ?: return
    pendingDeepLinkRef = code
    viewModelScope.launch {
      runCatching { repository.setPendingDeepLinkRef(code) }
      tryApplyPendingDeepLinkReferral()
    }
  }

  private fun tryApplyPendingDeepLinkReferral() {
    val code = pendingDeepLinkRef.trim()
    if (code.isEmpty()) return
    if (_uiState.value.progress.referredByCode.isNotBlank()) {
      pendingDeepLinkRef = ""
      viewModelScope.launch { runCatching { repository.setPendingDeepLinkRef("") } }
      return
    }
    if (_uiState.value.signedInUid == null || currentDeviceHash.isEmpty()) return
    applyReferralCodeInternal(code, showErrors = false)
  }

  fun applyReferralCodeFromInput(rawInput: String) {
    val code = ReferralHelpers.extractReferralCodeFromInput(rawInput)
    if (code == null) {
      showToast("Enter a valid invite code or link")
      return
    }
    if (_uiState.value.signedInUid == null) {
      pendingDeepLinkRef = code
      viewModelScope.launch { runCatching { repository.setPendingDeepLinkRef(code) } }
      showToast("Invite code saved! Sign in with Google to activate.")
      return
    }
    if (currentDeviceHash.isEmpty()) {
      showToast("Device info not ready — try again")
      return
    }
    applyReferralCodeInternal(code, showErrors = true)
  }

  private fun applyReferralCodeInternal(code: String, showErrors: Boolean) {
    val repo = cloudRepo ?: return
    val inviteeName = _uiState.value.progress.playerName
    val deviceHash = currentDeviceHash
    if (deviceHash.isEmpty()) return
    viewModelScope.launch {
      val result = repo.applyReferralCode(code, inviteeName, deviceHash)
      if (result.isSuccess) {
        val applied = result.getOrThrow()
        pendingDeepLinkRef = ""
        runCatching { repository.setPendingDeepLinkRef("") }
        saveProgress { it.copy(referredByCode = applied) }
        showToast("Invite code $applied applied!")
        // If user already completed Level 5 legitimately before applying, report it now
        val cur = _uiState.value.progress
        if (ReferralConstants.REQUIRED_LEVEL in cur.completedLevels && !cur.level5ReferralReported) {
          reportLevel5CompletedForReferral()
        }
      } else if (showErrors) {
        showToast(result.exceptionOrNull()?.message ?: "Could not apply invite code")
      } else {
        // Clear invalid/duplicate pending deep link so it doesn't spam retries
        val msg = result.exceptionOrNull()?.message.orEmpty()
        if (msg.contains("own", ignoreCase = true) ||
            msg.contains("already", ignoreCase = true) ||
            msg.contains("not found", ignoreCase = true)) {
          pendingDeepLinkRef = ""
          runCatching { repository.setPendingDeepLinkRef("") }
        }
      }
    }
  }

  private fun ensureAndRegisterReferralCode(uid: String) {
    val repo = cloudRepo ?: return
    val currentCode =
      _uiState.value.progress.referralCode.ifBlank {
        ReferralHelpers.generateReferralCode(uid)
      }
    val preferredCode = ReferralHelpers.generateReferralCode(uid)
    val finalLocalCode =
      if (currentCode.startsWith("LM") && currentCode == preferredCode) currentCode
      else preferredCode
    val name = _uiState.value.progress.playerName
    viewModelScope.launch {
      val registered = repo.registerReferralCode(finalLocalCode, name).getOrNull() ?: finalLocalCode
      if (_uiState.value.progress.referralCode != registered) {
        saveProgress { it.copy(referralCode = registered) }
      }
    }
  }

  private fun startInviteHistoryListener() {
    val repo = cloudRepo ?: return
    inviteHistoryJob?.cancel()
    _uiState.update { it.copy(inviteHistoryLoading = true) }
    inviteHistoryJob =
      viewModelScope.launch {
        repo
          .observeMyInvites()
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _uiState.update { it.copy(inviteHistoryLoading = false) }
          }
          .collect { invites ->
            _uiState.update { it.copy(inviteHistory = invites, inviteHistoryLoading = false) }
            // Auto-claim any completed Level 5 friend rewards exactly once
            for (item in invites) {
              val alreadyLocal = item.inviteeUid in claimedReferralIds
              if (ReferralHelpers.isEligibleForReward(
                  level5Completed = item.level5Completed,
                  rewardClaimed = item.rewardClaimed,
                  alreadyClaimedLocally = alreadyLocal,
                )
              ) {
                val claimed = repo.claimCompletedReferralReward(item.inviteeUid).getOrDefault(false)
                if (claimed) {
                  claimedReferralIds = claimedReferralIds + item.inviteeUid
                  runCatching { repository.addClaimedReferralId(item.inviteeUid) }
                  val pts = item.rewardPoints.coerceAtLeast(1)
                  saveProgress { prog ->
                    val withCoins = awardEarnedCoins(prog, pts)
                    withCoins.copy(
                      referralTotalPointsEarned = withCoins.referralTotalPointsEarned + pts
                    )
                  }
                  soundEffects.playTubeComplete(_uiState.value.progress.soundOn)
                  showToast("+$pts Points! Friend completed Level ${ReferralConstants.REQUIRED_LEVEL}!")
                }
              }
            }
          }
      }
  }

  private fun reportLevel5CompletedForReferral() {
    if (_uiState.value.isAdminTestMode) return
    val repo = cloudRepo ?: return
    if (_uiState.value.signedInUid == null) return
    viewModelScope.launch {
      val reported = repo.markReferralLevel5Completed().getOrDefault(false)
      if (reported && !_uiState.value.progress.level5ReferralReported) {
        saveProgress { it.copy(level5ReferralReported = true) }
      }
    }
  }

  private fun startAdminLevelOverrideListener() {
    val repo = cloudRepo ?: return
    if (!currentUserEmailVerified) return
    val email = _uiState.value.signedInEmail.orEmpty()
    if (!email.equals(GameConstants.OWNER_ADMIN_EMAIL, ignoreCase = true)) return

    adminLevelJob?.cancel()
    adminLevelJob =
      viewModelScope.launch {
        repo
          .observeAdminLevelOverride()
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
          }
          .collect { overrideDoc ->
            if (overrideDoc != null && overrideDoc.active) {
              val remoteSync = overrideDoc.syncId.toInt()
              val targetLevel = overrideDoc.targetLevel.toInt().coerceIn(1, GameConstants.TOTAL_LEVELS)
              _uiState.update { it.copy(ownerPinnedLevel = targetLevel) }
              if (remoteSync > lastAppliedAdminLevelSyncId) {
                lastAppliedAdminLevelSyncId = remoteSync
                runCatching { repository.setLastAdminLevelSyncId(remoteSync) }
                if (_uiState.value.screen == ScreenRoute.SPLASH) {
                  pendingAdminLevelToLoad = targetLevel
                } else {
                  openGameForAdminTest(targetLevel)
                }
              }
            } else {
              _uiState.update { it.copy(ownerPinnedLevel = null) }
            }
          }
      }
  }

  fun playOwnerPinnedLevel() {
    val state = _uiState.value
    val email = state.signedInEmail.orEmpty()
    val pinned = state.ownerPinnedLevel ?: return
    if (!state.isAdminVerified || !currentUserEmailVerified || !email.equals(GameConstants.OWNER_ADMIN_EMAIL, ignoreCase = true)) {
      return
    }
    closeSettingsModal()
    openGameForAdminTest(pinned)
  }

  fun applyOwnerLevelFromGame(targetLevel: Int) {
    val state = _uiState.value
    val email = state.signedInEmail.orEmpty()
    if (!state.isAdminVerified || !currentUserEmailVerified || !email.equals(GameConstants.OWNER_ADMIN_EMAIL, ignoreCase = true)) {
      return
    }
    val clamped = targetLevel.coerceIn(1, GameConstants.TOTAL_LEVELS)
    closeSettingsModal()
    openGameForAdminTest(clamped)
  }

  private fun openGameForAdminTest(level: Int) {
    val clamped = level.coerceIn(1, GameConstants.TOTAL_LEVELS)
    pourJob?.cancel()
    pourJob = null
    historyStack.clear()
    val generatedTubes = LevelGenerator.generateLevelTubes(clamped)
    _uiState.update {
      if (!it.isAdminTestMode && adminReturnLevel == null) {
        adminReturnLevel = it.progress.currentLevel
      }
      it.copy(
        progress = it.progress.copy(currentLevel = clamped),
        screen = ScreenRoute.GAME,
        tubes = generatedTubes,
        selectedTubeIdx = null,
        canUndo = false,
        isPouring = false,
        pourAnimation = null,
        showWinModal = false,
        doubleCoinsClaimedThisWin = false,
        isAdminTestMode = true,
      )
    }
    showToast("Admin Test Level #$clamped (progress unchanged)")
    refreshTutorialGuide()
  }

  fun dismissUpdateModal() {
    // Only closes for this app entry — never persists permanently so it returns next time the user enters.
    updatePopupDismissedForEntry = true
    _uiState.update { it.copy(showUpdateModal = false) }
  }

  fun manualCloudSyncNow() {
    if (_uiState.value.signedInUid == null) {
      showToast("Sign in with Google to sync progress")
      return
    }
    syncAndMergeCloudNow(showFeedback = true)
  }

  private fun syncAndMergeCloudNow(showFeedback: Boolean = false) {
    val repo = cloudRepo ?: return
    val uid = _uiState.value.signedInUid ?: return
    cloudSyncPlayerJob?.cancel()
    cloudSyncPlayerJob =
      viewModelScope.launch {
        _uiState.update { it.copy(isCloudSyncing = true) }
        if (hasRestoredCloudSaveForUid != uid) {
          // CRITICAL: Always fetch SERVER state before allowing any write so a fresh install never overwrites cloud data!
          val fetchResult = repo.fetchFullPlayerProgress()
          if (fetchResult.isSuccess) {
            val cloudSave = fetchResult.getOrNull()
            val toUpload: SavedProgress
            if (cloudSave != null) {
              var mergedResult: SavedProgress = _uiState.value.progress
              _uiState.update { state ->
                val merged = CloudSaveMerger.merge(state.progress, cloudSave, todayKey())
                mergedResult = merged
                state.copy(progress = merged)
              }
              toUpload = mergedResult
              if (isProgressLoaded) {
                runCatching { repository.saveProgress(toUpload) }
              }
            } else {
              toUpload = _uiState.value.progress
            }
            hasRestoredCloudSaveForUid = uid
            val pushRes = repo.saveFullPlayerProgress(toUpload)
            val nowMs = System.currentTimeMillis()
            if (pushRes.isSuccess) {
              runCatching { repository.setPendingCloudSync(false, nowMs) }
              _uiState.update {
                it.copy(pendingCloudSync = false, lastCloudSyncMs = nowMs, isCloudSyncing = false)
              }
              if (showFeedback) showToast("Cloud save synced!")
            } else {
              runCatching { repository.setPendingCloudSync(true) }
              _uiState.update { it.copy(pendingCloudSync = true, isCloudSyncing = false) }
              if (showFeedback) showToast("Saved locally. Will sync online.")
            }
          } else {
            // Network/server error on initial restore — DO NOT overwrite cloud save!
            runCatching { repository.setPendingCloudSync(true) }
            _uiState.update { it.copy(pendingCloudSync = true, isCloudSyncing = false) }
            if (showFeedback) showToast("Could not reach cloud. Local data kept safe.")
          }
        } else {
          val cur = _uiState.value.progress
          val day = todayKey()
          val pushRes = repo.saveFullPlayerProgress(cur)
          if (pushRes.isSuccess) {
            val nowMs = System.currentTimeMillis()
            runCatching { repository.setPendingCloudSync(false, nowMs) }
            runCatching {
              repo.upsertPlayerAnalytics(cur, day, BuildConfig.VERSION_NAME)
              repo.upsertLeaderboardEntry(cur, day)
            }
            _uiState.update {
              it.copy(pendingCloudSync = false, lastCloudSyncMs = nowMs, isCloudSyncing = false)
            }
            if (showFeedback) showToast("Cloud save synced!")
          } else {
            runCatching { repository.setPendingCloudSync(true) }
            _uiState.update { it.copy(pendingCloudSync = true, isCloudSyncing = false) }
            if (showFeedback) showToast("Saved offline. Will sync automatically.")
          }
        }
      }
  }

  fun onAppForeground() {
    refreshRemoteConfigNow()
    checkAndSettleTournament()
    _uiState.update { state ->
      state.copy(showUpdateModal = shouldShowUpdateModal(state.progress.adminConfig, state.screen))
    }
    val repo = cloudRepo ?: return
    if (_uiState.value.signedInUid != null) {
      viewModelScope.launch { runCatching { repo.updateOnlineState(true) } }
      syncAndMergeCloudNow()
    }
  }

  fun onAppBackground() {
    // Reset transient dismiss flag when leaving the app so the update popup returns on next entry.
    updatePopupDismissedForEntry = false
    val repo = cloudRepo ?: return
    if (_uiState.value.signedInUid != null) {
      val snapshot = _uiState.value.progress
      val canWriteSave = hasRestoredCloudSaveForUid == _uiState.value.signedInUid
      viewModelScope.launch {
        withContext(NonCancellable) {
          if (isProgressLoaded) {
            runCatching { repository.saveProgress(snapshot) }
          }
          if (canWriteSave) {
            val pushRes = repo.saveFullPlayerProgress(snapshot)
            if (pushRes.isSuccess) {
              runCatching { repository.setPendingCloudSync(false, System.currentTimeMillis()) }
            } else {
              runCatching { repository.setPendingCloudSync(true) }
            }
          }
          runCatching { repo.updateOnlineState(false) }
        }
      }
    }
  }

  fun prepareSignOut(onReadyToSignOut: suspend () -> Unit) {
    viewModelScope.launch {
      withContext(NonCancellable) {
        stopUserCloudListeners()
        runCatching { cloudRepo?.updateOnlineState(false) }
        _uiState.update {
          it.copy(
            cloudLeaderboardPlayers = emptyList(),
            isBanned = false,
            banReason = "",
            isAdminVerified = false,
            ownerPinnedLevel = null,
          )
        }
        onReadyToSignOut()
      }
    }
  }

  fun onAuthUserChanged(user: FirebaseUser?) {
    stopUserCloudListeners()
    if (user == null || user.uid.isBlank()) {
      OneSignalPushManager.logoutUser()
      _uiState.update {
        it.copy(
          signedInUid = null,
          signedInEmail = null,
          cloudLeaderboardPlayers = emptyList(),
          inviteHistory = emptyList(),
          inviteHistoryLoading = false,
          isBanned = false,
          banReason = "",
          isAdminVerified = false,
          isAdminTestMode = false,
          ownerPinnedLevel = null,
        )
      }
      return
    }

    val repo = cloudRepo ?: return
    val uid = user.uid
    val email = user.email
    currentUserEmailVerified = user.isEmailVerified
    val isVerifiedOwner =
      currentUserEmailVerified &&
        email?.equals(GameConstants.OWNER_ADMIN_EMAIL, ignoreCase = true) == true
    _uiState.update {
      it.copy(
        signedInUid = uid,
        signedInEmail = email,
        isAdminVerified = isVerifiedOwner,
      )
    }

    // 0. Permanently restore & monotonically merge full cloud save (never overwrites cloud on error!)
    syncAndMergeCloudNow()
    syncFcmToken()
    ensureAndRegisterReferralCode(uid)
    tryApplyPendingDeepLinkReferral()
    startInviteHistoryListener()
    if (ReferralConstants.REQUIRED_LEVEL in _uiState.value.progress.completedLevels &&
        !_uiState.value.progress.level5ReferralReported) {
      reportLevel5CompletedForReferral()
    }
    if (_uiState.value.screen == ScreenRoute.HOME || _uiState.value.screen == ScreenRoute.SPLASH) {
      viewModelScope.launch { runCatching { repo.logScreenView("home", todayKey()) } }
    }
    if (isVerifiedOwner) {
      startAdminLevelOverrideListener()
    }

    // 1. Observe today's real-player tournament leaderboard
    cloudLeaderboardJob =
      viewModelScope.launch {
        repo
          .observeLeaderboard(todayKey())
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
          }
          .collect { players ->
            _uiState.update { it.copy(cloudLeaderboardPlayers = players) }
          }
      }

    // 2. Observe Admin Coin Balance / Ban overrides on players/{uid}
    selfPlayerJob =
      viewModelScope.launch {
        repo
          .observeSelfPlayerDoc()
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
          }
          .collect { playerDoc ->
            if (playerDoc != null) {
              var updatedToPersist: SavedProgress? = null
              val remoteSyncId = playerDoc.adminCoinSyncId.toInt()
              val remoteAdminCoins = playerDoc.adminCoinBalance.toInt().coerceIn(0, 10_000_000)
              _uiState.update { state ->
                val curProgress = state.progress
                val nextProgress =
                  if (remoteSyncId > curProgress.adminCoinSyncId) {
                    val synced = curProgress.copy(coins = remoteAdminCoins, adminCoinSyncId = remoteSyncId)
                    updatedToPersist = synced
                    synced
                  } else {
                    curProgress
                  }
                state.copy(
                  progress = nextProgress,
                  isBanned = playerDoc.banned,
                  banReason = playerDoc.banReason,
                )
              }
              updatedToPersist?.let { toSave ->
                viewModelScope.launch { runCatching { repository.saveProgress(toSave) } }
              }
            }
          }
      }

    // 3. Upsert initial install/session analytics + 30s live online heartbeat
    heartbeatJob =
      viewModelScope.launch {
        var firstTick = true
        while (true) {
          val cur = _uiState.value.progress
          val day = todayKey()
          runCatching {
            repo.upsertPlayerAnalytics(
              progress = cur,
              dayKey = day,
              appVersion = BuildConfig.VERSION_NAME,
              online = true,
              isNewSession = firstTick,
            )
            repo.upsertLeaderboardEntry(cur, day)
          }
          firstTick = false
          delay(30_000L)
        }
      }
  }

  private fun startSplashSequence() {
    viewModelScope.launch {
      // Phase 1: Always display real app logo first for 2.4 seconds
      _uiState.update { it.copy(showSplashLogo = true, splashProgress = 0f) }
      delay(2400L)
      // Phase 2: Transition to loading progress bar before entering Home
      _uiState.update { it.copy(showSplashLogo = false, splashProgress = 0f) }
      val durationMs = 1500L
      val tickMs = 30L
      val steps = (durationMs / tickMs).toInt()
      for (i in 1..steps) {
        delay(tickMs)
        _uiState.update { it.copy(splashProgress = i.toFloat() / steps.toFloat()) }
      }
      _uiState.update { state ->
        state.copy(
          screen = ScreenRoute.HOME,
          splashProgress = 1f,
          showUpdateModal = shouldShowUpdateModal(state.progress.adminConfig, ScreenRoute.HOME),
        )
      }
      pendingAdminLevelToLoad?.let { adminLevel ->
        pendingAdminLevelToLoad = null
        openGameForAdminTest(adminLevel)
      }
    }
  }

  /**
   * Device-specific Test Ads check:
   * ONLY returns true for the configured Admin Device ID or verified Owner Admin account
   * when "Test Ads ON" is switched ON in Admin Panel. All other users ALWAYS see Real Ads!
   */
  fun isTestAdsForThisDevice(deviceId: String): Boolean {
    val state = _uiState.value
    val cfg = state.progress.adminConfig
    if (!cfg.testAdsEnabled) return false
    val normalizedDeviceId = deviceId.trim()
    val allowedIds =
      cfg.testAdsDeviceId
        .split(',', ';', '\n', ' ')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val matchesDevice =
      normalizedDeviceId.isNotEmpty() &&
        allowedIds.any { it.equals(normalizedDeviceId, ignoreCase = true) }
    val matchesVerifiedAdmin =
      currentUserEmailVerified &&
        state.signedInEmail?.equals(GameConstants.OWNER_ADMIN_EMAIL, ignoreCase = true) == true
    return matchesDevice || matchesVerifiedAdmin
  }

  fun resolveBannerAdId(deviceId: String): String =
    if (isTestAdsForThisDevice(deviceId)) GameConstants.TEST_BANNER_ID
    else _uiState.value.progress.adminConfig.bannerAdUnitId.ifBlank { GameConstants.DEFAULT_BANNER_ID }

  fun resolveInterstitialAdId(deviceId: String): String =
    if (isTestAdsForThisDevice(deviceId)) GameConstants.TEST_INTERSTITIAL_ID
    else _uiState.value.progress.adminConfig.interstitialAdUnitId.ifBlank { GameConstants.DEFAULT_INTERSTITIAL_ID }

  fun resolveRewardedAdId(deviceId: String): String =
    if (isTestAdsForThisDevice(deviceId)) GameConstants.TEST_REWARDED_ID
    else _uiState.value.progress.adminConfig.rewardedAdUnitId.ifBlank { GameConstants.DEFAULT_REWARDED_ID }

  fun logAdEvent(
    adType: String,
    status: String,
    errorCode: Int? = null,
    errorMessage: String = "",
    isTestAd: Boolean = false,
    deviceId: String = "",
  ) {
    val repo = cloudRepo ?: return
    if (_uiState.value.signedInUid == null) return
    val lvl = _uiState.value.progress.currentLevel
    val day = todayKey()
    viewModelScope.launch {
      runCatching { repo.logAdEvent(adType, status, lvl, day, errorCode, errorMessage, isTestAd, deviceId) }
    }
  }

  fun logScreenView(screenName: String) {
    val repo = cloudRepo ?: return
    if (_uiState.value.signedInUid == null) return
    val day = todayKey()
    viewModelScope.launch {
      runCatching { repo.logScreenView(screenName, day) }
    }
  }

  private fun saveProgress(transform: (SavedProgress) -> SavedProgress) {
    val updated = transform(_uiState.value.progress)
    _uiState.update { it.copy(progress = updated, pendingCloudSync = it.signedInUid != null) }
    if (isProgressLoaded) {
      viewModelScope.launch {
        runCatching {
          repository.saveProgress(updated)
          repository.setPendingCloudSync(true)
        }
      }
    }
    val repo = cloudRepo
    val uid = _uiState.value.signedInUid
    if (uid != null && repo != null) {
      cloudSyncPlayerJob?.cancel()
      cloudSyncPlayerJob =
        viewModelScope.launch {
          if (hasRestoredCloudSaveForUid != uid) {
            syncAndMergeCloudNow()
            return@launch
          }
          val day = todayKey()
          val pushRes = repo.saveFullPlayerProgress(updated)
          if (pushRes.isSuccess) {
            val nowMs = System.currentTimeMillis()
            runCatching { repository.setPendingCloudSync(false, nowMs) }
            runCatching {
              repo.upsertPlayerAnalytics(updated, day, BuildConfig.VERSION_NAME)
              repo.upsertLeaderboardEntry(updated, day)
            }
            _uiState.update { it.copy(pendingCloudSync = false, lastCloudSyncMs = nowMs) }
          } else {
            runCatching { repository.setPendingCloudSync(true) }
            _uiState.update { it.copy(pendingCloudSync = true) }
          }
        }
    }
  }

  fun showToast(message: String) {
    toastJob?.cancel()
    _uiState.update { it.copy(toastMessage = message) }
    toastJob =
      viewModelScope.launch {
        delay(1800)
        _uiState.update { it.copy(toastMessage = null) }
      }
  }

  fun refreshNetworkStatus(): NetworkStatus {
    val status = networkMonitor.refresh()
    _uiState.update { it.copy(networkStatus = status) }
    return status
  }

  fun navigateTo(screen: ScreenRoute) {
    pourJob?.cancel()
    pourJob = null
    _uiState.update {
      val exitingAdminTest = screen != ScreenRoute.GAME && it.isAdminTestMode
      val restoredLevel =
        if (exitingAdminTest) {
          val ret = adminReturnLevel
          adminReturnLevel = null
          ret ?: it.progress.unlockedLevel
        } else {
          it.progress.currentLevel
        }
      it.copy(
        progress = it.progress.copy(currentLevel = restoredLevel),
        screen = screen,
        isPouring = false,
        pourAnimation = null,
        selectedTubeIdx = null,
        showWinModal = false,
        showCoinModal = false,
        refillModalTool = null,
        showBonusModal = false,
        showBonusCongratsModal = false,
        showSpecialOfferModal = false,
        showLeaderboardModal = false,
        showInviteFriendModal = false,
        showSettingsModal = false,
        adPromptState = AdPromptState.NONE,
        tutorialTargetIdx = null,
        isAdminTestMode = if (screen == ScreenRoute.GAME) it.isAdminTestMode else false,
      )
    }
    when (screen) {
      ScreenRoute.HOME -> logScreenView("home")
      ScreenRoute.STORE -> logScreenView("store")
      ScreenRoute.LEVELS -> logScreenView("levels")
      ScreenRoute.GAME -> logScreenView("gameplay")
      ScreenRoute.SPLASH -> Unit
    }
  }

  fun toggleSound() {
    val next = !_uiState.value.progress.soundOn
    saveProgress { it.copy(soundOn = next) }
    if (next) soundEffects.playTap(true)
  }

  fun openGame(level: Int) {
    pourJob?.cancel()
    pourJob = null
    val clamped = level.coerceIn(1, GameConstants.TOTAL_LEVELS)
    adminReturnLevel = null
    historyStack.clear()
    val generatedTubes = LevelGenerator.generateLevelTubes(clamped)
    val highestUnlocked = maxOf(_uiState.value.progress.unlockedLevel, clamped)
    // Keep persisted unlockedLevel monotonic; only update in-memory currentLevel when replaying an earlier level
    _uiState.update {
      it.copy(
        progress = it.progress.copy(currentLevel = clamped, unlockedLevel = highestUnlocked),
        screen = ScreenRoute.GAME,
        tubes = generatedTubes,
        selectedTubeIdx = null,
        canUndo = false,
        isPouring = false,
        pourAnimation = null,
        showWinModal = false,
        doubleCoinsClaimedThisWin = false,
        isAdminTestMode = false,
      )
    }
    if (clamped >= highestUnlocked) {
      saveProgress { it.copy(currentLevel = clamped, unlockedLevel = highestUnlocked) }
    }
    logScreenView("gameplay")
    refreshTutorialGuide()
  }

  fun restartLevel() {
    pourJob?.cancel()
    pourJob = null
    soundEffects.playTap(_uiState.value.progress.soundOn)
    val state = _uiState.value
    if (state.isAdminTestMode) {
      openGameForAdminTest(state.progress.currentLevel)
    } else {
      openGame(state.progress.currentLevel)
    }
  }

  fun onTubeTapped(idx: Int) {
    val state = _uiState.value
    if (state.isPouring || idx !in state.tubes.indices) return
    val clickedTube = state.tubes[idx]

    if (clickedTube.locked) {
      _uiState.update { it.copy(selectedTubeIdx = null) }
      requestReward(
        type = RewardType.UNLOCK_GLASS,
        param = idx.toString(),
        title = "Unlock Extra Glass",
        description = "Watch a rewarded ad to unlock this extra glass for Level ${state.progress.currentLevel}.",
      )
      return
    }

    val currentSelected = state.selectedTubeIdx
    if (currentSelected == null) {
      if (clickedTube.layers.isEmpty() || LevelGenerator.isTubeCompleted(clickedTube)) return
      soundEffects.playTap(state.progress.soundOn)
      _uiState.update { it.copy(selectedTubeIdx = idx) }
      refreshTutorialGuide()
    } else if (currentSelected == idx) {
      soundEffects.playTap(state.progress.soundOn)
      _uiState.update { it.copy(selectedTubeIdx = null) }
      refreshTutorialGuide()
    } else {
      if (LevelGenerator.canPour(state.tubes[currentSelected], clickedTube)) {
        executePour(currentSelected, idx)
      } else {
        val nextSelected =
          if (clickedTube.layers.isNotEmpty() && !LevelGenerator.isTubeCompleted(clickedTube)) idx
          else null
        soundEffects.playTap(state.progress.soundOn)
        _uiState.update { it.copy(selectedTubeIdx = nextSelected) }
        refreshTutorialGuide()
      }
    }
  }

  private fun executePour(fromIdx: Int, toIdx: Int) {
    val state = _uiState.value
    if (fromIdx == toIdx || state.isPouring) return
    val currentTubes = state.tubes.toMutableList()
    val srcTube = currentTubes[fromIdx]
    val dstTube = currentTubes[toIdx]
    if (!LevelGenerator.canPour(srcTube, dstTube)) return

    historyStack.addLast(currentTubes.map { it.copy(layers = it.layers.toList()) })

    val movingColor = srcTube.layers.last()
    var countToMove = 0
    for (i in srcTube.layers.lastIndex downTo 0) {
      if (srcTube.layers[i] == movingColor && dstTube.layers.size + countToMove < GameConstants.CAPACITY) {
        countToMove++
      } else {
        break
      }
    }
    val liquidColor =
      GameConstants.LIQUID_COLORS[movingColor % GameConstants.LIQUID_COLORS.size]

    _uiState.update {
      it.copy(
        selectedTubeIdx = null,
        isPouring = true,
        tutorialTargetIdx = null,
        canUndo = historyStack.isNotEmpty(),
        pourAnimation =
          PourAnimationState(
            fromIdx = fromIdx,
            toIdx = toIdx,
            liquidColor = liquidColor,
            showStream = false,
          ),
      )
    }

    pourJob =
      viewModelScope.launch {
        try {
          delay(95)
          _uiState.update { it.copy(pourAnimation = it.pourAnimation?.copy(showStream = true)) }

          val workingTubes = currentTubes.toMutableList()
          for (step in 0 until countToMove) {
            val srcLayers = workingTubes[fromIdx].layers.toMutableList()
            val dstLayers = workingTubes[toIdx].layers.toMutableList()
            val dropped = srcLayers.removeAt(srcLayers.lastIndex)
            dstLayers.add(dropped)
            workingTubes[fromIdx] = workingTubes[fromIdx].copy(layers = srcLayers)
            workingTubes[toIdx] = workingTubes[toIdx].copy(layers = dstLayers)

            soundEffects.playWaterPour(_uiState.value.progress.soundOn, step)
            _uiState.update { it.copy(tubes = workingTubes.toList()) }
            delay(85)
          }

          _uiState.update { it.copy(pourAnimation = it.pourAnimation?.copy(showStream = false)) }
          delay(80)

          val completedDest = LevelGenerator.isTubeCompleted(workingTubes[toIdx])
          if (completedDest) {
            soundEffects.playTubeComplete(_uiState.value.progress.soundOn)
          }

          _uiState.update { it.copy(isPouring = false, pourAnimation = null) }

          if (LevelGenerator.isBoardSolved(workingTubes)) {
            onLevelCompleted()
          } else {
            refreshTutorialGuide()
          }
        } finally {
          _uiState.update { it.copy(isPouring = false, pourAnimation = null) }
        }
      }
  }

  private fun onLevelCompleted() {
    val state = _uiState.value
    if (state.isAdminTestMode) {
      // Admin preview/testing mode: NEVER grant coins, unlock levels, or trigger referral rewards.
      _uiState.update {
        it.copy(
          showWinModal = true,
          doubleCoinsClaimedThisWin = true,
          tutorialTargetIdx = null,
        )
      }
      showToast("Admin Test Complete — progress unchanged")
      return
    }
    val current = state.progress
    val lvl = current.currentLevel
    val rewardCoins = current.adminConfig.levelWinCoins
    val nextUnlocked =
      maxOf(current.unlockedLevel, (lvl + 1).coerceAtMost(GameConstants.TOTAL_LEVELS))

    saveProgress {
      val withCoins = awardEarnedCoins(it, rewardCoins)
      withCoins.copy(
        completedLevels = withCoins.completedLevels + lvl,
        skippedLevels = withCoins.skippedLevels - lvl,
        unlockedLevel = nextUnlocked,
        tutorialDone = withCoins.tutorialDone || lvl == 1,
      )
    }

    if (lvl == ReferralConstants.REQUIRED_LEVEL) {
      reportLevel5CompletedForReferral()
    }

    _uiState.update {
      it.copy(
        showWinModal = true,
        doubleCoinsClaimedThisWin = false,
        tutorialTargetIdx = null,
      )
    }
  }

  fun nextLevel() {
    val state = _uiState.value
    val currentLvl = state.progress.currentLevel
    _uiState.update { it.copy(showWinModal = false) }
    if (state.isAdminTestMode) {
      if (currentLvl >= GameConstants.TOTAL_LEVELS) {
        showToast("Admin Test reached Level 100")
        navigateTo(ScreenRoute.HOME)
      } else {
        openGameForAdminTest(currentLvl + 1)
      }
      return
    }
    if (currentLvl >= GameConstants.TOTAL_LEVELS) {
      showToast("All 100 Levels Completed!")
      navigateTo(ScreenRoute.LEVELS)
    } else {
      openGame(currentLvl + 1)
    }
  }

  fun handleUndo() {
    val state = _uiState.value
    if (state.isPouring) return
    if (historyStack.isEmpty()) {
      showToast("No moves to undo")
      return
    }
    if (state.progress.undos > 0) {
      val previous = historyStack.removeLast()
      soundEffects.playTap(state.progress.soundOn)
      saveProgress { it.copy(undos = it.undos - 1) }
      _uiState.update {
        it.copy(
          tubes = previous,
          selectedTubeIdx = null,
          canUndo = historyStack.isNotEmpty(),
        )
      }
      refreshTutorialGuide()
    } else {
      _uiState.update { it.copy(refillModalTool = "undo") }
    }
  }

  fun handleHint() {
    val state = _uiState.value
    if (!state.progress.adminConfig.hintsEnabled) {
      showToast("Hints are currently disabled by Admin")
      return
    }
    if (state.isPouring) return
    if (state.progress.hints > 0) {
      val move = LevelGenerator.findBestMove(state.tubes)
      if (move != null) {
        saveProgress { it.copy(hints = it.hints - 1) }
        executePour(move.first, move.second)
      } else {
        showToast("No valid move found — try +Glass or Restart")
      }
    } else {
      _uiState.update { it.copy(refillModalTool = "hint") }
    }
  }

  fun handleAddEmptyGlass() {
    val state = _uiState.value
    if (!state.progress.adminConfig.extraGlassEnabled) {
      showToast("+Glass is currently disabled by Admin")
      return
    }
    if (state.isPouring) return
    if (state.tubes.size >= GameConstants.MAX_TUBES) {
      showToast("Max glasses reached")
      return
    }
    if (state.progress.extraGlasses > 0) {
      saveProgress { it.copy(extraGlasses = it.extraGlasses - 1) }
      soundEffects.playTubeComplete(state.progress.soundOn)
      _uiState.update { it.copy(tubes = it.tubes + TubeState(emptyList(), locked = false)) }
      refreshTutorialGuide()
      showToast("Empty glass added!")
    } else {
      requestReward(
        type = RewardType.ADD_EMPTY_GLASS,
        title = "Add Empty Glass",
        description = "Watch a rewarded ad to add an extra empty glass to this board.",
      )
    }
  }

  fun buyToolBundleWithCoins() {
    val tool = _uiState.value.refillModalTool ?: return
    val progress = _uiState.value.progress
    if (progress.coins < GameConstants.TOOL_BUNDLE_PRICE) {
      showToast("Need ${GameConstants.TOOL_BUNDLE_PRICE} Coins!")
      return
    }
    saveProgress {
      it.copy(
        coins = it.coins - GameConstants.TOOL_BUNDLE_PRICE,
        undos = if (tool == "undo") it.undos + 3 else it.undos,
        hints = if (tool == "hint") it.hints + 3 else it.hints,
      )
    }
    soundEffects.playTubeComplete(progress.soundOn)
    _uiState.update { it.copy(refillModalTool = null) }
    showToast("+3 Tools purchased!")
  }

  fun openCoinModal() {
    _uiState.update { it.copy(showCoinModal = true) }
  }

  fun closeCoinModal() {
    _uiState.update { it.copy(showCoinModal = false) }
  }

  fun closeRefillModal() {
    _uiState.update { it.copy(refillModalTool = null) }
  }

  fun openDailyBonusModal() {
    _uiState.update { it.copy(showBonusModal = true) }
    logScreenView("daily_bonus")
  }

  fun closeDailyBonusModal() {
    _uiState.update { it.copy(showBonusModal = false) }
  }

  fun closeBonusCongratsModal() {
    _uiState.update { it.copy(showBonusCongratsModal = false) }
  }

  fun openSpecialOfferModal() {
    _uiState.update { it.copy(showSpecialOfferModal = true) }
    logScreenView("special_offer")
  }

  fun closeSpecialOfferModal() {
    _uiState.update { it.copy(showSpecialOfferModal = false) }
  }

  fun openLeaderboardFromOffer(): Boolean {
    val net = refreshNetworkStatus()
    if (net == NetworkStatus.OFFLINE) {
      _uiState.update {
        it.copy(
          showSpecialOfferModal = false,
          adPromptState = AdPromptState.NO_INTERNET,
          lastFailedReward = null,
        )
      }
      return false
    }
    val settled = settleExpiredTournamentIfNeeded(_uiState.value.progress)
    if (settled.second != null || settled.first != _uiState.value.progress) {
      saveProgress { settled.first }
      settled.second?.let { showToast(it) }
    }
    _uiState.update {
      it.copy(
        showSpecialOfferModal = false,
        showLeaderboardModal = true,
      )
    }
    logScreenView("leaderboard")
    return true
  }

  /**
   * Persistent repeating pattern for Special Offer -> Leaderboard:
   * Click 0 -> AD, Click 1 -> No Ad, Click 2 -> No Ad, Click 3 -> AD, Click 4 -> No Ad, ...
   */
  fun consumeLeaderboardOfferAdSlot(): Boolean {
    val currentCounter = _uiState.value.progress.leaderboardAdCounter.coerceAtLeast(0)
    val shouldShowAd = (currentCounter % 3) == 0
    saveProgress { it.copy(leaderboardAdCounter = currentCounter + 1) }
    return shouldShowAd
  }

  fun closeLeaderboardModal() {
    _uiState.update { it.copy(showLeaderboardModal = false) }
  }

  fun openInviteFriendFromOffer() {
    _uiState.update {
      it.copy(
        showSpecialOfferModal = false,
        showInviteFriendModal = true,
      )
    }
    val uid = _uiState.value.signedInUid
    if (uid != null) {
      ensureAndRegisterReferralCode(uid)
      startInviteHistoryListener()
    }
  }

  fun openInviteFriendFromProfile() {
    _uiState.update {
      it.copy(
        showSettingsModal = false,
        showInviteFriendModal = true,
      )
    }
    val uid = _uiState.value.signedInUid
    if (uid != null) {
      ensureAndRegisterReferralCode(uid)
      startInviteHistoryListener()
    }
  }

  /**
   * Persistent strictly alternating ad pattern for Special Offer -> Invite Friend:
   * Click 1 (counter=0) -> AD, Click 2 (counter=1) -> No Ad, Click 3 (counter=2) -> AD, ...
   */
  fun consumeInviteFriendAdSlot(): Boolean {
    val currentCounter = _uiState.value.progress.inviteFriendAdCounter.coerceAtLeast(0)
    val shouldShowAd = ReferralHelpers.shouldShowInviteFriendAd(currentCounter)
    saveProgress { it.copy(inviteFriendAdCounter = currentCounter + 1) }
    return shouldShowAd
  }

  fun closeInviteFriendModal() {
    _uiState.update { it.copy(showInviteFriendModal = false) }
  }

  fun openSettingsModal() {
    _uiState.update { it.copy(showSettingsModal = true) }
    logScreenView("settings")
  }

  fun closeSettingsModal() {
    _uiState.update { it.copy(showSettingsModal = false) }
  }

  fun updatePlayerProfile(
    name: String,
    avatar: PlayerAvatar,
    banner: PlayerBanner = _uiState.value.progress.playerBanner,
  ) {
    val cleaned = name.trim().ifBlank { _uiState.value.progress.playerName }
    saveProgress {
      it.copy(
        playerName = cleaned,
        playerAvatar = avatar,
        playerBanner = banner,
      )
    }
    soundEffects.playTap(_uiState.value.progress.soundOn)
    _uiState.update { it.copy(showSettingsModal = false) }
    showToast("Profile updated!")
  }

  fun isDailyBonusClaimedToday(): Boolean {
    return _uiState.value.progress.lastBonusClaimDayStr == todayKey()
  }

  fun claimDailyBonus() {
    val today = todayKey()
    val current = _uiState.value.progress
    if (!current.adminConfig.dailyBonusEnabled) {
      showToast("Daily Bonus is currently paused by Admin")
      return
    }
    if (current.lastBonusClaimDayStr == today) return

    val dayIdx = current.bonusDayIndex % 7
    val multiplier = current.adminConfig.dailyBonusMultiplier.coerceIn(1, 10)
    val baseDaily = current.adminConfig.dailyBonusCoins.coerceIn(1, 5000)
    val scaledDayAmt = ((GameConstants.DAILY_REWARDS[dayIdx] * baseDaily) / 10).coerceAtLeast(1)
    val baseAmt = scaledDayAmt * multiplier

    saveProgress {
      val withCoins = awardEarnedCoins(it, baseAmt)
      withCoins.copy(
        lastBonusClaimDayStr = today,
        lastClaimedDayIndex = dayIdx,
        bonusDayIndex = (dayIdx + 1) % 7,
      )
    }
    soundEffects.playTubeComplete(current.soundOn)
    _uiState.update {
      it.copy(
        showBonusModal = false,
        showBonusCongratsModal = true,
        lastBonusBaseAmt = baseAmt,
        bonusDoubleClaimed = false,
      )
    }
  }

  fun effectiveStorePrice(basePrice: Int): Int {
    val discount = _uiState.value.progress.adminConfig.storeDiscountPercent.coerceIn(0, 90)
    if (basePrice <= 0 || discount <= 0) return basePrice
    return ((basePrice * (100 - discount)) / 100.0).toInt().coerceAtLeast(1)
  }

  fun selectOrBuyGlass(design: GlassDesign) {
    val progress = _uiState.value.progress
    if (progress.activeShape == design) return
    val finalPrice = effectiveStorePrice(design.price)
    if (design.id in progress.unlockedShapes) {
      saveProgress { it.copy(activeShape = design) }
      soundEffects.playTap(progress.soundOn)
      showToast("${design.displayName} equipped")
    } else if (progress.coins >= finalPrice) {
      saveProgress {
        it.copy(
          coins = it.coins - finalPrice,
          unlockedShapes = it.unlockedShapes + design.id,
          activeShape = design,
        )
      }
      soundEffects.playTubeComplete(progress.soundOn)
      showToast("${design.displayName} unlocked!")
    } else {
      showToast("Need $finalPrice Coins!")
    }
  }

  fun selectOrBuyTheme(theme: BgTheme) {
    val progress = _uiState.value.progress
    if (progress.activeTheme == theme) return
    val finalPrice = effectiveStorePrice(theme.price)
    if (theme.id in progress.unlockedThemes) {
      saveProgress { it.copy(activeTheme = theme) }
      soundEffects.playTap(progress.soundOn)
      showToast("${theme.displayName} theme applied")
    } else if (progress.coins >= finalPrice) {
      saveProgress {
        it.copy(
          coins = it.coins - finalPrice,
          unlockedThemes = it.unlockedThemes + theme.id,
          activeTheme = theme,
        )
      }
      soundEffects.playTubeComplete(progress.soundOn)
      showToast("${theme.displayName} unlocked!")
    } else {
      showToast("Need $finalPrice Coins!")
    }
  }

  fun requestReward(
    type: RewardType,
    param: String? = null,
    title: String? = null,
    description: String? = null,
  ) {
    val admin = _uiState.value.progress.adminConfig
    if (type == RewardType.SKIP_LEVEL && !admin.skipLevelEnabled) {
      showToast("Skip Level is currently disabled by Admin")
      return
    }
    val winCoins = admin.levelWinCoins
    val doubleMult = admin.doubleCoinMultiplier.coerceIn(2, 10)
    val extraDoubleCoins = winCoins * (doubleMult - 1)
    val freeCoins = admin.freeCoinsBonus
    val specialCoins = admin.specialOfferCoins
    val (defaultTitle, defaultDesc) =
      when (type) {
        RewardType.FREE_25_COINS -> "Free Coins Bonus" to "Watch an ad to collect +$freeCoins Coins."
        RewardType.WATCH_AD_100_COINS -> "Watch Ad +$specialCoins Coins" to "Watch an ad to collect +$specialCoins Coins."
        RewardType.DOUBLE_COINS -> "${doubleMult}x Level Reward" to "Watch an ad to multiply your win reward (+$extraDoubleCoins extra coins)!"
        RewardType.UNLOCK_GLASS -> "Unlock Extra Glass" to "Watch an ad to unlock this sealed glass on the board."
        RewardType.ADD_EMPTY_GLASS -> "Add Empty Glass" to "Watch an ad to add a free empty glass."
        RewardType.REFILL_ONE_TOOL -> "Free Tool Refill" to "Watch an ad to get +1 ${param?.uppercase() ?: "TOOL"}."
        RewardType.DAILY_BONUS_2X -> "${doubleMult}x Daily Bonus" to "Watch an ad to multiply today's daily reward!"
        RewardType.SKIP_LEVEL -> "Skip Level" to "Watch an ad to unlock and skip to the next level."
      }
    val reward =
      PendingReward(
        type = type,
        param = param,
        title = title ?: defaultTitle,
        description = description ?: defaultDesc,
      )

    if (!admin.adsEnabled || !admin.rewardedEnabled) {
      _uiState.update { it.copy(pendingReward = reward) }
      completePendingReward()
      return
    }

    val net = refreshNetworkStatus()
    if (net == NetworkStatus.OFFLINE) {
      _uiState.update {
        it.copy(
          adPromptState = AdPromptState.NO_INTERNET,
          lastFailedReward = reward,
        )
      }
      return
    }

    _uiState.update {
      it.copy(
        pendingReward = reward,
        lastFailedReward = reward,
        adPromptState = AdPromptState.NONE,
      )
    }
  }

  fun markAdLoading() {
    _uiState.update { it.copy(adPromptState = AdPromptState.AD_LOADING) }
  }

  fun hideAdLoading() {
    _uiState.update {
      if (it.adPromptState == AdPromptState.AD_LOADING) it.copy(adPromptState = AdPromptState.NONE)
      else it
    }
  }

  fun markSlowInternetRetry(errorCode: Int? = null, errorMessage: String = "") {
    _uiState.update {
      it.copy(
        pendingReward = null,
        adPromptState = AdPromptState.SLOW_INTERNET_RETRY,
        lastAdErrorCode = errorCode,
        lastAdErrorMessage = errorMessage.take(200),
      )
    }
  }

  fun markNoInternetPrompt() {
    _uiState.update {
      it.copy(
        pendingReward = null,
        adPromptState = AdPromptState.NO_INTERNET,
        lastAdErrorCode = null,
        lastAdErrorMessage = "",
      )
    }
  }

  fun dismissAdPrompt() {
    _uiState.update {
      it.copy(
        adPromptState = AdPromptState.NONE,
        pendingReward = null,
        lastFailedReward = null,
        lastAdErrorCode = null,
        lastAdErrorMessage = "",
      )
    }
  }

  fun retryFailedReward() {
    val reward = _uiState.value.lastFailedReward
    _uiState.update { it.copy(adPromptState = AdPromptState.NONE) }
    if (reward != null) {
      requestReward(reward.type, reward.param, reward.title, reward.description)
    } else {
      openLeaderboardFromOffer()
    }
  }

  fun cancelPendingReward() {
    _uiState.update { it.copy(pendingReward = null, adPromptState = AdPromptState.NONE) }
  }

  fun completePendingReward() {
    val reward = _uiState.value.pendingReward ?: return
    _uiState.update {
      it.copy(
        pendingReward = null,
        lastFailedReward = null,
        adPromptState = AdPromptState.NONE,
      )
    }
    val state = _uiState.value
    val winCoins = state.progress.adminConfig.levelWinCoins
    val freeCoins = state.progress.adminConfig.freeCoinsBonus
    val specialCoins = state.progress.adminConfig.specialOfferCoins

    when (reward.type) {
      RewardType.FREE_25_COINS -> {
        saveProgress { awardEarnedCoins(it, freeCoins) }
        soundEffects.playTubeComplete(state.progress.soundOn)
        showToast("+$freeCoins Coins added!")
      }
      RewardType.WATCH_AD_100_COINS -> {
        saveProgress { awardEarnedCoins(it, specialCoins) }
        soundEffects.playTubeComplete(state.progress.soundOn)
        showToast("+$specialCoins Coins added!")
      }
      RewardType.DOUBLE_COINS -> {
        if (state.isAdminTestMode) {
          showToast("Admin Test Mode — rewards disabled")
          return
        }
        if (!state.doubleCoinsClaimedThisWin) {
          val mult = state.progress.adminConfig.doubleCoinMultiplier.coerceIn(2, 10)
          val extra = winCoins * (mult - 1)
          saveProgress { awardEarnedCoins(it, extra) }
          soundEffects.playTubeComplete(state.progress.soundOn)
          _uiState.update { it.copy(doubleCoinsClaimedThisWin = true) }
          showToast("${mult}x Coins claimed (+${winCoins * mult} total)!")
        }
      }
      RewardType.UNLOCK_GLASS -> {
        val idx = reward.param?.toIntOrNull()
        if (idx != null && idx in state.tubes.indices) {
          val updated =
            state.tubes.mapIndexed { i, t -> if (i == idx) t.copy(locked = false) else t }
          soundEffects.playTubeComplete(state.progress.soundOn)
          _uiState.update { it.copy(tubes = updated) }
          showToast("Glass unlocked!")
        }
      }
      RewardType.ADD_EMPTY_GLASS -> {
        if (state.tubes.size < GameConstants.MAX_TUBES) {
          soundEffects.playTubeComplete(state.progress.soundOn)
          _uiState.update { it.copy(tubes = it.tubes + TubeState(emptyList(), locked = false)) }
          refreshTutorialGuide()
          showToast("Empty glass added!")
        } else {
          showToast("Maximum glasses reached!")
        }
      }
      RewardType.REFILL_ONE_TOOL -> {
        saveProgress {
          it.copy(
            undos = if (reward.param == "undo") it.undos + 1 else it.undos,
            hints = if (reward.param == "hint") it.hints + 1 else it.hints,
          )
        }
        soundEffects.playTubeComplete(state.progress.soundOn)
        _uiState.update { it.copy(refillModalTool = null) }
        showToast("+1 Tool added!")
      }
      RewardType.DAILY_BONUS_2X -> {
        if (!state.bonusDoubleClaimed) {
          val mult = state.progress.adminConfig.doubleCoinMultiplier.coerceIn(2, 10)
          val extra = state.lastBonusBaseAmt * (mult - 1)
          saveProgress { awardEarnedCoins(it, extra) }
          soundEffects.playTubeComplete(state.progress.soundOn)
          _uiState.update { it.copy(bonusDoubleClaimed = true) }
          showToast("${mult}x Bonus (+${state.lastBonusBaseAmt * mult} coins total)!")
        }
      }
      RewardType.SKIP_LEVEL -> {
        val skippedLvl = state.progress.currentLevel
        val nextLvl = (skippedLvl + 1).coerceAtMost(GameConstants.TOTAL_LEVELS)
        if (state.isAdminTestMode) {
          showToast("Admin Test skipped to Level $nextLvl")
          openGameForAdminTest(nextLvl)
          return
        }
        val nextUnlocked =
          maxOf(state.progress.unlockedLevel, (skippedLvl + 1).coerceAtMost(GameConstants.TOTAL_LEVELS))

        saveProgress {
          it.copy(
            skippedLevels =
              if (skippedLvl !in it.completedLevels) it.skippedLevels + skippedLvl
              else it.skippedLevels,
            unlockedLevel = nextUnlocked,
            currentLevel = maxOf(it.currentLevel, nextUnlocked),
          )
        }
        showToast("Skipped to Level $nextLvl")
        openGame(nextLvl)
      }
    }
  }

  private fun refreshTutorialGuide() {
    val state = _uiState.value
    if (state.progress.currentLevel != 1 || state.isPouring) {
      _uiState.update { it.copy(tutorialTargetIdx = null) }
      return
    }
    val bestMove = LevelGenerator.findBestMove(state.tubes)
    if (bestMove == null) {
      _uiState.update { it.copy(tutorialTargetIdx = null) }
      return
    }
    val selected = state.selectedTubeIdx
    val targetIdx =
      if (selected != null) {
        val srcTube = state.tubes[selected]
        val isMonochrome = srcTube.layers.all { it == srcTube.layers.firstOrNull() }
        val nonEmptyMatch =
          state.tubes.indices.firstOrNull { j ->
            j != selected &&
              state.tubes[j].layers.isNotEmpty() &&
              LevelGenerator.canPour(srcTube, state.tubes[j])
          }
        val emptyMatch =
          if (!isMonochrome) {
            state.tubes.indices.firstOrNull { j ->
              j != selected &&
                state.tubes[j].layers.isEmpty() &&
                LevelGenerator.canPour(srcTube, state.tubes[j])
            }
          } else null
        nonEmptyMatch ?: emptyMatch ?: bestMove.first
      } else {
        bestMove.first
      }
    _uiState.update { it.copy(tutorialTargetIdx = targetIdx) }
  }

  private fun todayKey(): String {
    val cal = Calendar.getInstance()
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
  }

  private fun isTournamentLiveNow(): Boolean = true

  private fun currentTournamentRank(progress: SavedProgress): Int {
    val cloud = _uiState.value.cloudLeaderboardPlayers
    if (cloud.isEmpty()) return 1
    val merged = cloud.toMutableList()
    if (progress.dailyCoinsEarned > 0 && merged.none { it.isCurrentUser }) {
      merged.add(
        CloudLeaderboardPlayer(
          userId = "local_self",
          playerName = progress.playerName.ifBlank { "Player" },
          avatar = progress.playerAvatar,
          currentLevel = progress.unlockedLevel,
          dailyCoinsEarned = progress.dailyCoinsEarned,
          isCurrentUser = true,
        )
      )
    }
    val sorted = merged.filter { it.dailyCoinsEarned > 0 }.sortedByDescending { it.dailyCoinsEarned }
    val idx = sorted.indexOfFirst { it.isCurrentUser }
    return if (idx >= 0) idx + 1 else 1
  }

  private fun calculatePrizeForRank(rank: Int, pool: Int): Int {
    val basePrize = GameConstants.prizeForRank(rank)
    if (basePrize <= 0) return 0
    val safePool = pool.coerceAtLeast(100)
    return ((basePrize.toLong() * safePool.toLong()) / GameConstants.TOURNAMENT_PRIZE_POOL.toLong())
      .toInt()
      .coerceAtLeast(1)
  }

  private fun awardEarnedCoins(progress: SavedProgress, amount: Int): SavedProgress {
    val activeDay = todayKey()
    val settled = settleExpiredTournamentIfNeeded(progress).first
    val base = if (settled.dailyTournamentDayKey == activeDay) settled.dailyCoinsEarned else 0
    return settled.copy(
      coins = settled.coins + amount,
      dailyTournamentDayKey = activeDay,
      dailyCoinsEarned = base + amount,
    )
  }

  private fun settleExpiredTournamentIfNeeded(progress: SavedProgress): Pair<SavedProgress, String?> {
    val today = todayKey()
    val prevDay = progress.dailyTournamentDayKey

    // First-time init: start today's 12:00 AM -> 12:00 AM cycle immediately
    if (prevDay.isBlank()) {
      return progress.copy(dailyTournamentDayKey = today) to null
    }
    // Still inside the same midnight-to-midnight day
    if (prevDay == today) {
      return progress to null
    }
    // Crossed 12:00 AM midnight! Automatically award winners and restart leaderboard for today.
    if (progress.dailyCoinsEarned > 0 && progress.lastClaimedTournamentDayKey != prevDay) {
      val rank = currentTournamentRank(progress)
      val prize = calculatePrizeForRank(rank, progress.adminConfig.tournamentPrizePool)
      val winnerName = progress.playerName.ifBlank { "Player" }
      if (prize > 0) {
        val updated =
          progress.copy(
            coins = progress.coins + prize,
            dailyTournamentDayKey = today,
            dailyCoinsEarned = 0,
            lastClaimedTournamentDayKey = prevDay,
            lastWinnerName = winnerName,
            lastWinnerCoins = progress.dailyCoinsEarned,
            lastWinnerPrize = prize,
          )
        return updated to "Midnight Winner #$rank! +$prize Coins added!"
      }
    }
    val reset =
      progress.copy(
        dailyTournamentDayKey = today,
        dailyCoinsEarned = 0,
      )
    return reset to null
  }
}
