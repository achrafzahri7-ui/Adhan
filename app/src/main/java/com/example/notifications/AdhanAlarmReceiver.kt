package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.UserPreferencesRepository
import com.example.domain.AdhanSoundOption
import com.example.domain.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_STOP_ADHAN -> {
        AdhanPlayer.stop()
        AdhanNotificationHelper.cancelPrayerNotification(context)
      }
      ACTION_ADHAN_TRIGGER -> {
        val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY)
        val prayer = PrayerType.fromKey(prayerKey) ?: PrayerType.FAJR
        val locationName = intent.getStringExtra(EXTRA_LOCATION_NAME) ?: ""
        val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME) ?: ""
        val soundOption = AdhanSoundOption.fromId(intent.getStringExtra(EXTRA_SOUND_ID))

        AdhanNotificationHelper.showPrayerNotification(
          context = context,
          prayer = prayer,
          locationName = locationName,
          formattedTime = formattedTime,
          soundOption = soundOption,
          isTest = false,
        )

        if (soundOption != AdhanSoundOption.SILENT) {
          val effectiveSound = if (prayer == PrayerType.FAJR && soundOption == AdhanSoundOption.ADHAN_HIJAZ) {
            AdhanSoundOption.ADHAN_FAJR
          } else {
            soundOption
          }
          AdhanPlayer.play(context.applicationContext, effectiveSound)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
          try {
            val repo = UserPreferencesRepository(context.applicationContext)
            val settings = repo.getCurrentSettings()
            AdhanAlarmScheduler.scheduleAllUpcoming(context.applicationContext, settings)
          } finally {
            pendingResult.finish()
          }
        }
      }
    }
  }

  companion object {
    const val ACTION_ADHAN_TRIGGER = "com.example.action.ADHAN_TRIGGER"
    const val ACTION_STOP_ADHAN = "com.example.action.STOP_ADHAN"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_LOCATION_NAME = "extra_location_name"
    const val EXTRA_FORMATTED_TIME = "extra_formatted_time"
    const val EXTRA_SOUND_ID = "extra_sound_id"
  }
}
