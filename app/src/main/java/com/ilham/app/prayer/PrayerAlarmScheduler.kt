package com.ilham.app.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ilham.app.MainActivity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

class PrayerAlarmScheduler(private val context: Context) {
    private val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    suspend fun rescheduleFromStore() {
        reschedule(PrayerSettingsStore(context).settings.first())
    }

    fun reschedule(settings: PrayerSettings) {
        cancelAll()
        if (!settings.adhanEnabled) return

        val zone = settings.zone()
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()
        for (offset in 0..1) {
            val date = today.plusDays(offset.toLong())
            val day = PrayerTimeCalculator.calculate(settings, date)
            for ((index, moment) in day.prayers.withIndex()) {
                val instant = moment.time.toInstant()
                if (instant.isAfter(now)) {
                    val id = requestCode(offset, index)
                    val pending = prayerIntent(id, moment.prayer, instant)
                    schedule(pending, instant, alarmClock = true)
                }
            }
        }

        val refresh = nextRefresh(today, zone)
        schedule(refreshIntent(), refresh.toInstant(), alarmClock = false)
    }

    fun cancelAll() {
        for (offset in 0..1) {
            for (index in PrayerName.entries.indices) {
                val id = requestCode(offset, index)
                manager.cancel(prayerIntent(id, null, null))
            }
        }
        manager.cancel(refreshIntent())
    }

    private fun schedule(pending: PendingIntent, instant: Instant, alarmClock: Boolean) {
        val time = instant.toEpochMilli()
        if (canScheduleExactAlarms()) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
                return
            } catch (_: SecurityException) {
                // The user may have revoked permission between the check and scheduling.
            }
        }
        if (alarmClock) {
            // Alarm-clock alarms remain exact and are exempt from the SCHEDULE_EXACT_ALARM permission.
            val openApp = PendingIntent.getActivity(
                context,
                APP_REQUEST_CODE,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(time, openApp), pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
        }
    }

    private fun prayerIntent(id: Int, prayer: PrayerName?, instant: Instant?): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).setAction(PrayerAlarmReceiver.ACTION_PRAYER)
        if (prayer != null) intent.putExtra(PrayerAlarmReceiver.EXTRA_PRAYER, prayer.name)
        if (instant != null) intent.putExtra(PrayerAlarmReceiver.EXTRA_TIME, instant.toEpochMilli())
        return PendingIntent.getBroadcast(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun refreshIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REFRESH_REQUEST_CODE,
        Intent(context, PrayerAlarmReceiver::class.java).setAction(PrayerAlarmReceiver.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun nextRefresh(today: LocalDate, zone: ZoneId): ZonedDateTime =
        today.plusDays(1).atStartOfDay(zone).plusMinutes(1)

    private fun requestCode(offset: Int, prayerIndex: Int): Int = offset * PrayerName.entries.size + prayerIndex

    companion object {
        private const val REFRESH_REQUEST_CODE = 99
        private const val APP_REQUEST_CODE = 100
    }
}
