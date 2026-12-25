package com.ilham.app.prayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ilham.app.MainActivity
import com.ilham.app.R

class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private val audioManager: AudioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val focusListener = AudioManager.OnAudioFocusChangeListener { }

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            stopSelf()
            return START_NOT_STICKY
        }

        val prayer = PrayerName.entries.firstOrNull { it.name == intent?.getStringExtra(EXTRA_PRAYER) }
        val preview = intent?.getBooleanExtra(EXTRA_PREVIEW, false) == true
        val notification = notification(prayer, preview)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (intent?.action == ACTION_PLAY) {
            stopPlayback()
            playAudio()
        }
        return START_NOT_STICKY
    }

    private fun playAudio() {
        try {
            requestAudioFocus()
            val mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setWakeMode(this@AdhanService, PowerManager.PARTIAL_WAKE_LOCK)
                val asset = resources.openRawResourceFd(R.raw.adhan) ?: error("Adhan audio resource is unavailable")
                try {
                    setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
                } finally {
                    asset.close()
                }
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    stopPlayback()
                    stopSelf()
                }
                setOnErrorListener { _, _, _ ->
                    Log.e(TAG, "Adhan playback failed")
                    stopPlayback()
                    stopSelf()
                    true
                }
                prepareAsync()
            }
            player = mediaPlayer
        } catch (error: Exception) {
            Log.e(TAG, "Could not start adhan playback", error)
            stopPlayback()
            stopSelf()
        }
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= 26) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
    }

    private fun stopPlayback() {
        player?.setOnPreparedListener(null)
        player?.setOnCompletionListener(null)
        player?.setOnErrorListener(null)
        player?.release()
        player = null
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
        focusRequest = null
    }

    private fun notification(prayer: PrayerName?, preview: Boolean): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, AdhanService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = when {
            prayer != null -> getString(R.string.adhan_notification_prayer, getString(prayer.label))
            preview -> getString(R.string.adhan_notification_preview)
            else -> getString(R.string.adhan_notification_title)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.adhan_notification_title))
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(R.drawable.ic_stop, getString(R.string.stop_adhan), stop)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "ilham_adhan_playback"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_PLAY = "com.ilham.app.action.PLAY_ADHAN"
        private const val ACTION_STOP = "com.ilham.app.action.STOP_ADHAN"
        private const val EXTRA_PRAYER = "com.ilham.app.extra.ADHAN_PRAYER"
        private const val EXTRA_PREVIEW = "com.ilham.app.extra.ADHAN_PREVIEW"
        private const val TAG = "AdhanService"

        fun play(context: Context, prayer: PrayerName? = null, preview: Boolean = false) {
            val intent = Intent(context, AdhanService::class.java).setAction(ACTION_PLAY)
            if (prayer != null) intent.putExtra(EXTRA_PRAYER, prayer.name)
            intent.putExtra(EXTRA_PREVIEW, preview)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AdhanService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.adhan_notification_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                        description = context.getString(R.string.adhan_notification_channel_description)
                        setSound(null, null)
                        enableVibration(false)
                        enableLights(false)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
