package com.quran.techcsl.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.quran.techcsl.data.QuranRepository
import com.quran.techcsl.data.entity.SurahEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onOpenSurah: (Int) -> Unit, onOpenSearch: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { QuranRepository(context) }
    var surahs by remember { mutableStateOf<List<SurahEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        surahs = repo.surahs()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("قرآني") },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Default.Search, contentDescription = "بحث")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            items(surahs, key = { it.id }) { surah ->
                ListItem(
                    headlineContent = { Text(surah.nameArabic, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text("${surah.place} · ${surah.ayahCount} آية") },
                    trailingContent = { Text(surah.id.toString()) },
                    modifier = Modifier.clickable { onOpenSurah(surah.id) },
                )
                HorizontalDivider()
            }
        }
    }
}
