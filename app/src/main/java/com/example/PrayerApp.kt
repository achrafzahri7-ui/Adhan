package com.example

import android.app.Application
import com.example.data.UserPreferencesRepository
import com.example.notifications.AdhanAlarmScheduler
import com.example.notifications.AdhanNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PrayerApp : Application() {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    AdhanNotificationHelper.ensureChannels(this)
    appScope.launch {
      val settings = UserPreferencesRepository(this@PrayerApp).getCurrentSettings()
      AdhanAlarmScheduler.scheduleAllUpcoming(this@PrayerApp, settings)
    }
  }
}
