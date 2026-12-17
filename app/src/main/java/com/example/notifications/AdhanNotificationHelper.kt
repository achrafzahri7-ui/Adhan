package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AdhanSoundOption
import com.example.domain.PrayerType

object AdhanNotificationHelper {

  const val NOTIFICATION_ID_PRAYER = 2001

  fun channelIdFor(soundOption: AdhanSoundOption): String = when (soundOption) {
    AdhanSoundOption.ADHAN_HIJAZ -> "adhan_channel_hijaz_v1"
    AdhanSoundOption.ADHAN_FAJR -> "adhan_channel_fajr_v1"
    AdhanSoundOption.SYSTEM_DEFAULT -> "adhan_channel_system_v1"
    AdhanSoundOption.SILENT -> "adhan_channel_silent_v1"
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    AdhanSoundOption.entries.forEach { option ->
      val channelId = channelIdFor(option)
      if (nm.getNotificationChannel(channelId) == null) {
        val importance = if (option == AdhanSoundOption.SILENT) {
          NotificationManager.IMPORTANCE_DEFAULT
        } else {
          NotificationManager.IMPORTANCE_HIGH
        }
        val channel = NotificationChannel(
          channelId,
          "${context.getString(R.string.adhan_channel_name)} (${option.arabicName})",
          importance,
        ).apply {
          description = context.getString(R.string.adhan_channel_desc)
          enableVibration(true)
          if (option == AdhanSoundOption.SILENT) {
            setSound(null, null)
          } else {
            val uri = AdhanPlayer.soundUri(context, option)
            setSound(uri, audioAttrs)
          }
        }
        nm.createNotificationChannel(channel)
      }
    }
  }

  fun showPrayerNotification(
    context: Context,
    prayer: PrayerType,
    locationName: String,
    formattedTime: String,
    soundOption: AdhanSoundOption,
    isTest: Boolean = false,
  ) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(
      context,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
      action = AdhanAlarmReceiver.ACTION_STOP_ADHAN
    }
    val stopPending = PendingIntent.getBroadcast(
      context,
      999,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (isTest) {
      "تجربة تنبيه الأذان • صلاة ${prayer.arabicName}"
    } else if (prayer == PrayerType.SUNRISE) {
      "حان الآن وقت الشروق"
    } else {
      "حان الآن موعد أذان ${prayer.arabicName}"
    }

    val body = if (prayer == PrayerType.SUNRISE) {
      "$locationName • $formattedTime"
    } else {
      "$locationName • $formattedTime — حيّ على الصلاة، حيّ على الفلاح"
    }

    val builder = NotificationCompat.Builder(context, channelIdFor(soundOption))
      .setSmallIcon(R.drawable.ic_notification_mosque)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setAutoCancel(true)
      .setContentIntent(openPending)
      .setDeleteIntent(stopPending)

    if (soundOption != AdhanSoundOption.SILENT) {
      builder.addAction(
        android.R.drawable.ic_media_pause,
        context.getString(R.string.stop_adhan),
        stopPending,
      )
    }

    try {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PRAYER, builder.build())
    } catch (_: SecurityException) {
    }
  }

  fun cancelPrayerNotification(context: Context) {
    NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_PRAYER)
  }
}
