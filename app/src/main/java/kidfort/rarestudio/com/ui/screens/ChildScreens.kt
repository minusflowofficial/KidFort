package kidfort.rarestudio.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.enforcement.LiveViewStatus
import kidfort.rarestudio.com.enforcement.ScreenMirror
import kidfort.rarestudio.com.enforcement.ScreenMirrorService
import kidfort.rarestudio.com.enforcement.liveViewStatusText
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.components.ProgressRing
import kidfort.rarestudio.com.ui.components.ShieldIcon
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.ScreenTime

/**
 * Child Mode home screen (PRD FR-02). Visible and transparent, and
 * deliberately clean: a shield header, the time left, and read-only
 * menu-type rows. No parent controls, no settings and no control
 * buttons sit at the top, and nothing on this screen opens a parent
 * screen. Parent Mode is not shown as a button here at all: the
 * parent exit is hidden, five taps on the shield open the PIN or
 * biometric unlock, so a child cannot see or reach parent controls
 * from this screen. System back from here goes to the launcher
 * home screen, never back to the setup screens where a parent
 * entry sits.
 *
 * SOS stays: it is the child's emergency action, not a parent
 * control. Screen sharing is offered only as a menu row, and only
 * while the parent has asked for it; it is never a button at the
 * top of the screen.
 */
@Composable
fun ChildHomeScreen(viewModel: KidFortViewModel, onParentMode: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    val limit = child?.dailyLimitMinutes ?: 120
    val context = LocalContext.current
    // Item 18: the granted MediaProjection result (result code +
    // result data) is passed into the service, so capture can
    // actually start. Before this the launcher called
    // ScreenMirrorService.start(context) with no result at all, so
    // the service ran foreground-only and captured nothing.
    val captureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            ScreenMirrorService.start(context, result.resultCode, result.data!!)
            viewModel.setLiveViewStatus(LiveViewStatus.SHARING)
        } else {
            viewModel.setLiveViewStatus(LiveViewStatus.DECLINED)
        }
    }
    var shieldTaps by remember { mutableIntStateOf(0) }
    // Back from Child Mode must never reveal the pairing or
    // onboarding screens, where a parent entry sits. Go home.
    BackHandler {
        val home = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_HOME)
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(home)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        // Shield header, no top bar and no controls above it. Five
        // taps on the shield are the hidden parent exit. Item 36:
        // ShieldIcon crops the black square out of the PNG, so the
        // clean white shield shows on a light screen with no black
        // patch.
        ShieldIcon(
            sizeDp = 96,
            modifier = Modifier.clickable {
                shieldTaps++
                if (shieldTaps >= 5) {
                    shieldTaps = 0
                    onParentMode()
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.this_phone_is_protected_ask_a_parent_if_you_n),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(24.dp))
        ProgressRing(
            fraction = ScreenTime.progressFraction(limit, state.usedMinutesToday, child?.rewardMinutesToday ?: 0),
            centreText = ScreenTime.formatMinutes(state.remainingMinutes),
            label = stringResource(R.string.time_remaining)
        )
        Spacer(Modifier.height(24.dp))
        // Menu-type rows only: status, never controls.
        ChildMenuRow(
            title = stringResource(R.string.live_view),
            subtitle = liveViewStatusText(state.liveViewStatus)
        )
        Spacer(Modifier.height(12.dp))
        ChildMenuRow(
            title = stringResource(R.string.blocked_apps),
            subtitle = stringResource(R.string.if_an_app_is_blocked_you_will_see_a_screen_th)
        )
        // Screen sharing appears only as a menu row, and only while
        // the parent has asked for it. It is never shown at the top.
        if (state.liveViewStatus == LiveViewStatus.REQUESTED) {
            Spacer(Modifier.height(12.dp))
            GlassCard {
                Text(stringResource(R.string.share_screen_with_parent), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                GradientButton(text = stringResource(R.string.share_screen_with_parent), onClick = {
                    captureLauncher.launch(ScreenMirror.captureIntent(context))
                })
            }
        }
        if (state.liveViewStatus == LiveViewStatus.SHARING) {
            Spacer(Modifier.height(12.dp))
            GlassCard {
                Text(stringResource(R.string.stop_sharing_my_screen), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                GradientButton(text = stringResource(R.string.stop_sharing_my_screen), onClick = {
                    ScreenMirrorService.stop(context)
                    viewModel.setLiveViewStatus(LiveViewStatus.NOT_REQUESTED)
                })
            }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(text = stringResource(R.string.sos), onClick = { viewModel.addSosAlert() })
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.sos_alerts_the_parent_on_this_phone_with_a_no), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
        if (state.isLocked) {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.this_phone_is_locked_by_your_parent), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.height(96.dp))
    }
}

/** A read-only menu row on the child home screen: title plus status text, no buttons. */
@Composable
private fun ChildMenuRow(title: String, subtitle: String) {
    GlassCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
    }
}

