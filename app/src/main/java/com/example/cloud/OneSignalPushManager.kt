package com.example.cloud

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.game.GameConstants
import com.onesignal.OneSignal
import com.onesignal.debug.LogLevel
import com.onesignal.user.subscriptions.IPushSubscriptionObserver
import com.onesignal.user.subscriptions.PushSubscriptionChangedState
import java.util.concurrent.CopyOnWriteArraySet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Live push notification state shown in Settings.
 */
data class PushSubscriptionStatus(
  val notificationsOn: Boolean = false,
  val subscribed: Boolean = false,
  val hasSubId: Boolean = false,
  val hasPushToken: Boolean = false,
  val permissionRequested: Boolean = false,
)

/**
 * Manages push notifications via OneSignal Android SDK v5.
 * Uses only the public OneSignal App ID (never any REST API key or secret key).
 */
object OneSignalPushManager {
  private const val TAG = "LumiSortOneSignal"
  private const val PREFS_NAME = "lumisort_push_prefs"
  private const val KEY_ONESIGNAL_APP_ID = "onesignal_app_id"
  private const val KEY_PERMISSION_REQUESTED = "post_notifications_requested"
  private val UUID_REGEX =
    Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

  private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val statusListeners = CopyOnWriteArraySet<(PushSubscriptionStatus) -> Unit>()
  @Volatile private var initializedAppId: String? = null
  @Volatile private var loggedInUid: String? = null
  @Volatile private var observerAttached: Boolean = false
  @Volatile private var appContextRef: Context? = null

  private val subscriptionObserver =
    object : IPushSubscriptionObserver {
      override fun onPushSubscriptionChange(state: PushSubscriptionChangedState) {
        logSubscriptionState("observer-changed")
        notifyStatusListeners()
      }
    }

  fun isValidAppId(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    return UUID_REGEX.matches(clean)
  }

  /**
   * OneSignal FCM payloads carry a JSON string under data["custom"] containing the "i" notification UUID.
   * Custom FirebaseMessagingService handlers must skip these so OneSignal displays them cleanly.
   */
  fun isOneSignalPayload(data: Map<String, String>): Boolean {
    val custom = data["custom"].orEmpty()
    return custom.isNotEmpty() && (custom.contains("\"i\":") || custom.contains("\"i\" :"))
  }

