// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF7C3AED),                 // violet-600
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE9FE),        // violet-100
    onPrimaryContainer = Color(0xFF6D28D9),      // violet-700
    inversePrimary = Color(0xFFA78BFA),          // violet-400

    secondary = Color(0xFFC026D3),               // fuchsia-600
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFAE8FF),      // fuchsia-100
    onSecondaryContainer = Color(0xFF86198F),    // fuchsia-800

    tertiary = Color(0xFFDB2777),                // pink-600
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),       // pink-100
    onTertiaryContainer = Color(0xFF9D174D),     // pink-800

    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111827),            // gray-900
    surface = Color(0xFFF8FAFC),                 // slate-50
    onSurface = Color(0xFF111827),

    surfaceVariant = Color(0xFFF1F5F9),          // slate-100
    onSurfaceVariant = Color(0xFF475569),        // slate-600

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),     // slate-50
    surfaceContainer = Color(0xFFF1F5F9),        // slate-100
    surfaceContainerHigh = Color(0xFFE2E8F0),    // slate-200
    surfaceContainerHighest = Color(0xFFCBD5E1), // slate-300

    surfaceDim = Color(0xFFE2E8F0),              // slate-200
    surfaceBright = Color(0xFFFFFFFF),

    outline = Color(0xFFE5E7EB),                 // gray-200
    outlineVariant = Color(0xFFF1F5F9),          // slate-100

    error = Color(0xFFDC2626),                   // red-600
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),          // red-100
    onErrorContainer = Color(0xFF991B1B),        // red-800

    scrim = Color(0xFF0F172A),                   // slate-900
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA78BFA),                 // violet-400
    onPrimary = Color(0xFF2E1065),               // violet-950
    primaryContainer = Color(0xFF4C1D95),        // violet-900
    onPrimaryContainer = Color(0xFFC4B5FD),      // violet-300
    inversePrimary = Color(0xFF7C3AED),          // violet-600

    secondary = Color(0xFFE879F9),               // fuchsia-400
    onSecondary = Color(0xFF4A044E),             // fuchsia-950
    secondaryContainer = Color(0xFF701A75),      // fuchsia-800
    onSecondaryContainer = Color(0xFFF0ABFC),    // fuchsia-300

    tertiary = Color(0xFFF472B6),                // pink-400
    onTertiary = Color(0xFF500724),              // pink-950
    tertiaryContainer = Color(0xFF831843),       // pink-900
    onTertiaryContainer = Color(0xFFFBCFE8),     // pink-200

    // Dark surface stack lifted one slate-step from the original
    // slate-950/900/800 ladder to slate-900/800/700. The previous values felt
    // crushed/black on AMOLED screens; the new ladder still reads as a
    // "dark" theme but separates the surface layers more visibly and matches
    // what users expect from modern Material 3 dark themes (closer to the
    // M3 reference surface tones).
    background = Color(0xFF0F172A),              // slate-900 (was slate-950)
    onBackground = Color(0xFFF1F5F9),            // slate-100
    surface = Color(0xFF1E293B),                 // slate-800 (was slate-900)
    onSurface = Color(0xFFF1F5F9),

    surfaceVariant = Color(0xFF334155),          // slate-700 (was slate-800)
    onSurfaceVariant = Color(0xFFCBD5E1),        // slate-300 (was slate-400, more readable on lifted surface)

    surfaceContainerLowest = Color(0xFF0F172A),  // slate-900 (was slate-950)
    surfaceContainerLow = Color(0xFF1E293B),     // slate-800 (was slate-900)
    surfaceContainer = Color(0xFF283549),        // between 800/700 (was slate-800)
    surfaceContainerHigh = Color(0xFF334155),    // slate-700 (was between 800/700)
    surfaceContainerHighest = Color(0xFF475569), // slate-600 (was slate-700)

    surfaceDim = Color(0xFF0F172A),              // slate-900 (was slate-950)
    surfaceBright = Color(0xFF334155),           // slate-700 (was slate-800)

    outline = Color(0xFF475569),                 // slate-600 (was slate-700)
    outlineVariant = Color(0xFF334155),          // slate-700 (was slate-800)

    error = Color(0xFFF87171),                   // red-400
    onError = Color(0xFF450A0A),                 // red-950
    errorContainer = Color(0xFF7F1D1D),          // red-900
    onErrorContainer = Color(0xFFFECACA),        // red-200

    scrim = Color(0xFF000000),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AppTypography: Typography
    get() {
        val base = Typography()
        return base.copy(
            displayLarge = base.displayLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
            displayMedium = base.displayMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
            displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
            headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
            labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
            labelSmall = base.labelSmall.copy(fontWeight = FontWeight.Medium),
        )
    }

@Composable
fun IaChatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    ApplyStatusBarAppearance(isDark = useDark)
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
