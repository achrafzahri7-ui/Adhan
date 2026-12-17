package com.example

import com.example.domain.AsrMadhhab
import com.example.domain.CalculationMethod
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerTimeCalculatorTest {

  @Test
  fun casablanca_prayers_are_in_chronological_order() {
    val tz = TimeZone.getTimeZone("Africa/Casablanca")
    val cal = Calendar.getInstance(tz).apply {
      set(2026, Calendar.DECEMBER, 17, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val schedule = PrayerTimeCalculator.calculateSchedule(
      locationName = "الدار البيضاء",
      latitude = 33.5731,
      longitude = -7.5898,
      timeZoneId = "Africa/Casablanca",
      method = CalculationMethod.MOROCCO_HABOUS,
      madhhab = AsrMadhhab.STANDARD,
      nowMillis = cal.timeInMillis,
    )

    assertEquals(6, schedule.prayers.size)
    for (i in 0 until schedule.prayers.size - 1) {
      assertTrue(
        "Expected ${schedule.prayers[i].type} before ${schedule.prayers[i + 1].type}",
        schedule.prayers[i].timeMillis < schedule.prayers[i + 1].timeMillis,
      )
    }
    assertEquals(PrayerType.DHUHR, schedule.nextPrayer?.type)
  }

  @Test
  fun hanafi_asr_is_later_than_standard_asr() {
    val tz = TimeZone.getTimeZone("Africa/Casablanca")
    val cal = Calendar.getInstance(tz).apply {
      set(2026, Calendar.JUNE, 21, 8, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val standard = PrayerTimeCalculator.calculateSchedule(
      locationName = "الدار البيضاء",
      latitude = 33.5731,
      longitude = -7.5898,
      timeZoneId = "Africa/Casablanca",
      method = CalculationMethod.MWL,
      madhhab = AsrMadhhab.STANDARD,
      nowMillis = cal.timeInMillis,
    )
    val hanafi = PrayerTimeCalculator.calculateSchedule(
      locationName = "الدار البيضاء",
      latitude = 33.5731,
      longitude = -7.5898,
      timeZoneId = "Africa/Casablanca",
      method = CalculationMethod.MWL,
      madhhab = AsrMadhhab.HANAFI,
      nowMillis = cal.timeInMillis,
    )

    val stdAsr = standard.prayers.first { it.type == PrayerType.ASR }.timeMillis
    val hanAsr = hanafi.prayers.first { it.type == PrayerType.ASR }.timeMillis
    assertTrue("Hanafi Asr should be later than Standard Asr", hanAsr > stdAsr)
  }

  @Test
  fun qibla_bearing_is_accurate_for_casablanca_and_new_york() {
    val casaQibla = PrayerTimeCalculator.calculateQiblaBearing(33.5731, -7.5898)
    assertTrue("Casablanca Qibla ($casaQibla) should be ~94 degrees", casaQibla in 90.0..98.0)

    val nyQibla = PrayerTimeCalculator.calculateQiblaBearing(40.7128, -74.0060)
    assertTrue("New York Qibla ($nyQibla) should be ~58 degrees", nyQibla in 55.0..62.0)
  }

  @Test
  fun upcoming_prayers_returns_sorted_future_entries() {
    val now = System.currentTimeMillis()
    val upcoming = PrayerTimeCalculator.getUpcomingPrayers(
      latitude = 33.5731,
      longitude = -7.5898,
      timeZoneId = "Africa/Casablanca",
      method = CalculationMethod.MOROCCO_HABOUS,
      madhhab = AsrMadhhab.STANDARD,
      enabledPrayers = setOf(PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA),
      nowMillis = now,
      daysAhead = 2,
    )

    assertTrue(upcoming.isNotEmpty())
    assertTrue(upcoming.all { it.timeMillis > now })
    for (i in 0 until upcoming.size - 1) {
      assertTrue(upcoming[i].timeMillis <= upcoming[i + 1].timeMillis)
    }
  }
}
