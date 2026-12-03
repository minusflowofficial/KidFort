package kidfort.rarestudio.com.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.enforcement.BiometricUnlock
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.OnboardingCanvas
import kidfort.rarestudio.com.ui.components.KidFortWordmark
import kidfort.rarestudio.com.ui.components.ShieldIcon
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource

// Starting screens, structural clone of RareVid's SplashScreen and
// SignInScreen layout: black splash with the KidFort shield icon
// only (no wide logo), then
// 28.dp horizontal padding, back arrow, 48.dp spacer, headlineLarge
// Bold title, muted titleMedium subtitle, 32.dp spacer, 28.dp-radius
// fields, 14.dp gaps, 56.dp pill buttons, an "or" divider and a
// bottom link row. No 2x2 feature grid, no GlassCard mode-choice
// card, no pink gradients, no drop shadows. KidFort red is primary;
// RareVid branding and video features are not copied.
private fun fadeEnter(delay: Int) =
    fadeIn(animationSpec = tween(250, delayMillis = delay))

/**
 * Splash, cloned from RareVid SplashScreen: black background, centred
 * KidFort shield icon only (the wide logo is not used here), app
 * name in headlineMedium below it, muted subtitle below that,
 * auto-navigates after about 2.6 seconds. The icon fades in and pops
 * with a spring, then the name, subtitle and tagline fade in one
 * after another, all under 300 ms each. There is NO sound on app
 * open: the intro jingle was removed entirely, and there is no mute
 * toggle, because the app must open silently.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.8f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "splash_logo_scale"
    )
    LaunchedEffect(Unit) {
        visible = true
        delay(2600)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Shield only, in greyscale like the Calm Monochrome
            // Studio mockup. The wide logo is never shown on
            // Splash. It fades in first, then the texts follow.
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(300))
            ) {
                ShieldIcon(
                    sizeDp = 180,
                    modifier = Modifier.scale(logoScale),
                    monochrome = true
                )
            }
            Spacer(Modifier.height(24.dp))
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(250, delayMillis = 150)) +
                    slideInVertically(
                        animationSpec = tween(250, delayMillis = 150),
                        initialOffsetY = { it / 4 }
                    )
            ) {
                // Monochrome wordmark in the current theme colour,
                // like the mockup: "KidFort" in bold near-black.
                KidFortWordmark(
                    style = MaterialTheme.typography.headlineMedium,
                    kidColor = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(8.dp))
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(250, delayMillis = 350)) +
                    slideInVertically(
                        animationSpec = tween(250, delayMillis = 350),
                        initialOffsetY = { it / 4 }
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "MINUSFLOW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 3.sp
                        ),
                        color = LocalKidFortColors.current.textMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.screen_time_apps_location_and_sos_for_your_ki),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** SignIn-style back arrow, top-left, 28.dp icon in a 48.dp button. Fades in on entry instead of appearing as a hard cut. */
