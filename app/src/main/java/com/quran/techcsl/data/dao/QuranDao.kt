package com.quran.techcsl.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.quran.techcsl.data.entity.*

@Dao
interface SurahDao {
    @Query("SELECT * FROM surahs ORDER BY id")
    suspend fun all(): List<SurahEntity>

    @Query("SELECT * FROM surahs WHERE id = :id")
    suspend fun byId(id: Int): SurahEntity?
}

@Dao
interface VerseDao {
    @Query("SELECT * FROM verses WHERE surah = :surah ORDER BY ayah")
    suspend fun versesOf(surah: Int): List<VerseEntity>

    @Query("SELECT * FROM verses WHERE surah = :surah AND ayah = :ayah")
    suspend fun verse(surah: Int, ayah: Int): VerseEntity?

    @Query("SELECT * FROM verses_mushaf WHERE surah = :surah ORDER BY ayah")
    suspend fun mushafVersesOf(surah: Int): List<VerseMushafEntity>

    @Query("SELECT * FROM verses_fts WHERE verses_fts MATCH :query LIMIT 200")
    suspend fun search(query: String): List<VerseFtsEntity>
}

@Dao
interface PageDao {
    @Query("SELECT * FROM page_segments WHERE riwayah = :riwayah AND page = :page ORDER BY seq")
    suspend fun page(riwayah: String, page: Int): List<PageSegmentEntity>

    @Query("SELECT MAX(page) FROM page_segments WHERE riwayah = :riwayah")
    suspend fun pageCount(riwayah: String): Int
}

@Dao
interface JuzHizbDao {
    @Query("SELECT * FROM juz_ranges WHERE juz = :juz ORDER BY surah, ayahStart")
    suspend fun juz(juz: Int): List<JuzRangeEntity>

    @Query("SELECT * FROM hizb_quarters ORDER BY quarterIndex")
    suspend fun hizbQuarters(): List<HizbQuarterEntity>

    @Query("SELECT * FROM sajdah_verses")
    suspend fun sajdahVerses(): List<SajdahVerseEntity>
}

@Dao
interface TafsirDao {
    @Query("SELECT * FROM tafsir_books")
    suspend fun books(): List<TafsirBookEntity>

    @Query(
        """
        SELECT * FROM tafsir_entries
        WHERE bookId = :bookId AND surah = :surah AND ayahStart <= :ayah AND ayahEnd >= :ayah
        LIMIT 1
        """
    )
    suspend fun entryFor(bookId: String, surah: Int, ayah: Int): TafsirEntryEntity?

    @Query("SELECT * FROM tafsir_intros WHERE bookId = :bookId AND surah = :surah")
    suspend fun intro(bookId: String, surah: Int): TafsirIntroEntity?

    @Query("SELECT * FROM tafsir_entries WHERE bookId = :bookId AND surah = :surah ORDER BY ayahStart")
    suspend fun entriesForSurah(bookId: String, surah: Int): List<TafsirEntryEntity>
}
