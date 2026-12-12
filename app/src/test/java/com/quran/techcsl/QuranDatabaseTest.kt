package com.quran.techcsl

import androidx.test.core.app.ApplicationProvider
import com.quran.techcsl.data.QuranRepository
import com.quran.techcsl.data.db.QuranDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Opens the real prepackaged `assets/database/quran.db` through Room, on the JVM via
 * Robolectric — no emulator needed. This is the one thing a plain `assembleDebug` build can't
 * catch: Room validates the asset's on-disk schema against what the `@Entity`/`@Fts4` classes
 * expect, and throws at runtime (not at compile time) if they don't match exactly.
 *
 * Pinned to API 34: Robolectric 4.14.1 doesn't ship a shadow framework for the app's real
 * compileSdk/targetSdk (36) yet. This only affects which Android version this JVM test
 * simulates — the app itself still targets/compiles against 36.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuranDatabaseTest {

    @Test
    fun `opens and has all 114 surahs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        val db = QuranDatabase.get(context)
        val surahs = db.surahDao().all()
        assertEquals(114, surahs.size)
        assertEquals("الفاتحة", surahs.first().nameArabic)
    }

    @Test
    fun `al-Fatiha has 7 verses`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        val db = QuranDatabase.get(context)
        val verses = db.verseDao().versesOf(1)
        assertEquals(7, verses.size)
        assertTrue(verses.first().textHafs.contains("بِسْمِ"))
    }

    @Test
    fun `search finds a common word typed without diacritics`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        val repo = QuranRepository(context)
        val results = repo.search("الرحمن")
        assertTrue(results.isNotEmpty())
    }

    @Test
    fun `tafsir entries exist for al-Fatiha`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<MyQuranApp>()
        val db = QuranDatabase.get(context)
        val books = db.tafsirDao().books()
        assertTrue(books.isNotEmpty())
        val entry = db.tafsirDao().entryFor(books.first().id, 1, 1)
        assertTrue(entry != null)
    }
}
