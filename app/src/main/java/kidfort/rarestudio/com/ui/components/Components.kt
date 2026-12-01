package kidfort.rarestudio.com.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.KidFortRedDark
import kidfort.rarestudio.com.ui.theme.KidFortRedLight
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * KidFortCard, the ONE shared card: frosted glassmorphism, 24.dp
 * radius, a translucent surface over the canvas with a 1.dp
 * hairline border (24 percent when selected) and a soft shadow,
 * so every screen built on it feels premium instead of flat.
 * Colours stay the RareVid monochrome tokens with KidFort red
 * as the only accent.
 *
 * Item 14 fix (Run #52 feedback): the card used a TRANSLUCENT
 * fill (alpha 0.72 / 0.85) with a 6.dp shadow. On the light
 * theme that fill is near-white over a near-white canvas, so the
 * card rendered as a weird white patch / double rectangle inside
 * its own border (see the "Set up protection" screenshot). The
 * fill is now fully OPAQUE and the shadow is gone, as in the
 * earlier RareVid design language: solid surface, hairline
 * border, zero drop shadows. The card is only "glass" when it
 * sits on the tinted gradient canvas (OnboardingCanvas), never
 * on flat white.
 */
@Composable
fun KidFortCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    selected: Boolean = false,
    shape: Shape = MaterialTheme.shapes.large,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val containerColor = if (elevated) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.outline
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val border = BorderStroke(width = 1.dp, color = borderColor)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/** Backwards-compatible name: GlassCard is now a KidFortCard. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    KidFortCard(modifier = modifier, content = content)
}

/**
 * Round 12 item 89: the faux-3D chip is GONE. Round 11 added a
 * gradient plus gloss plus shadow chip, and the user has now said
 * clearly to drop the 3D style and follow the reference app
 * instead: flat, clean, no depth, no gloss, no shadow drama.
 * This chip is now a flat solid maroon rounded square with a
 * plain white icon. Same name and signature, so every call site
 * (Home tiles, Alerts rows, Set up protection rows, Profile
 * rows, banner, feature cards) keeps compiling unchanged.
 */
@Composable
fun ThreeDIconChip(
    icon: ImageVector,
    sizeDp: Int = 52,
    iconSizeDp: Int = 28,
    cornerDp: Int = 16
) {
    val shape = RoundedCornerShape(cornerDp.dp)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(KidFortRed),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSizeDp.dp)
        )
    }
}

/**
 * Staggered card entrance: fade plus a short slide up, 250 ms, with a
 * per-card delay so sections appear one after another instead of all
 * at once. Fast by design, so it never feels like lag. No blur.
 */
@Composable
fun AnimatedCardEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(250, delayMillis = delayMillis)) +
            slideInVertically(
                animationSpec = tween(250, delayMillis = delayMillis),
                initialOffsetY = { it / 4 }
            ),
        modifier = modifier
    ) {
        content()
    }
}

/**
 * KidFortPrimaryButton, cloned from RareVid's DreamVidPrimaryButton:
 * full-width pill, 54.dp height, red gradient (KidFort red to deep
 * red) with white text, labelLarge SemiBold. Press scale 0.96 is
 * built in, so every primary button animates.
 */
@Composable
fun KidFortPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 54,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "primary_press"
    )
    Box(modifier = modifier.scale(scale)) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                // Round 12 item 89: flat solid maroon, no gradient,
                // no 3D drama. Reference app buttons are flat pills.
                .background(color = KidFortRed, shape = CircleShape),
            enabled = enabled,
            shape = CircleShape,
            interactionSource = interaction,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = ButtonDefaults.ContentPadding
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/** Backwards-compatible name: GradientButton is now a red pill. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    heightDp: Int = 54
) {
    // Press scale lives inside KidFortPrimaryButton now, so this wrapper
    // no longer scales as well. Two scales would give 0.92 on press.
    KidFortPrimaryButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled, heightDp = heightDp)
}

/**
 * Secondary pill button: 54.dp, CircleShape, surface container fill
 * with a 1.dp hairline border and onSurface text. Replaces the old
 * white glass outline button.
 */
@Composable
fun KidFortSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 54
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "secondary_press"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .scale(scale)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CircleShape
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Backwards-compatible name: OutlineButton is now a secondary pill. */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    KidFortSecondaryButton(text = text, onClick = onClick, modifier = modifier)
}

/**
 * KidFortFilterChip, cloned from RareVid's DreamVidFilterChip:
 * 36.dp pill. Selected is a solid pill in the foreground colour
 * (white on the dark theme, black on the light theme) with the
 * canvas colour text, as in RareVid's Tools and Profile tabs.
 * Unselected is surface container bg with muted text and a 1.dp
 * hairline border.
 */
