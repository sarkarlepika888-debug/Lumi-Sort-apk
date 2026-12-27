package com.example.cloud

import android.content.Context
import android.util.Log
import com.onesignal.OneSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manages free closed-app push notifications via OneSignal Android SDK v5.
 * No Firebase Blaze plan is required. The App ID is cached locally and also
 * updated dynamically from Firestore `adminControls/global.onesignal_app_id`.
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

  fun getCachedAppId(context: Context): String {
    return context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_ONESIGNAL_APP_ID, "")
      .orEmpty()
      .trim()
  }

  private fun cacheAppId(context: Context, appId: String) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_ONESIGNAL_APP_ID, appId.trim())
      .apply()
  }

  fun initFromCache(context: Context) {
    val cached = getCachedAppId(context)
    if (isValidAppId(cached)) {
      initIfConfigured(context, cached, externalUserId = null)
    }
  }

  fun initIfConfigured(
    context: Context,
    appId: String?,
    externalUserId: String? = null,
    requestPermissionIfNeeded: Boolean = false,
  ) {
    val cleanId = appId?.trim().orEmpty()
    if (!isValidAppId(cleanId)) return

    val appCtx = context.applicationContext
    cacheAppId(appCtx, cleanId)

    synchronized(this) {
      if (initializedAppId != cleanId) {
        runCatching {
          OneSignal.initWithContext(appCtx, cleanId)
          initializedAppId = cleanId
          Log.i(TAG, "OneSignal initialized for closed-app push.")
        }.onFailure { err ->
          Log.w(TAG, "OneSignal init failed: ${err.message}")
          return
        }
      }
    }

    if (requestPermissionIfNeeded) {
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

  fun logoutUser() {
    if (initializedAppId != null && loggedInUid != null) {
      loggedInUid = null
      runCatching { OneSignal.logout() }
    }
  }
}
