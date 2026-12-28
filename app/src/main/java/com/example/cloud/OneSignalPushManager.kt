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
          Log.i(TAG, "OneSignal initialized for push notifications.")
        }.onFailure { err ->
          Log.w(TAG, "OneSignal init failed: ${err.message}")
          return
        }
      }
    }

    val hasNotificationPermission =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    if (hasNotificationPermission) {
      runCatching { OneSignal.User.pushSubscription.optIn() }
    } else if (requestPermissionIfNeeded) {
      scope.launch {
        runCatching {
          if (!OneSignal.Notifications.permission) {
            OneSignal.Notifications.requestPermission(false)
          }
        }
      }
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

  fun onNotificationPermissionGranted(context: Context, externalUserId: String? = null) {
    val appCtx = context.applicationContext
    initIfConfigured(appCtx, resolveAppId(appCtx), externalUserId, requestPermissionIfNeeded = false)
    runCatching { OneSignal.User.pushSubscription.optIn() }
  }

  fun logoutUser() {
    if (initializedAppId != null && loggedInUid != null) {
      loggedInUid = null
      runCatching { OneSignal.logout() }
    }
  }
}
