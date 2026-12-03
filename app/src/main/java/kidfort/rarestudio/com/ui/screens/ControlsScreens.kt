package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.net.VpnService
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.style.TextOverflow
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
import kidfort.rarestudio.com.ui.InstalledAppUi
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.util.Modes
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
    // Round 17 item 106: the Web Filter has its own consent
    // launcher. Turning the filter on asks the system VPN dialog
    // first, and only starts the filter when it is accepted.
    val filterConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.setWebFilterEnabled(context, true)
        } else {
            viewModel.setWebFilterError(context.getString(R.string.web_filter_consent_declined))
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
            // Round 18 item 108c: the floating reels counter
            // pill sits over the top of this screen, and the
            // Protection card used to start right under the top
            // bar, so its title was covered by the pill at rest.
            // This spacer moves the first card below the pill
            // band, so the title is fully visible on entry.
            // The pill itself is untouched: it floats by design.
            Spacer(Modifier.height(72.dp))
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
            // Round 17 item 107: each mode now explains itself.
            // Root cause of "what happens in Bedtime and Study is
            // a mystery": the old rows were a bare title, one vague
            // line and a switch, with no time, no status and no way
            // to choose the apps. Each mode now shows what it locks,
            // when it runs, whether it is on right now, and the
            // controls that make it real: time pickers for Bedtime
            // and School, app pickers for Study and School.
            KidFortCard {
                Text(stringResource(R.string.modes), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                val nowMinutes = java.util.Calendar.getInstance().let {
                    it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE)
                }
                var studyPickerExpanded by remember { mutableStateOf(false) }
                var schoolPickerExpanded by remember { mutableStateOf(false) }
                // Bedtime
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.bedtime_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.bedtime_mode_explained),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            modeStatusText(
                                enabled = state.bedtimeEnabled,
                                activeNow = state.bedtimeEnabled && Modes.isBedtimeNow(nowMinutes, state.bedtimeStart, state.bedtimeEnd),
                                startsAt = formatTime24to12(state.bedtimeStart)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = state.bedtimeEnabled,
                        onCheckedChange = { viewModel.setBedtimeEnabled(it) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeButton(
                        label = stringResource(R.string.bedtime_start_label),
                        time = formatTime24to12(state.bedtimeStart),
                        onClick = {
                            showTimePicker(context, state.bedtimeStart) { hour, minute ->
                                viewModel.setBedtimeTime(formatTime24(hour, minute), state.bedtimeEnd)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimeButton(
                        label = stringResource(R.string.bedtime_end_label),
                        time = formatTime24to12(state.bedtimeEnd),
                        onClick = {
                            showTimePicker(context, state.bedtimeEnd) { hour, minute ->
                                viewModel.setBedtimeTime(state.bedtimeStart, formatTime24(hour, minute))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(16.dp))
                // School
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.school_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.school_mode_explained),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            modeStatusText(
                                enabled = state.schoolModeEnabled,
                                activeNow = state.schoolModeEnabled && Modes.isSchoolTimeNow(nowMinutes, state.schoolStart, state.schoolEnd),
                                startsAt = formatTime24to12(state.schoolStart)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = state.schoolModeEnabled,
                        onCheckedChange = { viewModel.setSchoolModeEnabled(it) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeButton(
                        label = stringResource(R.string.school_start_label),
                        time = formatTime24to12(state.schoolStart),
                        onClick = {
                            showTimePicker(context, state.schoolStart) { hour, minute ->
                                viewModel.setSchoolTime(formatTime24(hour, minute), state.schoolEnd)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimeButton(
                        label = stringResource(R.string.school_end_label),
                        time = formatTime24to12(state.schoolEnd),
                        onClick = {
                            showTimePicker(context, state.schoolEnd) { hour, minute ->
                                viewModel.setSchoolTime(state.schoolStart, formatTime24(hour, minute))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                ModeAppPicker(
                    title = stringResource(R.string.choose_learning_apps),
                    chosen = state.allowedLearningPackages,
                    apps = state.installedApps,
                    expanded = schoolPickerExpanded,
                    onToggleExpanded = { schoolPickerExpanded = !schoolPickerExpanded },
                    onToggleApp = { packageName ->
                        val chosen = state.allowedLearningPackages
                        viewModel.setAllowedLearningPackages(
                            if (packageName in chosen) chosen - packageName else chosen + packageName
                        )
                    }
                )
                Spacer(Modifier.height(16.dp))
                // Study
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.study_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.study_mode_explained),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            modeStatusText(
                                enabled = state.studyModeEnabled,
                                activeNow = state.studyModeEnabled,
                                startsAt = ""
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = state.studyModeEnabled,
                        onCheckedChange = { viewModel.setStudyModeEnabled(it) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                ModeAppPicker(
                    title = stringResource(R.string.choose_study_apps),
                    chosen = state.studyPackages,
                    apps = state.installedApps,
                    expanded = studyPickerExpanded,
                    onToggleExpanded = { studyPickerExpanded = !studyPickerExpanded },
                    onToggleApp = { packageName ->
                        val chosen = state.studyPackages
                        viewModel.setStudyPackages(
                            if (packageName in chosen) chosen - packageName else chosen + packageName
                        )
                    }
                )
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
            // Round 17 item 106: Web Filter now really works.
            // Root cause: the VPN filter engine existed, but nothing
            // ever started it. The only caller of
            // KidFortVpnService.start was Pause Internet, and there
            // was no on/off switch for the filter itself, so adult
            // sites were never blocked. The master switch below
            // starts the DNS filter VPN (with the system consent
            // dialog first), the category rows switch the Adult and
            // Gambling lists on and off, and the custom sites list
            // is unchanged. A blocked site shows the same neutral
            // KidFort block screen as every other block and sends
            // an alert to the parent.
            KidFortCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.web_filter), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.web_filter_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (state.webFilterEnabled) stringResource(R.string.web_filter_status_on)
                            else stringResource(R.string.web_filter_status_off),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        // Round 18 item 111: ON means armed, not
                        // blocking. Say so on the card, so the
                        // parent knows turning it on bans nothing
                        // by itself: a site is blocked only when
                        // it is actually opened.
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.web_filter_armed_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.webFilterEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                val intent = viewModel.webFilterConsentIntent(context)
                                if (intent == null) {
                                    viewModel.setWebFilterEnabled(context, true)
                                } else {
                                    filterConsentLauncher.launch(intent)
                                }
                            } else {
                                viewModel.setWebFilterEnabled(context, false)
                            }
                        }
                    )
                }
                if (state.webFilterError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        state.webFilterError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.web_filter_adult),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.web_filter_adult_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.webFilterAdult,
                        enabled = state.webFilterEnabled,
                        onCheckedChange = { viewModel.setWebFilterAdult(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.web_filter_gambling),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            stringResource(R.string.web_filter_gambling_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = state.webFilterGambling,
                        enabled = state.webFilterEnabled,
                        onCheckedChange = { viewModel.setWebFilterGambling(it) }
                    )
                }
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

/** Round 17 item 107: "9:00 PM" from "21:00". */
private fun formatTime24to12(time24: String): String {
    val parts = time24.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return time24
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = if (hour >= 12) "PM" else "AM"
    val hour12 = when (hour % 12) { 0 -> 12 else -> hour % 12 }
    return "$hour12:${minute.toString().padStart(2, '0')} $suffix"
}

private fun formatTime24(hour: Int, minute: Int): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

/** Round 17 item 107: the system time picker for a mode window. */
private fun showTimePicker(context: Context, current24: String, onPicked: (Int, Int) -> Unit) {
    val parts = current24.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 21
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    TimePickerDialog(
        context,
        { _, pickedHour, pickedMinute -> onPicked(pickedHour, pickedMinute) },
        hour,
        minute,
        DateFormat.is24HourFormat(context)
    ).show()
}

/** Round 17 item 107: one plain line saying whether a mode is on right now. */
@Composable
private fun modeStatusText(enabled: Boolean, activeNow: Boolean, startsAt: String): String {
    return when {
        !enabled -> stringResource(R.string.mode_status_off)
        activeNow -> stringResource(R.string.mode_status_on_now)
        else -> stringResource(R.string.mode_status_starts_at, startsAt)
    }
}

/** Round 18 item 108d: a time button for a mode window. The old
 * one put "Bedtime starts: 9:00 PM" on one line inside a
 * KidFortSecondaryButton whose text wraps inside a fixed-height
 * pill, so the text wrapped to two lines and overflowed the pill.
 * This one is two short lines that can never wrap: the label in
 * small muted text, the time in SemiBold below it, each a single
 * line that ellipsizes instead of overflowing. */
@Composable
private fun TimeButton(
    label: String,
    time: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalKidFortColors.current.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = time,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Round 17 item 107: the app picker for Study and School mode.
 * The parent taps the row to open the installed-apps list and
 * checks the apps that may stay open. Without chosen apps the
 * mode locks everything, and the row says so plainly.
 */
@Composable
private fun ModeAppPicker(
    title: String,
    chosen: Set<String>,
    apps: List<InstalledAppUi>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleApp: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onToggleExpanded() }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    if (chosen.isEmpty()) stringResource(R.string.no_apps_chosen_yet)
                    else stringResource(R.string.apps_chosen_count, chosen.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = title
            )
        }
        if (expanded) {
            for (app in apps) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleApp(app.packageName) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.appName,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                app.appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        app.appName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = app.packageName in chosen,
                        onCheckedChange = { onToggleApp(app.packageName) }
                    )
                }
            }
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
