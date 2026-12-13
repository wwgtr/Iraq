package com.quran.techcsl.security

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shown instead of the app when a critical tamper signal is detected.
 *
 * A native Compose port of the Flutter app's `SecurityBlockPage`, with the
 * same Arabic copy and the same reasons list, so a tampered build is refused
 * in exactly the same way regardless of which rewrite is installed.
 */
@Composable
fun SecurityBlockScreen(report: SecurityReport) {
    val context = LocalContext.current
    val reasons = reasonsFor(report)

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Filled.GppMaybe,
                    contentDescription = null,
                    modifier = Modifier.height(72.dp).width(72.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "تعذّر تشغيل التطبيق",
                    textAlign = TextAlign.Center,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "تم رصد تعديل غير مصرّح به على نسخة التطبيق أو محاولة " +
                        "فحص/هندسة عكسية، لذلك تم إيقاف التشغيل لحماية التطبيق " +
                        "وبياناتك. يُرجى تثبيت النسخة الأصلية من مصدرها الرسمي.",
                    textAlign = TextAlign.Center,
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                )
                if (reasons.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            reasons.forEach { reason ->
                                Row(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(8.dp)
                                            .width(8.dp)
                                            .background(MaterialTheme.colorScheme.onSurface, CircleShape),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(reason)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        (context as? Activity)?.finishAffinity()
                        android.os.Process.killProcess(android.os.Process.myPid())
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(imageVector = Icons.Filled.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إغلاق التطبيق")
                }
            }
        }
    }
}

private fun reasonsFor(report: SecurityReport): List<String> = buildList {
    if (!report.signatureValid) add("توقيع التطبيق (التوقيع الرقمي) غير مطابق للنسخة الأصلية.")
    if (report.frida) add("تم رصد أداة فحص/تعديل ذاكرة (Frida).")
    if (report.debugger) add("تم رصد مصحّح أخطاء (Debugger) متصل بالتطبيق.")
    if (report.rooted) add("الجهاز مروّت (Root).")
    if (report.emulator) add("التطبيق يعمل على محاكي.")
}
