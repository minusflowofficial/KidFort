package kidfort.rarestudio.com.ui.theme

import androidx.compose.ui.graphics.Color

// Round 16 item 99: RareVid Theme Guide, Calm Monochrome
// Studio, locked 30 Nov 2026. The interface is black, white
// and grey only; all colour comes from photos and media. The
// maroon whole-app accent from round 9 (item 56) is superseded
// by this guide. Dark canvas #09090B, card #121215, raised
// #1A1A1E, pressed/icon box #242429; light mirrors it
// (#F8F8FA / #FFFFFF / #F1F1F4 / #E4E4E9). The old KidFortRed
// values below are kept only so nothing breaks if an old
// reference is missed; no UI code should use them any more.
// The shield logo image itself stays in full colour: it is the
// app's identity media, not interface colour.
val KidFortRed = Color(0xFF7A0E1E)
val KidFortRedDark = Color(0xFF5A0A16)
val KidFortRedLight = Color(0xFFB03A4B)
val KidFortPink = Color(0xFFF9E9EB)
val KidFortWhite = Color(0xFFFFFFFF)

// RareVid design tokens, Calm Monochrome Studio (guide page 3).
// Monochrome canvas and surfaces, hairline borders, no colour
// accent. Dark tokens first, light mirrors them.
val CanvasDark = Color(0xFF09090B)
val SurfaceElevated = Color(0xFF1A1A1E)
val SurfaceHigh = Color(0xFF242429)
val CardDark = Color(0xFF121215)
val StrongBorderDark = Color(0xFF303036)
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
