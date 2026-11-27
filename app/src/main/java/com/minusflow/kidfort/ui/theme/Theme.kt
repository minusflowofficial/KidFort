package com.minusflow.kidfort.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// KidFort design system: red and white glassmorphism.
// Light mode first, dark mode supported. No emojis in copy.
val KidFortRed = Color(0xFFE11D2E)
val KidFortRedDark = Color(0xFFB30F1E)
val KidFortRedLight = Color(0xFFFF5A6A)
val KidFortPink = Color(0xFFFFE8EA)
val KidFortWhite = Color(0xFFFFFFFF)
val KidFortBackgroundLight = Color(0xFFF7F5F5)
val KidFortSurfaceLight = Color(0xFFFFFFFF)
val KidFortTextLight = Color(0xFF1A1A1A)
val KidFortMutedLight = Color(0xFF6B7280)
val KidFortBackgroundDark = Color(0xFF141014)
val KidFortSurfaceDark = Color(0xFF221C22)
val KidFortTextDark = Color(0xFFF5F5F5)
val KidFortMutedDark = Color(0xFFB0A8B0)
val KidFortGlassBorderLight = Color(0x66FFFFFF)
val KidFortGlassBorderDark = Color(0x33FFFFFF)

private val LightScheme = lightColorScheme(
    primary = KidFortRed,
    onPrimary = KidFortWhite,
    secondary = KidFortRedDark,
    background = KidFortBackgroundLight,
    surface = KidFortSurfaceLight,
    onSurface = KidFortTextLight,
    onBackground = KidFortTextLight
)

private val DarkScheme = darkColorScheme(
    primary = KidFortRedLight,
    onPrimary = Color(0xFF2A0000),
    secondary = KidFortRed,
    background = KidFortBackgroundDark,
    surface = KidFortSurfaceDark,
    onSurface = KidFortTextDark,
    onBackground = KidFortTextDark
)

@Composable
fun KidFortTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = KidFortTypography,
        content = content
    )
}
