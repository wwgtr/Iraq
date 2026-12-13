package com.quran.techcsl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.quran.techcsl.navigation.AppNavHost
import com.quran.techcsl.security.SecurityBlockScreen
import com.quran.techcsl.security.SecurityGuard
import com.quran.techcsl.security.SecurityReport
import com.quran.techcsl.ui.theme.MyQuranTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Refuse to run a tampered or instrumented release build (repackaged/
        // re-signed APK, Frida, or an attached debugger). Debug builds are
        // exempt so development keeps working — mirrors the Flutter app's
        // `main()` gate (`!kDebugMode && SecurityService.isSupported`).
        val skipCheck = SecurityGuard.isDebugBuild(applicationContext)

        setContent {
            var report by remember { mutableStateOf<SecurityReport?>(if (skipCheck) SecurityReport.SAFE else null) }

            if (!skipCheck) {
                LaunchedEffect(Unit) {
                    report = withContext(Dispatchers.Default) {
                        SecurityGuard.report(applicationContext)
                    }
                }
            }

            val current = report
            // The app's own text is Arabic throughout, so the whole UI reads right-to-left,
            // mirroring the Flutter app's `Directionality(textDirection: TextDirection.rtl)`.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyQuranTheme {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        when {
                            current == null -> {
                                // Checks still running — render nothing over the splash
                                // rather than flashing the real app's content first.
                            }
                            current.hasCriticalThreat -> SecurityBlockScreen(current)
                            else -> AppNavHost()
                        }
                    }
                }
            }
        }
    }
}
