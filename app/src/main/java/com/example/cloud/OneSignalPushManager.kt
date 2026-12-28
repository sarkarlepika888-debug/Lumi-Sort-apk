package com.example.cloud

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.game.GameConstants
import com.onesignal.OneSignal
import com.onesignal.debug.LogLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manages push notifications via OneSignal Android SDK v5.
 * Uses only the public OneSignal App ID (never any REST API key or secret key).
 */
object OneSignalPushManager {
  private const val TAG = "LumiSortOneSignal"
  private const val PREFS_NAME = "lumisort_push_prefs"
  private const val KEY_ONESIGNAL_APP_ID = "onesignal_app_id"
  private val UUID_REGEX =
    Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  @Volatile private var initializedAppId: String? = null
  @Volatile private var loggedInUid: String? = null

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

  private fun hasOsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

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
  }

  /**
   * Uses OneSignal v5's native permission handshake so the SDK immediately syncs
   * the FCM registration token and marks the device as opted-in for background pushes.
   */
  fun requestPermissionAndOptIn(
    context: Context,
    externalUserId: String? = null,
    onResult: ((Boolean) -> Unit)? = null,
  ) {
    val appCtx = context.applicationContext
    initIfConfigured(appCtx, resolveAppId(appCtx), externalUserId, requestPermissionIfNeeded = false)

    if (hasOsNotificationPermission(appCtx)) {
      runCatching { OneSignal.User.pushSubscription.optIn() }
      logSubscriptionState("already-granted")
      onResult?.invoke(true)
      return
    }

    scope.launch {
      val granted =
        runCatching { OneSignal.Notifications.requestPermission(false) }
          .onFailure { err -> Log.w(TAG, "OneSignal permission request failed: ${err.message}") }
          .getOrDefault(false)
      if (granted || hasOsNotificationPermission(appCtx)) {
        runCatching { OneSignal.User.pushSubscription.optIn() }
      }
      logSubscriptionState("after-request")
      onResult?.invoke(granted || hasOsNotificationPermission(appCtx))
    }
  }

  fun onNotificationPermissionGranted(context: Context, externalUserId: String? = null) {
    val appCtx = context.applicationContext
    initIfConfigured(appCtx, resolveAppId(appCtx), externalUserId, requestPermissionIfNeeded = false)
    runCatching { OneSignal.User.pushSubscription.optIn() }
    logSubscriptionState("granted-callback")
  }

  fun logoutUser() {
    if (initializedAppId != null && loggedInUid != null) {
      loggedInUid = null
      runCatching { OneSignal.logout() }
    }
  }
}
