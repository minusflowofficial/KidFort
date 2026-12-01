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

// KidFort theme, Calm Monochrome Studio (RareVid Theme Guide,
// locked 30 Nov 2026). Monochrome canvas and surfaces, hairline
// borders, zero drop shadows, white-pill primary in dark and
// dark-pill primary in light. Both themes exist: Dark is the
// RareVid canvas #09090B, Light is the #F8F8FA canvas. The user
// picks Dark, Light or System in Settings; Light is the default.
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
    // Round 16 item 99, RareVid guide: the primary button is a
    // white pill with black text in the dark theme, and a dark
    // pill with white text in the light theme. No colour accent.
    primary = Color.White,
    onPrimary = Color(0xFF09090B),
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
    // Round 16 item 99, RareVid guide: primary flips in light
    // theme, dark pill with white text.
    primary = Color(0xFF09090B),
    onPrimary = Color.White,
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

