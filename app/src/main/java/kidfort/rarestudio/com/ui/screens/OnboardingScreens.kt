package kidfort.rarestudio.com.ui.screens

import android.content.Context
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.util.IntroJingle
import kidfort.rarestudio.com.ui.theme.CanvasDark
import kidfort.rarestudio.com.ui.theme.GreyText
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.ui.theme.TextPrimary
import kotlinx.coroutines.delay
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
 * auto-navigates after about 2.6 seconds, once the intro melody has
 * played in full. The icon fades in and pops with a spring, then the
 * name, subtitle and tagline fade in one after another, all under
 * 300 ms each. A short warm intro jingle plays once, only when the
 * device is not silent, and stops when Splash leaves; the speaker
 * button mutes it. The jingle is generated in code
 * (util/IntroJingle, AudioTrack two-phrase C major melody), no audio
 * file, after Run 30 failed in :app:mergeDebugResources on the
 * res/raw audio file.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    var soundOn by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val jingleTrack = remember { mutableStateOf<AudioTrack?>(null) }
    DisposableEffect(Unit) {
        onDispose { IntroJingle.stop(jingleTrack.value) }
    }
    LaunchedEffect(soundOn) {
        if (!soundOn) {
            IntroJingle.stop(jingleTrack.value)
            jingleTrack.value = null
            return@LaunchedEffect
        }
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return@LaunchedEffect
        jingleTrack.value = IntroJingle.play()
    }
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
            .background(CanvasDark)
    ) {
        IconButton(
            onClick = { soundOn = !soundOn },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(48.dp)
        ) {
            Icon(
                imageVector = if (soundOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                contentDescription = if (soundOn) stringResource(R.string.mute_intro_sound) else stringResource(R.string.play_intro_sound),
                tint = GreyText,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Shield icon only: the wide logo is never shown on
            // Splash. The icon artwork is a white rounded square,
            // so it sits directly on the dark canvas. It fades in
            // first, then the texts follow one after another.
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(300))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "KidFort",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(180.dp)
                        .scale(logoScale)
                        .clip(RoundedCornerShape(28.dp))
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
                Text(
                    "KidFort",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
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
                        "MinusFlow",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GreyText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.screen_time_apps_location_and_sos_for_your_ki),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GreyText,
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
 * Onboarding in SignIn layout: big Bold title, muted subtitle,
 * Parent Mode as a full-width 56.dp pill, "or" divider, Child Mode
 * as a secondary 56.dp pill, trust line at the bottom. The old 2x2
 * feature grid and GlassCard mode-choice layout are gone.
 */
@Composable
fun OnboardingScreen(
    viewModel: KidFortViewModel,
    onParent: () -> Unit,
    onChild: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {}
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(Modifier.height(48.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column {
                // Shield icon only at the top, same as Splash.
                // The wide logo is never shown on starting screens.
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "KidFort",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    stringResource(R.string.welcome_to_kidfort),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.set_screen_time_app_and_web_rules_and_see_loc),
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
            Column {
                // Language first: pick a language before choosing a
                // mode, so any user can explore the whole app in
                // their language. Only the shared strings are
                // translated for every language; the picker says so.
                LanguagePicker()
                Spacer(Modifier.height(24.dp))
                GradientButton(
                    text = stringResource(R.string.parent_mode),
                    onClick = { viewModel.setMode("parent"); onParent() },
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                OrDivider()
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.child_mode),
                    onClick = { viewModel.setMode("child"); onChild() },
                    heightDp = 56
                )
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
        AnimatedVisibility(visible = visible, enter = fadeEnter(300)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = LocalKidFortColors.current.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.kidfort_does_not_read_messages_calls_or_photo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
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
                if (filled) KidFortRed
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
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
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
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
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
                    onClick = {
                        if (pin.length != 4) { error = context.getString(R.string.enter_a_4_digit_pin); return@GradientButton }
                        viewModel.setPin(pin) { saved ->
                            if (saved) onDone()
                            else error = context.getString(R.string.could_not_save_the_pin_try_again)
                        }
                    },
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                OrDivider()
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.use_fingerprint_or_face_instead),
                    onClick = onBiometric,
                    heightDp = 56
                )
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

/** Parent unlock in SignIn layout: PIN first, biometrics as a separate action (PRD FR-05). */
@Composable
fun PinUnlockScreen(
    viewModel: KidFortViewModel,
    onUnlocked: () -> Unit,
    onBiometric: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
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
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.parent_mode_opens_only_with_your_pin_or_biome),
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
                    label = { Text("PIN") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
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
                    text = stringResource(R.string.unlock),
                    onClick = {
                        if (pin.length != 4) { error = context.getString(R.string.enter_a_4_digit_pin); return@GradientButton }
                        viewModel.verifyPin(pin) { ok, message ->
                            if (ok) onUnlocked()
                            else { error = message; pin = "" }
                        }
                    },
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                OrDivider()
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.unlock_with_fingerprint_or_face),
                    onClick = onBiometric,
                    heightDp = 56
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
