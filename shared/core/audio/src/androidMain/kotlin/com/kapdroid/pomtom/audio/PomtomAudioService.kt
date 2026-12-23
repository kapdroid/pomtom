package com.kapdroid.pomtom.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService

class PomtomAudioService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        inForeground = true
        if (!wanted) stop(this)
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService<NotificationManager>() ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Focus sounds",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps ambient sounds playing while Pomtom is in the background."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("PomTom")
        .setContentText("Focus sounds playing")
        .setSmallIcon(com.kapdroid.pomtom.platform.R.drawable.ic_stat_pomtom)
        .setContentIntent(
            packageManager.getLaunchIntentForPackage(packageName)
                ?.let { PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE) },
        )
        .setOngoing(true)
        .setSilent(true)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .build()

    companion object {
        private const val CHANNEL_ID = "pomtom_audio"
        private const val NOTIFICATION_ID = 4242

        // Android kills the app if a service is stopped between startForegroundService() and
        // startForeground(). So a stop that comes too early waits for onStartCommand.
        // Main thread only, like everything that drives this service.
        private var wanted = false
        private var inForeground = false

        fun start(context: Context) {
            wanted = true
            val intent = Intent(context, PomtomAudioService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            wanted = false
            if (!inForeground) return
            inForeground = false
            context.stopService(Intent(context, PomtomAudioService::class.java))
        }
    }
}
