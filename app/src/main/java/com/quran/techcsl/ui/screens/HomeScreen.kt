package com.quran.techcsl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier

private enum class HomeTab(val label: String) {
    QURAN("القرآن"),
    ADHKAR("الأذكار"),
    DUAA("الأدعية"),
    LIBRARY("المحفوظات"),
    PRAYER("المواقيت"),
}

/**
 * The app's single bottom-nav shell. Each tab keeps its own scroll/filter state across
 * switches (remembered here, not inside the tab composables), matching the Flutter app's
 * persistent bottom-tab behavior.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSurah: (Int, Int?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAdhkarCategory: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.QURAN) }
    var settingsOpen by remember { mutableStateOf(false) }

    // A soft, translucent "glass" chrome — a scoped, dependency-free take on the Flutter
    // app's liquid-glass surfaces (real backdrop blur needs a dedicated renderer; see README).
    val glassAlpha = 0.86f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (tab == HomeTab.QURAN) "قرآني" else tab.label) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = glassAlpha),
                ),
                actions = {
                    if (tab == HomeTab.QURAN) {
                        IconButton(onClick = onOpenSearch) {
                            Icon(Icons.Default.Search, contentDescription = "بحث")
                        }
                    }
                    IconButton(onClick = { settingsOpen = true }) {
                        Icon(Icons.Default.Palette, contentDescription = "المظهر")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = glassAlpha)) {
                NavigationBarItem(
                    selected = tab == HomeTab.QURAN,
                    onClick = { tab = HomeTab.QURAN },
                    icon = { Icon(Icons.Default.AutoStories, contentDescription = null) },
                    label = { Text(HomeTab.QURAN.label) },
                )
                NavigationBarItem(
                    selected = tab == HomeTab.ADHKAR,
                    onClick = { tab = HomeTab.ADHKAR },
                    icon = { Icon(Icons.Default.SelfImprovement, contentDescription = null) },
                    label = { Text(HomeTab.ADHKAR.label) },
                )
                NavigationBarItem(
                    selected = tab == HomeTab.DUAA,
                    onClick = { tab = HomeTab.DUAA },
                    icon = { Icon(Icons.Default.VolunteerActivism, contentDescription = null) },
                    label = { Text(HomeTab.DUAA.label) },
                )
                NavigationBarItem(
                    selected = tab == HomeTab.LIBRARY,
                    onClick = { tab = HomeTab.LIBRARY },
                    icon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
                    label = { Text(HomeTab.LIBRARY.label) },
                )
                NavigationBarItem(
                    selected = tab == HomeTab.PRAYER,
                    onClick = { tab = HomeTab.PRAYER },
                    icon = { Icon(Icons.Default.AccessTime, contentDescription = null) },
                    label = { Text(HomeTab.PRAYER.label) },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                HomeTab.QURAN -> QuranTab(onOpenSurah = onOpenSurah)
                HomeTab.ADHKAR -> AdhkarHomeTab(onOpenCategory = onOpenAdhkarCategory)
                HomeTab.DUAA -> DuaaTab()
                HomeTab.LIBRARY -> LibraryTab(onOpenVerse = { s, a -> onOpenSurah(s, a) })
                HomeTab.PRAYER -> PrayerTab()
            }
        }
    }

    if (settingsOpen) {
        SettingsSheet(onDismiss = { settingsOpen = false })
    }
}
