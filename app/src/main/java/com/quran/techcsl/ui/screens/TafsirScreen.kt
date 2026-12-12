package com.quran.techcsl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.techcsl.data.QuranRepository
import com.quran.techcsl.data.entity.SurahEntity
import com.quran.techcsl.data.entity.TafsirBookEntity
import com.quran.techcsl.data.entity.TafsirEntryEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirScreen(surahId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { QuranRepository(context) }
    var surah by remember { mutableStateOf<SurahEntity?>(null) }
    var books by remember { mutableStateOf<List<TafsirBookEntity>>(emptyList()) }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    var intro by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<TafsirEntryEntity>>(emptyList()) }
    var bookMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(surahId) {
        surah = repo.surah(surahId)
        books = repo.tafsirBooks()
        if (selectedBook == null) selectedBook = books.firstOrNull()?.id
    }

    LaunchedEffect(surahId, selectedBook) {
        val book = selectedBook ?: return@LaunchedEffect
        intro = repo.tafsirIntro(book, surahId)?.text
        entries = repo.tafsirEntriesForSurah(book, surahId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفسير ${surah?.nameArabic ?: ""}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    Box {
                        TextButton(onClick = { bookMenuOpen = true }) {
                            Text(books.firstOrNull { it.id == selectedBook }?.title ?: "اختر التفسير")
                        }
                        DropdownMenu(expanded = bookMenuOpen, onDismissRequest = { bookMenuOpen = false }) {
                            books.forEach { book ->
                                DropdownMenuItem(
                                    text = { Text(book.title) },
                                    onClick = { selectedBook = book.id; bookMenuOpen = false },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            val introText = intro
            if (!introText.isNullOrBlank()) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        Text(introText, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            items(entries) { entry ->
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Text(
                        text = if (entry.ayahStart == entry.ayahEnd) "آية ${entry.ayahStart}" else "آيات ${entry.ayahStart}-${entry.ayahEnd}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(entry.text, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
                }
            }
            if (entries.isEmpty() && introText.isNullOrBlank()) {
                item { Text("لا يوجد تفسير لهذه السورة في هذا الكتاب") }
            }
        }
    }
}
