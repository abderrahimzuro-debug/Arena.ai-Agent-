package com.ilham.app.prayer

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimeCalculatorTest {
    private val settings = PrayerSettings()

    @Test fun `five obligatory prayers are ordered`() {
        val day = PrayerTimeCalculator.calculate(settings, LocalDate.of(2026, 12, 25))
        assertEquals(PrayerName.entries, day.prayers.map { it.prayer })
        assertTrue(day.prayers.zipWithNext().all { (first, second) -> first.time.isBefore(second.time) })
        assertTrue(day.prayers.all { it.time.zone == ZoneId.of(settings.timeZone) })
    }

    @Test fun `hanafi changes only asr`() {
        val date = LocalDate.of(2026, 6, 15)
        val shafii = PrayerTimeCalculator.calculate(settings, date).prayers
        val hanafi = PrayerTimeCalculator.calculate(settings.copy(hanafi = true), date).prayers
        assertTrue(hanafi.single { it.prayer == PrayerName.ASR }.time.isAfter(shafii.single { it.prayer == PrayerName.ASR }.time))
        assertEquals(shafii.filter { it.prayer != PrayerName.ASR }, hanafi.filter { it.prayer != PrayerName.ASR })
    }

    @Test fun `next prayer rolls over to tomorrow fajr`() {
        val date = LocalDate.of(2026, 12, 25)
        val day = PrayerTimeCalculator.calculate(settings, date)
        val afterIsha = day.prayers.last().time.plusMinutes(1).toInstant()
        val snapshot = PrayerTimeCalculator.snapshot(settings, afterIsha)
        assertEquals(PrayerName.FAJR, snapshot.next.prayer)
        assertEquals(date.plusDays(1), snapshot.next.time.toLocalDate())
    }

    @Test fun `countdown is stable and never negative`() {
        val time = Instant.parse("2026-12-25T10:00:00Z")
        val moment = PrayerMoment(PrayerName.DHUHR, time.atZone(ZoneId.of("UTC")))
        assertEquals("01:02:03", PrayerTimeCalculator.countdown(time.minusSeconds(3723), moment))
        assertEquals("00:00:00", PrayerTimeCalculator.countdown(time.plusSeconds(1), moment))
    }

    @Test fun `hijri date is available offline`() {
        val label = PrayerTimeCalculator.hijriLabel(LocalDate.of(2026, 3, 5))
        assertTrue(label.contains("رمضان"))
        assertTrue(label.contains("1447 هـ"))
    }
}
