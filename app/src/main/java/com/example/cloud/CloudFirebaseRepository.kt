package com.example.cloud

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.R
import com.example.game.AdminConfig
import com.example.game.CloudLeaderboardPlayer
import com.example.game.GameConstants
import com.example.game.InstallTrackerHelpers
import com.example.game.PlayerAvatar
import com.example.game.ReferralConstants
import com.example.game.ReferralHelpers
import com.example.game.ReferralHistoryItem
import com.example.game.SavedProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val currentUser: FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()
  val providerInfoList =
    currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

  val authInfoJson =
    JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

  val errorInfoJson =
    JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

class CloudFirebaseRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val appContext: Context? = null,
) {
  constructor(context: Context) : this(
    db = FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    auth = Firebase.auth,
    appContext = context.applicationContext,
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  /**
   * Reads primary live Admin Controls from `adminControls/global` without requiring player login.
   * Falls back to `app_config/global` only if `adminControls/global` has not been created yet.
   */
  fun observeAppConfig(): Flow<AdminConfig?> = flow {
    val docRef = db.collection("adminControls").document("global")
    val path = docRef.path
    emitAll(
      docRef
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot
              .toObject(
                CloudAdminControlsDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              ?.toDomain()
          } else {
            runCatching {
              val legacy = db.collection("app_config").document("global").get().await()
              if (legacy.exists()) {
                legacy
                  .toObject(
                    CloudAppConfigDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                  )
                  ?.toDomain()
              } else null
            }.getOrNull()
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun fetchAppConfigFromServer(): AdminConfig? {
    val docRef = db.collection("adminControls").document("global")
    return try {
      val snapshot =
        runCatching { docRef.get(Source.SERVER).await() }
          .getOrElse { docRef.get().await() }
      if (snapshot.exists()) {
        snapshot
          .toObject(
            CloudAdminControlsDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
          ?.toDomain()
      } else {
        val legacyRef = db.collection("app_config").document("global")
        val legacy =
          runCatching { legacyRef.get(Source.SERVER).await() }
            .getOrElse { legacyRef.get().await() }
        if (legacy.exists()) {
          legacy
            .toObject(
              CloudAppConfigDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            ?.toDomain()
        } else {
          null
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      null
    }
  }

  /**
   * Watches `app_broadcasts/latest` ONLY to clear/cancel deleted or inactive notifications
   * from the phone notification tray. Never shows an in-app popup or re-posts old alerts.
   */
  fun observeLatestBroadcast(): Flow<CloudBroadcastDoc?> = flow {
    val docRef = db.collection("app_broadcasts").document("latest")
    emitAll(
      docRef
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              CloudBroadcastDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  /**
   * Streams all active notifications from `notifications` (where `active == true`)
   * in real time for both signed-in and signed-out players.
   * When Admin deletes a notification, it immediately disappears from this stream.
   */
  fun observeActiveNotifications(): Flow<List<CloudNotificationDoc>> = flow {
    val query = db.collection("notifications").whereEqualTo("active", true)
    val path = "notifications"
    emitAll(
      query
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { docSnap ->
            val raw =
              runCatching {
                docSnap.toObject(
                  CloudNotificationDoc::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
              }.getOrNull() ?: return@mapNotNull null
            if (raw.id.isBlank()) raw.copy(id = docSnap.id) else raw
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  /**
   * Registers this device's real FCM push token in `fcm_tokens/{sha256(token)}`
   * so Admin Panel can see registered devices and send targeted/broadcast pushes.
   */
  suspend fun registerFcmToken(token: String, appVersion: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val cleanToken = token.trim()
    if (cleanToken.length < 20 || cleanToken.length > 500) return Result.success(Unit)
    val docId = NotificationDeliveryGuard.tokenDocId(cleanToken)
    val docRef = db.collection("fcm_tokens").document(docId)
    return try {
      val cleanVersion = appVersion.trim().ifBlank { "1.0.5" }.take(24)
      val payload =
        mapOf(
          "userId" to uid,
          "token" to cleanToken,
          "platform" to "android",
          "topic" to LumiSortMessagingService.FCM_TOPIC_ALL,
          "enabled" to true,
          "appVersion" to cleanVersion,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  /**
   * Admin-only live level selector listener (`admin_private/level_override`).
   * Firestore security rules strictly deny reads for all non-admin accounts.
   */
  fun observeAdminLevelOverride(): Flow<CloudAdminLevelOverrideDoc?> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val docRef = db.collection("admin_private").document("level_override")
    emitAll(
      docRef
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              CloudAdminLevelOverrideDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  fun observeSelfPlayerDoc(): Flow<CloudPlayerAnalyticsDoc?> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val docRef = db.collection("players").document(uid)
    emitAll(
      docRef
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              CloudPlayerAnalyticsDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else null
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  fun observeLeaderboard(todayKey: String): Flow<List<CloudLeaderboardPlayer>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val query =
      db.collection("leaderboard_entries").whereEqualTo("dayKey", todayKey).limit(100)
    val path = "leaderboard_entries"
    emitAll(
      query
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              CloudLeaderboardEntryDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .filter { it.dailyCoinsEarned > 0L }
            .sortedByDescending { it.dailyCoinsEarned }
            .take(GameConstants.LEADERBOARD_MAX_PLAYERS)
            .map { doc ->
              CloudLeaderboardPlayer(
                userId = doc.userId,
                playerName = doc.playerName.ifBlank { "Player" },
                avatar = PlayerAvatar.fromId(doc.avatarId),
                currentLevel = doc.currentLevel.toInt().coerceIn(1, GameConstants.TOTAL_LEVELS),
                dailyCoinsEarned = doc.dailyCoinsEarned.toInt().coerceAtLeast(0),
                isCurrentUser = doc.userId == uid,
              )
            }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  private fun detectCity(timeZoneId: String, countryName: String): String {
    if (timeZoneId.equals("Asia/Calcutta", ignoreCase = true) ||
        timeZoneId.equals("Asia/Kolkata", ignoreCase = true)) {
      return "Kolkata"
    }
    val rawCity = timeZoneId.substringAfterLast('/', "").replace('_', ' ').trim()
    return when {
      rawCity.isNotBlank() && !rawCity.equals("UTC", ignoreCase = true) && !rawCity.equals("GMT", ignoreCase = true) ->
        rawCity.take(64)
      countryName.isNotBlank() -> countryName.take(64)
      else -> "Unknown"
    }
  }

  private fun detectInstallSource(): String {
    val ctx = appContext ?: return "Unknown"
    val installer =
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
        } else {
          @Suppress("DEPRECATION")
          ctx.packageManager.getInstallerPackageName(ctx.packageName)
        }
      }.getOrNull().orEmpty()

    return when (installer) {
      "com.android.vending" -> "Play Store"
      "com.google.android.packageinstaller",
      "com.google.android.gms" -> "Google"
      else -> "Unknown"
    }
  }

  suspend fun upsertPlayerAnalytics(
    progress: SavedProgress,
    dayKey: String,
    appVersion: String,
    online: Boolean = true,
    isNewSession: Boolean = false,
  ): Result<Unit> {
    val uidFallback = auth.currentUser?.uid ?: "unauthenticated"
    var path = "players/$uidFallback"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("players").document(uid)
      path = docRef.path
      val locale = Locale.getDefault()
      val rawCountryCode = locale.country.trim().uppercase(Locale.US)
      val countryCode = if (rawCountryCode.length in 2..8) rawCountryCode else "ZZ"
      val countryName = locale.displayCountry.trim().ifBlank { "Global" }.take(80)
      val timeZoneRegion = TimeZone.getDefault().id.trim().ifBlank { "UTC" }.take(64)
      val city = detectCity(timeZoneRegion, countryName)
      val installSource = detectInstallSource()
      val cleanVersion = appVersion.trim().ifBlank { "1.0" }.take(24)
      val cleanDay = dayKey.trim().ifBlank { "2026-12-18" }.take(20)
      val cleanName = progress.playerName.trim().ifBlank { "Player" }.take(40)
      val cleanLevel = progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS)
      val cleanUnlocked = progress.unlockedLevel.coerceIn(1, GameConstants.TOTAL_LEVELS)
      val cleanCoins = progress.coins.coerceIn(0, 10_000_000)

      val existingSnap = docRef.get().await()
      if (!existingSnap.exists()) {
        val createPayload =
          mapOf(
            "userId" to uid,
            "playerName" to cleanName,
            "level" to cleanLevel,
            "unlockedLevel" to cleanUnlocked,
            "coins" to cleanCoins,
            "online" to online,
            "lastActive" to FieldValue.serverTimestamp(),
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "city" to city,
            "countryCode" to countryCode,
            "countryName" to countryName,
            "timeZoneRegion" to timeZoneRegion,
            "installSource" to installSource,
            "appVersion" to cleanVersion,
            "activeDayKey" to cleanDay,
            "firstActiveDayKey" to cleanDay,
            "sessionsCount" to 1,
            "cameBack" to false,
            "banned" to false,
            "adminCoinBalance" to cleanCoins,
            "adminCoinSyncId" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(createPayload).await()
      } else {
        val prevSessions = (existingSnap.getLong("sessionsCount") ?: 1L).toInt().coerceAtLeast(1)
        val firstDay = existingSnap.getString("firstActiveDayKey").orEmpty().ifBlank { cleanDay }
        val nextSessions = if (isNewSession) (prevSessions + 1).coerceAtMost(1_000_000) else prevSessions
        val cameBack = nextSessions >= 2 || firstDay != cleanDay
        val existingCoinSyncId = (existingSnap.getLong("adminCoinSyncId") ?: 0L).toInt()
        val existingAdminBalance = (existingSnap.getLong("adminCoinBalance") ?: cleanCoins.toLong()).toInt()
        val existingBanned = existingSnap.getBoolean("banned") ?: false

        val updatePayload =
          mutableMapOf<String, Any>(
            "playerName" to cleanName,
            "level" to cleanLevel,
            "unlockedLevel" to cleanUnlocked,
            "coins" to cleanCoins,
            "online" to online,
            "lastActive" to FieldValue.serverTimestamp(),
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "city" to city,
            "countryCode" to countryCode,
            "countryName" to countryName,
            "timeZoneRegion" to timeZoneRegion,
            "installSource" to installSource,
            "appVersion" to cleanVersion,
            "activeDayKey" to cleanDay,
            "firstActiveDayKey" to firstDay,
            "sessionsCount" to nextSessions,
            "cameBack" to cameBack,
            "banned" to existingBanned,
            "adminCoinBalance" to existingAdminBalance,
            "adminCoinSyncId" to existingCoinSyncId,
          )
        docRef.update(updatePayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateOnlineState(online: Boolean): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val docRef = db.collection("players").document(uid)
    return try {
      val snap = docRef.get().await()
      if (snap.exists() && snap.getString("firstActiveDayKey") != null) {
        docRef
          .update(
            mapOf(
              "online" to online,
              "lastActive" to FieldValue.serverTimestamp(),
              "lastSeenAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun upsertLeaderboardEntry(progress: SavedProgress, dayKey: String): Result<Unit> {
    val uidFallback = auth.currentUser?.uid ?: "unauthenticated"
    var path = "leaderboard_entries/$uidFallback"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("leaderboard_entries").document(uid)
      path = docRef.path
      val cleanName = progress.playerName.trim().ifBlank { "Player" }.take(32)
      val cleanDay = dayKey.trim().ifBlank { "2026-12-18" }.take(20)
      val exists = docRef.get().await().exists()
      if (!exists) {
        val createPayload =
          mapOf(
            "userId" to uid,
            "playerName" to cleanName,
            "avatarId" to progress.playerAvatar.id,
            "currentLevel" to progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
            "dailyCoinsEarned" to progress.dailyCoinsEarned.coerceIn(0, 1_000_000),
            "dayKey" to cleanDay,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(createPayload).await()
      } else {
        val updatePayload =
          mapOf(
            "playerName" to cleanName,
            "avatarId" to progress.playerAvatar.id,
            "currentLevel" to progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
            "dailyCoinsEarned" to progress.dailyCoinsEarned.coerceIn(0, 1_000_000),
            "dayKey" to cleanDay,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updatePayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun fetchFullPlayerProgress(): Result<CloudPlayerSaveDoc?> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docRef = db.collection("player_saves").document(uid)
    return try {
      val snapshot = docRef.get(Source.SERVER).await()
      val doc =
        if (snapshot.exists()) {
          snapshot.toObject(
            CloudPlayerSaveDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        } else null
      Result.success(doc)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveFullPlayerProgress(progress: SavedProgress): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docRef = db.collection("player_saves").document(uid)
    return try {
      val cleanName = progress.playerName.trim().ifBlank { "Player" }.take(40)
      val payload =
        mapOf(
          "userId" to uid,
          "playerName" to cleanName,
          "playerAvatar" to progress.playerAvatar.id,
          "playerBanner" to progress.playerBanner.id.take(40),
          "coins" to progress.coins.coerceIn(0, 10_000_000),
          "currentLevel" to progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
          "unlockedLevel" to progress.unlockedLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
          "completedLevels" to progress.completedLevels.sorted().take(GameConstants.TOTAL_LEVELS),
          "skippedLevels" to progress.skippedLevels.sorted().take(GameConstants.TOTAL_LEVELS),
          "unlockedShapes" to progress.unlockedShapes.sorted().take(20),
          "activeShape" to progress.activeShape.id.take(40),
          "unlockedThemes" to progress.unlockedThemes.sorted().take(20),
          "activeTheme" to progress.activeTheme.id.take(40),
          "undos" to progress.undos.coerceIn(0, 100_000),
          "hints" to progress.hints.coerceIn(0, 100_000),
          "extraGlasses" to progress.extraGlasses.coerceIn(0, 100_000),
          "soundOn" to progress.soundOn,
          "tutorialDone" to progress.tutorialDone,
          "bonusDayIndex" to progress.bonusDayIndex.coerceIn(0, 6),
          "lastBonusClaimDayStr" to progress.lastBonusClaimDayStr.take(20),
          "lastClaimedDayIndex" to progress.lastClaimedDayIndex.coerceIn(-1, 6),
          "dailyTournamentDayKey" to progress.dailyTournamentDayKey.take(20),
          "dailyCoinsEarned" to progress.dailyCoinsEarned.coerceIn(0, 1_000_000),
          "lastClaimedTournamentDayKey" to progress.lastClaimedTournamentDayKey.take(20),
          "lastWinnerName" to progress.lastWinnerName.take(40),
          "lastWinnerCoins" to progress.lastWinnerCoins.coerceIn(0, 1_000_000),
          "lastWinnerPrize" to progress.lastWinnerPrize.coerceIn(0, 1_000_000),
          "leaderboardAdCounter" to progress.leaderboardAdCounter.coerceIn(0, 10_000_000),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  /**
   * Logs real ad telemetry events for the Admin Panel's live counters & rolling 7-day report.
   * Only writes when authenticated so Firestore security rules remain strictly closed.
   */
  suspend fun logAdEvent(
    adType: String,
    status: String,
    level: Int,
    dayKey: String,
    errorCode: Int? = null,
    errorMessage: String = "",
    isTestAd: Boolean = false,
    deviceId: String = "",
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val safeType = adType.lowercase(Locale.US)
    val safeStatus = status.lowercase(Locale.US)
    if (safeType !in setOf("banner", "interstitial", "rewarded")) return Result.success(Unit)
    if (safeStatus !in setOf("request", "loaded", "failed", "watched")) return Result.success(Unit)
    val safeLevel = level.coerceIn(1, GameConstants.TOTAL_LEVELS)
    val safeDay = dayKey.trim().take(20)
    if (safeDay.length < 8) return Result.success(Unit)

    return try {
      val eventDoc =
        mutableMapOf<String, Any>(
          "userId" to uid,
          "adType" to safeType,
          "status" to safeStatus,
          "level" to safeLevel,
          "dayKey" to safeDay,
          "isTestAd" to isTestAd,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      if (errorCode != null) {
        eventDoc["errorCode"] = errorCode
      }
      val cleanMsg = errorMessage.trim().take(200)
      if (cleanMsg.isNotEmpty()) {
        eventDoc["errorMessage"] = cleanMsg
      }
      val cleanDeviceId = deviceId.trim().take(120)
      if (cleanDeviceId.isNotEmpty()) {
        eventDoc["deviceId"] = cleanDeviceId
      }
      db.collection("ad_events").add(eventDoc).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("AdTelemetry", "Skipped ad_event ($safeType/$safeStatus): ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Logs screen/modal open events for the Admin Panel's live Most Viewed Report.
   * Only writes when authenticated so Firestore security rules remain strictly closed.
   */
  suspend fun logScreenView(
    screenName: String,
    dayKey: String,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val safeScreen = screenName.lowercase(Locale.US).trim()
    val allowed =
      setOf(
        "home",
        "store",
        "leaderboard",
        "gameplay",
        "levels",
        "daily_bonus",
        "special_offer",
        "settings",
      )
    if (safeScreen !in allowed) return Result.success(Unit)
    val safeDay = dayKey.trim().take(20)
    if (safeDay.length < 8) return Result.success(Unit)

    return try {
      val eventDoc =
        mapOf(
          "userId" to uid,
          "screenName" to safeScreen,
          "dayKey" to safeDay,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.collection("screen_events").add(eventDoc).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("ScreenTelemetry", "Skipped screen_event ($safeScreen): ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Records a unique first-time app install keyed strictly by the 64-hex SHA-256 deviceHash.
   * Reopening or reinstalling the app on the same device will NEVER double-count because
   * Firestore rules deny updates and reject create when the deviceHash document already exists.
   */
  suspend fun recordFirstAppInstall(
    deviceHash: String,
    source: String,
    appVersion: String,
    isDeveloperDevice: Boolean,
    referralCode: String? = null,
    userId: String? = null,
  ): Result<Boolean> {
    val cleanHash = deviceHash.trim().lowercase(Locale.US)
    if (!Regex("^[a-f0-9]{64}$").matches(cleanHash)) {
      return Result.failure(IllegalArgumentException("Invalid device hash"))
    }
    val safeSource = InstallTrackerHelpers.normalizeSource(source)
    val safeVersion = appVersion.trim().ifBlank { "1.0.0" }.take(24)
    val data =
      mutableMapOf<String, Any>(
        "deviceHash" to cleanHash,
        "dayKey" to InstallTrackerHelpers.dayKeyUtc(System.currentTimeMillis()),
        "source" to safeSource,
        "appVersion" to safeVersion,
        "isDeveloperDevice" to isDeveloperDevice,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    val cleanRef = referralCode?.let { ReferralHelpers.normalizeCode(it) }
    if (!cleanRef.isNullOrEmpty()) {
      data["referralCode"] = cleanRef
    }
    val cleanUid = userId?.trim().orEmpty().take(128)
    if (cleanUid.isNotEmpty()) {
      data["userId"] = cleanUid
    }
    return try {
      db.collection("app_installs").document(cleanHash).set(data).await()
      Result.success(true)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
          e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        // Already recorded on server (update is denied by rules); treat as deduplicated success
        Result.success(false)
      } else {
        Log.w("InstallTrack", "Failed to record first install: ${e.message}")
        Result.failure(e)
      }
    } catch (e: Exception) {
      Log.w("InstallTrack", "Failed to record first install: ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Registers the current signed-in player's unique referral code in `referral_codes/{code}`
   * so invited friends can resolve the inviter UID without listing other users.
   */
  suspend fun registerReferralCode(code: String, playerName: String): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val normalized = ReferralHelpers.normalizeCode(code)
      ?: return Result.failure(IllegalArgumentException("Invalid referral code"))
    val safeName = playerName.trim().ifBlank { ReferralHelpers.fallbackFriendName(uid) }.take(40)
    val docRef = db.collection("referral_codes").document(normalized)
    return try {
      val existing = docRef.get(Source.SERVER).await()
      if (!existing.exists()) {
        docRef
          .set(
            mapOf(
              "code" to normalized,
              "ownerUid" to uid,
              "ownerName" to safeName,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        Result.success(normalized)
      } else {
        val ownerUid = existing.getString("ownerUid").orEmpty()
        if (ownerUid == uid) {
          Result.success(normalized)
        } else {
          // Rare hash collision: append UID tail to keep code unique
          val fallbackCode = ReferralHelpers.normalizeCode("${normalized.take(6)}${uid.take(2).uppercase(Locale.US)}")
            ?: normalized
          val altRef = db.collection("referral_codes").document(fallbackCode)
          val altExisting = altRef.get(Source.SERVER).await()
          if (!altExisting.exists()) {
            altRef
              .set(
                mapOf(
                  "code" to fallbackCode,
                  "ownerUid" to uid,
                  "ownerName" to safeName,
                  "createdAt" to FieldValue.serverTimestamp(),
                )
              )
              .await()
          }
          Result.success(fallbackCode)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("Referral", "Failed to register referral code: ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Atomically applies a friend's referral code for the signed-in invitee.
   * Blocks self-referral, duplicate referral for the same account, and duplicate device hash.
   */
  suspend fun applyReferralCode(
    rawInput: String,
    inviteeName: String,
    deviceHash: String,
  ): Result<String> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Please sign in with Google first"))
    val code = ReferralHelpers.extractReferralCodeFromInput(rawInput)
      ?: return Result.failure(IllegalArgumentException("Enter a valid invite code or link"))
    val cleanDeviceHash = deviceHash.trim().lowercase(Locale.US)
    if (cleanDeviceHash.length != 64) {
      return Result.failure(IllegalStateException("Device identifier unavailable"))
    }
    return try {
      val codeSnap = db.collection("referral_codes").document(code).get(Source.SERVER).await()
      if (!codeSnap.exists()) {
        return Result.failure(IllegalArgumentException("Invite code not found"))
      }
      val inviterUid = codeSnap.getString("ownerUid").orEmpty()
      val inviterName = codeSnap.getString("ownerName").orEmpty().trim().take(40)
      val referralRef = db.collection("referrals").document(uid)
      val deviceRef = db.collection("referral_devices").document(cleanDeviceHash)
      val existingReferral = referralRef.get(Source.SERVER).await()
      val existingDevice = deviceRef.get(Source.SERVER).await()

      if (inviterUid == uid) {
        return Result.failure(IllegalArgumentException("You cannot use your own invite code"))
      }
      if (!ReferralHelpers.canApplyReferral(
          inviterUid = inviterUid,
          inviteeUid = uid,
          alreadyReferred = existingReferral.exists(),
          deviceAlreadyUsed = existingDevice.exists(),
        )
      ) {
        return Result.failure(IllegalStateException("An invite reward was already applied on this account or device"))
      }

      val safeName = inviteeName.trim().ifBlank { ReferralHelpers.fallbackFriendName(uid) }.take(40)
      val inviteeEmail = auth.currentUser?.email?.trim().orEmpty().take(120)
      val referralDoc =
        mutableMapOf<String, Any>(
          "inviteeUid" to uid,
          "inviteeName" to safeName,
          "inviterUid" to inviterUid,
          "referralCode" to code,
          "deviceHash" to cleanDeviceHash,
          "dayKey" to InstallTrackerHelpers.dayKeyUtc(System.currentTimeMillis()),
          "status" to "joined",
          "level5Completed" to false,
          "rewardClaimed" to false,
          "rewardPoints" to ReferralConstants.REWARD_POINTS,
          "joinedAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (inviterName.isNotEmpty()) {
        referralDoc["inviterName"] = inviterName
      }
      if (inviteeEmail.isNotEmpty()) {
        referralDoc["inviteeEmail"] = inviteeEmail
      }
      val batch = db.batch()
      batch.set(
        deviceRef,
        mapOf(
          "deviceHash" to cleanDeviceHash,
          "inviteeUid" to uid,
          "inviterUid" to inviterUid,
          "referralCode" to code,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(referralRef, referralDoc)
      batch.commit().await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("Referral", "Failed to apply referral code: ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Marks the signed-in invitee's referral doc as Level 5 completed.
   * Must ONLY be called after a real Level 5 win (never during Admin Level Test mode).
   */
  suspend fun markReferralLevel5Completed(): Result<Boolean> {
    val uid = auth.currentUser?.uid ?: return Result.success(false)
    val docRef = db.collection("referrals").document(uid)
    return try {
      val snap = docRef.get(Source.SERVER).await()
      if (!snap.exists()) return Result.success(false)
      if (snap.getBoolean("level5Completed") == true) return Result.success(true)
      docRef
        .update(
          mapOf(
            "level5Completed" to true,
            "status" to "level5_completed",
            "level5CompletedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(true)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("Referral", "Failed to mark Level 5 referral complete: ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Observes the current user's invite history (friends who joined via their link).
   */
  fun observeMyInvites(): Flow<List<ReferralHistoryItem>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    emitAll(
      db.collection("referrals")
        .whereEqualTo("inviterUid", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.documents
            .map { doc ->
              val inviteeUid = doc.getString("inviteeUid").orEmpty().ifBlank { doc.id }
              val rawName = doc.getString("inviteeName").orEmpty().trim()
              ReferralHistoryItem(
                inviteeUid = inviteeUid,
                inviteeName = rawName.ifBlank { ReferralHelpers.fallbackFriendName(inviteeUid) },
                joinedAtMs = doc.getTimestamp("joinedAt")?.toDate()?.time ?: 0L,
                level5Completed = doc.getBoolean("level5Completed") == true,
                rewardClaimed = doc.getBoolean("rewardClaimed") == true,
                rewardPoints = (doc.getLong("rewardPoints") ?: ReferralConstants.REWARD_POINTS.toLong()).toInt(),
              )
            }
            .sortedByDescending { it.joinedAtMs }
        }
    )
  }

  /**
   * Atomically claims a single completed referral reward (+100 points) for the inviter.
   * Returns true ONLY if this call transitioned `rewardClaimed` from false -> true.
   */
  suspend fun claimCompletedReferralReward(inviteeUid: String): Result<Boolean> {
    val uid = auth.currentUser?.uid ?: return Result.success(false)
    val cleanInvitee = inviteeUid.trim()
    if (cleanInvitee.isEmpty()) return Result.success(false)
    val docRef = db.collection("referrals").document(cleanInvitee)
    return try {
      val claimed =
        db.runTransaction { tx ->
          val snap = tx.get(docRef)
          if (!snap.exists()) return@runTransaction false
          val inviterUid = snap.getString("inviterUid").orEmpty()
          val level5Done = snap.getBoolean("level5Completed") == true
          val alreadyClaimed = snap.getBoolean("rewardClaimed") == true
          if (inviterUid != uid || !level5Done || alreadyClaimed) {
            return@runTransaction false
          }
          tx.update(
            docRef,
            mapOf(
              "rewardClaimed" to true,
              "status" to "rewarded",
              "rewardedAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          true
        }.await()
      Result.success(claimed)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("Referral", "Failed to claim referral reward for $cleanInvitee: ${e.message}")
      Result.failure(e)
    }
  }
}
