package com.quran.techcsl.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.quran.techcsl.R

object AppFonts {
    /** The app's everyday Arabic UI/reading font — clearer for sustained reading than the system default. */
    val Amiri = FontFamily(
        Font(R.font.amiri_regular, FontWeight.Normal),
        Font(R.font.amiri_bold, FontWeight.Bold),
    )

    /** A rounder, more modern companion face used for short UI labels (buttons, chips, nav). */
    val Almarai = FontFamily(
        Font(R.font.almarai_regular, FontWeight.Normal),
        Font(R.font.almarai_bold, FontWeight.Bold),
    )

    /**
     * The KFGQPC Hafs-Smart mushaf font — only renders correctly against the private-use-area
     * glyph text in `verses_mushaf` ([com.quran.techcsl.data.entity.VerseMushafEntity]), not
     * plain diacritized Unicode text.
     */
    val HafsSmart = FontFamily(Font(R.font.hafs_smart, FontWeight.Normal))
}
