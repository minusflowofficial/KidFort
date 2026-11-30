package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kidfort.rarestudio.com.enforcement.PermissionActions
import kidfort.rarestudio.com.enforcement.PermissionKey
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.onboardingGradientBrush
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.components.ShieldIcon
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.PairingCode
import kidfort.rarestudio.com.util.QrCode
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/** Child pairing: 6 digit code, verified by the backend in production. */
@Composable
fun PairingScreen(onPaired: () -> Unit, viewModel: KidFortViewModel? = null) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.enter_pairing_code))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.ask_the_parent_for_the_6_digit_code_from_the), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) code = it },
                label = { Text(stringResource(R.string.six_digit_code)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
            )
            if (error != null) { Spacer(Modifier.height(8.dp)); Text(error!!, color = MaterialTheme.colorScheme.error) }
            if (notice != null) { Spacer(Modifier.height(8.dp)); Text(notice!!, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(16.dp))
            GradientButton(text = stringResource(R.string.verify_and_pair), onClick = {
                when (PairingCode.validateFormat(code)) {
                    PairingCode.Validation.WrongLength -> error = context.getString(R.string.enter_all_6_digits)
                    PairingCode.Validation.NotNumeric -> error = context.getString(R.string.use_digits_only)
                    PairingCode.Validation.ValidFormat -> {
                        // Round 9 item 61: the code is now claimed
                        // against Firestore. A real code links this
                        // phone to its parent; a wrong or expired
                        // code says so instead of pairing anyway.
                        if (viewModel != null) {
                            notice = context.getString(R.string.pairing_verifying)
                            error = null
                            viewModel.claimPairingCode(code) { ok ->
                                if (ok) onPaired()
                                else {
                                    notice = null
                                    error = context.getString(R.string.pairing_code_not_found)
                                }
                            }
                        } else {
                            notice = context.getString(R.string.local_only_mode_the_backend_is_not_connected)
                            error = null
                        }
                    }
                }
            })
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.local_only_mode), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.pairing_rule_sync_and_alerts_need_the_backend), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.pair_with_a_qr_code), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.the_parent_phone_can_show_a_qr_code_for_the_s), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

data class PermissionItem(val title: String, val why: String, val granted: Boolean)

/**
 * Guided permission checklist (PRD Flow 2). Every row button now works:
 * it opens the exact Android settings screen for that permission through
 * PermissionActions, and "Check again" re-reads the real granted state
 * from the system. Before this the buttons called an empty lambda, so
 * tapping them did nothing. "Skip for now" goes to Parent Home, and
 * skipped permissions can be granted later from Settings, Permissions.
 */
