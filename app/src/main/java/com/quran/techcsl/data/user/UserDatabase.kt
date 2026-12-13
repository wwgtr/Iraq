package com.quran.techcsl.data.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's own writable data: bookmarks, notes, reading position, adhkar progress, du'a
 * favorites. Kept separate from [com.quran.techcsl.data.db.QuranDatabase], which is a read-only
 * prepackaged asset — mixing a writable table into that database would make Room's `createFromAsset`
 * schema check a moving target.
 */
@Database(
    entities = [
        BookmarkCategoryEntity::class,
        VerseBookmarkEntity::class,
        VerseNoteEntity::class,
        ReadingPositionEntity::class,
        AdhkarProgressEntity::class,
        DuaaFavoriteEntity::class,
        PrayerSettingsEntity::class,
        ThemeSettingsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun noteDao(): NoteDao
    abstract fun readingPositionDao(): ReadingPositionDao
    abstract fun adhkarProgressDao(): AdhkarProgressDao
    abstract fun duaaFavoriteDao(): DuaaFavoriteDao
    abstract fun prayerSettingsDao(): PrayerSettingsDao
    abstract fun themeSettingsDao(): ThemeSettingsDao

    companion object {
        @Volatile private var instance: UserDatabase? = null

        fun get(context: Context): UserDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    UserDatabase::class.java,
                    "user_data.db",
                ).build().also { instance = it }
            }
    }
}

/** Default bookmark categories, seeded once on first run — mirrors the Flutter app's own set. */
object DefaultBookmarkCategories {
    val all = listOf(
        BookmarkCategoryEntity(id = "default", title = "عام", colorArgb = 0xFF2196F3),
        BookmarkCategoryEntity(id = "memorization", title = "حفظ", colorArgb = 0xFF4CAF50),
        BookmarkCategoryEntity(id = "review", title = "مراجعة", colorArgb = 0xFFFF9800),
        BookmarkCategoryEntity(id = "tafsir", title = "تفسير", colorArgb = 0xFF9C27B0),
    )
}
