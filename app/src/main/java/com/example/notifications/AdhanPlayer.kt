package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import com.example.R
import com.example.domain.AdhanSoundOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdhanPlayer {
  private var mediaPlayer: MediaPlayer? = null
  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

  fun soundUri(context: Context, option: AdhanSoundOption): Uri? {
    return when (option) {
      AdhanSoundOption.ADHAN_HIJAZ ->
        Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_hijaz}")
      AdhanSoundOption.ADHAN_FAJR ->
        Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_fajr}")
      AdhanSoundOption.SYSTEM_DEFAULT ->
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      AdhanSoundOption.SILENT -> null
    }
  }

  @Synchronized
  fun play(context: Context, option: AdhanSoundOption) {
    stop()
    if (option == AdhanSoundOption.SILENT) return

    val uri = soundUri(context, option) ?: return
    try {
      val mp = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        setDataSource(context.applicationContext, uri)
        setOnCompletionListener {
          stop()
        }
        setOnErrorListener { _, _, _ ->
          stop()
          true
        }
        prepare()
        start()
      }
      mediaPlayer = mp
      _isPlaying.value = true
    } catch (_: Throwable) {
      _isPlaying.value = false
    }
  }

  @Synchronized
  fun stop() {
    try {
      mediaPlayer?.let { mp ->
        if (mp.isPlaying) mp.stop()
        mp.release()
      }
    } catch (_: Throwable) {
    } finally {
      mediaPlayer = null
      _isPlaying.value = false
    }
  }
}
