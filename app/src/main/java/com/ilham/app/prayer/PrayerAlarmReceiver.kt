package com.ilham.app.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PRAYER -> {
                val prayer = PrayerName.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_PRAYER) }
                if (prayer != null) AdhanService.play(context, prayer = prayer)
            }
            ACTION_REFRESH, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        PrayerAlarmScheduler(context.applicationContext).rescheduleFromStore()
                    } catch (error: Exception) {
                        Log.e(TAG, "Could not reschedule prayer alarms", error)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_PRAYER = "com.ilham.app.action.PRAYER_ALARM"
        const val ACTION_REFRESH = "com.ilham.app.action.REFRESH_PRAYER_ALARMS"
        const val EXTRA_PRAYER = "com.ilham.app.extra.PRAYER"
        const val EXTRA_TIME = "com.ilham.app.extra.TIME"
        private const val TAG = "PrayerAlarmReceiver"
    }
}
