package com.quran.techcsl.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import com.quran.techcsl.data.user.UserDataRepository

private val AppTypography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.withAmiri(),
        displayMedium = base.displayMedium.withAmiri(),
        displaySmall = base.displaySmall.withAmiri(),
        headlineLarge = base.headlineLarge.withAmiri(),
        headlineMedium = base.headlineMedium.withAmiri(),
        headlineSmall = base.headlineSmall.withAmiri(),
        titleLarge = base.titleLarge.withAmiri(),
        titleMedium = base.titleMedium.withAmiri(),
        titleSmall = base.titleSmall.withAmiri(),
        bodyLarge = base.bodyLarge.withAmiri(),
        bodyMedium = base.bodyMedium.withAmiri(),
        bodySmall = base.bodySmall.withAmiri(),
        labelLarge = base.labelLarge.withAlmarai(),
        labelMedium = base.labelMedium.withAlmarai(),
        labelSmall = base.labelSmall.withAlmarai(),
    )
}

private fun TextStyle.withAmiri() = copy(fontFamily = AppFonts.Amiri)
private fun TextStyle.withAlmarai() = copy(fontFamily = AppFonts.Almarai)

/**
 * Reads the user's saved seed color / dark-mode choice ([com.quran.techcsl.data.user.ThemeSettingsEntity])
 * and applies it, falling back to the default green seed + system dark mode before the setting
 * has loaded.
 */
@Composable
fun MyQuranTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    val settings by userRepo.themeSettingsFlow().collectAsState(initial = null)
    val systemDark = isSystemInDarkTheme()

    val darkTheme = when (settings?.darkMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val seed = themeSeed(settings?.seedId ?: 0)

    val colorScheme = if (darkTheme) {
        darkColorScheme(primary = seed.darkPrimary, secondary = seed.darkSecondary)
    } else {
        lightColorScheme(primary = seed.lightPrimary, secondary = seed.lightSecondary)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
