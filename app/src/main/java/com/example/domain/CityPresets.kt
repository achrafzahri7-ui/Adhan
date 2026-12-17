package com.example.domain

object CityPresets {
  val all: List<CityPreset> = listOf(
    CityPreset("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("rabat", "الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("marrakech", "مراكش", "المغرب", 31.6295, -7.9811, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("fes", "فاس", "المغرب", 34.0181, -5.0078, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("tangier", "طنجة", "المغرب", 35.7595, -5.8340, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("agadir", "أكادير", "المغرب", 30.4278, -9.5981, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("meknes", "مكناس", "المغرب", 33.8935, -5.5473, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("oujda", "وجدة", "المغرب", 34.6814, -1.9086, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("tetouan", "تطوان", "المغرب", 35.5889, -5.3626, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS),
    CityPreset("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    CityPreset("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6112, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    CityPreset("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    CityPreset("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo", CalculationMethod.EGYPTIAN),
    CityPreset("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai", CalculationMethod.UMM_AL_QURA),
    CityPreset("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers", CalculationMethod.MWL),
    CityPreset("tunis", "تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis", CalculationMethod.MWL),
    CityPreset("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem", CalculationMethod.MWL),
    CityPreset("paris", "باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris", CalculationMethod.MWL),
    CityPreset("london", "لندن", "المملكة المتحدة", 51.5074, -0.1278, "Europe/London", CalculationMethod.MWL),
    CityPreset("new_york", "نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York", CalculationMethod.ISNA),
  )

  fun findNearestCity(latitude: Double, longitude: Double): CityPreset {
    return all.minByOrNull { city ->
      PrayerTimeCalculator.distanceKm(latitude, longitude, city.latitude, city.longitude)
    } ?: all.first()
  }
}