@Composable
fun PermissionChecklistScreen(
    items: List<PermissionItem>,
    onOpenSettings: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    // Items 34 and 35: Device Admin and VPN consent are system
    // activities that must be launched from an Activity with
    // startActivityForResult. Plain startActivity from a context
    // opened nothing on the parent phone, and the result was lost
    // so the checklist never refreshed. Launching them here also
    // re-reads the granted state when the parent comes back.
    val deviceAdminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refreshTick++ }
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refreshTick++ }
    // Re-read the real granted state every time this screen comes
    // back to the foreground, for example after the parent grants
    // a permission in Android settings and returns. Before this
    // the rows only refreshed on a "Check again" tap, so a granted
    // permission kept showing "Not granted" until the parent
    // tapped again, which looked like the buttons did nothing.
    val lifecycleOwner = LocalContext.current as? androidx.activity.ComponentActivity
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // When the caller passes items, show only those permissions, matched
    // by title. An empty list means the full checklist.
    val keys = remember(items) {
        if (items.isEmpty()) PermissionKey.entries
        else PermissionKey.entries.filter { key -> items.any { it.title == key.title } }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Item 14: the tinted gradient canvas, not flat white,
            // so the cards never sit on a weird white patch. The
            // rows below are opaque KidFortCards (item 14), not
            // translucent GlassCards.
            .background(onboardingGradientBrush())
            .verticalScroll(rememberScrollState())
    ) {
        KidFortTopBar(title = stringResource(R.string.set_up_protection), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Item 24 (showcase): title row with the red shield
            // at the top right, and the subtitle under the title.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    stringResource(R.string.grant_a_few_permissions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                ShieldIcon(sizeDp = 64)
            }
            Spacer(Modifier.height(16.dp))
            for (key in keys) {
                // Live status, re-read from the system on every
                // "Check again" tap and every return to this screen.
                // Never a stored flag.
                val granted = remember(key, refreshTick) { PermissionActions.isGranted(context, key) }
                // Item 24 (showcase): one row per permission, red
                // icon in a light red square on the left, title and
                // reason in the middle, a red filled check circle
                // when granted and an empty circle when not. The
                // whole row opens the Android settings screen for
                // that permission; there is no separate button.
                KidFortCard(
                    modifier = Modifier.padding(bottom = 12.dp),
                    onClick = {
                        // Items 34 and 35: Device Admin and VPN go
                        // through Activity result launchers, so the
                        // system screen really opens and the granted
                        // state refreshes on return. The other rows
                        // use plain settings intents, which work.
                        when (key) {
                            PermissionKey.DEVICE_ADMIN -> {
                                try {
                                    deviceAdminLauncher.launch(
                                        PermissionActions.deviceAdminIntent(context)
                                    )
                                } catch (e: Exception) {
                                    PermissionActions.openSettings(context, key)
                                }
                            }
                            PermissionKey.VPN -> {
                                val prepare = PermissionActions.vpnPrepareIntent(context)
                                if (prepare == null) {
                                    PermissionActions.openSettings(context, key)
                                } else {
                                    try {
                                        vpnConsentLauncher.launch(prepare)
                                    } catch (e: Exception) {
                                        PermissionActions.openSettings(context, key)
                                    }
                                }
                            }
                            else -> PermissionActions.openSettings(context, key)
                        }
                        onOpenSettings(key.title)
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    KidFortRed.copy(alpha = 0.12f),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = permissionIcon(key),
                                contentDescription = null,
                                tint = KidFortRed,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(key.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                key.why,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                            if (key == PermissionKey.VPN && granted) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.vpn_consent_is_already_granted_on_this_phone),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                            // Item 20: on Android 13+ a sideloaded
                            // app cannot be turned on in
                            // Accessibility until "Allow restricted
                            // settings" is tapped in App info. Show
                            // where to find it, under the row.
                            val restrictedHint = remember(key, refreshTick) {
                                PermissionActions.restrictedSettingsHint(context, key)
                            }
                            if (restrictedHint != null && !granted) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    restrictedHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                            // Item 33: the overlay list is long, so
                            // tell the parent exactly where KidFort
                            // sits in Android settings.
                            if (key == PermissionKey.OVERLAY && !granted) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.overlay_find_kidfort_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        // Status circle: red with a white check when
                        // granted, an empty outline circle when not.
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(
                                    color = if (granted) KidFortRed
                                    else androidx.compose.ui.graphics.Color.Transparent,
                                    shape = CircleShape
                                )
                                .then(
                                    if (granted) Modifier else Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (granted) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.granted),
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GradientButton(text = stringResource(R.string.continue_action), onClick = onContinue)
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = stringResource(R.string.skip_for_now), onClick = onSkip)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.skipped_permissions_can_be_granted_later_in_s),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Red icon for each permission row, matching the showcase style. */
@Composable
private fun permissionIcon(key: PermissionKey): androidx.compose.ui.graphics.vector.ImageVector {
    return when (key) {
        PermissionKey.USAGE_ACCESS -> Icons.Filled.DateRange
        PermissionKey.DEVICE_ADMIN -> Icons.Filled.Security
        PermissionKey.VPN -> Icons.Filled.VpnKey
        PermissionKey.LOCATION -> Icons.Filled.LocationOn
        PermissionKey.NOTIFICATIONS -> Icons.Filled.Notifications
        PermissionKey.BATTERY -> Icons.Filled.BatteryFull
        PermissionKey.OVERLAY -> Icons.Filled.Layers
        PermissionKey.ACCESSIBILITY -> Icons.Filled.Accessibility
    }
}

/**
 * Parent-side pairing code screen: shows BOTH the 6 digit code and
 * a scannable QR code for the same code, with an expiry countdown.
 * The child types the code in, or scans the QR code with a camera
 * to read it. The code is single-use and expires after 10 minutes.
 */
@Composable
fun PairingCodeScreen(viewModel: KidFortViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) {
        if (state.pairingCode == null || viewModel.pairingSecondsLeft() <= 0) {
            viewModel.generatePairingCode()
        }
    }
    var secondsLeft by remember { mutableStateOf(viewModel.pairingSecondsLeft()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            secondsLeft = viewModel.pairingSecondsLeft()
        }
    }
    val code = state.pairingCode ?: "------"
    val childName = state.selectedChild?.name ?: stringResource(R.string.your_child)
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.pairing_code), onBackClick = onBack)
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.pair_0_with_this_code_or_let_the_child_phone, childName),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Text(
                code.chunked(3).joinToString(" "),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (secondsLeft > 0) stringResource(R.string.expires_in_0_1, secondsLeft / 60, (secondsLeft % 60).toString().padStart(2, '0')) else stringResource(R.string.code_expired_generate_a_new_one),
                style = MaterialTheme.typography.bodyMedium,
                color = if (secondsLeft > 0) LocalKidFortColors.current.textMuted else MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            if (secondsLeft > 0) {
                QrCodeImage(payload = "KIDFORT:$code", modifier = Modifier.fillMaxWidth(0.8f))
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.scan_this_qr_code_on_the_child_phone_to_read),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(text = stringResource(R.string.generate_a_new_code), onClick = { viewModel.generatePairingCode() })
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = stringResource(R.string.back), onClick = onBack)
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.the_code_works_once_and_expires_after_10_minu),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Draws a real, scannable QR code for [payload], with a 4-module quiet zone. */
@Composable
fun QrCodeImage(payload: String, modifier: Modifier = Modifier) {
    val grid = remember(payload) { QrCode.encode(payload) }
    if (grid == null) {
        Text(
            stringResource(R.string.this_code_is_too_long_for_a_qr_code_use_the_6),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        return
    }
    val modules = grid.size
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        val cell = size.width / (modules + 8).toFloat()
        val offset = cell * 4f
        for (row in 0 until modules) {
            for (col in 0 until modules) {
                if (grid[row][col]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(offset + col * cell, offset + row * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}
