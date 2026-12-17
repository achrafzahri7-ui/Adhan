package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AdhanSoundOption
import com.example.domain.AsrMadhhab
import com.example.domain.CalculationMethod
import com.example.domain.CityPreset
import com.example.domain.PrayerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.prayerDataStore: DataStore<Preferences> by preferencesDataStore(name = "prayer_settings")

data class UserPrayerSettings(
  val locationName: String = "الدار البيضاء",
  val latitude: Double = 33.5731,
  val longitude: Double = -7.5898,
  val timeZoneId: String = "Africa/Casablanca",
  val isUsingGps: Boolean = false,
  val calculationMethod: CalculationMethod = CalculationMethod.MOROCCO_HABOUS,
  val asrMadhhab: AsrMadhhab = AsrMadhhab.STANDARD,
  val adhanSound: AdhanSoundOption = AdhanSoundOption.ADHAN_HIJAZ,
  val notificationsEnabled: Boolean = true,
  val enabledPrayers: Set<PrayerType> = setOf(
    PrayerType.FAJR,
    PrayerType.DHUHR,
    PrayerType.ASR,
    PrayerType.MAGHRIB,
    PrayerType.ISHA,
  ),
  val hijriAdjustmentDays: Int = 0,
  val tasbihCount: Int = 0,
  val tasbihTotal: Int = 0,
  val tasbihPhraseIndex: Int = 0,
  val themeMode: String = "system",
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val LOCATION_NAME = stringPreferencesKey("location_name")
    val LATITUDE = doublePreferencesKey("latitude")
    val LONGITUDE = doublePreferencesKey("longitude")
    val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    val IS_USING_GPS = booleanPreferencesKey("is_using_gps")
    val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
    val ASR_MADHHAB = stringPreferencesKey("asr_madhhab")
    val ADHAN_SOUND = stringPreferencesKey("adhan_sound")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val ENABLED_PRAYERS = stringSetPreferencesKey("enabled_prayers")
    val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")
    val TASBIH_COUNT = intPreferencesKey("tasbih_count")
    val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
    val TASBIH_PHRASE_INDEX = intPreferencesKey("tasbih_phrase_index")
    val THEME_MODE = stringPreferencesKey("theme_mode")
  }

  val settingsFlow: Flow<UserPrayerSettings> = context.prayerDataStore.data.map { prefs ->
    val defaultEnabled = setOf(
      PrayerType.FAJR.key,
      PrayerType.DHUHR.key,
      PrayerType.ASR.key,
      PrayerType.MAGHRIB.key,
      PrayerType.ISHA.key,
    )
    val prayerKeys = prefs[Keys.ENABLED_PRAYERS] ?: defaultEnabled
    val prayers = prayerKeys.mapNotNull { PrayerType.fromKey(it) }.toSet()

    UserPrayerSettings(
      locationName = prefs[Keys.LOCATION_NAME] ?: "الدار البيضاء",
      latitude = prefs[Keys.LATITUDE] ?: 33.5731,
      longitude = prefs[Keys.LONGITUDE] ?: -7.5898,
      timeZoneId = prefs[Keys.TIMEZONE_ID] ?: "Africa/Casablanca",
      isUsingGps = prefs[Keys.IS_USING_GPS] ?: false,
      calculationMethod = CalculationMethod.fromId(prefs[Keys.CALCULATION_METHOD]),
      asrMadhhab = AsrMadhhab.fromId(prefs[Keys.ASR_MADHHAB]),
      adhanSound = AdhanSoundOption.fromId(prefs[Keys.ADHAN_SOUND]),
      notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
      enabledPrayers = prayers,
      hijriAdjustmentDays = (prefs[Keys.HIJRI_ADJUSTMENT] ?: 0).coerceIn(-2, 2),
      tasbihCount = prefs[Keys.TASBIH_COUNT] ?: 0,
      tasbihTotal = prefs[Keys.TASBIH_TOTAL] ?: 0,
      tasbihPhraseIndex = prefs[Keys.TASBIH_PHRASE_INDEX] ?: 0,
      themeMode = prefs[Keys.THEME_MODE] ?: "system",
    )
  }

  suspend fun getCurrentSettings(): UserPrayerSettings = settingsFlow.first()

  suspend fun selectCity(city: CityPreset) {
    context.prayerDataStore.edit { prefs ->
      prefs[Keys.LOCATION_NAME] = city.arabicName
      prefs[Keys.LATITUDE] = city.latitude
      prefs[Keys.LONGITUDE] = city.longitude
      prefs[Keys.TIMEZONE_ID] = city.timeZoneId
      prefs[Keys.CALCULATION_METHOD] = city.defaultMethod.id
      prefs[Keys.IS_USING_GPS] = false
    }
  }

  suspend fun updateGpsLocation(
    locationName: String,
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    recommendedMethod: CalculationMethod? = null,
  ) {
    context.prayerDataStore.edit { prefs ->
      prefs[Keys.LOCATION_NAME] = locationName
      prefs[Keys.LATITUDE] = latitude
      prefs[Keys.LONGITUDE] = longitude
      prefs[Keys.TIMEZONE_ID] = timeZoneId
      prefs[Keys.IS_USING_GPS] = true
      if (recommendedMethod != null) {
        prefs[Keys.CALCULATION_METHOD] = recommendedMethod.id
      }
    }
  }

  suspend fun setCalculationMethod(method: CalculationMethod) {
    context.prayerDataStore.edit { it[Keys.CALCULATION_METHOD] = method.id }
  }

  suspend fun setAsrMadhhab(madhhab: AsrMadhhab) {
    context.prayerDataStore.edit { it[Keys.ASR_MADHHAB] = madhhab.id }
  }

  suspend fun setAdhanSound(sound: AdhanSoundOption) {
    context.prayerDataStore.edit { it[Keys.ADHAN_SOUND] = sound.id }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.prayerDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun togglePrayerNotification(prayer: PrayerType, enabled: Boolean) {
    context.prayerDataStore.edit { prefs ->
      val current = (prefs[Keys.ENABLED_PRAYERS] ?: setOf(
        PrayerType.FAJR.key,
        PrayerType.DHUHR.key,
        PrayerType.ASR.key,
        PrayerType.MAGHRIB.key,
        PrayerType.ISHA.key,
      )).toMutableSet()
      if (enabled) current.add(prayer.key) else current.remove(prayer.key)
      prefs[Keys.ENABLED_PRAYERS] = current
    }
  }

  suspend fun setHijriAdjustment(days: Int) {
    context.prayerDataStore.edit { it[Keys.HIJRI_ADJUSTMENT] = days.coerceIn(-2, 2) }
  }

  suspend fun updateTasbih(count: Int, total: Int, phraseIndex: Int) {
    context.prayerDataStore.edit { prefs ->
      prefs[Keys.TASBIH_COUNT] = count
      prefs[Keys.TASBIH_TOTAL] = total
      prefs[Keys.TASBIH_PHRASE_INDEX] = phraseIndex
    }
  }

  suspend fun setThemeMode(mode: String) {
    context.prayerDataStore.edit { it[Keys.THEME_MODE] = mode }
  }
}
