package com.example

import android.app.Application
import com.example.cloud.LumiSortMessagingService
import com.example.cloud.OneSignalPushManager

class LumiSortApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    LumiSortMessagingService.createPushNotificationChannel(this)
    OneSignalPushManager.initOnAppStart(this)
  }
}
