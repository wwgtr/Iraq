package com.quran.techcsl.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.quran.techcsl.data.QuranRepository
import com.quran.techcsl.data.entity.VerseEntity
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(onBack: () -> Unit, onOpenSurah: (Int) -> Unit) {
    val context = LocalContext.current
    val repo = remember { QuranRepository(context) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<VerseEntity>>(emptyList()) }

    LaunchedEffect(query) {
        delay(250) // debounce
        results = repo.search(query)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("ابحث في القرآن...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            items(results, key = { it.flatIndex }) { verse ->
                ListItem(
                    headlineContent = { Text(verse.textHafs) },
                    supportingContent = { Text("سورة ${verse.surah} · آية ${verse.ayah}") },
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clickable { onOpenSurah(verse.surah) },
                )
                HorizontalDivider()
            }
        }
    }
}