/** Block screen shown when a blocked app is opened (PRD FR-16).
 * Round 8 item 49: a proper KidFort message, not a silent close.
 *
 * Round 9 item 59: the design is the same for EVERY reason, like
 * the reference image. Maroon top with the white KidFort shield
 * and name, the blocked app name in big white text, the blocked
 * app real icon in a circle overlapping the curved bottom edge of
 * the maroon area, the KidFort shield below it, then a white card
 * with the per-reason message and a big maroon Go Home pill. Only
 * the app name, the app icon and the message in the card change:
 * blocked app, daily limit, per-app limit, reels quota, bedtime
 * and study time all use this one layout. Back never returns to
 * the blocked app. */
/**
 * Round 9 item 57: when [parentUnlock] is true, this is a
 * Bedtime or Study Time lock. There is no Go Home button and back
 * does nothing: only the parent PIN or fingerprint clears the
 * latch, through [onUnlockPin] and [onUnlockBiometric]. The PIN is
 * checked against the stored salted hash by the caller, never
 * here, and the entered digits are cleared after every attempt.
 * The PIN section sits inside the same white card, under the
 * lock message, so the lock screen keeps the reference design.
 */
@Composable
fun BlockScreenContent(
    appName: String,
    headline: String? = null,
    reasonText: String? = null,
    detail: String? = null,
    onBack: () -> Unit,
    appPackage: String? = null,
    parentUnlock: Boolean = false,
    pinSet: Boolean = false,
    onUnlockPin: ((String, (Boolean, String?) -> Unit) -> Unit)? = null,
    onUnlockBiometric: (() -> Unit)? = null,
    /** Round 10 item 72: the bell opens the Alerts screen. When
     * null (the block screen is shown from a plain context), the
     * bell falls back to going Home. */
    onOpenAlerts: (() -> Unit)? = null
) {
    var pin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    // Round 10 item 72: the warning icon toggles this, so the
    // person seeing the block can read why it appeared.
    var showDetails by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Item 59: the blocked app real icon, loaded from the package
    // manager. Falls back to the app initial when the package is
    // unknown or has no icon.
    val appIcon = remember(appPackage) {
        if (appPackage == null) null else try {
            context.packageManager.getApplicationIcon(appPackage).toBitmap(144, 144).asImageBitmap()
        } catch (e: Exception) { null }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Maroon top, like the reference: shield and KidFort name
        // at the top, the blocked app name in big white text, and
        // the app icon overlapping the curved bottom edge. The
        // icon lives in the outer Box, not inside the clipped
        // maroon Box, or the clip would cut the half that sticks
        // out below the maroon area.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(348.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(bottomStart = 48.dp, bottomEnd = 48.dp))
                    .background(Color(0xFF121215))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Round 10 item 80: the block screen draws
                        // under the status bar, so the top icons
                        // used to sit under the battery, time and
                        // signal icons. Keep them below the status
                        // bar, inside their own limits.
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Round 10 item 72: every icon on the block
                    // screen does something. The shield goes Home,
                    // the warning shows why this screen appeared,
                    // the bell opens Alerts. No dead icons.
                    Box(
                        modifier = Modifier.clickable { onBack() }
                    ) {
                        ShieldIcon(sizeDp = 40)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "KidFort",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showDetails = !showDetails }) {
                        Icon(
                            Icons.Filled.WarningAmber,
                            contentDescription = stringResource(R.string.block_details_title),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = { (onOpenAlerts ?: onBack)() }) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = stringResource(R.string.alerts),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    appName,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 56.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Text(
                        appName.firstOrNull()?.toString() ?: "K",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        ShieldIcon(sizeDp = 72)
        Spacer(Modifier.height(20.dp))
        // White message card, like the reference: the per-reason
        // headline in bold, then the reason and the detail lines.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(24.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                headline ?: stringResource(R.string.block_headline_blocked_app),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (reasonText != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    reasonText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
            if (detail != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (parentUnlock) {
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.lock_parent_unlock_text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                if (pinSet) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                        label = { Text(stringResource(R.string.lock_enter_parent_pin)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            pinError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onUnlockPin?.invoke(pin) { ok, message ->
                                if (ok) pin = ""
                                else {
                                    pinError = message
                                    pin = ""
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Text(
                            stringResource(R.string.lock_unlock),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(
                        text = stringResource(R.string.lock_unlock_with_biometric),
                        onClick = { onUnlockBiometric?.invoke() }
                    )
                } else {
                    Text(
                        stringResource(R.string.lock_no_pin_set),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        if (showDetails) {
            // Round 10 item 72: the warning icon opens this, so
            // the person seeing the block can read exactly why it
            // appeared: which app, what happened, and how much is
            // left. Neutral system wording, no parent mention.
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    stringResource(R.string.block_details_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.block_app_label) + ": " + appName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (reasonText != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        reasonText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (detail != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (!parentUnlock) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(56.dp)
            ) {
                Text(
                    stringResource(R.string.block_go_home),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        Spacer(Modifier.height(96.dp))
    }
}
