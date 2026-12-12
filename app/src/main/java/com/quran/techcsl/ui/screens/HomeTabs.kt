package com.quran.techcsl.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.techcsl.data.QuranRepository
import com.quran.techcsl.data.content.AdhkarCategory
import com.quran.techcsl.data.content.AdhkarContent
import com.quran.techcsl.data.content.Duaa
import com.quran.techcsl.data.content.DuaaContent
import com.quran.techcsl.data.entity.SurahEntity
import com.quran.techcsl.data.user.ReadingPositionEntity
import com.quran.techcsl.data.user.UserDataRepository
import com.quran.techcsl.data.user.VerseBookmarkEntity
import com.quran.techcsl.data.user.VerseNoteEntity
import kotlinx.coroutines.launch

// ── قائمة السور + متابعة القراءة ────────────────────────────────────────────

@Composable
fun QuranTab(onOpenSurah: (Int, Int?) -> Unit) {
    val context = LocalContext.current
    val repo = remember { QuranRepository(context) }
    val userRepo = remember { UserDataRepository(context) }
    var surahs by remember { mutableStateOf<List<SurahEntity>>(emptyList()) }
    val lastPosition by userRepo.positionFlow().collectAsState(initial = null)

    LaunchedEffect(Unit) { surahs = repo.surahs() }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        val pos = lastPosition
        if (pos != null) {
            item {
                ContinueReadingCard(pos, onClick = { onOpenSurah(pos.surah, pos.ayah) })
            }
        }
        items(surahs, key = { it.id }) { surah ->
            ListItem(
                headlineContent = { Text(surah.nameArabic, style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("${surah.place} · ${surah.ayahCount} آية") },
                trailingContent = { Text(surah.id.toString()) },
                modifier = Modifier.clickable { onOpenSurah(surah.id, null) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun ContinueReadingCard(position: ReadingPositionEntity, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(16.dp).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("متابعة القراءة", fontWeight = FontWeight.Bold)
                Text("سورة ${position.surah} · آية ${position.ayah}", style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronLeft, contentDescription = null)
        }
    }
}

// ── الأذكار ──────────────────────────────────────────────────────────────

@Composable
fun AdhkarHomeTab(onOpenCategory: (String) -> Unit) {
    val context = LocalContext.current
    var categories by remember { mutableStateOf<List<AdhkarCategory>>(emptyList()) }

    LaunchedEffect(Unit) { categories = AdhkarContent.categories(context) }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(categories, key = { it.id }) { cat ->
            ListItem(
                headlineContent = { Text(cat.title, style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text("${cat.items.size} ذكر") },
                modifier = Modifier.clickable { onOpenCategory(cat.id) },
            )
            HorizontalDivider()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarCategoryScreen(categoryId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    var category by remember { mutableStateOf<AdhkarCategory?>(null) }
    val progress by userRepo.todaysProgressFlow().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    LaunchedEffect(categoryId) {
        category = AdhkarContent.categories(context).firstOrNull { it.id == categoryId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category?.title ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize().padding(12.dp)) {
            items(category?.items ?: emptyList(), key = { it.id }) { dhikr ->
                val count = progress.firstOrNull { it.itemId == dhikr.id }?.count ?: 0
                val done = count >= dhikr.repeat
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(dhikr.text, style = MaterialTheme.typography.bodyLarge, lineHeight = 30.sp)
                        dhikr.reference?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$count / ${dhikr.repeat}", fontWeight = FontWeight.Bold)
                            Row {
                                if (count > 0) {
                                    IconButton(onClick = { scope.launch { userRepo.resetAdhkar(dhikr.id) } }) {
                                        Icon(Icons.Default.Refresh, contentDescription = "إعادة")
                                    }
                                }
                                FilledTonalButton(
                                    enabled = !done,
                                    onClick = { scope.launch { userRepo.incrementAdhkar(dhikr.id, dhikr.repeat) } },
                                ) {
                                    Text(if (done) "تم" else "سبّح")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── الأدعية ──────────────────────────────────────────────────────────────

@Composable
fun DuaaTab() {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    var duaas by remember { mutableStateOf<List<Duaa>>(emptyList()) }
    var categories by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    val favorites by userRepo.favoriteDuaaIdsFlow().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        duaas = DuaaContent.all(context)
        categories = DuaaContent.categories(context)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("الكل") },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        val visible = duaas.filter { selectedCategory == null || it.category == selectedCategory }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(visible, key = { it.id }) { duaa ->
                val isFav = duaa.id in favorites
                val expanded = expandedId == duaa.id
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                        .clickable { expandedId = if (expanded) null else duaa.id },
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(duaa.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { scope.launch { userRepo.toggleDuaaFavorite(duaa.id) } }) {
                                Icon(
                                    if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "مفضلة",
                                    tint = if (isFav) MaterialTheme.colorScheme.error else LocalContentColor.current,
                                )
                            }
                        }
                        Text(
                            text = duaa.text,
                            maxLines = if (expanded) Int.MAX_VALUE else 3,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

// ── المحفوظات: الإشارات المرجعية + الملاحظات ─────────────────────────────

@Composable
fun LibraryTab(onOpenVerse: (Int, Int) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الإشارات المرجعية") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الملاحظات") })
        }
        if (tab == 0) BookmarksList(onOpenVerse) else NotesList(onOpenVerse)
    }
}

@Composable
private fun BookmarksList(onOpenVerse: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    val bookmarks by userRepo.bookmarksFlow().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    if (bookmarks.isEmpty()) {
        EmptyHint("لا توجد إشارات مرجعية بعد")
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(bookmarks, key = { it.id }) { b: VerseBookmarkEntity ->
            ListItem(
                headlineContent = { Text("سورة ${b.surah} — آية ${b.ayah}") },
                trailingContent = {
                    IconButton(onClick = { scope.launch { userRepo.toggleBookmark(b.surah, b.ayah) } }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف")
                    }
                },
                modifier = Modifier.clickable { onOpenVerse(b.surah, b.ayah) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun NotesList(onOpenVerse: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    val notes by userRepo.notesFlow().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    if (notes.isEmpty()) {
        EmptyHint("لا توجد ملاحظات بعد")
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(notes, key = { it.id }) { n: VerseNoteEntity ->
            ListItem(
                headlineContent = { Text("سورة ${n.surah} — آية ${n.ayah}") },
                supportingContent = { Text(n.text, maxLines = 2) },
                trailingContent = {
                    IconButton(onClick = { scope.launch { userRepo.deleteNote(n.id) } }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف")
                    }
                },
                modifier = Modifier.clickable { onOpenVerse(n.surah, n.ayah) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.outline)
    }
}
