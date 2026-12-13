package com.quran.techcsl.data.user

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private fun todayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

class UserDataRepository(context: Context) {
    private val db = UserDatabase.get(context)
    private val bookmarkDao = db.bookmarkDao()
    private val noteDao = db.noteDao()
    private val positionDao = db.readingPositionDao()
    private val adhkarDao = db.adhkarProgressDao()
    private val duaaDao = db.duaaFavoriteDao()
    private val prayerDao = db.prayerSettingsDao()
    private val themeDao = db.themeSettingsDao()

    // ── Bookmarks ────────────────────────────────────────────────────────
    fun categoriesFlow(): Flow<List<BookmarkCategoryEntity>> = bookmarkDao.categoriesFlow()

    suspend fun ensureDefaultCategories() {
        if (bookmarkDao.hasDefaultCategory() == 0) {
            DefaultBookmarkCategories.all.forEach { bookmarkDao.upsertCategory(it) }
        }
    }

    fun bookmarksFlow(): Flow<List<VerseBookmarkEntity>> = bookmarkDao.bookmarksFlow()

    suspend fun isBookmarked(surah: Int, ayah: Int): Boolean =
        bookmarkDao.bookmarkFor(surah, ayah) != null

    suspend fun toggleBookmark(surah: Int, ayah: Int, categoryId: String = "default") {
        val existing = bookmarkDao.bookmarkFor(surah, ayah)
        if (existing != null) {
            bookmarkDao.deleteBookmark(surah, ayah)
        } else {
            val now = System.currentTimeMillis()
            bookmarkDao.upsertBookmark(
                VerseBookmarkEntity(
                    id = UUID.randomUUID().toString(),
                    surah = surah,
                    ayah = ayah,
                    categoryId = categoryId,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
    }

    suspend fun addCategory(title: String, colorArgb: Long) {
        bookmarkDao.upsertCategory(
            BookmarkCategoryEntity(id = UUID.randomUUID().toString(), title = title, colorArgb = colorArgb),
        )
    }

    suspend fun deleteCategory(id: String) {
        bookmarkDao.reassignBookmarksToDefault(id)
        bookmarkDao.deleteCategory(id)
    }

    // ── Notes ────────────────────────────────────────────────────────────
    fun notesFlow(): Flow<List<VerseNoteEntity>> = noteDao.notesFlow()
    fun notesForVerseFlow(surah: Int, ayah: Int): Flow<List<VerseNoteEntity>> =
        noteDao.notesForVerseFlow(surah, ayah)

    suspend fun addNote(surah: Int, ayah: Int, text: String) {
        val now = System.currentTimeMillis()
        noteDao.upsertNote(
            VerseNoteEntity(
                id = UUID.randomUUID().toString(),
                surah = surah,
                ayah = ayah,
                text = text,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun updateNote(note: VerseNoteEntity, newText: String) {
        noteDao.upsertNote(note.copy(text = newText, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(id: String) = noteDao.deleteNote(id)

    // ── Reading position ─────────────────────────────────────────────────
    fun positionFlow(): Flow<ReadingPositionEntity?> = positionDao.positionFlow()

    suspend fun lastPosition(): ReadingPositionEntity? = positionDao.position()

    suspend fun savePosition(surah: Int, ayah: Int) {
        positionDao.savePosition(ReadingPositionEntity(surah = surah, ayah = ayah, updatedAt = System.currentTimeMillis()))
    }

    // ── Adhkar progress (resets daily by local date, no background job needed) ─────────────
    fun todaysProgressFlow(): Flow<List<AdhkarProgressEntity>> = adhkarDao.progressForDayFlow(todayKey())

    suspend fun incrementAdhkar(itemId: String, target: Int): Int {
        val key = todayKey()
        val current = (adhkarDao.countFor(itemId, key) ?: 0)
        val next = (current + 1).coerceAtMost(target)
        adhkarDao.upsert(AdhkarProgressEntity(itemId = itemId, dayKey = key, count = next))
        adhkarDao.pruneOtherDays(key)
        return next
    }

    suspend fun resetAdhkar(itemId: String) {
        adhkarDao.upsert(AdhkarProgressEntity(itemId = itemId, dayKey = todayKey(), count = 0))
    }

    // ── Du'a favorites ───────────────────────────────────────────────────
    fun favoriteDuaaIdsFlow(): Flow<List<String>> = duaaDao.favoriteIdsFlow()

    suspend fun toggleDuaaFavorite(duaaId: String) {
        val current = duaaDao.favoriteIdsFlow().first()
        if (duaaId in current) {
            duaaDao.remove(duaaId)
        } else {
            duaaDao.add(DuaaFavoriteEntity(duaaId = duaaId, addedAt = System.currentTimeMillis()))
        }
    }

    // ── Prayer-time settings ─────────────────────────────────────────────
    fun prayerSettingsFlow(): Flow<PrayerSettingsEntity> =
        prayerDao.settingsFlow().map { it ?: PrayerSettingsEntity() }

    suspend fun prayerSettings(): PrayerSettingsEntity = prayerDao.settings() ?: PrayerSettingsEntity()

    suspend fun savePrayerSettings(settings: PrayerSettingsEntity) = prayerDao.save(settings)

    // ── Appearance ───────────────────────────────────────────────────────
    fun themeSettingsFlow(): Flow<ThemeSettingsEntity> =
        themeDao.settingsFlow().map { it ?: ThemeSettingsEntity() }

    suspend fun saveThemeSettings(settings: ThemeSettingsEntity) = themeDao.save(settings)
}
