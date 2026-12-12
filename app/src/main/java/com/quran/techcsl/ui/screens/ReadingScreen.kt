package com.quran.techcsl.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingScreen(surahId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { QuranRepository(context) }
    var surah by remember { mutableStateOf<SurahEntity?>(null) }
    var verses by remember { mutableStateOf<List<VerseEntity>>(emptyList()) }

    LaunchedEffect(surahId) {
        surah = repo.surah(surahId)
        verses = repo.verses(surahId)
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
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
        ) {
            items(verses, key = { it.ayah }) { verse ->
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = verse.textHafs + " ",
                        fontSize = 22.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "﴿${verse.ayah}﴾",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                HorizontalDivider(color = Color.Transparent, thickness = 8.dp)
            }
        }
    }
}
