package com.quran.techcsl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.quran.techcsl.navigation.AppNavHost
import com.quran.techcsl.ui.theme.MyQuranTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The app's own text is Arabic throughout, so the whole UI reads right-to-left,
            // mirroring the Flutter app's `Directionality(textDirection: TextDirection.rtl)`.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MyQuranTheme {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AppNavHost()
                    }
                }
            }
        }
    }
}
