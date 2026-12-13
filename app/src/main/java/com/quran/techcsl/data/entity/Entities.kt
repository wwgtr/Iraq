package com.quran.techcsl.data.entity

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

/** One of the 114 surahs. */
@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val id: Int,
    val nameEnglish: String,
    val nameArabic: String,
    val ayahCount: Int,
    val place: String, // "Makkah" / "Madinah"
)

/** One verse, in both supported recitations (Hafs an Asim, Warsh an Nafi). */
@Entity(tableName = "verses", primaryKeys = ["surah", "ayah"])
data class VerseEntity(
    val surah: Int,
    val ayah: Int,
    val textHafs: String,
    val textWarsh: String,
    /** Flattened running index across the whole Quran (1-based), used by the FTS mapping table. */
    val flatIndex: Int,
)

/**
 * The KFGQPC/Hafs-Smart glyph-encoded text used for the real mushaf page layout (private-use-area
 * codepoints — must be rendered with the bundled HafsSmart font, see res/font/hafs_smart.ttf and
 * [com.quran.techcsl.ui.theme.AppFonts]).
 */
@Entity(tableName = "verses_mushaf", primaryKeys = ["surah", "ayah"])
data class VerseMushafEntity(
    val surah: Int,
    val ayah: Int,
    val textGlyph: String,
)

/**
 * Full-text index over the Quran text, for in-app search. Self-contained (not an
 * external-content table tied to [VerseEntity]) so the prebuilt asset database doesn't have to
 * reproduce Room's internal external-content FTS schema exactly.
 */
@Fts4
@Entity(tableName = "verses_fts")
data class VerseFtsEntity(
    /** Diacritics-stripped, alef-normalized form of [textHafs] — what MATCH queries run
     *  against. See `normalize_arabic()` in tools/build_quran_db.py and the matching
     *  `normalizeArabic()` Kotlin function used to normalize the user's typed query. */
    val searchText: String,
    val surah: Int,
    val ayah: Int,
    val textHafs: String,
    val textWarsh: String,
    val flatIndex: Int,
)

/** One segment of a mushaf page: a page can be made of more than one (surah, start, end) run. */
@Entity(tableName = "page_segments")
data class PageSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val riwayah: String, // "hafs" or "warsh"
    val page: Int, // 1-based page number
    val seq: Int, // order within the page
    val surah: Int,
    val ayahStart: Int,
    val ayahEnd: Int,
)

@Entity(tableName = "juz_ranges")
data class JuzRangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val juz: Int, // 1..30
    val surah: Int,
    val ayahStart: Int,
    val ayahEnd: Int,
)

@Entity(tableName = "hizb_quarters")
data class HizbQuarterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quarterIndex: Int, // 0-based, 240 total
    val surah: Int,
    val ayah: Int,
)

@Entity(tableName = "sajdah_verses")
data class SajdahVerseEntity(
    @PrimaryKey val surah: Int,
    val ayah: Int,
)

@Entity(tableName = "tafsir_books")
data class TafsirBookEntity(
    @PrimaryKey val id: String, // "mizan", "amthal", "majma", "noor", "akhar"
    val title: String,
    val author: String,
)

@Entity(tableName = "tafsir_entries", primaryKeys = ["bookId", "surah", "ayahStart"])
data class TafsirEntryEntity(
    val bookId: String,
    val surah: Int,
    val ayahStart: Int,
    val ayahEnd: Int,
    val text: String,
)

@Entity(tableName = "tafsir_intros", primaryKeys = ["bookId", "surah"])
data class TafsirIntroEntity(
    val bookId: String,
    val surah: Int,
    val text: String,
)
