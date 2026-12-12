package com.quran.techcsl

import android.app.Application
import com.quran.techcsl.data.user.UserDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyQuranApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            UserDataRepository(this@MyQuranApp).ensureDefaultCategories()
        }
    }
}