@Composable
private fun AuthBackButton(onBack: (() -> Unit)?) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(250)) +
            slideInVertically(animationSpec = tween(250), initialOffsetY = { it / 4 })
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            IconButton(
                onClick = { onBack?.invoke() },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

/** SignIn-style divider: line, "or", line. */
@Composable
private fun OrDivider() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            "or",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * Item 24 (showcase): onboarding is THREE separate screens.
 *
 * Screen 1 (this one) is the Welcome screen, exactly like the
 * showcase: a father and son illustration with a red shield badge,
 * "Welcome to KidFort", the subtitle, three page dots, and a red
 * "Get Started" button. Get Started goes to the Language screen.
 * The language picker used to live on this screen; it is now its
 * own screen (LanguageScreen below).
 *
 * The illustration is drawn in Compose from simple shapes (two
 * figures, a tablet, a shield badge): there is no image file for
 * the showcase artwork, and no new binary asset can be pushed
 * through the API, so the exact 3D artwork is not reproduced.
 * Everything else on the screen, text, dots and button, matches
 * the showcase.
 */
@Composable
fun OnboardingScreen(
    viewModel: KidFortViewModel,
    onParent: () -> Unit,
    onChild: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onContinue: () -> Unit = {}
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    OnboardingCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
                WelcomeIllustration()
            }
            Spacer(Modifier.height(28.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Item 26, second UI kit: the Welcome title is
                    // "Keep Your Child Safe Online", with "Child Safe
                    // Online" in red, exactly like the kit.
                    Text(
                        stringResource(R.string.keep_your),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(R.string.child_safe_online),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.welcome_subtitle_2),
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalKidFortColors.current.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(250)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, shape = CircleShape)
                    )
                    Box(
                        modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.outlineVariant, shape = CircleShape)
                    )
                    Box(
                        modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.outlineVariant, shape = CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(300)) {
                GradientButton(
                    text = stringResource(R.string.get_started) + " \u2192",
                    onClick = onContinue,
                    heightDp = 56
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Item 24 (showcase): the Language screen, on its own after
 * Welcome. Back arrow, "Choose Your Language", a red globe, "The
 * app is available in 64 languages.", the searchable language
 * list, and a red Continue button that goes to mode selection.
 *
 * Tapping a language applies it and the activity restarts, which
 * lands back on the Welcome screen in that language; Get Started
 * brings the parent back here. That restart is how the whole app
 * switches language, and it is the same behaviour the picker had
 * before, only the screen changed.
 */
@Composable
fun LanguageScreen(
    viewModel: KidFortViewModel,
    onContinue: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    // Round 13 item 93: solid background, no gradient canvas.
    // The old Language screen sat on OnboardingCanvas, a white
    // to pink gradient with faint red circles, and the picker
    // rows were transparent, so the whole list looked
    // transparent and washed out. Solid white in light mode,
    // solid black in dark mode, nothing showing through.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Item 42: no outer scroll on this screen. The header is
        // fixed, the language list takes the remaining height and
        // scrolls on its own, and the Continue button sits in a
        // fixed footer at the bottom, always visible, never
        // scrolling away to the end of the 64-language list.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(Modifier.height(16.dp))
            AuthBackButton(onBack)
            Spacer(Modifier.height(16.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.choose_your_language),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.app_available_in_64_languages),
                            style = MaterialTheme.typography.titleMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    GlobeIcon(sizeDp = 72)
                }
            }
            Spacer(Modifier.height(24.dp))
            AnimatedVisibility(
                visible = visible,
                enter = fadeEnter(150),
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                LanguagePicker(
                    modifier = Modifier.fillMaxSize(),
                    fillAvailableHeight = true
                )
            }
            Spacer(Modifier.height(16.dp))
            GradientButton(
                text = stringResource(R.string.continue_action),
                onClick = onContinue,
                heightDp = 56
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Flat illustration for the Welcome screen: a father and a son
 * holding a tablet, with a red shield badge overlapping the top
 * right, on a soft red-tinted panel. Drawn from plain shapes, so
 * it stays crisp at any size and needs no image asset.
 */
@Composable
private fun WelcomeIllustration() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        // Faint decorative circles, like the showcase panel.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 20.dp)
                .size(72.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .size(56.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape)
        )
        // Father: taller figure on the left.
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 52.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Head with hair.
            Box(modifier = Modifier.size(64.dp)) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(androidx.compose.ui.graphics.Color(0xFFF0C8A0), shape = CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 26.dp)
                        .background(
                            androidx.compose.ui.graphics.Color(0xFF3B2A20),
                            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        )
                )
            }
            Spacer(Modifier.height(6.dp))
            // Body, dark shirt, monochrome like the rest of the
            // interface. The figures keep their skin and hair
            // tones: they depict people, like photos keep colour.
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 84.dp)
                    .background(MaterialTheme.colorScheme.onSurface, shape = RoundedCornerShape(24.dp))
            )
        }
        // Son: smaller figure on the right, slightly lower.
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(androidx.compose.ui.graphics.Color(0xFFF5D0A9), shape = CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 20.dp)
                        .background(
                            androidx.compose.ui.graphics.Color(0xFF3B2A20),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                )
            }
            Spacer(Modifier.height(6.dp))
            // Son's shirt, monochrome grey like the father's.
            Box(
                modifier = Modifier
                    .size(width = 80.dp, height = 64.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, shape = RoundedCornerShape(20.dp))
            )
        }
        // Tablet between them.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
                .size(width = 72.dp, height = 48.dp)
                .background(MaterialTheme.colorScheme.onSurface, shape = RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 36.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(4.dp))
            )
        }
        // Red shield badge overlapping the top right, like the
        // showcase illustration.
        Box(
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 12.dp)
        ) {
            ShieldIcon(sizeDp = 64)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Red globe for the Language screen header: a red circle with
 * white meridian arcs and an equator line, drawn on a Canvas.
 */
@Composable
private fun GlobeIcon(sizeDp: Int) {
    // Read the theme colour in @Composable scope first: the Canvas
    // onDraw lambda is a DrawScope, not a @Composable context, so
    // MaterialTheme.colorScheme cannot be called inside it.
    val globeColor = MaterialTheme.colorScheme.onSurface
    androidx.compose.foundation.Canvas(
        modifier = Modifier.size(sizeDp.dp)
    ) {
        val radius = size.minDimension / 2f
        drawCircle(color = globeColor, radius = radius, center = center)
        val white = androidx.compose.ui.graphics.Color.White
        // Vertical meridian (tall ellipse) and equator.
        drawArc(
            color = white,
            startAngle = 270f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(center.x - radius * 0.45f, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
        drawArc(
            color = white,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(center.x - radius * 0.45f, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
        drawLine(
            color = white,
            start = androidx.compose.ui.geometry.Offset(center.x - radius, center.y),
            end = androidx.compose.ui.geometry.Offset(center.x + radius, center.y),
            strokeWidth = 3f
        )
    }
}

/**
 * Item 15, screen 2: mode selection, on its own screen.
 *
 * Parent Mode and Child Mode are two detailed cards, not bare
 * pills: each card says what that mode does, so the choice is
 * obvious without scrolling. Parent Mode signs in first, then
 * unlocks or sets a PIN; Child Mode never asks for an account.
 * Privacy Policy and Terms are here too, as on screen 1.
 */
@Composable
fun ModeSelectScreen(
    viewModel: KidFortViewModel,
    onParent: () -> Unit,
    onChild: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    OnboardingCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(Modifier.height(16.dp))
            AuthBackButton(onBack)
            Spacer(Modifier.height(32.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
                Column {
                    ShieldIcon(sizeDp = 72)
                    Spacer(Modifier.height(24.dp))
                    Text(
                        stringResource(R.string.who_is_using_this_phone),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.choose_your_mode),
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
                Column {
                    KidFortCard(
                        onClick = { viewModel.setMode("parent"); onParent() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.parent_mode),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.parent_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = stringResource(R.string.parent_mode),
                            onClick = { viewModel.setMode("parent"); onParent() },
                            heightDp = 56
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    OrDivider()
                    Spacer(Modifier.height(14.dp))
                    KidFortCard(
                        onClick = { viewModel.setMode("child"); onChild() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.child_mode),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.child_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        KidFortSecondaryButton(
                            text = stringResource(R.string.child_mode),
                            onClick = { viewModel.setMode("child"); onChild() },
                            heightDp = 56
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.this_choice_is_per_install_only_a_parent_can),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KidFortSecondaryButton(
                            text = stringResource(R.string.privacy_policy),
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier.weight(1f),
                            heightDp = 48
                        )
                        KidFortSecondaryButton(
                            text = stringResource(R.string.terms_2),
                            onClick = onOpenTerms,
                            modifier = Modifier.weight(1f),
                            heightDp = 48
                        )
                    }
                }
            }
            Spacer(Modifier.height(48.dp))
        }
    }
}

/** One PIN dot: pops to 1.25x with a spring when its digit is entered. */
@Composable
private fun PinDot(filled: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (filled) 1.25f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "pin_dot_pop"
    )
    Box(
        modifier = Modifier
            .size(16.dp)
            .scale(scale)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(
                if (filled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
    )
}

/** Large PIN dots: filled for each digit entered, empty for the rest. */
@Composable
private fun PinDots(pin: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0 until 4) {
            PinDot(filled = i < pin.length)
        }
    }
}

/** Parent PIN setup in SignIn layout: 4 digit PIN, stored as a salted hash, never plain text. */
@Composable
fun PinSetupScreen(
    viewModel: KidFortViewModel,
    onDone: () -> Unit,
    onBiometric: () -> Unit,
    onBack: (() -> Unit)? = null,
    // Round 14 item 94: a PIN that is already set can be reset
    // from here too, so a returning parent is never stuck.
    onForgotPin: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    // Round 15 item 97: saving state. The old screen had none:
    // while the save was stuck behind the cloud backup the
    // button looked dead with no feedback at all, and every
    // extra tap stacked another save. Now the buttons disable
    // and a spinner shows until the save reports back.
    var saving by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    // Round 13 item 92: one save path shared by the Save button
    // and the keyboard Done key, so both always do the same thing.
    fun savePin() {
        if (saving) return
        if (pin.length != 4) { error = context.getString(R.string.enter_a_4_digit_pin); return }
        error = null
        saving = true
        viewModel.setPin(pin) { saved ->
            saving = false
            if (saved) onDone()
            else error = context.getString(R.string.could_not_save_the_pin_try_again)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(Modifier.height(16.dp))
        AuthBackButton(onBack)
        Spacer(Modifier.height(48.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column {
                Text(
                    stringResource(R.string.create_your_parent_pin),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.choose_a_4_digit_pin_you_will_use_it_to_open),
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PinDots(pin)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text(stringResource(R.string.four_digit_pin)) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { savePin() }),
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = stringResource(R.string.save_pin_and_continue),
                    onClick = { savePin() },
                    enabled = !saving,
                    heightDp = 56
                )
                if (saving) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.saving_your_pin),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                OrDivider()
                Spacer(Modifier.height(14.dp))
                // Round 12 item 87: fingerprint is an ADD-ON to a
                // PIN, never a replacement for it. The old button
                // skipped PIN creation entirely, so no PIN was ever
                // stored and every typed 4 digit PIN failed at
                // unlock ("no PIN set"), leaving fingerprint as the
                // only way in. Now the button saves the typed PIN
                // first, then enables fingerprint with it.
                KidFortSecondaryButton(
                    text = stringResource(R.string.use_fingerprint_or_face_instead),
                    onClick = {
                        // Round 15 item 97: same saving guard as
                        // the Save button, so a second tap cannot
                        // stack another save while one is running.
                        if (saving) return@KidFortSecondaryButton
                        if (pin.length != 4) {
                            error = context.getString(R.string.set_pin_first_then_fingerprint)
                            return@KidFortSecondaryButton
                        }
                        error = null
                        saving = true
                        viewModel.setPin(pin) { saved ->
                            saving = false
                            if (saved) onBiometric()
                            else error = context.getString(R.string.could_not_save_the_pin_try_again)
                        }
                    },
                    heightDp = 56
                )
                // Round 14 item 94: when a PIN is already set, the
                // parent can reach the reset flow from here too.
                if (state.pinSet) {
                    Spacer(Modifier.height(14.dp))
                    KidFortSecondaryButton(
                        text = stringResource(R.string.forgot_pin_reset_it),
                        onClick = onForgotPin,
                        heightDp = 56
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.forgot_pin_you_can_reset_it_after_verifying_y),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Round 18 item 112: the registration selfie step. It runs
 * between sign-in and PIN setup: first the parent takes a
 * selfie, then they set the PIN. The photo is picked from the
 * gallery (the same GetContent picker the reset flow uses), so
 * no camera permission or FileProvider is needed. The selfie is
 * saved by the ViewModel to the local cache and to Firebase
 * Storage under the signed-in account, as the parent's
 * registered identity. Skipping is allowed: the selfie is a
 * verification photo, not a gate, and a parent who skips can
 * add one later from the Profile screen. Honest limit, shown
 * on the screen itself: the selfie is not a face match.
 * Unlocking still needs the PIN or fingerprint.
 */
@Composable
fun ParentSelfieScreen(
    viewModel: KidFortViewModel,
    onDone: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selfieUri by remember { mutableStateOf<Uri?>(null) }
    var selfieBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        selfieUri = uri
        error = null
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val input = context.contentResolver.openInputStream(uri)
                    val decoded = BitmapFactory.decodeStream(input)
                    input?.close()
                    decoded
                } catch (e: Exception) { null }
            }
            selfieBitmap = bitmap
        }
    }
    fun saveSelfie() {
        val uri = selfieUri
        if (uri == null) {
            error = context.getString(R.string.selfie_needed_to_continue)
            return
        }
        if (saving) return
        error = null
        saving = true
        viewModel.saveParentSelfie(uri) { saved ->
            saving = false
            if (saved) onDone()
            else error = context.getString(R.string.could_not_save_selfie)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(Modifier.height(16.dp))
        AuthBackButton(onBack)
        Spacer(Modifier.height(48.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column {
                Text(
                    stringResource(R.string.parent_selfie_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.parent_selfie_desc),
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = selfieBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(
                        if (selfieUri == null) R.string.take_selfie else R.string.retake_selfie
                    ),
                    onClick = { picker.launch("image/*") },
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = stringResource(R.string.save_selfie_and_continue),
                    onClick = { saveSelfie() },
                    enabled = !saving && selfieUri != null,
                    heightDp = 56
                )
                if (saving) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.saving_your_selfie),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(14.dp))
                OrDivider()
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.skip_for_now),
                    onClick = onDone,
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.parent_selfie_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Opens the system screen that enrolls a fingerprint or face, with a fallback to Security settings. */
private fun openBiometricSettings(context: Context) {
    val targets = listOf(
        Intent(Settings.ACTION_BIOMETRIC_ENROLL),
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    )
    for (intent in targets) {
        try {
            context.startActivity(intent)
            return
        } catch (e: Exception) { /* Try the next one. */ }
    }
}

/** Parent unlock in SignIn layout: PIN first, biometrics as a separate action (PRD FR-05). */
@Composable
fun PinUnlockScreen(
    viewModel: KidFortViewModel,
    onUnlocked: () -> Unit,
    onBiometric: () -> Unit,
    onForgotPin: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    // Round 18 item 112: unlock-with-selfie record state. The
    // picker saves the new selfie as a verification record and
    // the info line tells the parent the PIN is still needed.
    var info by remember { mutableStateOf<String?>(null) }
    var savingSelfie by remember { mutableStateOf(false) }
    val selfieUnlockPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (savingSelfie) return@rememberLauncherForActivityResult
        savingSelfie = true
        viewModel.saveSelfieUnlockRecord(uri) { saved ->
            savingSelfie = false
            if (saved) info = context.getString(R.string.selfie_saved_enter_pin)
            else error = context.getString(R.string.could_not_save_selfie_record)
        }
    }
    LaunchedEffect(Unit) { visible = true }
    // Round 13 item 92: one submit path shared by the Unlock
    // button, the keyboard Done key and the 4th digit. The old
    // screen only verified when the Unlock button was tapped:
    // typing the 4th digit did nothing at all, and the keyboard
    // Done key did nothing either, so entering the code felt
    // dead. The verifying flag stops double submits while the
    // DataStore read runs.
    fun submitPin() {
        if (verifying) return
        if (pin.length != 4) { error = context.getString(R.string.enter_a_4_digit_pin); return }
        error = null
        verifying = true
        viewModel.verifyPin(pin) { ok, message ->
            verifying = false
            if (ok) onUnlocked()
            else { error = message; pin = "" }
        }
    }
    LaunchedEffect(pin) {
        if (pin.length == 4 && !verifying) submitPin()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(Modifier.height(16.dp))
        AuthBackButton(onBack)
        Spacer(Modifier.height(48.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column {
                Text(
                    stringResource(R.string.welcome_back_parent),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.parent_mode_opens_only_with_your_pin_or_biome),
                    style = MaterialTheme.typography.bodyLarge,
                    color = LocalKidFortColors.current.textMuted
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PinDots(pin)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text("PIN") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitPin() }),
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
                if (info != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        info!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
                if (verifying) {
                    Spacer(Modifier.height(14.dp))
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = stringResource(R.string.unlock),
                    onClick = { submitPin() },
                    heightDp = 56,
                    enabled = !verifying
                )
                Spacer(Modifier.height(14.dp))
                OrDivider()
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.unlock_with_fingerprint_or_face),
                    onClick = onBiometric,
                    heightDp = 56
                )
                // Round 18 item 112: unlock with selfie, shown only
                // when a registration selfie exists. It saves the
                // new selfie as a verification record and then the
                // parent still enters the PIN: the selfie alone
                // never unlocks, because KidFort does no face match.
                if (state.parentSelfieUrl != null || state.parentSelfieLocalPath != null) {
                    Spacer(Modifier.height(14.dp))
                    KidFortSecondaryButton(
                        text = stringResource(R.string.unlock_with_selfie),
                        onClick = { selfieUnlockPicker.launch("image/*") },
                        heightDp = 56
                    )
                }
                // Round 14 item 95: show the real biometric state
                // instead of a dead button. When no fingerprint is
                // enrolled, say so plainly and offer the Settings
                // screen that enrolls one.
                val biometricActivity = context as? FragmentActivity
                val biometricAvailable = biometricActivity?.let {
                    BiometricUnlock.canUseBiometrics(it)
                } ?: false
                if (biometricActivity != null && !biometricAvailable) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.fingerprint_not_set_up_add_one_in_settings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = { openBiometricSettings(context) }) {
                        Text(stringResource(R.string.open_fingerprint_settings))
                    }
                }
                Spacer(Modifier.height(14.dp))
                // Round 14 item 94: PIN reset is a full-width
                // button now, not a tiny link at the bottom. The
                // old TextButton was easy to miss, so the user saw
                // no reset concept at all. It opens the reset flow
                // (fingerprint, or ID card and selfie).
                KidFortSecondaryButton(
                    text = stringResource(R.string.forgot_pin_reset_it),
                    onClick = onForgotPin,
                    heightDp = 56
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
