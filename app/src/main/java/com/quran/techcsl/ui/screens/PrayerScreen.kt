package com.quran.techcsl.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quran.techcsl.data.user.UserDataRepository
import com.quran.techcsl.prayer.PrayerMath
import com.quran.techcsl.prayer.PrayerScheduler
import com.quran.techcsl.prayer.mainPrayerKeys
import com.quran.techcsl.prayer.prayerCities
import com.quran.techcsl.prayer.prayerKeys
import com.quran.techcsl.prayer.prayerLabels
import com.quran.techcsl.prayer.prayerMethods
import com.quran.techcsl.prayer.resolveCity
import com.quran.techcsl.prayer.resolveMethod
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun PrayerTab() {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    val scope = rememberCoroutineScope()
    val settings by userRepo.prayerSettingsFlow().collectAsState(initial = null)

    var cityMenuOpen by remember { mutableStateOf(false) }
    var methodMenuOpen by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* result observed indirectly via the next toggle attempt */ }

    val current = settings ?: return
    val city = resolveCity(current)
    val method = resolveMethod(current)

    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale("ar")) }
    val todayTimes = remember(city, method) {
        val now = java.util.Calendar.getInstance()
        PrayerMath.calculate(
            now.get(java.util.Calendar.YEAR),
            now.get(java.util.Calendar.MONTH) + 1,
            now.get(java.util.Calendar.DAY_OF_MONTH),
            city, method,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("المدينة", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box {
            OutlinedButton(onClick = { cityMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(city.name)
            }
            DropdownMenu(expanded = cityMenuOpen, onDismissRequest = { cityMenuOpen = false }) {
                prayerCities.forEachIndexed { index, c ->
                    DropdownMenuItem(
                        text = { Text(c.name) },
                        onClick = {
                            cityMenuOpen = false
                            scope.launch {
                                userRepo.savePrayerSettings(current.copy(cityIndex = index, customLat = null, customLng = null))
                                PrayerScheduler.rescheduleNow(context)
                            }
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("طريقة الحساب", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box {
            OutlinedButton(onClick = { methodMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(method.label)
            }
            DropdownMenu(expanded = methodMenuOpen, onDismissRequest = { methodMenuOpen = false }) {
                prayerMethods.forEachIndexed { index, m ->
                    DropdownMenuItem(
                        text = { Text(m.label) },
                        onClick = {
                            methodMenuOpen = false
                            scope.launch {
                                userRepo.savePrayerSettings(current.copy(methodIndex = index))
                                PrayerScheduler.rescheduleNow(context)
                            }
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("إشعارات أوقات الصلاة", fontWeight = FontWeight.Bold)
            Switch(
                checked = current.notificationsEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        userRepo.savePrayerSettings(current.copy(notificationsEnabled = enabled))
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val alarmManager = context.getSystemService(AlarmManager::class.java)
                                if (alarmManager?.canScheduleExactAlarms() == false) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                                    )
                                }
                            }
                            PrayerScheduler.ensureDailyJob(context)
                            PrayerScheduler.rescheduleNow(context)
                        } else {
                            PrayerScheduler.cancelAll(context)
                        }
                    }
                },
            )
        }

        Spacer(Modifier.height(24.dp))
        Text("مواقيت اليوم", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                prayerKeys.forEach { key ->
                    val time = todayTimes.times[key]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            prayerLabels[key] ?: key,
                            fontWeight = if (key in mainPrayerKeys) FontWeight.Bold else FontWeight.Normal,
                        )
                        Text(time?.let { timeFormat.format(Date(it)) } ?: "—")
                    }
                }
            }
        }
    }
}
