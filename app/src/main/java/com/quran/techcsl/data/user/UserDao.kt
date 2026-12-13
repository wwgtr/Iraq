package com.quran.techcsl.data.user

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmark_categories ORDER BY (id = 'default') DESC, title")
    fun categoriesFlow(): Flow<List<BookmarkCategoryEntity>>

    @Query("SELECT COUNT(*) FROM bookmark_categories WHERE id = 'default'")
    suspend fun hasDefaultCategory(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: BookmarkCategoryEntity)

    @Query("DELETE FROM bookmark_categories WHERE id = :id AND id != 'default'")
    suspend fun deleteCategory(id: String)

    @Query("UPDATE verse_bookmarks SET categoryId = 'default' WHERE categoryId = :id")
    suspend fun reassignBookmarksToDefault(id: String)

    @Query("SELECT * FROM verse_bookmarks ORDER BY updatedAt DESC")
    fun bookmarksFlow(): Flow<List<VerseBookmarkEntity>>

    @Query("SELECT * FROM verse_bookmarks WHERE surah = :surah AND ayah = :ayah LIMIT 1")
    suspend fun bookmarkFor(surah: Int, ayah: Int): VerseBookmarkEntity?

    @Upsert
    suspend fun upsertBookmark(bookmark: VerseBookmarkEntity)

    @Query("DELETE FROM verse_bookmarks WHERE surah = :surah AND ayah = :ayah")
    suspend fun deleteBookmark(surah: Int, ayah: Int)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM verse_notes ORDER BY updatedAt DESC")
    fun notesFlow(): Flow<List<VerseNoteEntity>>

    @Query("SELECT * FROM verse_notes WHERE surah = :surah AND ayah = :ayah ORDER BY createdAt")
    fun notesForVerseFlow(surah: Int, ayah: Int): Flow<List<VerseNoteEntity>>

    @Upsert
    suspend fun upsertNote(note: VerseNoteEntity)

    @Query("DELETE FROM verse_notes WHERE id = :id")
    suspend fun deleteNote(id: String)
}

@Dao
interface ReadingPositionDao {
    @Query("SELECT * FROM reading_position WHERE id = 0 LIMIT 1")
    fun positionFlow(): Flow<ReadingPositionEntity?>

    @Query("SELECT * FROM reading_position WHERE id = 0 LIMIT 1")
    suspend fun position(): ReadingPositionEntity?

    @Upsert
    suspend fun savePosition(position: ReadingPositionEntity)
}

@Dao
interface AdhkarProgressDao {
    @Query("SELECT * FROM adhkar_progress WHERE dayKey = :dayKey")
    fun progressForDayFlow(dayKey: String): Flow<List<AdhkarProgressEntity>>

    @Query("SELECT count FROM adhkar_progress WHERE itemId = :itemId AND dayKey = :dayKey")
    suspend fun countFor(itemId: String, dayKey: String): Int?

    @Upsert
    suspend fun upsert(progress: AdhkarProgressEntity)

    @Query("DELETE FROM adhkar_progress WHERE dayKey != :keepDayKey")
    suspend fun pruneOtherDays(keepDayKey: String)
}

@Dao
interface ThemeSettingsDao {
    @Query("SELECT * FROM theme_settings WHERE id = 0 LIMIT 1")
    fun settingsFlow(): Flow<ThemeSettingsEntity?>

    @Upsert
    suspend fun save(settings: ThemeSettingsEntity)
}

@Dao
interface PrayerSettingsDao {
    @Query("SELECT * FROM prayer_settings WHERE id = 0 LIMIT 1")
    fun settingsFlow(): Flow<PrayerSettingsEntity?>

    @Query("SELECT * FROM prayer_settings WHERE id = 0 LIMIT 1")
    suspend fun settings(): PrayerSettingsEntity?

    @Upsert
    suspend fun save(settings: PrayerSettingsEntity)
}

@Dao
interface DuaaFavoriteDao {
    @Query("SELECT duaaId FROM duaa_favorites")
    fun favoriteIdsFlow(): Flow<List<String>>

    @Upsert
    suspend fun add(favorite: DuaaFavoriteEntity)

    @Query("DELETE FROM duaa_favorites WHERE duaaId = :duaaId")
    suspend fun remove(duaaId: String)

    @Delete
    suspend fun delete(favorite: DuaaFavoriteEntity)
}
