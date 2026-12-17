package com.example.domain

enum class PrayerType(
  val key: String,
  val arabicName: String,
  val isObligatory: Boolean,
  val requestCode: Int,
) {
  FAJR("fajr", "الفجر", true, 101),
  SUNRISE("sunrise", "الشروق", false, 102),
  DHUHR("dhuhr", "الظهر", true, 103),
  ASR("asr", "العصر", true, 104),
  MAGHRIB("maghrib", "المغرب", true, 105),
  ISHA("isha", "العشاء", true, 106);

  companion object {
    fun fromKey(key: String?): PrayerType? = entries.find { it.key == key }
  }
}

enum class CalculationMethod(
  val id: String,
  val arabicName: String,
  val fajrAngle: Double,
  val ishaAngle: Double?,
  val ishaMinutesAfterMaghrib: Int? = null,
  val dhuhrOffsetMinutes: Int = 0,
  val maghribOffsetMinutes: Int = 0,
) {
  MOROCCO_HABOUS(
    id = "morocco",
    arabicName = "وزارة الأوقاف - المغرب",
    fajrAngle = 19.0,
    ishaAngle = 17.0,
    dhuhrOffsetMinutes = 5,
    maghribOffsetMinutes = 5,
  ),
  MWL(
    id = "mwl",
    arabicName = "رابطة العالم الإسلامي",
    fajrAngle = 18.0,
    ishaAngle = 17.0,
  ),
  UMM_AL_QURA(
    id = "umm_al_qura",
    arabicName = "أم القرى - مكة المكرمة",
    fajrAngle = 18.5,
    ishaAngle = null,
    ishaMinutesAfterMaghrib = 90,
  ),
  EGYPTIAN(
    id = "egyptian",
    arabicName = "الهيئة المصرية للمساحة",
    fajrAngle = 19.5,
    ishaAngle = 17.5,
  ),
  ISNA(
    id = "isna",
    arabicName = "أمريكا الشمالية (ISNA)",
    fajrAngle = 15.0,
    ishaAngle = 15.0,
  ),
  KARACHI(
    id = "karachi",
    arabicName = "جامعة العلوم الإسلامية - كراتشي",
    fajrAngle = 18.0,
    ishaAngle = 18.0,
  );

  companion object {
    fun fromId(id: String?): CalculationMethod =
      entries.find { it.id == id } ?: MOROCCO_HABOUS
  }
}

enum class AsrMadhhab(
  val id: String,
  val arabicName: String,
  val shadowFactor: Int,
) {
  STANDARD("standard", "الجمهور (المالكي والشافعي والحنبلي)", 1),
  HANAFI("hanafi", "المذهب الحنفي", 2);

  companion object {
    fun fromId(id: String?): AsrMadhhab =
      entries.find { it.id == id } ?: STANDARD
  }
}

enum class AdhanSoundOption(
  val id: String,
  val arabicName: String,
) {
  ADHAN_HIJAZ("adhan_hijaz", "أذان الحجاز"),
  ADHAN_FAJR("adhan_fajr", "أذان الفجر الهادئ"),
  SYSTEM_DEFAULT("system", "نغمة النظام"),
  SILENT("silent", "تنبيه صامت");

  companion object {
    fun fromId(id: String?): AdhanSoundOption =
      entries.find { it.id == id } ?: ADHAN_HIJAZ
  }
}

data class CityPreset(
  val id: String,
  val arabicName: String,
  val countryArabic: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String,
  val defaultMethod: CalculationMethod,
)

data class PrayerTimeEntry(
  val type: PrayerType,
  val timeMillis: Long,
  val formattedTime: String,
  val isNext: Boolean = false,
  val isPassed: Boolean = false,
)

data class DailyPrayerSchedule(
  val locationName: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String,
  val hijriDateText: String,
  val gregorianDateText: String,
  val prayers: List<PrayerTimeEntry>,
  val nextPrayer: PrayerTimeEntry?,
  val midnightText: String,
  val lastThirdNightText: String,
  val qiblaBearingDegrees: Double,
  val distanceToMakkahKm: Int,
)
