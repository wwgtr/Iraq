package com.quran.techcsl.data

import android.content.Context
import com.quran.techcsl.data.db.QuranDatabase
import com.quran.techcsl.data.entity.SurahEntity
import com.quran.techcsl.data.entity.VerseEntity
import com.quran.techcsl.data.entity.VerseMushafEntity

/** Thin facade over the Room DAOs — the single place the UI layer talks to for Quran data. */
class QuranRepository(context: Context) {
    private val db = QuranDatabase.get(context)

    suspend fun surahs(): List<SurahEntity> = db.surahDao().all()

    suspend fun surah(id: Int): SurahEntity? = db.surahDao().byId(id)

    suspend fun verses(surah: Int, warsh: Boolean = false): List<VerseEntity> =
        db.verseDao().versesOf(surah)

    /** The mushaf-accurate, page-layout text (PUA glyph codepoints — needs the HafsSmart font). */
    suspend fun mushafVerses(surah: Int): List<VerseMushafEntity> = db.verseDao().mushafVersesOf(surah)

    suspend fun search(query: String): List<VerseEntity> {
        val sanitized = normalizeArabic(query.trim()).replace("\"", "")
        if (sanitized.isEmpty()) return emptyList()
        return db.verseDao().search("\"$sanitized*\"").map {
            VerseEntity(it.surah, it.ayah, it.textHafs, it.textWarsh, it.flatIndex)
        }
    }

    suspend fun tafsir(bookId: String, surah: Int, ayah: Int) =
        db.tafsirDao().entryFor(bookId, surah, ayah)

    suspend fun tafsirBooks() = db.tafsirDao().books()

    suspend fun tafsirIntro(bookId: String, surah: Int) = db.tafsirDao().intro(bookId, surah)

    suspend fun tafsirEntriesForSurah(bookId: String, surah: Int) =
        db.tafsirDao().entriesForSurah(bookId, surah)
}