  fun getCachedAppId(context: Context): String {
    return context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_ONESIGNAL_APP_ID, "")
      .orEmpty()
      .trim()
  }

  fun hasRequestedNotificationPermission(context: Context): Boolean {
    return context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_PERMISSION_REQUESTED, false)
  }

  fun markNotificationPermissionRequested(context: Context) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_PERMISSION_REQUESTED, true)
      .apply()
  }

  private fun resolveAppId(context: Context, candidate: String? = null): String {
    val cleanCandidate = candidate?.trim().orEmpty()
    if (isValidAppId(cleanCandidate)) return cleanCandidate
    val cached = getCachedAppId(context)
    if (isValidAppId(cached)) return cached
    return GameConstants.DEFAULT_ONESIGNAL_APP_ID
  }

  private fun cacheAppId(context: Context, appId: String) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_ONESIGNAL_APP_ID, appId.trim())
      .apply()
  }

  fun hasOsNotificationPermission(context: Context): Boolean {
    val runtimeGranted =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    if (!runtimeGranted) return false
    return runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }
      .getOrDefault(true)
  }

  fun getStatus(context: Context): PushSubscriptionStatus {
    val appCtx = context.applicationContext
    val notificationsOn = hasOsNotificationPermission(appCtx)
    val requested = hasRequestedNotificationPermission(appCtx)
    if (initializedAppId == null) {
      return PushSubscriptionStatus(
        notificationsOn = notificationsOn,
        subscribed = false,
        permissionRequested = requested,
      )
    }
    return runCatching {
      val sub = OneSignal.User.pushSubscription
      val hasSubId = sub.id.isNotBlank()
      val hasPushToken = sub.token.isNotBlank()
      val subscribed = notificationsOn && sub.optedIn && (hasSubId || hasPushToken)
      PushSubscriptionStatus(
        notificationsOn = notificationsOn,
        subscribed = subscribed,
        hasSubId = hasSubId,
        hasPushToken = hasPushToken,
        permissionRequested = requested,
      )
    }.getOrElse {
      PushSubscriptionStatus(
        notificationsOn = notificationsOn,
        subscribed = false,
        permissionRequested = requested,
      )
    }
  }

  fun addStatusListener(listener: (PushSubscriptionStatus) -> Unit) {
    statusListeners.add(listener)
    appContextRef?.let { ctx ->
      listener(getStatus(ctx))
    }
  }

  fun removeStatusListener(listener: (PushSubscriptionStatus) -> Unit) {
    statusListeners.remove(listener)
  }

  private fun notifyStatusListeners() {
    val ctx = appContextRef ?: return
    val status = getStatus(ctx)
    mainScope.launch {
      for (listener in statusListeners) {
        runCatching { listener(status) }
      }
    }
  }

  private fun logSubscriptionState(contextLabel: String) {
    if (!BuildConfig.DEBUG) return
    runCatching {
      val sub = OneSignal.User.pushSubscription
      Log.d(
        TAG,
        "[$contextLabel] permission=${OneSignal.Notifications.permission}, optedIn=${sub.optedIn}, " +
          "hasSubId=${sub.id.isNotBlank()}, hasPushToken=${sub.token.isNotBlank()}",
      )
    }
  }

  fun initOnAppStart(context: Context) {
    appContextRef = context.applicationContext
    if (BuildConfig.DEBUG) {
      runCatching { OneSignal.Debug.logLevel = LogLevel.VERBOSE }
    }
    val resolvedId = resolveAppId(context)
    initIfConfigured(context, resolvedId, externalUserId = null, requestPermissionIfNeeded = false)
  }

  fun initFromCache(context: Context) {
    initOnAppStart(context)
  }

  fun initIfConfigured(
    context: Context,
    appId: String?,
    externalUserId: String? = null,
    requestPermissionIfNeeded: Boolean = false,
  ) {
    val appCtx = context.applicationContext
    appContextRef = appCtx
    val cleanId = resolveAppId(appCtx, appId)
    if (!isValidAppId(cleanId)) return

    cacheAppId(appCtx, cleanId)

    synchronized(this) {
      if (initializedAppId != cleanId) {
        runCatching {
          OneSignal.initWithContext(appCtx, cleanId)
          initializedAppId = cleanId
          Log.i(TAG, "OneSignal initialized for background push notifications.")
        }.onFailure { err ->
          Log.w(TAG, "OneSignal init failed: ${err.message}")
          return
        }
      }
      if (!observerAttached) {
        runCatching {
          OneSignal.User.pushSubscription.addObserver(subscriptionObserver)
          observerAttached = true
        }
      }
    }

    if (hasOsNotificationPermission(appCtx)) {
      runCatching { OneSignal.User.pushSubscription.optIn() }
      logSubscriptionState("init-opted-in")
    } else if (requestPermissionIfNeeded) {
      requestPermissionAndOptIn(appCtx, externalUserId)
    }

    val uid = externalUserId?.trim().orEmpty()
    if (uid.isNotEmpty() && loggedInUid != uid) {
      runCatching {
        OneSignal.login(uid)
        loggedInUid = uid
      }.onFailure { err ->
        Log.w(TAG, "OneSignal login failed: ${err.message}")
      }
    }
    notifyStatusListeners()
  }

  /**
   * Fallback OneSignal v5 permission handshake running on Main dispatcher.
   * Primary permission request on Android 13+ should be triggered via ActivityResultContracts.RequestPermission()
   * in MainActivity so Android always records and presents the POST_NOTIFICATIONS runtime dialog reliably.
   */
  fun requestPermissionAndOptIn(
    context: Context,
    externalUserId: String? = null,
    fallbackToSettings: Boolean = false,
    onResult: ((Boolean) -> Unit)? = null,
  ) {
    val appCtx = context.applicationContext
    appContextRef = appCtx
    initIfConfigured(appCtx, resolveAppId(appCtx), externalUserId, requestPermissionIfNeeded = false)

    if (hasOsNotificationPermission(appCtx)) {
      runCatching { OneSignal.User.pushSubscription.optIn() }
      logSubscriptionState("already-granted")
      notifyStatusListeners()
      onResult?.invoke(true)
      return
    }

    mainScope.launch {
      markNotificationPermissionRequested(appCtx)
      val granted =
        runCatching { OneSignal.Notifications.requestPermission(fallbackToSettings) }
          .onFailure { err -> Log.w(TAG, "OneSignal permission request failed: ${err.message}") }
          .getOrDefault(false)
      val finalGranted = granted || hasOsNotificationPermission(appCtx)
      if (finalGranted) {
        runCatching { OneSignal.User.pushSubscription.optIn() }
      }
      logSubscriptionState("after-request")
      notifyStatusListeners()
      onResult?.invoke(finalGranted)
    }
  }

  fun onNotificationPermissionGranted(context: Context, externalUserId: String? = null) {
    val appCtx = context.applicationContext
    appContextRef = appCtx
    initIfConfigured(appCtx, resolveAppId(appCtx), externalUserId, requestPermissionIfNeeded = false)
    if (hasOsNotificationPermission(appCtx)) {
      runCatching { OneSignal.User.pushSubscription.optIn() }
    }
    logSubscriptionState("granted-callback")
    notifyStatusListeners()
  }

  fun logoutUser() {
    if (initializedAppId != null && loggedInUid != null) {
      loggedInUid = null
      runCatching { OneSignal.logout() }
      notifyStatusListeners()
    }
  }
}
