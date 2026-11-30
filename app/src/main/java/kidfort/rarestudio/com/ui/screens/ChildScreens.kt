package kidfort.rarestudio.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.ui.theme.KidFortRed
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
 * The red shield on top, then one big headline per reason, for
 * example "You are not allowed to use this app" or "You have
 * completed your daily view quota", then the app name in red and
 * the reason detail, with a red Go Home button. Back never
 * returns to the blocked app. */
@Composable
/**
 * Round 9 item 57: when [parentUnlock] is true, this is a
 * Bedtime or Study Time lock. There is no Go Home button and back
 * does nothing: only the parent PIN or fingerprint clears the
 * latch, through [onUnlockPin] and [onUnlockBiometric]. The PIN is
 * checked against the stored salted hash by the caller, never
 * here, and the entered digits are cleared after every attempt.
 */
@Composable
fun BlockScreenContent(
    appName: String,
    headline: String? = null,
    reasonText: String? = null,
    detail: String? = null,
    onBack: () -> Unit,
    parentUnlock: Boolean = false,
    pinSet: Boolean = false,
    onUnlockPin: ((String, (Boolean, String?) -> Unit) -> Unit)? = null,
    onUnlockBiometric: (() -> Unit)? = null
) {
    var pin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(64.dp))
            ShieldIcon(sizeDp = 96)
            Spacer(Modifier.height(24.dp))
            Text(
                headline ?: stringResource(R.string.block_headline_blocked_app),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                appName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = KidFortRed,
                textAlign = TextAlign.Center
            )
            if (reasonText != null) {
                Spacer(Modifier.height(12.dp))
                Text(reasonText, style = MaterialTheme.typography.bodyLarge, color = LocalKidFortColors.current.textMuted, textAlign = TextAlign.Center)
            }
            if (detail != null) {
                Spacer(Modifier.height(8.dp))
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(32.dp))
            if (parentUnlock) {
                Text(
                    stringResource(R.string.lock_parent_unlock_text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = LocalKidFortColors.current.textMuted,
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
                    GradientButton(
                        text = stringResource(R.string.lock_unlock),
                        onClick = {
                            onUnlockPin?.invoke(pin) { ok, message ->
                                if (ok) pin = ""
                                else {
                                    pinError = message
                                    pin = ""
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(
                        text = stringResource(R.string.lock_unlock_with_biometric),
                        onClick = { onUnlockBiometric?.invoke() }
                    )
                } else {
                    Text(
                        stringResource(R.string.lock_no_pin_set),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                GradientButton(text = stringResource(R.string.block_go_home), onClick = onBack)
            }
        }
    }
}
