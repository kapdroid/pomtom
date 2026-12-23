package com.kapdroid.pomtom.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService

private const val TIMER_CHANNEL = "session_timer"
private const val DONE_CHANNEL = "session_done"
private const val TIMER_ID = 4243
private const val DONE_ID = 4244
private const val EXTRA_TITLE = "title"
private const val EXTRA_TEXT = "text"

// ponytail: the alarm is not restored after a reboot; add a BOOT_COMPLETED receiver if people miss it.
actual class SessionNotifier(private val context: Context, private val activityHolder: ActivityHolder) {

    private val alarms = context.getSystemService<AlarmManager>()
    private var endsAtMs = 0L

    actual fun showRunning(title: String, endsAtMs: Long, doneTitle: String, doneText: String) {
        this.endsAtMs = endsAtMs
        context.notifications?.cancel(DONE_ID)
        // Already over (app reopened late): the app itself is about to finish the session.
        if (endsAtMs <= System.currentTimeMillis()) return
        val post = {
            context.post(TIMER_ID, TIMER_CHANNEL) {
                setContentTitle(title)
                setWhen(endsAtMs)
                setUsesChronometer(true)
                setChronometerCountDown(true)
                setOngoing(true)
                setSilent(true)
            }
        }
        withPermission(post)
        val done = alarmIntent(doneTitle, doneText)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms?.canScheduleExactAlarms() == true
        if (exact) alarms?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMs, done)
        else alarms?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMs, done)
    }

    actual fun showPaused(title: String, text: String) {
        endsAtMs = 0
        alarms?.cancel(alarmIntent())
        context.post(TIMER_ID, TIMER_CHANNEL) {
            setContentTitle(title)
            setContentText(text)
            setOngoing(true)
            setSilent(true)
        }
    }

    actual fun clear() {
        context.notifications?.cancel(TIMER_ID)
        // When time is up in the background the due alarm must still fire: it is the alert.
        if (SessionAlarmReceiver.appVisible || System.currentTimeMillis() < endsAtMs) alarms?.cancel(alarmIntent())
        endsAtMs = 0 // so a late answer to the permission question doesn't bring the countdown back
    }

    private fun alarmIntent(title: String? = null, text: String? = null) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, SessionAlarmReceiver::class.java).putExtra(EXTRA_TITLE, title).putExtra(EXTRA_TEXT, text),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Asked when the first session starts, which is when a countdown notification makes sense. */
    private fun withPermission(post: () -> Unit) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        ) return post()
        val registry = activityHolder.activity?.activityResultRegistry ?: return
        registry.register("session_notifications", ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && System.currentTimeMillis() < endsAtMs) post()
        }.launch(permission)
    }
}

class SessionAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.notifications?.cancel(TIMER_ID)
        // On screen, the app celebrates with its own chime and vibration.
        if (appVisible) return
        context.post(DONE_ID, DONE_CHANNEL) {
            setContentTitle(intent.getStringExtra(EXTRA_TITLE))
            setContentText(intent.getStringExtra(EXTRA_TEXT))
            setCategory(NotificationCompat.CATEGORY_ALARM)
            setPriority(NotificationCompat.PRIORITY_HIGH)
            setDefaults(NotificationCompat.DEFAULT_ALL)
            setAutoCancel(true)
        }
    }

    companion object {
        @Volatile
        var appVisible = false
            private set

        fun onAppVisible(context: Context, visible: Boolean) {
            appVisible = visible
            if (visible) context.notifications?.cancel(DONE_ID)
        }
    }
}

private val Context.notifications get() = getSystemService<NotificationManager>()

private fun Context.post(id: Int, channel: String, content: NotificationCompat.Builder.() -> Unit) {
    val manager = notifications ?: return
    manager.createNotificationChannel(
        NotificationChannel(TIMER_CHANNEL, "Session countdown", NotificationManager.IMPORTANCE_LOW)
            .apply { setShowBadge(false) },
    )
    manager.createNotificationChannel(
        NotificationChannel(DONE_CHANNEL, "Session finished", NotificationManager.IMPORTANCE_HIGH)
            .apply { enableVibration(true) },
    )
    val open = packageManager.getLaunchIntentForPackage(packageName)
        ?.let { PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE) }
    manager.notify(
        id,
        NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_stat_pomtom)
            .setColor(0xFFCF3620.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .apply(content)
            .build(),
    )
}
