package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.enforcement.LiveFrameStore
import kidfort.rarestudio.com.enforcement.LocalMirrorClient
import kidfort.rarestudio.com.enforcement.LocalMirrorDiscovery
import kidfort.rarestudio.com.enforcement.MirrorDevice
import kidfort.rarestudio.com.enforcement.ScreenMirror
import kidfort.rarestudio.com.enforcement.ScreenMirrorService
import kidfort.rarestudio.com.enforcement.PermissionActions
import kidfort.rarestudio.com.enforcement.PermissionKey
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.enforcement.LiveViewStatus

/**
 * Item 17: Controls live on their own screen, not on Home.
 *
 * Everything the old Home Controls card held is here, plus the
 * mode switches that used to sit on the Screen Time screen, so
 * the parent has one place for every control: Lock Now / Unlock,
 * Pause / Resume Internet (real VPN, with the system consent
 * dialog first), Bedtime, School mode, Study mode. Each control
 * shows its current state and what it does, so the screen is
 * detailed, not a row of bare buttons.
 *
 * The VPN consent launcher lives here now: Pause Internet asks
 * the system for VPN consent when it has none, and only stores
 * the pause when consent is accepted.
 */
@Composable
fun ControlsScreen(
    viewModel: KidFortViewModel,
    onBack: (() -> Unit)? = null,
    onOpenReels: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.setInternetPaused(context, true)
        } else {
            viewModel.setInternetError(context.getString(R.string.vpn_consent_was_declined_pause_internet_needs))
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        KidFortTopBar(title = stringResource(R.string.controls), onBackClick = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Light-theme reference match: the Protection master
            // switch moved here from the Home card. Turning it
            // off pauses rules, blocking and monitoring.
            KidFortCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.protection),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (state.protectionEnabled) stringResource(R.string.monitoring_is_active)
                            else stringResource(R.string.protection_paused_rules_not_enforced),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.protectionEnabled,
                        onCheckedChange = { viewModel.setProtectionEnabled(it) }
                    )
                }
            }
            KidFortCard {
                Text(stringResource(R.string.controls), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.controls_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton(
                        text = if (state.isLocked) stringResource(R.string.unlock_now) else stringResource(R.string.lock_now),
                        onClick = { if (state.isLocked) viewModel.unlockChild() else viewModel.lockNow() },
                        modifier = Modifier.weight(1f)
                    )
                    KidFortSecondaryButton(
                        text = if (state.internetPaused) stringResource(R.string.resume_internet) else stringResource(R.string.pause_internet),
                        onClick = {
                            if (state.internetPaused) {
                                viewModel.setInternetPaused(context, false)
                            } else {
                                val prepare = VpnService.prepare(context)
                                if (prepare == null) {
                                    viewModel.setInternetPaused(context, true)
                                } else {
                                    vpnConsentLauncher.launch(prepare)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.lockError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.lockError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                    KidFortSecondaryButton(
                        text = stringResource(R.string.open_device_admin_settings),
                        onClick = {
                            viewModel.clearLockError()
                            PermissionActions.openSettings(context, PermissionKey.DEVICE_ADMIN)
                        }
                    )
                }
                if (state.internetError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.internetError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            KidFortCard {
                Text(stringResource(R.string.modes), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.bedtime_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.bedtime_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.bedtimeEnabled,
                        onCheckedChange = { viewModel.setBedtimeEnabled(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.school_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.school_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.schoolModeEnabled,
                        onCheckedChange = { viewModel.setSchoolModeEnabled(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.study_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.study_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.studyModeEnabled,
                        onCheckedChange = { viewModel.setStudyModeEnabled(it) }
                    )
                }
            }
            KidFortCard {
                Text(stringResource(R.string.reels), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.reels_limit_and_tasks_live_here),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.reels),
                    onClick = onOpenReels
                )
            }
            // Round 10 item 83: Web Filter. Adult, porn and
            // gambling sites are blocked device-wide through the
            // VPN DNS filter, in the browser and inside apps. A
            // blocked site shows the same neutral KidFort block
            // screen as every other block and sends an alert to
            // the parent. The parent adds their own blocked
            // sites here. Honest limit, shown on screen: sites
            // using private DNS, DNS over HTTPS, cached records
            // or IPv6 are not covered by this filter.
            KidFortCard {
                Text(stringResource(R.string.web_filter), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.web_filter_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                var newSite by remember { mutableStateOf("") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSite,
                        onValueChange = { newSite = it },
                        placeholder = { Text(stringResource(R.string.blocked_site_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    GradientButton(
                        text = stringResource(R.string.add_blocked_site),
                        onClick = {
                            if (newSite.isNotBlank()) {
                                viewModel.addBlockedSite(newSite)
                                newSite = ""
                            }
                        }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.your_blocked_sites),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                if (state.customBlockedSites.isEmpty()) {
                    Text(
                        stringResource(R.string.no_blocked_sites_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                } else {
                    for (site in state.customBlockedSites) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                site,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.removeBlockedSite(site) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.remove_blocked_site, site)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.web_filter_limits_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

/**
 * Item 17 + item 18 + item 31: Live now lives on its own screen,
 * and it shows the child's screen for real.
 *
 * Item 31, the real bug on the phone: the parent tapped Request
 * Live View and nothing ever started, because the only place
 * that could accept the system screen-share prompt was the
 * Child Home screen, which the parent never sees. This screen
 * now has its own capture launcher: Start screen sharing on
 * this phone asks the system prompt right here, passes the
 * granted result into ScreenMirrorService, and the captured
 * frames render below with a LIVE badge. Request Live View is
 * still there for the two-phone flow, but on one phone the
 * parent no longer waits for a prompt that never comes.
 *
 * Honest limit, shown on screen: live view across two
 * different phones needs a backend to carry the frames, and
 * that is not in this build. Nothing here pretends to stream
 * to another phone.
 *
 * Item 60: this is a proper scene, not a placeholder. It has a
 * LIVE badge with the child name over the live frame, Start and
 * Stop screen sharing, a waiting state while the first frame is
 * on its way, and a proper empty state with an icon, a title and
 * the Start button when nothing is sharing yet.
 *
 * Item 61: same-network mirroring lives here too. When both
 * phones are on the same WiFi, the child phone serves its live
 * frames on the local network and this screen discovers it and
 * shows them, with no TURN server and no cost. Internet
 * mirroring still needs a TURN server and is not built.
 */
@Composable
fun LiveScreen(
    viewModel: KidFortViewModel,
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsState()
    val liveFrame by LiveFrameStore.latest.collectAsState()
    // Item 61: the frame shown is the same-network mirror frame
    // when connected, else the on-phone captured frame.
    val mirrorFrame by LocalMirrorClient.frame.collectAsState()
    val frame = mirrorFrame ?: liveFrame
    val child = state.selectedChild
    val context = LocalContext.current
    // Item 61: same-network discovery runs while this screen is
    // open. Found child phones appear below with a Connect button.
    var mirrorDevices by remember { mutableStateOf<List<MirrorDevice>>(emptyList()) }
    var mirrorConnected by remember { mutableStateOf<MirrorDevice?>(null) }
    val mirrorScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        LocalMirrorDiscovery.discover(context).collect { mirrorDevices = it }
    }
    // Item 31: the capture launcher lives on this screen, so the
    // parent can start sharing on this phone without switching
    // to Child Mode first.
    val captureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenMirrorService.start(context, result.resultCode, result.data!!)
            viewModel.setLiveViewStatus(LiveViewStatus.SHARING)
        } else {
            viewModel.setLiveViewStatus(LiveViewStatus.DECLINED)
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        KidFortTopBar(title = stringResource(R.string.live_view), onBackClick = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KidFortCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = if (state.liveViewStatus == LiveViewStatus.SHARING) MaterialTheme.colorScheme.onSurface else LocalKidFortColors.current.textMuted,
                                shape = CircleShape
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (child != null) stringResource(R.string.live_now_0, child.name)
                        else stringResource(R.string.live_now),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.live_view_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                if (state.currentAppName != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.current_app_0, state.currentAppName!!),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(12.dp))
                when (state.liveViewStatus) {
                    LiveViewStatus.NOT_REQUESTED -> {
                        GradientButton(
                            text = stringResource(R.string.request_live_view),
                            onClick = { viewModel.requestLiveView() }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.live_view_start_on_this_phone_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        KidFortSecondaryButton(
                            text = stringResource(R.string.start_screen_sharing),
                            onClick = { captureLauncher.launch(ScreenMirror.captureIntent(context)) }
                        )
                    }
                    LiveViewStatus.SHARING -> KidFortSecondaryButton(
                        text = stringResource(R.string.stop_live_view),
                        onClick = { viewModel.cancelLiveView() }
                    )
                    else -> {
                        KidFortSecondaryButton(
                            text = stringResource(R.string.start_screen_sharing),
                            onClick = { captureLauncher.launch(ScreenMirror.captureIntent(context)) }
                        )
                        Spacer(Modifier.height(8.dp))
                        KidFortSecondaryButton(
                            text = stringResource(R.string.cancel_live_view_request),
                            onClick = { viewModel.cancelLiveView() }
                        )
                    }
                }
            }
            // Item 61: same-network mirroring. Both phones on
            // the same WiFi: the child phone serves its live
            // frames on the local network, this phone finds it
            // here and shows them in the frame card above. No
            // TURN server, no internet mirroring, no cost.
            KidFortCard {
                Text(
                    stringResource(R.string.mirror_same_network),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.mirror_same_network_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                val connected = mirrorConnected
                if (connected != null) {
                    Text(
                        stringResource(R.string.mirror_connected_to_0, connected.name),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    KidFortSecondaryButton(
                        text = stringResource(R.string.mirror_disconnect),
                        onClick = {
                            LocalMirrorClient.disconnect()
                            mirrorConnected = null
                            viewModel.setLiveViewStatus(LiveViewStatus.NOT_REQUESTED)
                        }
                    )
                } else if (mirrorDevices.isEmpty()) {
                    Text(
                        stringResource(R.string.mirror_no_device_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                } else {
                    for (device in mirrorDevices) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    device.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    device.host.hostAddress ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                            KidFortSecondaryButton(
                                text = stringResource(R.string.mirror_connect),
                                onClick = {
                                    LocalMirrorClient.connect(mirrorScope, device)
                                    mirrorConnected = device
                                    viewModel.setLiveViewStatus(LiveViewStatus.SHARING)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.mirror_local_only_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            // The captured frame, when the child is sharing. Before
            // sharing starts, or when no frame has arrived yet, the
            // card below says so plainly instead of showing a fake
            // screenshot.
            if (frame != null) {
                KidFortCard {
                    // Item 60: a clear LIVE badge plus the child
                    // name, so the parent always knows whose live
                    // screen this is.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.live_view_live),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (child != null) stringResource(R.string.live_now_0, child.name)
                            else stringResource(R.string.live_now),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Image(
                        bitmap = frame!!.asImageBitmap(),
                        contentDescription = stringResource(R.string.child_screen_live),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            } else if (state.liveViewStatus == LiveViewStatus.SHARING) {
                KidFortCard {
                    Text(
                        stringResource(R.string.waiting_for_the_first_frame),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            } else {
                // Item 60: a proper empty state, not a bare line of
                // text. Big screen icon, title, what to do, and the
                // Start button right here, so the parent can begin
                // sharing without hunting for it.
                KidFortCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Cast,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.live_view_empty_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.live_view_empty_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        KidFortSecondaryButton(
                            text = stringResource(R.string.start_screen_sharing),
                            onClick = { captureLauncher.launch(ScreenMirror.captureIntent(context)) }
                        )
                    }
                }
            }
            KidFortCard {
                Text(
                    stringResource(R.string.live_view_local_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}
