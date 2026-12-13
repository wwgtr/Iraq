package com.quran.techcsl.data.user

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A category a bookmark can belong to (user-creatable; "default" always exists). */
@Entity(tableName = "bookmark_categories")
data class BookmarkCategoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val colorArgb: Long,
)

/** A saved verse. One bookmark per (surah, ayah) — adding again just updates it. */
@Entity(tableName = "verse_bookmarks")
data class VerseBookmarkEntity(
    @PrimaryKey val id: String,
    val surah: Int,
    val ayah: Int,
    val categoryId: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/** A free-text note attached to a verse. A verse can have several. */
@Entity(tableName = "verse_notes")
data class VerseNoteEntity(
    @PrimaryKey val id: String,
    val surah: Int,
    val ayah: Int,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Where the user left off reading. Single row, id is always 0. */
@Entity(tableName = "reading_position")
data class ReadingPositionEntity(
    @PrimaryKey val id: Int = 0,
    val surah: Int,
    val ayah: Int,
    val updatedAt: Long,
)

/**
 * Daily tasbeeh/repeat progress for one adhkar item. `dayKey` is "yyyy-MM-dd" in the device's
 * local time zone, so progress naturally resets at local midnight without a background job.
 */
@Entity(tableName = "adhkar_progress", primaryKeys = ["itemId", "dayKey"])
data class AdhkarProgressEntity(
    val itemId: String,
    val dayKey: String,
    val count: Int,
)

/** A favorited du'a (saved by id, from the bundled duaas.json). */
@Entity(tableName = "duaa_favorites")
data class DuaaFavoriteEntity(
    @PrimaryKey val duaaId: String,
    val addedAt: Long,
)

/** The user's appearance choices. Single row, id is always 0. */
@Entity(tableName = "theme_settings")
data class ThemeSettingsEntity(
    @PrimaryKey val id: Int = 0,
    val seedId: Int = 0,
    val darkMode: String = "system", // "system" | "light" | "dark"
    val useMushafFont: Boolean = false,
)

/** The user's prayer-time city/method/notification choice. Single row, id is always 0. */
@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
    @PrimaryKey val id: Int = 0,
    val cityIndex: Int = 2, // بغداد
    val methodIndex: Int = 0, // الجعفري
    val customLat: Double? = null,
    val customLng: Double? = null,
    val customName: String? = null,
    val notificationsEnabled: Boolean = false,
)
