package com.quran.techcsl.data

/**
 * Strips Arabic diacritics/tatweel and folds alef variants together, so a search query typed
 * without diacritics (or with a different alef form, e.g. "اللة" instead of "اللّٰه") still
 * matches the fully-diacritized Quran text. Must mirror `normalize_arabic()` in
 * tools/build_quran_db.py exactly — that's what built the `searchText` column being matched
 * against.
 */
fun normalizeArabic(text: String): String {
    val diacritics = Regex("[ً-ٰٟۖ-ۭࣔ-ࣿـ]")
    val alefVariants = Regex("[آأإٱ]")
    return diacritics.replace(text, "").let { alefVariants.replace(it, "ا") }
}
