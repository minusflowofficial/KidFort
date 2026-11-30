package kidfort.rarestudio.com.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.KidFortRedDark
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
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(KidFortRed, KidFortRedDark)
                    ),
                    shape = CircleShape
                ),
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
 * Item 36 fix: the KidFort shield icon, with NO black background.
 *
 * The icon PNG (ic_launcher_foreground, 432x432) has a solid BLACK
 * rounded square baked into the artwork: it spans x 72..359 and
 * y 72..359, and the white rounded square with the red shield sits
 * inside it at about x 85..344. The old ShieldIcon showed the raw
 * PNG on a dark tile, so on the Home top bar it rendered as a
 * black circle (see the Run #59 screenshot) and on light screens
 * as a black patch.
 *
 * The fix is a trim, not a new asset: the image is zoomed 1.66x
 * (432 / 260) so only the central 260x260 white square is visible
 * and the black square is cropped out entirely. The white square
 * itself has rounded corners, so the zoomed view still carries tiny
 * black corner triangles (about 5 percent of the pixels); those are
 * removed by the 28 percent rounded-corner clip, which is rounder
 * than the artwork's own corners. No dark tile, no border, no black
 * anywhere. The same PNG is still used for the launcher adaptive
 * icon, which is untouched by this change.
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
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(scaleX = 1.66f, scaleY = 1.66f)
        )
    }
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
