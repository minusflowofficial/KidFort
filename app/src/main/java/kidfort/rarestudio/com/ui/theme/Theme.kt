package kidfort.rarestudio.com.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
// borders, zero drop shadows. Both themes exist: Dark is the RareVid
// black canvas #09090B, Light is the #F8F8FA canvas. The user picks
// Dark, Light or System in Settings; Light is the default.
enum class KidFortThemePreference {
    DARK, LIGHT, SYSTEM;

    companion object {
        fun fromString(value: String?): KidFortThemePreference = when (value) {
            "dark" -> DARK
            "system" -> SYSTEM
            else -> LIGHT
        }
    }
}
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

/** Resolves a theme preference to dark or light, following the system for SYSTEM. */
@Composable
fun KidFortThemePreference.isDark(): Boolean = when (this) {
    KidFortThemePreference.DARK -> true
    KidFortThemePreference.LIGHT -> false
    KidFortThemePreference.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun KidFortTheme(
    themePreference: KidFortThemePreference = KidFortThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = themePreference.isDark()
    val colorScheme = if (darkTheme) KidFortDarkScheme else KidFortLightScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    CompositionLocalProvider(LocalKidFortColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KidFortTypography,
            shapes = KidFortShapes,
            content = content
        )
    }
}

