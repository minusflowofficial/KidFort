package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.ScreenTime

/**
 * Item 32: child detail screen. Tapping a child in the Children
 * screen opens this screen for that child, with all of the
 * child's controls in one place. Every control here calls a real
 * ViewModel action, none is decoration:
 *
 * Home menu (back to Parent Home), Lock Now / Unlock (real
 * Device Admin lockNow), Power Off (locks the device and turns
 * the screen off, the closest action Android allows, with the
 * note on screen), Restart (real reboot when KidFort is the
 * device owner, otherwise locks and says so), Pause / Resume
 * Internet (real VPN, system consent first), Block Apps, Screen
 * Time, Reels, Location, Alerts and Live View (each opens its
 * screen for this child), Bedtime, School mode and Study mode
 * switches, and SOS.
 */
@Composable
fun ChildDetailScreen(
    viewModel: KidFortViewModel,
    onBack: (() -> Unit)? = null,
    onOpenApps: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onOpenLocation: () -> Unit = {},
    onOpenAlerts: () -> Unit = {},
    onOpenLive: () -> Unit = {},
    onOpenHome: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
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
        KidFortTopBar(
            title = child?.name ?: stringResource(R.string.children),
            onBackClick = onBack
        )
        if (child == null) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp)) {
                Text(
                    stringResource(R.string.no_child_selected),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            return@Column
        }
        val online = state.lastSeenMillis != null &&
            System.currentTimeMillis() - state.lastSeenMillis!! < 10 * 60 * 1000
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
                            .size(52.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            child.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(child.name, style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.age_0, child.age),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "\u00b7",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        color = if (online) MaterialTheme.colorScheme.onSurface else LocalKidFortColors.current.textMuted,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (online) stringResource(R.string.active) else stringResource(R.string.offline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (online) MaterialTheme.colorScheme.onSurface else LocalKidFortColors.current.textMuted
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.daily_limit_value) + ": " + ScreenTime.formatMinutes(child.dailyLimitMinutes),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.used_today) + ": " + ScreenTime.formatMinutes(state.usedMinutesToday),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (state.currentAppName != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.current_app) + ": " + state.currentAppName!!,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            KidFortCard {
                Text(stringResource(R.string.device_controls), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.power_off_note),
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
                        text = stringResource(R.string.power_off),
                        onClick = { viewModel.powerOffChild() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KidFortSecondaryButton(
                        text = stringResource(R.string.restart_phone),
                        onClick = { viewModel.restartChild() },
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
                if (state.deviceActionMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.deviceActionMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    KidFortSecondaryButton(
                        text = stringResource(R.string.ok),
                        onClick = { viewModel.clearDeviceActionMessage() }
                    )
                }
                if (state.lockError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.lockError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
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
                Text(stringResource(R.string.child_controls), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KidFortSecondaryButton(text = stringResource(R.string.block_apps), onClick = onOpenApps, modifier = Modifier.fillMaxWidth())
                    KidFortSecondaryButton(text = stringResource(R.string.screen_time), onClick = onOpenScreenTime, modifier = Modifier.fillMaxWidth())
                    KidFortSecondaryButton(text = stringResource(R.string.reels), onClick = onOpenReels, modifier = Modifier.fillMaxWidth())
                    KidFortSecondaryButton(text = stringResource(R.string.location), onClick = onOpenLocation, modifier = Modifier.fillMaxWidth())
                    KidFortSecondaryButton(text = stringResource(R.string.alerts), onClick = onOpenAlerts, modifier = Modifier.fillMaxWidth())
                    KidFortSecondaryButton(text = stringResource(R.string.live_view), onClick = onOpenLive, modifier = Modifier.fillMaxWidth())
                }
            }
            KidFortCard {
                Text(stringResource(R.string.modes), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.bedtime_mode), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.bedtime_mode_desc), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    }
                    Switch(checked = state.bedtimeEnabled, onCheckedChange = { viewModel.setBedtimeEnabled(it) })
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.school_mode), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.school_mode_desc), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    }
                    Switch(checked = state.schoolModeEnabled, onCheckedChange = { viewModel.setSchoolModeEnabled(it) })
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.study_mode), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(stringResource(R.string.study_mode_desc), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    }
                    Switch(checked = state.studyModeEnabled, onCheckedChange = { viewModel.setStudyModeEnabled(it) })
                }
            }
            GradientButton(text = stringResource(R.string.sos), onClick = { viewModel.addSosAlert() })
            KidFortSecondaryButton(
                text = stringResource(R.string.home_menu),
                onClick = onOpenHome,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.height(96.dp))
        }
    }
}
