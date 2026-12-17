package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.UserPrayerSettings
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType

object AdhanAlarmScheduler {

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return am.canScheduleExactAlarms()
  }

  fun scheduleAllUpcoming(context: Context, settings: UserPrayerSettings) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

    // Cancel existing prayer alarms first
    PrayerType.entries.forEach { prayer ->
      val pi = buildTriggerPendingIntent(
        context = context,
        prayer = prayer,
        locationName = settings.locationName,
        formattedTime = "",
        soundId = settings.adhanSound.id,
        flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
      if (pi != null) {
        am.cancel(pi)
        pi.cancel()
      }
    }

    if (!settings.notificationsEnabled || settings.enabledPrayers.isEmpty()) return

    val upcoming = PrayerTimeCalculator.getUpcomingPrayers(
      latitude = settings.latitude,
      longitude = settings.longitude,
      timeZoneId = settings.timeZoneId,
      method = settings.calculationMethod,
      madhhab = settings.asrMadhhab,
      enabledPrayers = settings.enabledPrayers,
      daysAhead = 2,
    )

    // Schedule the earliest upcoming alarm per enabled PrayerType
    val scheduledTypes = mutableSetOf<PrayerType>()
    for (entry in upcoming) {
      if (entry.type in scheduledTypes) continue
      scheduledTypes.add(entry.type)

      val pi = buildTriggerPendingIntent(
        context = context,
        prayer = entry.type,
        locationName = settings.locationName,
        formattedTime = entry.formattedTime,
        soundId = settings.adhanSound.id,
        flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      ) ?: continue

      try {
        if (canScheduleExactAlarms(context)) {
          am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.timeMillis, pi)
        } else {
          am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.timeMillis, pi)
        }
      } catch (_: SecurityException) {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.timeMillis, pi)
      }
    }
  }

  private fun buildTriggerPendingIntent(
    context: Context,
    prayer: PrayerType,
    locationName: String,
    formattedTime: String,
    soundId: String,
    flags: Int,
  ): PendingIntent? {
    val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
      action = AdhanAlarmReceiver.ACTION_ADHAN_TRIGGER
      putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_KEY, prayer.key)
      putExtra(AdhanAlarmReceiver.EXTRA_LOCATION_NAME, locationName)
      putExtra(AdhanAlarmReceiver.EXTRA_FORMATTED_TIME, formattedTime)
      putExtra(AdhanAlarmReceiver.EXTRA_SOUND_ID, soundId)
    }
    return PendingIntent.getBroadcast(context, prayer.requestCode, intent, flags)
  }
}
