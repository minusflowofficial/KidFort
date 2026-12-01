package kidfort.rarestudio.com.ui.theme

import androidx.compose.ui.graphics.Color

// Round 12 correction: the user wants the REFERENCE STYLE
// (slider, cards, pills, rounded corners, no cut-off), NOT a
// 100 percent black copy. Default theme stays WHITE (light),
// both themes exist, and the dark theme is pure black like the
// reference app. Maroon stays the accent in both themes.
val KidFortRed = Color(0xFF7A0E1E)
val KidFortRedDark = Color(0xFF5A0A16)
val KidFortRedLight = Color(0xFFB03A4B)
val KidFortPink = Color(0xFFF9E9EB)
val KidFortWhite = Color(0xFFFFFFFF)

// RareVid design tokens, cloned from RareVid-UI (Gemini Neon / Flow).
// Monochrome canvas and surfaces, hairline borders, no colour accent
// except KidFort red as primary. Dark tokens first, light mirrors them.
// Round 12: dark canvas is pure black #000000, like the reference
// app, with near-black cards #141416 and #1C1C1F.
val CanvasDark = Color(0xFF000000)
val SurfaceElevated = Color(0xFF1C1C1F)
val SurfaceHigh = Color(0xFF26262A)
val CardDark = Color(0xFF141416)
val TextPrimary = Color(0xFFF5F5F7)
val GreyText = Color(0xFFA1A1AA)
val TextMuted = Color(0xFF63636B)
val HairlineBorder = Color(0x14FFFFFF)
val ActiveBorder = Color(0x3DFFFFFF)
val ErrorDesaturated = Color(0xFFF87171)
val NavBarBackground = Color(0xF0121215)

val CanvasLight = Color(0xFFF8F8FA)
val CardLight = Color(0xFFFFFFFF)
val SurfaceElevatedLight = Color(0xFFF1F1F4)
val SurfaceHighLight = Color(0xFFE4E4E9)
val TextPrimaryLight = Color(0xFF09090B)
val GreyTextLight = Color(0xFF52525B)
val TextMutedLight = Color(0xFF71717A)
val HairlineBorderLight = Color(0x14000000)
val ActiveBorderLight = Color(0x3D000000)
val ErrorDesaturatedLight = Color(0xFFDC2626)
val NavBarBackgroundLight = Color(0xF0FFFFFF)

// Legacy KidFort tokens, kept so older references still resolve.
val KidFortBackgroundLight = CanvasLight
val KidFortSurfaceLight = CardLight
val KidFortTextLight = TextPrimaryLight
val KidFortMutedLight = TextMutedLight
val KidFortBackgroundDark = CanvasDark
val KidFortSurfaceDark = CardDark
val KidFortTextDark = TextPrimary
val KidFortMutedDark = GreyText
val KidFortGlassBorderLight = HairlineBorderLight
val KidFortGlassBorderDark = HairlineBorder
