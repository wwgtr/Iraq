package com.quran.techcsl

import android.app.Application
import com.quran.techcsl.data.user.UserDataRepository
import com.quran.techcsl.prayer.PrayerScheduler
import com.quran.techcsl.prayer.ensurePrayerNotificationChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyQuranApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ensurePrayerNotificationChannel(this)
        CoroutineScope(Dispatchers.IO).launch {
            val repo = UserDataRepository(this@MyQuranApp)
            repo.ensureDefaultCategories()
            if (repo.prayerSettings().notificationsEnabled) {
                PrayerScheduler.ensureDailyJob(this@MyQuranApp)
            }
        }
    }
}
