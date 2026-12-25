package com.ilham.app.prayer

import androidx.annotation.StringRes
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.ilham.app.R
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Locale
import kotlinx.datetime.Instant as KotlinInstant
import kotlinx.datetime.LocalDateTime as KotlinLocalDateTime

/** The five obligatory prayers, in chronological order. */
enum class PrayerName(@StringRes val label: Int) {
    FAJR(R.string.fajr),
    DHUHR(R.string.dhuhr),
    ASR(R.string.asr),
    MAGHRIB(R.string.maghrib),
    ISHA(R.string.isha),
}

data class PrayerMoment(val prayer: PrayerName, val time: ZonedDateTime)

data class PrayerDay(val date: LocalDate, val prayers: List<PrayerMoment>)

data class PrayerSnapshot(val today: PrayerDay, val next: PrayerMoment)

data class PrayerSettings(
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val timeZone: String = "Asia/Riyadh",
    val hanafi: Boolean = false,
    val adhanEnabled: Boolean = true,
    val locationSource: LocationSource = LocationSource.DEFAULT,
) {
    fun zone(): ZoneId = ZoneId.of(timeZone)
}

enum class LocationSource { DEFAULT, MANUAL, GPS }

object PrayerTimeCalculator {
    fun calculate(settings: PrayerSettings, date: LocalDate): PrayerDay {
        val zone = settings.zone()
        val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val parameters = CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters.copy(
            madhab = if (settings.hanafi) Madhab.HANAFI else Madhab.SHAFI,
        )
        val times = PrayerTimes(Coordinates(settings.latitude, settings.longitude), components, parameters)
        return PrayerDay(
            date = date,
            prayers = listOf(
                PrayerMoment(PrayerName.FAJR, zoned(times.fajr, zone)),
                PrayerMoment(PrayerName.DHUHR, zoned(times.dhuhr, zone)),
                PrayerMoment(PrayerName.ASR, zoned(times.asr, zone)),
                PrayerMoment(PrayerName.MAGHRIB, zoned(times.maghrib, zone)),
                PrayerMoment(PrayerName.ISHA, zoned(times.isha, zone)),
            ),
        )
    }

    fun snapshot(settings: PrayerSettings, now: Instant): PrayerSnapshot {
        val today = now.atZone(settings.zone()).toLocalDate()
        val day = calculate(settings, today)
        val next = day.prayers.firstOrNull { it.time.toInstant().isAfter(now) }
            ?: calculate(settings, today.plusDays(1)).prayers.first()
        return PrayerSnapshot(day, next)
    }

    fun countdown(now: Instant, next: PrayerMoment): String {
        val seconds = Duration.between(now, next.time.toInstant()).seconds.coerceAtLeast(0)
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remaining = seconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, remaining)
    }

    fun hijriLabel(date: LocalDate): String {
        val hijri = HijrahDate.from(date)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val months = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
        return "${hijri.get(ChronoField.DAY_OF_MONTH)} ${months[month - 1]} ${hijri.get(ChronoField.YEAR)} هـ"
    }

    private fun zoned(value: Any, zone: ZoneId): ZonedDateTime = when (value) {
        is KotlinInstant -> Instant.ofEpochMilli(value.toEpochMilliseconds()).atZone(zone)
        is Instant -> value.atZone(zone)
        is java.util.Date -> value.toInstant().atZone(zone)
        is KotlinLocalDateTime -> LocalDateTime.of(
            value.year, value.monthNumber, value.dayOfMonth, value.hour, value.minute, value.second,
            value.nanosecond,
        ).atZone(zone)
        is LocalDateTime -> value.atZone(zone)
        else -> error("Unsupported prayer time type: ${value::class.java.name}")
    }
}