@Composable
fun KidFortFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Item 30 (showcase): the selected tab is a solid red pill
    // with white text, exactly as the reference screens show it
    // (All Apps, Daily Limit). The old dark pill did not match.
    Surface(
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = CircleShape,
        color = if (selected) KidFortRed else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * KidFortTopBar, cloned from RareVid's DreamVidTopBar: 56.dp height,
 * 16.dp horizontal padding, headlineMedium title, optional back arrow.
 */
@Composable
fun KidFortTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBackClick != null) {
            IconButton(onClick = onBackClick, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.weight(1f))
        actions()
    }
}

/**
 * Progress ring for time remaining, restyled to the RareVid tokens:
 * track is surfaceContainerHigh, progress is KidFort red, no shadow.
 */
@Composable
fun ProgressRing(
    fraction: Float,
    centreText: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "progress_ring"
    )
    Box(modifier = modifier.size(180.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { 1f },
            modifier = Modifier.size(180.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            strokeWidth = 12.dp
        )
        CircularProgressIndicator(
            progress = { animated },
            modifier = Modifier.size(180.dp),
            color = KidFortRed,
            strokeWidth = 12.dp,
            strokeCap = StrokeCap.Round
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centreText, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
    }
}

/** The onboarding gradient, shared by OnboardingCanvas and screens that cannot use the canvas wrapper. */
@Composable
fun onboardingGradientBrush(): Brush {
    val isDark = LocalKidFortColors.current.isDark
    return if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF09090B),
                Color(0xFF160A0D),
                Color(0xFF09090B)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFFFF1F2),
                Color(0xFFFFE4E6)
            )
        )
    }
}

/**
 * Item 14 fix: the onboarding / setup canvas.
 *
 * The old screens used a flat Material background (near-white
 * #F8F8FA in light mode) with translucent cards on top, which is
 * exactly the weird white background in the Run #52 screenshots:
 * flat white, white cards, white patches. This canvas is a real
 * tinted gradient instead (white to a soft red tint in light
 * mode, black to a deep red-black in dark mode) with two large,
 * very faint red circles, so the opaque KidFortCards on top read
 * as glass over colour, the way the earlier design did.
 */
@Composable
fun OnboardingCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalKidFortColors.current.isDark
    val gradient = onboardingGradientBrush()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        // Decorative tint circles, faint on purpose: they give the
        // gradient depth without ever sitting under text.
        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(x = 140.dp, y = (-80).dp)
                .background(
                    color = KidFortRed.copy(alpha = if (isDark) 0.16f else 0.10f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(220.dp)
                .offset(x = (-90).dp, y = 560.dp)
                .background(
                    color = KidFortRed.copy(alpha = if (isDark) 0.12f else 0.08f),
                    shape = CircleShape
                )
        )
        content()
    }
}

/**
 * Round 10 item 65/66: the KidFort shield icon, the user's own
 * image, everywhere.
 *
 * The user uploaded a new maroon shield icon (Secure_Learning_
 * Shield_Icon.png) and it now IS ic_launcher_foreground.png on
 * GitHub. It is a full-bleed maroon rounded square, 1254x1254,
 * with the shield, the children and the padlock filling the
 * frame. There is no black square baked in any more, so the old
 * item 36 fix, zooming 1.66x to crop a black square out of the
 * OLD png, is wrong for this image: it would cut the shield edges
 * off and show only the middle of the artwork. That zoom is why
 * the app kept showing a strange different icon in the app
 * viewer, the sidebar and the splash, while the launcher (which
 * points at ic_launcher_foreground_safe.xml) showed yet another
 * one, the clean vector.
 *
 * Now one image is used in all four places: the PNG is shown
 * whole, ContentScale.Crop, with only the 28 percent rounded
 * corner clip, so the launcher icon, the in-app shield, the
 * sidebar icon and the app-switcher icon are all the same shield
 * the user gave. The adaptive icon foreground
 * (ic_launcher_foreground_safe.xml) points at this same PNG.
 */
@Composable
fun ShieldIcon(
    sizeDp: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(percent = 28)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "KidFort",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Round 10 item 65: the user's wide KidFort logo
 * (KidFort_Parental_Control_Shield.png, now kidfort_logo.png):
 * shield plus "KidFort PARENTAL CONTROL APP". Used on white
 * surfaces where the full logo belongs, for example the drawer
 * header. ContentScale.Fit, so the whole logo shows, never
 * cropped.
 */
@Composable
fun KidFortWideLogo(
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.kidfort_logo),
        contentDescription = "KidFort",
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

/**
 * Item 38: the KidFort wordmark. "Kid" is black (onSurface in the
 * current theme, so it stays readable in dark mode) and "Fort" is
 * KidFort red, exactly like the reference images. Use this
 * everywhere the name is shown instead of a single-colour Text.
 * On a dark background (Splash) pass kidColor = TextPrimary
 * (near-white), since black text on black is unreadable.
 */
@Composable
fun KidFortWordmark(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    kidColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = kidColor)) { append("Kid") }
            withStyle(SpanStyle(color = KidFortRed)) { append("Fort") }
        },
        style = style,
        modifier = modifier,
        maxLines = 1
    )
}

