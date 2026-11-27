package com.minusflow.kidfort.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// KidFort theme, cloned from RareVid's DreamVidTheme (Gemini Neon).
// Monochrome canvas and surfaces, KidFort red as primary, hairline
// borders, zero drop shadows. FORCE DARK: RareVid is a black app and
// the user tested KidFort in light mode and it looked wrong, so the
// dark canvas #09090B scheme is always used. The light scheme is
// kept in code but is not used by default.
private val KidFortDarkScheme = darkColorScheme(
    primary = KidFortRed,
    onPrimary = KidFortWhite,
    secondary = SurfaceElevated,
    onSecondary = TextPrimary,
    background = CanvasDark,
    onBackground = TextPrimary,
    surface = CanvasDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = GreyText,
    surfaceContainerLow = CardDark,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHigh,
    outlineVariant = HairlineBorder,
    outline = ActiveBorder,
    error = ErrorDesaturated,
    onError = CanvasDark
)

private val KidFortLightScheme = lightColorScheme(
    primary = KidFortRed,
    onPrimary = KidFortWhite,
    secondary = SurfaceElevatedLight,
    onSecondary = TextPrimaryLight,
    background = CanvasLight,
    onBackground = TextPrimaryLight,
    surface = CanvasLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceElevatedLight,
    onSurfaceVariant = GreyTextLight,
    surfaceContainerLow = CardLight,
    surfaceContainer = SurfaceElevatedLight,
    surfaceContainerHigh = SurfaceHighLight,
    outlineVariant = HairlineBorderLight,
    outline = ActiveBorderLight,
    error = ErrorDesaturatedLight,
    onError = KidFortWhite
)

// Extra colours with no Material 3 slot, as in RareVid.
@Immutable
data class KidFortExtraColors(
    val textMuted: Color,
    val navBarBackground: Color,
    val isDark: Boolean
)

private val DarkExtraColors = KidFortExtraColors(
    textMuted = TextMuted,
    navBarBackground = NavBarBackground,
    isDark = true
)

private val LightExtraColors = KidFortExtraColors(
    textMuted = TextMutedLight,
    navBarBackground = NavBarBackgroundLight,
    isDark = false
)

val LocalKidFortColors = staticCompositionLocalOf { DarkExtraColors }

// RareVid shapes: small 12, medium 16, large 24, extraLarge 28.
// Pill CTAs and chips set CircleShape on themselves, never via a slot.
val KidFortShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KidFortTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    // Forced dark, always: the parameter is kept for call-site
    // compatibility but is ignored. RareVid is black; KidFort is black.
    val colorScheme = KidFortDarkScheme
    val extraColors = DarkExtraColors
    CompositionLocalProvider(LocalKidFortColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KidFortTypography,
            shapes = KidFortShapes,
            content = content
        )
    }
}
