package com.example.cloud

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Pure notification filtering logic so unit tests can verify expiry,
 * permanent deletion blocking, and duplicate suppression without Android.
 */
object NotificationDeliveryGuard {
  fun shouldDisplay(
    notifId: String,
    expiresAtMs: Long,
    deletedIds: Set<String>,
    shownIds: Set<String>,
    nowMs: Long,
  ): Boolean {
    val cleanId = notifId.trim()
    if (cleanId.isEmpty()) return false
    if (cleanId in deletedIds) return false
    if (cleanId in shownIds) return false
    if (expiresAtMs > 0L && nowMs > expiresAtMs) return false
    return true
  }

  fun tokenDocId(token: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(token.trim().toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(64)
  }
}

/**
 * Real Firebase Cloud Messaging (FCM) service.
 * Delivers high-priority system notification bar/tray notifications with sound
 * whether LumiSort is open, in background, or completely closed.
 */
class LumiSortMessagingService : FirebaseMessagingService() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    createPushNotificationChannel(applicationContext)
  }

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Log.i(TAG, "FCM token refreshed")
    saveCachedToken(applicationContext, token)
    serviceScope.launch {
      runCatching { FirebaseMessaging.getInstance().subscribeToTopic(FCM_TOPIC_ALL).await() }
      runCatching {
        CloudFirebaseRepository(applicationContext).registerFcmToken(token, BuildConfig.VERSION_NAME)
      }
    }
  }

  override fun onMessageReceived(remoteMessage: RemoteMessage) {
    super.onMessageReceived(remoteMessage)
    val data = remoteMessage.data
    if (OneSignalPushManager.isOneSignalPayload(data)) {
      Log.d(TAG, "Skipping OneSignal payload so OneSignal SDK handles it.")
      return
    }
    val action = data["action"].orEmpty().trim().lowercase()

    if (action == ACTION_DELETE_NOTIFICATION) {
      val notifId = data["notifId"].orEmpty().trim()
      if (notifId.isNotEmpty()) {
        cancelAndBlockNotification(applicationContext, notifId)
      }
      return
    }

    val notifId =
      data["notifId"].orEmpty().trim()
        .ifBlank { remoteMessage.messageId.orEmpty().trim() }
        .ifBlank { "fcm_${System.currentTimeMillis()}" }
    val title =
      data["title"].orEmpty().trim()
        .ifBlank { remoteMessage.notification?.title.orEmpty().trim() }
        .ifBlank { getString(R.string.app_name) }
    val message =
      data["message"].orEmpty().trim()
        .ifBlank { remoteMessage.notification?.body.orEmpty().trim() }
    val expiresAtMs = data["expiresAtMs"]?.toLongOrNull() ?: 0L

    if (message.isNotEmpty()) {
      showSystemPushNotification(
        context = applicationContext,
        notifId = notifId,
        title = title,
        message = message,
        expiresAtMs = expiresAtMs,
      )
    }
  }

  companion object {
    private const val TAG = "LumiSortFCM"
    const val PUSH_CHANNEL_ID = "lumisort_push_channel"
    const val FCM_TOPIC_ALL = "lumisort_all"
    const val ACTION_DELETE_NOTIFICATION = "delete_notification"

    private const val PREFS_NAME = "lumisort_push_prefs"
    private const val KEY_DELETED_IDS = "deleted_notif_ids"
    private const val KEY_SHOWN_IDS = "shown_notif_ids"
    private const val KEY_FCM_TOKEN = "fcm_token"
    private const val MAX_TRACKED_IDS = 120

    fun createPushNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
          val manager = context.getSystemService(NotificationManager::class.java) ?: return
          val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
          val audioAttrs =
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_NOTIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          val channel =
            NotificationChannel(
                PUSH_CHANNEL_ID,
                "LumiSort Notifications",
                NotificationManager.IMPORTANCE_HIGH,
              )
              .apply {
                description = "Live updates, events, and alerts from LumiSort"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setSound(soundUri, audioAttrs)
              }
          manager.createNotificationChannel(channel)
        }
      }
    }

    fun getCachedToken(context: Context): String {
      return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_FCM_TOKEN, "")
        .orEmpty()
    }

    private fun saveCachedToken(context: Context, token: String) {
      val clean = token.trim()
      if (clean.isEmpty()) return
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_FCM_TOKEN, clean)
        .apply()
    }

    private fun readIdSet(context: Context, key: String): Set<String> {
      val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getStringSet(key, emptySet())
      return raw?.toSet() ?: emptySet()
    }

    private fun addId(context: Context, key: String, notifId: String) {
      val clean = notifId.trim()
      if (clean.isEmpty()) return
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val next = (prefs.getStringSet(key, emptySet())?.toMutableList() ?: mutableListOf())
      next.remove(clean)
      next.add(clean)
      while (next.size > MAX_TRACKED_IDS) {
        next.removeAt(0)
      }
      prefs.edit().putStringSet(key, next.toSet()).apply()
    }

    fun showSystemPushNotification(
      context: Context,
      notifId: String,
      title: String,
      message: String,
      expiresAtMs: Long = 0L,
    ): Boolean {
      createPushNotificationChannel(context)
      val deletedIds = readIdSet(context, KEY_DELETED_IDS)
      val shownIds = readIdSet(context, KEY_SHOWN_IDS)
      val nowMs = System.currentTimeMillis()
      if (!NotificationDeliveryGuard.shouldDisplay(notifId, expiresAtMs, deletedIds, shownIds, nowMs)) {
        return false
      }
      val hasPermission =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
      if (!hasPermission) return false

      return runCatching {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val openIntent =
          Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("extra_notif_id", notifId)
          }
        val pendingFlags =
          PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val contentIntent = PendingIntent.getActivity(context, notifId.hashCode(), openIntent, pendingFlags)
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification =
          NotificationCompat.Builder(context, PUSH_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_onesignal_default)
            .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(contentIntent)
            .build()

        // Use notifId as tag so delete/cancel clears both system-shown and foreground-shown pushes.
        manager.notify(notifId, notifId.hashCode(), notification)
        addId(context, KEY_SHOWN_IDS, notifId)
        true
      }.getOrDefault(false)
    }

    fun cancelAndBlockNotification(context: Context, notifId: String) {
      val clean = notifId.trim()
      if (clean.isEmpty()) return
      addId(context, KEY_DELETED_IDS, clean)
      runCatching {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(clean, clean.hashCode())
        manager.cancel(clean.hashCode())
      }
    }

    fun clearAllIfDeleted(context: Context, activeNotifIds: Set<String>) {
      val shown = readIdSet(context, KEY_SHOWN_IDS)
      val deleted = readIdSet(context, KEY_DELETED_IDS)
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      for (id in shown) {
        if (id in deleted || id !in activeNotifIds) {
          runCatching {
            manager.cancel(id, id.hashCode())
            manager.cancel(id.hashCode())
          }
        }
      }
    }

    fun clearAllIfDeleted(context: Context, activeNotifId: String?) {
      clearAllIfDeleted(context, if (activeNotifId.isNullOrBlank()) emptySet() else setOf(activeNotifId))
    }

    suspend fun subscribeAndSyncToken(
      context: Context,
      cloudRepo: CloudFirebaseRepository?,
      appVersion: String,
    ): String? {
      createPushNotificationChannel(context)
      runCatching {
        FirebaseMessaging.getInstance().subscribeToTopic(FCM_TOPIC_ALL).await()
        Log.i(TAG, "Subscribed to FCM topic: $FCM_TOPIC_ALL")
      }.onFailure { err ->
        Log.w(TAG, "FCM topic subscribe failed: ${err.message}")
      }
      val token =
        runCatching { FirebaseMessaging.getInstance().token.await() }
          .onFailure { err -> Log.w(TAG, "FCM token fetch failed: ${err.message}") }
          .getOrNull()
          ?.trim()
          .orEmpty()
      if (token.isNotEmpty()) {
        saveCachedToken(context, token)
        runCatching {
          cloudRepo?.registerFcmToken(token, appVersion)
        }
      }
      return token.ifEmpty { null }
    }
  }
}