/**
 * Round 12 item 4: bottom spacer for every scrollable screen.
 * The user reports content cut off at the bottom. The Scaffold
 * bottom bar padding alone is not enough: a scroll container
 * that ends flush at the screen edge leaves its last row half
 * hidden behind the system navigation bar. Every screen ends
 * with this spacer, 96.dp of scrollable space plus the system
 * navigation bar inset, so the last row always scrolls fully
 * into view. No em dashes.
 */
@Composable
fun ScreenBottomSpacer() {
    Spacer(
        modifier = Modifier
            .height(96.dp)
            .navigationBarsPadding()
    )
}

/** One page of the Home banner slider: title, subtitle, pill button text, icon. */
data class HomeBannerPage(
    val title: String,
    val subtitle: String,
    val buttonText: String,
    val icon: ImageVector
)

/**
 * Round 12 items 2 and 3: the Home top slider, copied from the
 * reference app style. A dark rounded card (24.dp) with a flat
 * maroon icon chip on the right, a bold white title, a grey
 * subtitle and a white pill button, with slider dots below it.
 * The page auto-advances every 4 seconds and the dots are
 * tappable. The card is dark in BOTH themes, like the reference
 * banner, so it reads as a banner on the white default theme too.
 * Item 89: flat, no 3D, no gloss, no shadow.
 */
@Composable
fun HomeBannerSlider(
    pages: List<HomeBannerPage>,
    onButtonClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pages.isEmpty()) return
    var index by remember { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, pages.lastIndex)
    LaunchedEffect(safeIndex) {
        kotlinx.coroutines.delay(4000)
        index = (safeIndex + 1) % pages.size
    }
    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = safeIndex,
            transitionSpec = {
                (slideInHorizontally(animationSpec = tween(300)) { it } + fadeIn(tween(300)))
                    .togetherWith(slideOutHorizontally(animationSpec = tween(300)) { -it } + fadeOut(tween(300)))
            },
            label = "home_banner"
        ) { pageIndex ->
            val page = pages[pageIndex]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF141416))
                    .clickable { onButtonClick(pageIndex) }
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = page.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = page.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = page.buttonText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.Black
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ThreeDIconChip(icon = page.icon, sizeDp = 64, iconSizeDp = 32)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            pages.forEachIndexed { dotIndex, _ ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (dotIndex == safeIndex) 20.dp else 8.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (dotIndex == safeIndex) Color.White else Color.White.copy(alpha = 0.4f)
                        )
                        .clickable { index = dotIndex }
                )
            }
        }
    }
}

/**
 * Round 12 item 3: the reference-style feature card. Text on
 * the left (bold label, grey subtitle), a tilted flat icon
 * visual on the right, rounded 24.dp corners, like the
 * reference app cards (Create Image, Image to Video). Works in
 * both themes: the card surface follows the theme, the icon
 * chip is flat maroon. Item 89: flat, no 3D, no gloss.
 */
@Composable
fun ReferenceFeatureCard(
    label: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KidFortCard(
        modifier = modifier.height(128.dp),
        onClick = onClick,
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.graphicsLayer {
                    rotationZ = 8f
                    scaleX = 1.05f
                    scaleY = 1.05f
                }
            ) {
                ThreeDIconChip(icon = icon, sizeDp = 64, iconSizeDp = 32)
            }
        }
    }
}

@Composable
fun rememberPhotoBitmap(path: String?): Bitmap? {
    return remember(path) {
        if (path.isNullOrBlank()) return@remember null
        try {
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(path, options)
        } catch (e: Exception) { null }
    }
}

@Composable
fun ParentPhotoAvatar(
    displayName: String,
    localPath: String?,
    sizeDp: Int,
    modifier: Modifier = Modifier,
    onDarkBackground: Boolean = false
) {
    val bitmap = rememberPhotoBitmap(localPath)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                if (onDarkBackground) Color.White.copy(alpha = 0.2f)
                else KidFortRed.copy(alpha = 0.12f)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "P",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = if (onDarkBackground) Color.White else KidFortRed
            )
        }
    }
}
