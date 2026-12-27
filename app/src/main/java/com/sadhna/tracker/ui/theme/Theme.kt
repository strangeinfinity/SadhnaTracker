package com.sadhna.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.sadhna.tracker.data.local.ThemeMode

private val LocalSadhnaColors = staticCompositionLocalOf { LightPaperColors }

object SadhnaTheme {
    val colors: SadhnaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSadhnaColors.current
}

private fun SadhnaColors.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = primaryAccent,
        onPrimary = Color(0xFF28160F),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = goldAccent,
        onSecondary = Color(0xFF2B1C06),
        secondaryContainer = goldContainer,
        onSecondaryContainer = inkPrimary,
        tertiary = kumkumMet,
        onTertiary = Color(0xFF2B110B),
        tertiaryContainer = kumkumContainer,
        onTertiaryContainer = onKumkumContainer,
        background = paperCanvas,
        onBackground = inkPrimary,
        surface = paperSheet,
        onSurface = inkPrimary,
        surfaceVariant = paperParchment,
        onSurfaceVariant = inkSecondary,
        outline = paperBorder,
        outlineVariant = paperRule,
        error = errorCrimson,
        onError = Color(0xFF2E0B08),
        errorContainer = errorContainer,
        onErrorContainer = errorCrimson,
        inverseSurface = Color(0xFF362823),
        inverseOnSurface = inkPrimary,
        inversePrimary = goldAccent
    )
} else {
    lightColorScheme(
        primary = primaryAccent,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = goldAccent,
        onSecondary = inkPrimary,
        secondaryContainer = goldContainer,
        onSecondaryContainer = inkPrimary,
        tertiary = kumkumMet,
        onTertiary = Color.White,
        tertiaryContainer = kumkumContainer,
        onTertiaryContainer = onKumkumContainer,
        background = paperCanvas,
        onBackground = inkPrimary,
        surface = paperSheet,
        onSurface = inkPrimary,
        surfaceVariant = paperParchment,
        onSurfaceVariant = inkSecondary,
        outline = paperBorder,
        outlineVariant = paperRule,
        error = errorCrimson,
        onError = Color.White,
        errorContainer = errorContainer,
        onErrorContainer = errorCrimson,
        inverseSurface = Color(0xFF311F1A),
        inverseOnSurface = Color(0xFFFDF8F5),
        inversePrimary = goldAccent
    )
}

@Composable
fun SadhnaTrackerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val sadhnaColors = if (useDark) DarkPaperColors else LightPaperColors

    CompositionLocalProvider(LocalSadhnaColors provides sadhnaColors) {
        MaterialTheme(
            colorScheme = sadhnaColors.toMaterialColorScheme(),
            typography = SadhnaTypography,
            content = content
        )
    }
}
