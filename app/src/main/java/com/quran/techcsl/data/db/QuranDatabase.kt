package com.quran.techcsl.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.quran.techcsl.data.dao.*
import com.quran.techcsl.data.entity.*

/**
 * The whole Quran text, mushaf layout, tafsir and search index, pre-built once (see
 * tools/build_quran_db.py) and bundled as a read-only asset. This replaces the Flutter app's
 * bundled JSON files — one `.db` instead of dozens of `.json`/`.json.gz` assets parsed at
 * runtime.
 */
@Database(
    entities = [
        SurahEntity::class,
        VerseEntity::class,
        VerseMushafEntity::class,
        VerseFtsEntity::class,
        PageSegmentEntity::class,
        JuzRangeEntity::class,
        HizbQuarterEntity::class,
        SajdahVerseEntity::class,
        TafsirBookEntity::class,
        TafsirEntryEntity::class,
        TafsirIntroEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun surahDao(): SurahDao
    abstract fun verseDao(): VerseDao
    abstract fun pageDao(): PageDao
    abstract fun juzHizbDao(): JuzHizbDao
    abstract fun tafsirDao(): TafsirDao

    companion object {
        @Volatile private var instance: QuranDatabase? = null

        fun get(context: Context): QuranDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "quran.db",
                )
                    .createFromAsset("database/quran.db")
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
