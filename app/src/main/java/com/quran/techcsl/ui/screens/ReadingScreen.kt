package com.quran.techcsl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.techcsl.data.QuranRepository
import com.quran.techcsl.data.entity.SurahEntity
import com.quran.techcsl.data.entity.VerseEntity
import com.quran.techcsl.data.user.UserDataRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingScreen(
    surahId: Int,
    startAyah: Int? = null,
    onBack: () -> Unit,
    onOpenTafsir: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val repo = remember { QuranRepository(context) }
    val userRepo = remember { UserDataRepository(context) }
    val scope = rememberCoroutineScope()

    var surah by remember { mutableStateOf<SurahEntity?>(null) }
    var verses by remember { mutableStateOf<List<VerseEntity>>(emptyList()) }
    val bookmarkedAyahs = remember { mutableStateMapOf<Int, Boolean>() }
    var noteDialogAyah by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(surahId) {
        surah = repo.surah(surahId)
        verses = repo.verses(surahId)
        verses.forEach { v -> bookmarkedAyahs[v.ayah] = userRepo.isBookmarked(surahId, v.ayah) }
        val jumpTo = startAyah ?: userRepo.lastPosition()?.takeIf { it.surah == surahId }?.ayah
        val index = verses.indexOfFirst { it.ayah == jumpTo }
        if (index >= 0) listState.scrollToItem(index)
    }

    // Persist the last-visible verse as the reading position, debounced so it isn't
    // written on every pixel of scroll.
    val firstVisibleFlow = remember(listState) { snapshotFlow { listState.firstVisibleItemIndex } }
    LaunchedEffect(firstVisibleFlow, surahId, verses) {
        firstVisibleFlow.conflate().collect { index ->
            val verse = verses.getOrNull(index) ?: return@collect
            delay(600)
            userRepo.savePosition(surahId, verse.ayah)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(surah?.nameArabic ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { onOpenTafsir(surahId) }) {
                        Icon(Icons.Default.MenuBook, contentDescription = "التفسير")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
        ) {
            items(verses, key = { it.ayah }) { verse ->
                val isBookmarked = bookmarkedAyahs[verse.ayah] ?: false
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = verse.textHafs + " ",
                        fontSize = 22.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "﴿${verse.ayah}﴾",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Row {
                        IconButton(onClick = {
                            scope.launch {
                                userRepo.toggleBookmark(surahId, verse.ayah)
                                bookmarkedAyahs[verse.ayah] = !isBookmarked
                            }
                        }) {
                            Icon(
                                if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "إشارة مرجعية",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                            )
                        }
                        IconButton(onClick = { noteDialogAyah = verse.ayah }) {
                            Icon(Icons.Default.NoteAdd, contentDescription = "إضافة ملاحظة")
                        }
                    }
                }
                HorizontalDivider(color = Color.Transparent, thickness = 8.dp)
            }
        }
    }

    val ayahForNote = noteDialogAyah
    if (ayahForNote != null) {
        var text by remember(ayahForNote) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { noteDialogAyah = null },
            title = { Text("ملاحظة على الآية $ayahForNote") },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 3, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) {
                        scope.launch { userRepo.addNote(surahId, ayahForNote, text) }
                    }
                    noteDialogAyah = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { noteDialogAyah = null }) { Text("إلغاء") }
            },
        )
    }
}
