package com.quran.techcsl.ui.theme

import androidx.compose.ui.graphics.Color

/** One curated color pairing, picked by hand per seed rather than algorithmically derived. */
data class ThemeSeed(
    val id: Int,
    val label: String,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val darkPrimary: Color,
    val darkSecondary: Color,
)

val themeSeeds = listOf(
    ThemeSeed(0, "أخضر", Color(0xFF2E7D32), Color(0xFF6D4C41), Color(0xFF81C784), Color(0xFFBCAAA4)),
    ThemeSeed(1, "أزرق", Color(0xFF1565C0), Color(0xFF00695C), Color(0xFF90CAF9), Color(0xFF80CBC4)),
    ThemeSeed(2, "كهرماني", Color(0xFF6D4C2F), Color(0xFF8D6E63), Color(0xFFD7B98E), Color(0xFFBCAAA4)),
    ThemeSeed(3, "عنّابي", Color(0xFF6A1B2A), Color(0xFF4A148C), Color(0xFFE6A5B0), Color(0xFFCE93D8)),
    ThemeSeed(4, "فيروزي", Color(0xFF00695C), Color(0xFF37474F), Color(0xFF80CBC4), Color(0xFFB0BEC5),
    ),
)

fun themeSeed(id: Int): ThemeSeed = themeSeeds.firstOrNull { it.id == id } ?: themeSeeds[0]
