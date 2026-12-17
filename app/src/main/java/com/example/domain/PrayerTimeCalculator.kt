package com.example.domain

import android.icu.util.IslamicCalendar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimeCalculator {

  private const val KAABA_LAT = 21.422487
  private const val KAABA_LNG = 39.826206
  private const val EARTH_RADIUS_KM = 6371.0

  private val hijriMonthsArabic = arrayOf(
    "محرم",
    "صفر",
    "ربيع الأول",
    "ربيع الآخر",
    "جمادى الأولى",
    "جمادى الآخرة",
    "رجب",
    "شعبان",
    "رمضان",
    "شوال",
    "ذو القعدة",
    "ذو الحجة",
  )

  private val arabicWeekDays = mapOf(
    Calendar.SUNDAY to "الأحد",
    Calendar.MONDAY to "الإثنين",
    Calendar.TUESDAY to "الثلاثاء",
    Calendar.WEDNESDAY to "الأربعاء",
    Calendar.THURSDAY to "الخميس",
    Calendar.FRIDAY to "الجمعة",
    Calendar.SATURDAY to "السبت",
  )

  private val gregorianMonthsArabic = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "ماي", "يونيو",
    "يوليوز", "غشت", "شتنبر", "أكتوبر", "نونبر", "دجنبر",
  )

  /**
   * Computes daily prayer times for the date containing [nowMillis] in [timeZoneId].
   */
  fun calculateSchedule(
    locationName: String,
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    method: CalculationMethod,
    madhhab: AsrMadhhab,
    hijriAdjustmentDays: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
  ): DailyPrayerSchedule {
    val tz = TimeZone.getTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }

    val todayTimes = computeRawPrayerTimesForDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
      latitude = latitude,
      longitude = longitude,
      tz = tz,
      method = method,
      madhhab = madhhab,
    )

    val timeFormatter = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }

    // Determine next prayer (could be tomorrow's Fajr if Isha has passed)
    var nextType: PrayerType? = null
    for ((type, millis) in todayTimes) {
      if (millis > nowMillis) {
        nextType = type
        break
      }
    }

    val entries = todayTimes.map { (type, millis) ->
      PrayerTimeEntry(
        type = type,
        timeMillis = millis,
        formattedTime = timeFormatter.format(Date(millis)),
        isNext = (type == nextType),
        isPassed = millis <= nowMillis,
      )
    }

    val nextEntry: PrayerTimeEntry? = if (nextType != null) {
      entries.firstOrNull { it.type == nextType }
    } else {
      val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
      val tomorrowTimes = computeRawPrayerTimesForDate(
        year = tomorrowCal.get(Calendar.YEAR),
        month = tomorrowCal.get(Calendar.MONTH) + 1,
        day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
        latitude = latitude,
        longitude = longitude,
        tz = tz,
        method = method,
        madhhab = madhhab,
      )
      val fajrTomorrow = tomorrowTimes.first { it.first == PrayerType.FAJR }.second
      PrayerTimeEntry(
        type = PrayerType.FAJR,
        timeMillis = fajrTomorrow,
        formattedTime = timeFormatter.format(Date(fajrTomorrow)),
        isNext = true,
        isPassed = false,
      )
    }

    // Night intervals: Maghrib -> Fajr(tomorrow)
    val maghribToday = todayTimes.first { it.first == PrayerType.MAGHRIB }.second
    val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val tomorrowFajr = computeRawPrayerTimesForDate(
      year = tomorrowCal.get(Calendar.YEAR),
      month = tomorrowCal.get(Calendar.MONTH) + 1,
      day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
      latitude = latitude,
      longitude = longitude,
      tz = tz,
      method = method,
      madhhab = madhhab,
    ).first { it.first == PrayerType.FAJR }.second

    val nightDuration = tomorrowFajr - maghribToday
    val midnightMillis = maghribToday + nightDuration / 2L
    val lastThirdMillis = maghribToday + (nightDuration * 2L) / 3L

    val dayName = arabicWeekDays[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
    val gDay = cal.get(Calendar.DAY_OF_MONTH)
    val gMonth = gregorianMonthsArabic[cal.get(Calendar.MONTH)]
    val gYear = cal.get(Calendar.YEAR)
    val gregorianText = "$dayName، $gDay $gMonth $gYear"

    val hijriText = formatHijriDate(nowMillis, tz, hijriAdjustmentDays)

    return DailyPrayerSchedule(
      locationName = locationName,
      latitude = latitude,
      longitude = longitude,
      timeZoneId = timeZoneId,
      hijriDateText = hijriText,
      gregorianDateText = gregorianText,
      prayers = entries,
      nextPrayer = nextEntry,
      midnightText = timeFormatter.format(Date(midnightMillis)),
      lastThirdNightText = timeFormatter.format(Date(lastThirdMillis)),
      qiblaBearingDegrees = calculateQiblaBearing(latitude, longitude),
      distanceToMakkahKm = distanceKm(latitude, longitude, KAABA_LAT, KAABA_LNG).roundToInt(),
    )
  }

  /**
   * Returns upcoming obligatory (and sunrise if enabled) prayer timestamps for the next [daysAhead] days.
   */
  fun getUpcomingPrayers(
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    method: CalculationMethod,
    madhhab: AsrMadhhab,
    enabledPrayers: Set<PrayerType>,
    nowMillis: Long = System.currentTimeMillis(),
    daysAhead: Int = 3,
  ): List<PrayerTimeEntry> {
    val tz = TimeZone.getTimeZone(timeZoneId)
    val timeFormatter = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }
    val baseCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val upcoming = mutableListOf<PrayerTimeEntry>()

    for (dayOffset in 0 until daysAhead) {
      val dayCal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
      val raw = computeRawPrayerTimesForDate(
        year = dayCal.get(Calendar.YEAR),
        month = dayCal.get(Calendar.MONTH) + 1,
        day = dayCal.get(Calendar.DAY_OF_MONTH),
        latitude = latitude,
        longitude = longitude,
        tz = tz,
        method = method,
        madhhab = madhhab,
      )
      for ((type, millis) in raw) {
        if (type in enabledPrayers && millis > nowMillis + 2_000L) {
          upcoming.add(
            PrayerTimeEntry(
              type = type,
              timeMillis = millis,
              formattedTime = timeFormatter.format(Date(millis)),
            )
          )
        }
      }
    }
    return upcoming.sortedBy { it.timeMillis }
  }

  internal fun computeRawPrayerTimesForDate(
    year: Int,
    month: Int,
    day: Int,
    latitude: Double,
    longitude: Double,
    tz: TimeZone,
    method: CalculationMethod,
    madhhab: AsrMadhhab,
  ): List<Pair<PrayerType, Long>> {
    val julianDay = toJulianDay(year, month, day) - longitude / (15.0 * 24.0)

    // Local start of day midnight UTC offset
    val midnightCal = Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val tzOffsetHours = tz.getOffset(midnightCal.timeInMillis) / 3_600_000.0

    val baseMidnightCal = Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val dayStartMillis = baseMidnightCal.timeInMillis

    fun hoursToMillis(hours: Double): Long {
      val clamped = ((hours % 24.0) + 24.0) % 24.0
      val totalMinutes = (clamped * 60.0).roundToInt()
      return dayStartMillis + totalMinutes * 60_000L
    }

    // First-pass estimates in fractional days relative to J2000
    val fajrHours = sunAngleTime(julianDay + 5.0 / 24.0, latitude, longitude, tzOffsetHours, method.fajrAngle, isMorning = true)
    val sunriseHours = sunAngleTime(julianDay + 6.0 / 24.0, latitude, longitude, tzOffsetHours, 0.833, isMorning = true)
    val dhuhrHours = midDay(julianDay + 12.0 / 24.0, longitude, tzOffsetHours) + method.dhuhrOffsetMinutes / 60.0
    val asrHours = asrTime(julianDay + 15.0 / 24.0, latitude, longitude, tzOffsetHours, madhhab.shadowFactor)
    val sunsetHours = sunAngleTime(julianDay + 18.0 / 24.0, latitude, longitude, tzOffsetHours, 0.833, isMorning = false)
    val maghribHours = sunsetHours + method.maghribOffsetMinutes / 60.0

    val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
      maghribHours + method.ishaMinutesAfterMaghrib / 60.0
    } else {
      sunAngleTime(julianDay + 19.5 / 24.0, latitude, longitude, tzOffsetHours, method.ishaAngle ?: 17.0, isMorning = false)
    }

    return listOf(
      PrayerType.FAJR to hoursToMillis(fajrHours),
      PrayerType.SUNRISE to hoursToMillis(sunriseHours),
      PrayerType.DHUHR to hoursToMillis(dhuhrHours),
      PrayerType.ASR to hoursToMillis(asrHours),
      PrayerType.MAGHRIB to hoursToMillis(maghribHours),
      PrayerType.ISHA to hoursToMillis(ishaHours),
    )
  }

  private fun toJulianDay(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2.0 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunPosition(jd: Double): Pair<Double, Double> {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
    val eqt = q / 15.0 - fixHour(ra)
    val decl = darcsin(dsin(e) * dsin(l))
    return decl to eqt
  }

  private fun midDay(jd: Double, longitude: Double, tzOffsetHours: Double): Double {
    val (_, eqt) = sunPosition(jd)
    return fixHour(12.0 - eqt + tzOffsetHours - longitude / 15.0)
  }

  private fun sunAngleTime(
    jd: Double,
    latitude: Double,
    longitude: Double,
    tzOffsetHours: Double,
    angle: Double,
    isMorning: Boolean,
  ): Double {
    val (decl, _) = sunPosition(jd)
    val noon = midDay(jd, longitude, tzOffsetHours)
    val numerator = -dsin(angle) - dsin(decl) * dsin(latitude)
    val denominator = dcos(decl) * dcos(latitude)
    val ratio = (numerator / denominator).coerceIn(-0.9999, 0.9999)
    val t = darccos(ratio) / 15.0
    return if (isMorning) noon - t else noon + t
  }

  private fun asrTime(
    jd: Double,
    latitude: Double,
    longitude: Double,
    tzOffsetHours: Double,
    shadowFactor: Int,
  ): Double {
    val (decl, _) = sunPosition(jd)
    val angle = -darccot(shadowFactor + dtan(kotlin.math.abs(latitude - decl)))
    return sunAngleTime(jd, latitude, longitude, tzOffsetHours, angle, isMorning = false)
  }

  fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
    val lat1 = Math.toRadians(latitude)
    val lat2 = Math.toRadians(KAABA_LAT)
    val dLng = Math.toRadians(KAABA_LNG - longitude)
    val y = sin(dLng)
    val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLng)
    val deg = Math.toDegrees(atan2(y, x))
    return ((deg % 360.0) + 360.0) % 360.0
  }

  fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
      sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return EARTH_RADIUS_KM * c
  }

  private fun formatHijriDate(
    millis: Long,
    tz: TimeZone,
    adjustmentDays: Int,
  ): String {
    return try {
      val adjustedMillis = millis + adjustmentDays * 86_400_000L
      val icuTz = android.icu.util.TimeZone.getTimeZone(tz.id)
      val islamic = IslamicCalendar(icuTz, Locale("ar"))
      islamic.timeInMillis = adjustedMillis
      val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
      val monthIdx = islamic.get(IslamicCalendar.MONTH).coerceIn(0, 11)
      val year = islamic.get(IslamicCalendar.YEAR)
      "$day ${hijriMonthsArabic[monthIdx]} $year هـ"
    } catch (_: Throwable) {
      ""
    }
  }

  private fun dsin(d: Double) = sin(d * PI / 180.0)
  private fun dcos(d: Double) = cos(d * PI / 180.0)
  private fun dtan(d: Double) = tan(d * PI / 180.0)
  private fun darcsin(x: Double) = asin(x) * 180.0 / PI
  private fun darccos(x: Double) = acos(x) * 180.0 / PI
  private fun darctan2(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
  private fun darccot(x: Double) = atan2(1.0, x) * 180.0 / PI
  private fun fixAngle(a: Double) = ((a % 360.0) + 360.0) % 360.0
  private fun fixHour(h: Double) = ((h % 24.0) + 24.0) % 24.0
}
