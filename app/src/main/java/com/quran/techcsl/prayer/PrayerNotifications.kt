package com.quran.techcsl.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.quran.techcsl.MainActivity

const val PRAYER_NOTIFICATION_CHANNEL = "prayer_times"

fun ensurePrayerNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(PRAYER_NOTIFICATION_CHANNEL) != null) return
    val channel = NotificationChannel(
        PRAYER_NOTIFICATION_CHANNEL,
        "مواقيت الصلاة",
        NotificationManager.IMPORTANCE_HIGH,
    ).apply { description = "تنبيه عند دخول وقت كل صلاة" }
    manager.createNotificationChannel(channel)
}

/** Fired by an exact alarm at a single prayer's time; just posts the notification. */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra(EXTRA_PRAYER_KEY) ?: return
        val label = prayerLabels[key] ?: key
        ensurePrayerNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, key.hashCode(), openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, PRAYER_NOTIFICATION_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("حان وقت صلاة $label")
            .setContentText("قرآني")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).apply {
            runCatching { notify(key.hashCode(), notification) }
        }
    }

    companion object {
        const val EXTRA_PRAYER_KEY = "prayer_key"
    }
}

/** Alarms set with setExactAndAllowWhileIdle don't survive a reboot — re-arm them once the device is back up. */
class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        PrayerScheduler.rescheduleNow(context)
    }
}
