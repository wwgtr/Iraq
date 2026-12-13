package com.quran.techcsl.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.quran.techcsl.data.user.PrayerSettingsEntity
import com.quran.techcsl.data.user.UserDataRepository
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val UNIQUE_WORK_NAME = "prayer_daily_schedule"

fun resolveCity(settings: PrayerSettingsEntity): PrayerCity {
    val lat = settings.customLat
    val lng = settings.customLng
    if (lat != null && lng != null) {
        val offset = TimeZone.getDefault().rawOffset / 3600000.0
        return PrayerCity(settings.customName ?: "موقعي الحالي", lat, lng, offset)
    }
    return prayerCities.getOrElse(settings.cityIndex) { prayerCities[2] }
}

fun resolveMethod(settings: PrayerSettingsEntity): PrayerMethod =
    prayerMethods.getOrElse(settings.methodIndex) { prayerMethods[0] }

/** (Re)schedules the recurring daily background job that arms today's prayer-time alarms. */
object PrayerScheduler {
    fun ensureDailyJob(context: Context) {
        val request = PeriodicWorkRequestBuilder<PrayerScheduleWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /** Runs the scheduling logic immediately (e.g. right after the user changes a setting). */
    fun rescheduleNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<PrayerScheduleWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        val manager = context.getSystemService(AlarmManager::class.java)
        for (key in mainPrayerKeys) {
            manager?.cancel(alarmPendingIntent(context, key))
        }
    }

    private fun alarmPendingIntent(context: Context, key: String): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_KEY, key)
        return PendingIntent.getBroadcast(
            context, key.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Computes today's remaining prayer times for [city]/[method] and arms an exact alarm for each. */
    fun armTodaysAlarms(context: Context, city: PrayerCity, method: PrayerMethod) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val offsetMinutes = (city.timezone * 60).toInt()
        val cityZone = java.util.SimpleTimeZone(offsetMinutes * 60_000, "cityFixed")
        val cal = Calendar.getInstance(cityZone)
        val result = PrayerMath.calculate(
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
            city, method,
        )
        val now = System.currentTimeMillis()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

        for (key in mainPrayerKeys) {
            val time = result.times[key] ?: continue
            if (time <= now) continue
            val pendingIntent = alarmPendingIntent(context, key)
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pendingIntent)
            } else {
                manager.set(AlarmManager.RTC_WAKEUP, time, pendingIntent)
            }
        }
    }
}

class PrayerScheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = UserDataRepository(applicationContext)
        val settings = repo.prayerSettings()
        if (!settings.notificationsEnabled) return Result.success()

        ensurePrayerNotificationChannel(applicationContext)
        val city = resolveCity(settings)
        val method = resolveMethod(settings)
        PrayerScheduler.armTodaysAlarms(applicationContext, city, method)
        return Result.success()
    }
}
