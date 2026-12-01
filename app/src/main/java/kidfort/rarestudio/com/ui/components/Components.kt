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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * KidFortCard, the ONE shared card, Calm Monochrome Studio
 * (RareVid Theme Guide): 16.dp corners, 1.dp thin border, no
 * shadow, 14.dp inside padding, opaque monochrome surface.
 * Selected state uses the stronger border (white 24 percent in
 * dark, black 24 percent in light).
 */
@Composable
fun KidFortCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    selected: Boolean = false,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: PaddingValues = PaddingValues(14.dp),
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
 * Round 16 item 99: the icon chip follows the RareVid guide.
 * Flat monochrome icon box, pressed grey #242429 in dark and
 * #E4E4E9 in light, icon in the main text colour. No colour,
 * no gradient, no gloss, no shadow. Same name and signature,
 * so every call site keeps compiling unchanged.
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
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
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
 * KidFortPrimaryButton, Calm Monochrome Studio (RareVid guide):
 * full-width pill, 54.dp height, white fill with black text in
 * the dark theme and dark fill with white text in the light
 * theme, labelLarge SemiBold. One primary button per screen.
 * Press scale 0.96 is built in, so every primary button animates.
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
                .height(heightDp.dp),
            enabled = enabled,
            shape = CircleShape,
            interactionSource = interaction,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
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

/** Backwards-compatible name: GradientButton is now the monochrome primary pill. */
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
 * KidFortFilterChip, Calm Monochrome Studio (RareVid guide):
 * 36.dp pill. Selected is the raised surface #1A1A1E in dark
 * (#F1F1F4 in light) with the stronger border, white at 24
 * percent in dark and black at 24 percent in light. Unselected
 * is surface container bg with muted text and a 1.dp hairline
 * border. No colour accent.
 */
@Composable
fun KidFortFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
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
 * Progress ring, Calm Monochrome Studio: track is
 * surfaceContainerHigh, progress is the primary pill colour,
 * no shadow.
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
            color = MaterialTheme.colorScheme.primary,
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

/**
 * Round 16 item 99: the onboarding canvas is a solid monochrome
 * canvas, no gradient, no tint circles, per the RareVid guide.
 * The old pink/red gradient and faint red circles are gone.
 * Kept as a wrapper so every call site keeps compiling.
 */
@Composable
fun OnboardingCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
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
    modifier: Modifier = Modifier,
    // Light-theme reference match: on Splash and the Home top
    // bar the shield renders in greyscale, exactly like the
    // Calm Monochrome Studio mockup. Everywhere else the
    // shield keeps its full colour.
    monochrome: Boolean = false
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
            colorFilter = if (monochrome) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else null,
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
 * Round 16 item 99: the wordmark is monochrome now, per the
 * RareVid guide. The old "Kid black / Fort red" split (item 38)
 * is superseded: no colour accent in the interface. The name
 * reads in one colour, the current onSurface. The shield logo
 * image still carries the brand colour.
 */
@Composable
fun KidFortWordmark(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    kidColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = "KidFort",
        style = style,
        color = kidColor,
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
                    .background(Color(0xFF121215))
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
 * Light-theme reference match: the Home tile is a white card
 * with the title and subtitle stacked top-left and the icon in
 * a monochrome rounded square at the bottom-right, exactly like
 * the Calm Monochrome Studio mockup (Screen Time, App Controls,
 * Reels and Video, Live Location). 16.dp corners, no tilt, no
 * shadow. The All features grid reuses the same tile.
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
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ThreeDIconChip(icon = icon, sizeDp = 48, iconSizeDp = 24, cornerDp = 12)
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
                else MaterialTheme.colorScheme.surfaceContainerHigh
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
                color = if (onDarkBackground) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
