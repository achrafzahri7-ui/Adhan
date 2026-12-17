package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.UserPrayerSettings
import com.example.data.UserPreferencesRepository
import com.example.domain.AdhanSoundOption
import com.example.domain.AsrMadhhab
import com.example.domain.CalculationMethod
import com.example.domain.CityPreset
import com.example.domain.DailyPrayerSchedule
import com.example.domain.DhikrItem
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType
import com.example.location.LocationHelper
import com.example.notifications.AdhanAlarmScheduler
import com.example.notifications.AdhanNotificationHelper
import com.example.notifications.AdhanPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

data class PrayerUiState(
  val settings: UserPrayerSettings = UserPrayerSettings(),
  val schedule: DailyPrayerSchedule = PrayerTimeCalculator.calculateSchedule(
    locationName = "الدار البيضاء",
    latitude = 33.5731,
    longitude = -7.5898,
    timeZoneId = "Africa/Casablanca",
    method = CalculationMethod.MOROCCO_HABOUS,
    madhhab = AsrMadhhab.STANDARD,
  ),
  val countdownText: String = "00:00:00",
  val countdownProgress: Float = 0f,
  val isDetectingLocation: Boolean = false,
  val statusMessage: String? = null,
  val isAdhanPlaying: Boolean = false,
  val dhikrCounts: Map<String, Int> = emptyMap(),
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = UserPreferencesRepository(application)
  private val nowMillisFlow = MutableStateFlow(System.currentTimeMillis())
  private val isDetectingFlow = MutableStateFlow(false)
  private val statusMessageFlow = MutableStateFlow<String?>(null)
  private val dhikrCountsFlow = MutableStateFlow<Map<String, Int>>(emptyMap())

  val uiState: StateFlow<PrayerUiState> = combine(
    repository.settingsFlow,
    nowMillisFlow,
    isDetectingFlow,
    statusMessageFlow,
    AdhanPlayer.isPlaying,
    dhikrCountsFlow,
  ) { array ->
    val settings = array[0] as UserPrayerSettings
    val now = array[1] as Long
    val detecting = array[2] as Boolean
    val statusMsg = array[3] as String?
    val playing = array[4] as Boolean
    @Suppress("UNCHECKED_CAST")
    val dhikrCounts = array[5] as Map<String, Int>

    val schedule = PrayerTimeCalculator.calculateSchedule(
      locationName = settings.locationName,
      latitude = settings.latitude,
      longitude = settings.longitude,
      timeZoneId = settings.timeZoneId,
      method = settings.calculationMethod,
      madhhab = settings.asrMadhhab,
      hijriAdjustmentDays = settings.hijriAdjustmentDays,
      nowMillis = now,
    )

    val next = schedule.nextPrayer
    val remainingMillis = ((next?.timeMillis ?: now) - now).coerceAtLeast(0L)
    val totalSec = remainingMillis / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    val countdown = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

    // Compute progress between previous passed prayer and next prayer
    val passedMillis = schedule.prayers.lastOrNull { it.isPassed }?.timeMillis
    val progress = if (next != null && passedMillis != null && next.timeMillis > passedMillis) {
      ((now - passedMillis).toFloat() / (next.timeMillis - passedMillis).toFloat()).coerceIn(0f, 1f)
    } else {
      0.5f
    }

    PrayerUiState(
      settings = settings,
      schedule = schedule,
      countdownText = countdown,
      countdownProgress = progress,
      isDetectingLocation = detecting,
      statusMessage = statusMsg,
      isAdhanPlaying = playing,
      dhikrCounts = dhikrCounts,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = PrayerUiState(),
  )

  init {
    viewModelScope.launch {
      while (isActive) {
        nowMillisFlow.value = System.currentTimeMillis()
        delay(1_000L)
      }
    }
  }

  fun clearStatusMessage() {
    statusMessageFlow.value = null
  }

  fun detectCurrentLocation() {
    if (isDetectingFlow.value) return
    viewModelScope.launch {
      isDetectingFlow.value = true
      val context = getApplication<Application>()
      val detected = LocationHelper.detectCurrentLocation(context)
      if (detected != null) {
        repository.updateGpsLocation(
          locationName = detected.locationName,
          latitude = detected.latitude,
          longitude = detected.longitude,
          timeZoneId = detected.timeZoneId,
          recommendedMethod = detected.recommendedMethod,
        )
        rescheduleAlarms()
        statusMessageFlow.value = "تم تحديث الموقع: ${detected.locationName}"
      } else {
        statusMessageFlow.value = "تعذر تحديد الموقع تلقائياً. يمكنك اختيار مدينتك من القائمة."
      }
      isDetectingFlow.value = false
    }
  }

  fun selectCity(city: CityPreset) {
    viewModelScope.launch {
      repository.selectCity(city)
      rescheduleAlarms()
      statusMessageFlow.value = "تم اختيار مدينة ${city.arabicName}"
    }
  }

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch {
      repository.setCalculationMethod(method)
      rescheduleAlarms()
    }
  }

  fun setAsrMadhhab(madhhab: AsrMadhhab) {
    viewModelScope.launch {
      repository.setAsrMadhhab(madhhab)
      rescheduleAlarms()
    }
  }

  fun setAdhanSound(sound: AdhanSoundOption) {
    viewModelScope.launch {
      repository.setAdhanSound(sound)
      rescheduleAlarms()
    }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.setNotificationsEnabled(enabled)
      rescheduleAlarms()
    }
  }

  fun togglePrayerNotification(prayer: PrayerType, enabled: Boolean) {
    viewModelScope.launch {
      repository.togglePrayerNotification(prayer, enabled)
      rescheduleAlarms()
    }
  }

  fun setHijriAdjustment(days: Int) {
    viewModelScope.launch {
      repository.setHijriAdjustment(days)
    }
  }

  fun setThemeMode(mode: String) {
    viewModelScope.launch {
      repository.setThemeMode(mode)
    }
  }

  fun incrementTasbih(target: Int) {
    viewModelScope.launch {
      val s = uiState.value.settings
      val nextCount = if (s.tasbihCount + 1 > target) 1 else s.tasbihCount + 1
      repository.updateTasbih(nextCount, s.tasbihTotal + 1, s.tasbihPhraseIndex)
    }
  }

  fun resetTasbih() {
    viewModelScope.launch {
      val s = uiState.value.settings
      repository.updateTasbih(0, s.tasbihTotal, s.tasbihPhraseIndex)
    }
  }

  fun selectTasbihPhrase(index: Int) {
    viewModelScope.launch {
      val s = uiState.value.settings
      repository.updateTasbih(0, s.tasbihTotal, index)
    }
  }

  fun incrementDhikr(item: DhikrItem) {
    val current = dhikrCountsFlow.value[item.id] ?: 0
    if (current < item.targetCount) {
      dhikrCountsFlow.value = dhikrCountsFlow.value + (item.id to (current + 1))
    }
  }

  fun resetDhikr(itemId: String) {
    dhikrCountsFlow.value = dhikrCountsFlow.value - itemId
  }

  fun previewAdhanSound(context: Context, option: AdhanSoundOption) {
    if (option == AdhanSoundOption.SILENT) {
      AdhanPlayer.stop()
    } else {
      AdhanPlayer.play(context, option)
    }
  }

  fun stopAdhan() {
    AdhanPlayer.stop()
    AdhanNotificationHelper.cancelPrayerNotification(getApplication())
  }

  fun triggerTestAdhan(context: Context) {
    val state = uiState.value
    val next = state.schedule.nextPrayer ?: state.schedule.prayers.first()
    AdhanNotificationHelper.showPrayerNotification(
      context = context,
      prayer = next.type,
      locationName = state.schedule.locationName,
      formattedTime = next.formattedTime,
      soundOption = state.settings.adhanSound,
      isTest = true,
    )
    if (state.settings.adhanSound != AdhanSoundOption.SILENT) {
      AdhanPlayer.play(context, state.settings.adhanSound)
    }
  }

  private suspend fun rescheduleAlarms() {
    val context = getApplication<Application>()
    val latest = repository.getCurrentSettings()
    AdhanAlarmScheduler.scheduleAllUpcoming(context, latest)
  }
}
