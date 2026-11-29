package kidfort.rarestudio.com.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.VpnService
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.enforcement.LiveViewStatus
import kidfort.rarestudio.com.enforcement.PermissionActions
import kidfort.rarestudio.com.enforcement.PermissionKey
import kidfort.rarestudio.com.enforcement.liveViewStatusText
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.AnimatedCardEntrance
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.KidFortFilterChip
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.navigation.Screen
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.ScreenTime
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

private data class HomeBanner(val title: String, val subtitle: String, val icon: ImageVector)

/**
 * One of the 2x2 big cards, RareVid Home style: large, label only,
 * with a tilted stacked icon visual on the right. No subtitle.
 */
@Composable
private fun HomeBigCard(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KidFortCard(
        modifier = modifier.height(148.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(72.dp)
                    .graphicsLayer { rotationZ = 15f },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(72.dp)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KidFortRed,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
}

@Composable
private fun HomeBigCardRow(
    leftLabel: String,
    leftIcon: ImageVector,
    leftRoute: String,
    rightLabel: String,
    rightIcon: ImageVector,
    rightRoute: String,
    onNavigate: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeBigCard(
            label = leftLabel,
            icon = leftIcon,
            onClick = { onNavigate(leftRoute) },
            modifier = Modifier.weight(1f)
        )
        HomeBigCard(
            label = rightLabel,
            icon = rightIcon,
            onClick = { onNavigate(rightRoute) },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Button 1, Home / Dashboard (PRD FR-36), structural clone of
 * RareVid HomeScreen: 56.dp top bar with a settings icon, a 3-slide
 * banner auto-advancing every 4 seconds with dots, a horizontal
 * chips row, 2x2 big cards, then a horizontal "Top apps today" row
 * like RareVid Trending. All ViewModel data and navigation intact.
 */
@Composable
fun HomeScreen(
    viewModel: KidFortViewModel,
    onNavigate: (String) -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onChildrenClick: () -> Unit = {},
    onReelsClick: () -> Unit = {},
    themePreference: String = "dark",
    onThemePreferenceChange: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    val context = LocalContext.current
    // VPN consent for Pause Internet, Milestone 2: the system dialog
    // must be accepted before the VPN service can start. When the
    // parent accepts, Pause Internet starts for real; when declined,
    // the pause is not stored as if it worked.
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.setInternetPaused(context, true)
        } else {
            viewModel.setInternetError(context.getString(R.string.vpn_consent_was_declined_pause_internet_needs))
        }
    }
    val banners = listOf(
        HomeBanner(stringResource(R.string.screen_time), stringResource(R.string.set_daily_limits_for_your_child), Icons.Filled.DateRange),
        HomeBanner(stringResource(R.string.app_control), stringResource(R.string.block_or_allow_apps), Icons.Filled.List),
        HomeBanner(stringResource(R.string.location), stringResource(R.string.safe_zones_and_live_location), Icons.Filled.LocationOn)
    )
    var slide by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            slide = (slide + 1) % banners.size
        }
    }
    var chip by remember { mutableStateOf(context.getString(R.string.all)) }
    val lastPoint = state.locationHistory.lastOrNull()
    val lastSeenText = when {
        state.lastSeenMillis != null -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(state.lastSeenMillis!!))
        lastPoint != null -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(lastPoint.timestampMillis))
        else -> stringResource(R.string.no_data_yet)
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(
            title = stringResource(R.string.home),
            actions = {
                // Profile avatar: initial letter in a red circle.
                // Opens the Profile screen.
                val profileInitial = state.parentName.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(KidFortRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            profileInitial,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
                // Quick theme toggle: Dark and Light. System is
                // chosen in Settings. The icon shows the theme you
                // switch to, so a sun in dark mode, a moon in light.
                val effectiveDark = when (themePreference) {
                    "light" -> false
                    "system" -> isSystemInDarkTheme()
                    else -> true
                }
                IconButton(
                    onClick = {
                        onThemePreferenceChange(if (effectiveDark) "light" else "dark")
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (effectiveDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (effectiveDark) stringResource(R.string.switch_to_light_theme) else stringResource(R.string.switch_to_dark_theme),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onSettingsClick, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.settings),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Controls are at the TOP, always visible without
            // scrolling. They were buried below Top apps before.
            // Entrance is staggered: controls first, then Live now,
            // then the banner, then the big cards, 100 ms apart.
            AnimatedCardEntrance(delayMillis = 0) {
            KidFortCard {
                Text(stringResource(R.string.controls), style = MaterialTheme.typography.titleMedium)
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
                                // VPN consent first: without it the
                                // service cannot start, so ask now
                                // instead of storing a pause that
                                // does nothing.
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
                Spacer(Modifier.height(8.dp))
                KidFortSecondaryButton(
                    text = if (state.bedtimeEnabled) stringResource(R.string.bedtime_mode_on) else stringResource(R.string.bedtime_mode_off),
                    onClick = { viewModel.setBedtimeEnabled(!state.bedtimeEnabled) }
                )
            }
            }
            Spacer(Modifier.height(12.dp))
            // Children live on their own screen, not on Home: many
            // children listed here would clutter the dashboard. The
            // selected child is still shown in "Live now" below.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KidFortSecondaryButton(
                    text = stringResource(R.string.children),
                    onClick = onChildrenClick,
                    modifier = Modifier.weight(1f)
                )
                KidFortSecondaryButton(
                    text = stringResource(R.string.reels),
                    onClick = onReelsClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            // Live now: what the child is doing right now, from real
            // stored data only. A row is shown only when it has real
            // data behind it: no "Unknown", no "Not reported yet",
            // no "No data yet" lines. With no child, the card shows
            // only the Children button, nothing else.
            AnimatedCardEntrance(delayMillis = 100) {
            KidFortCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = if (state.currentAppName != null) Color(0xFF22C55E) else Color(0xFFF59E0B),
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
                if (child == null) {
                    Spacer(Modifier.height(12.dp))
                    KidFortSecondaryButton(
                        text = stringResource(R.string.children),
                        onClick = onChildrenClick
                    )
                } else {
                    if (state.currentAppName != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.current_app_0, state.currentAppName!!), style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.screen_time_today_0_used_1_left, ScreenTime.formatMinutes(state.usedMinutesToday), ScreenTime.formatMinutes(state.remainingMinutes)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (lastPoint != null) {
                        Text(
                            stringResource(R.string.location_2) + "${lastPoint.latitude}, ${lastPoint.longitude}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (state.lastSeenMillis != null || lastPoint != null) {
                        Text(
                            stringResource(R.string.last_seen_0, lastSeenText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (state.liveViewStatus) {
                    LiveViewStatus.NOT_REQUESTED -> GradientButton(
                        text = stringResource(R.string.request_live_view),
                        onClick = { viewModel.requestLiveView() }
                    )
                    LiveViewStatus.SHARING -> KidFortSecondaryButton(
                        text = stringResource(R.string.stop_live_view),
                        onClick = { viewModel.cancelLiveView() }
                    )
                    else -> KidFortSecondaryButton(
                        text = stringResource(R.string.cancel_live_view_request),
                        onClick = { viewModel.cancelLiveView() }
                    )
                }
            }
            }
            Spacer(Modifier.height(16.dp))
            Text(state.syncStatus, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(16.dp))
            // Banner slides visibly to the next slide every 4 seconds:
            // 250 ms slide in from the right plus fade, instead of a
            // hard cut. The dots below follow the current slide.
            AnimatedContent(
                targetState = slide,
                transitionSpec = {
                    (slideInHorizontally(animationSpec = tween(250)) { it } + fadeIn(tween(250)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(250)) { -it } + fadeOut(tween(250)))
                },
                label = "home_banner_slide",
                modifier = Modifier.fillMaxWidth()
            ) { targetSlide ->
                val bannerSlide = banners[targetSlide]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(KidFortRed)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bannerSlide.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Spacer(Modifier.height(8.dp))
                            Text(bannerSlide.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
                        }
                        Icon(
                            imageVector = bannerSlide.icon,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.size(110.dp).graphicsLayer { rotationZ = 15f }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                banners.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(if (index == slide) 24.dp else 8.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (index == slide) KidFortRed
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            val filterAllLabel = stringResource(R.string.all)
            val filterTodayLabel = stringResource(R.string.today)
            val filterWeekLabel = stringResource(R.string.this_week)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(filterAllLabel, filterTodayLabel, filterWeekLabel)) { label ->
                    KidFortFilterChip(label = label, selected = chip == label, onClick = { chip = label })
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(child?.name ?: stringResource(R.string.no_child_added_yet), style = MaterialTheme.typography.titleLarge)
                Text(
                    if (child == null) stringResource(R.string.add_a_child_to_start) else ScreenTime.formatMinutes(state.remainingMinutes) + stringResource(R.string.left_today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            HomeBigCardRow(
                leftLabel = stringResource(R.string.screen_time), leftIcon = Icons.Filled.DateRange, leftRoute = Screen.ScreenTime.route,
                rightLabel = stringResource(R.string.apps), rightIcon = Icons.Filled.List, rightRoute = Screen.Apps.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(12.dp))
            HomeBigCardRow(
                leftLabel = stringResource(R.string.location), leftIcon = Icons.Filled.LocationOn, leftRoute = Screen.Location.route,
                rightLabel = stringResource(R.string.alerts), rightIcon = Icons.Filled.Notifications, rightRoute = Screen.Alerts.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.top_apps_today), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    state.topApps.isEmpty() -> stringResource(R.string.no_usage_yet_today_grant_usage_access_in_setu)
                    state.usageSource == "REAL" -> stringResource(R.string.real_usage_from_usagestats)
                    else -> stringResource(R.string.sample_data_grant_usage_access_in_setup_to_se)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.height(12.dp))
            if (state.topApps.isEmpty()) {
                Text(stringResource(R.string.no_usage_yet_today), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.topApps) { app ->
                        KidFortCard(modifier = Modifier.width(160.dp).height(100.dp)) {
                            Text(app.appName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                            Text(ScreenTime.formatMinutes(app.minutes), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(if (app.blocked) stringResource(R.string.blocked) else stringResource(R.string.allowed), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Button 2, Screen Time (PRD FR-08, FR-09, FR-12, FR-13, FR-14).
 * Shows real UsageStats usage for the selected child, or for the
 * person using this phone themselves when no child exists (self
 * mode). Usage is loaded when this screen opens, so the numbers
 * are the real minutes on this phone, never a stale list. */
@Composable
fun ScreenTimeScreen(viewModel: KidFortViewModel, onWeeklyReportClick: () -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    // The subject of this screen: the selected child, or "You" in
    // self mode. The daily limit follows the subject too.
    val subjectName = child?.name ?: stringResource(R.string.yourself_name)
    val effectiveLimit = child?.dailyLimitMinutes ?: state.selfDailyLimitMinutes
    // Keyed on the subject and the saved limit, so the field shows
    // the value that was actually saved, never a stale typed value.
    var limitText by remember(child?.id, effectiveLimit) { mutableStateOf(effectiveLimit.toString()) }
    LaunchedEffect(Unit) {
        viewModel.loadUsageToday()
        viewModel.refreshWeeklyReport()
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.screen_time))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                stringResource(R.string.screen_time_for_0, subjectName),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KidFortFilterChip(label = stringResource(R.string.daily_limit), selected = true, onClick = {})
                KidFortFilterChip(label = stringResource(R.string.weekly_report), selected = false, onClick = onWeeklyReportClick)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.daily_limit), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.at_the_limit_non_essential_use_stops_showing), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = limitText, onValueChange = { if (it.all { c -> c.isDigit() }) limitText = it }, label = { Text(stringResource(R.string.minutes_per_day)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.save_limit), onClick = { limitText.toIntOrNull()?.let { viewModel.setDailyLimit(it) } })
                if (child != null) {
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(text = stringResource(R.string.grant_reward_time_30_minutes), onClick = { viewModel.grantRewardMinutes(30) })
                }
            }
            // Bedtime, school and study are rules for a child, so
            // this card only shows when a child is selected. In
            // self mode the parent's own Screen Time is the daily
            // limit and the usage above.
            if (child != null) {
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.bedtime_mode), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.bedtime_0_to_1, child?.bedtimeStart ?: "21:00", child?.bedtimeEnd ?: "07:00"), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.bedtime_on), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.bedtimeEnabled, onCheckedChange = { viewModel.setBedtimeEnabled(it) })
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.school_mode), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.school_0_to_1_only_approved_learning_and_esse, child?.schoolStart ?: "08:00", child?.schoolEnd ?: "15:00"), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.school_mode_on), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.schoolModeEnabled, onCheckedChange = { viewModel.setSchoolModeEnabled(it) })
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.study_mode), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.study_mode_allows_learning_apps_only_chosen_f), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.study_mode_on), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.studyModeEnabled, onCheckedChange = { viewModel.setStudyModeEnabled(it) })
                }
                val nowMinutes = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) * 60 + java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)
                val restriction = viewModel.restrictionNow(nowMinutes)
                Spacer(Modifier.height(8.dp))
                Text(if (restriction == null) stringResource(R.string.no_restriction_right_now) else stringResource(R.string.restriction_now_0, restriction), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.usage_today), style = MaterialTheme.typography.titleMedium)
                if (state.topApps.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.no_usage_yet_today_grant_usage_access_in_setu), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                } else {
                    Text(
                        stringResource(R.string.screen_time_today_0_used_1_left, ScreenTime.formatMinutes(state.usedMinutesToday), ScreenTime.formatMinutes(state.remainingMinutes)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    state.topApps.forEach { app ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                            Text(ScreenTime.formatMinutes(app.minutes), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // The weekly report card is tappable: it opens the full
            // weekly report screen with the real stored data. The
            // chip above does the same.
            GlassCard(modifier = Modifier.clickable { onWeeklyReportClick() }) {
                Text(stringResource(R.string.weekly_report), style = MaterialTheme.typography.titleMedium)
                val report = state.weeklyReport
                if (report == null || report.totalMinutes == 0) {
                    Text(stringResource(R.string.no_usage_history_stored_yet_recorded_days_app), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                } else {
                    Text(stringResource(R.string.total_this_week_0, ScreenTime.formatMinutes(report.totalMinutes)), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.blocked_attempts_0_alerts_1, report.blockedAttempts, report.alertCount), style = MaterialTheme.typography.bodyMedium)
                    report.totalsByDay.forEach { day ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(day.date, style = MaterialTheme.typography.bodyMedium)
                            Text(ScreenTime.formatMinutes(day.totalMinutes), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    report.totalsByApp.forEach { app ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                            Text(ScreenTime.formatMinutes(app.totalMinutes), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Weekly report detail screen. Opens from the weekly report chip
 * or card on the Screen Time screen, and shows the real report
 * for the selected child, or for the person using this phone
 * themselves in self mode: total minutes this week, blocked
 * attempts and alerts, totals per day and per app, all computed
 * from the stored daily usage rows. Refresh re-reads the stored
 * rows; the rows themselves are written by loadUsageToday from
 * real UsageStats minutes.
 */
@Composable
fun WeeklyReportScreen(viewModel: KidFortViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    val subjectName = child?.name ?: stringResource(R.string.yourself_name)
    LaunchedEffect(Unit) {
        viewModel.loadUsageToday()
        viewModel.refreshWeeklyReport()
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.weekly_report), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                stringResource(R.string.screen_time_for_0, subjectName),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(16.dp))
            GlassCard {
                val report = state.weeklyReport
                if (report == null || report.totalMinutes == 0) {
                    Text(stringResource(R.string.no_usage_history_stored_yet_recorded_days_app), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                } else {
                    Text(stringResource(R.string.total_this_week_0, ScreenTime.formatMinutes(report.totalMinutes)), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.blocked_attempts_0_alerts_1, report.blockedAttempts, report.alertCount), style = MaterialTheme.typography.bodyMedium)
                    if (report.alertsByType.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        report.alertsByType.forEach { (type, count) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(type, style = MaterialTheme.typography.bodyMedium)
                                Text(count.toString(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    report.totalsByDay.forEach { day ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(day.date, style = MaterialTheme.typography.bodyMedium)
                            Text(ScreenTime.formatMinutes(day.totalMinutes), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    report.totalsByApp.forEach { app ->
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                            Text(ScreenTime.formatMinutes(app.totalMinutes), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlineButton(text = stringResource(R.string.refresh_weekly_report), onClick = { viewModel.refreshWeeklyReport() })
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Button 3, Apps (PRD FR-15 to FR-17, FR-18, FR-19).
 * Real installed-apps list from PackageManager, with Block/Allow
 * per app, per-app limits, install approval, and uninstall control.
 * The old version only showed the 3 sample top apps. */
@Composable
fun AppsScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
        viewModel.loadUsageToday()
    }
    // Per-app limit editor: the old "Limit 60m" button always
    // wrote 60 and never let the parent pick a value.
    var limitTarget by remember { mutableStateOf<kidfort.rarestudio.com.ui.InstalledAppUi?>(null) }
    var limitInput by remember { mutableStateOf("60") }
    Box(modifier = Modifier.fillMaxSize()) {
        val target = limitTarget
        if (target != null) {
            AlertDialog(
                onDismissRequest = { limitTarget = null },
                title = { Text(stringResource(R.string.daily_limit_for_0, target.appName)) },
                text = {
                    OutlinedTextField(
                        value = limitInput,
                        onValueChange = { if (it.all { c -> c.isDigit() }) limitInput = it },
                        label = { Text(stringResource(R.string.minutes_per_day)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    GradientButton(text = stringResource(R.string.save_limit), onClick = {
                        limitInput.toIntOrNull()?.let { viewModel.setPerAppLimit(target.packageName, it) }
                        limitTarget = null
                    })
                },
                dismissButton = {
                    OutlineButton(text = stringResource(R.string.cancel), onClick = { limitTarget = null })
                }
            )
        }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            KidFortTopBar(title = stringResource(R.string.apps))
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    stringResource(R.string.block_or_allow_apps_from_the_real_installed_a),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (state.installedApps.isEmpty()) stringResource(R.string.loading_installed_apps) else stringResource(R.string.installed_apps_count, state.installedApps.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(16.dp))
            }
        }
        items(state.installedApps) { app ->
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                            Text(
                                (if (app.minutes > 0) ScreenTime.formatMinutes(app.minutes) + stringResource(R.string.today_2) else "") + if (app.isSystem) stringResource(R.string.system_app) else stringResource(R.string.installed_app),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        }
                        Switch(checked = !app.blocked, onCheckedChange = { viewModel.toggleInstalledAppBlocked(app.packageName) })
                    }
                    Text(if (app.blocked) stringResource(R.string.blocked) else stringResource(R.string.allowed), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlineButton(
                            text = if (state.perAppLimits[app.packageName] != null) stringResource(R.string.limit_0, ScreenTime.formatMinutes(state.perAppLimits[app.packageName]!!)) else stringResource(R.string.set_limit),
                            onClick = {
                                limitInput = (state.perAppLimits[app.packageName] ?: 60).toString()
                                limitTarget = app
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlineButton(
                            text = stringResource(R.string.uninstall),
                            onClick = {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_DELETE,
                                    android.net.Uri.parse("package:" + app.packageName)
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.uninstall_opens_the_android_system_prompt_the),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.per_app_limits), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.set_a_daily_limit_for_one_app_at_that_limit_t), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                for (app in state.installedApps.filter { app -> state.perAppLimits.containsKey(app.packageName) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(app.appName + stringResource(R.string.limit_0_2, ScreenTime.formatMinutes(state.perAppLimits[app.packageName] ?: 0)), style = MaterialTheme.typography.bodyMedium)
                        OutlineButton(text = stringResource(R.string.remove_limit), onClick = { viewModel.removePerAppLimit(app.packageName) }, modifier = Modifier.fillMaxWidth(0.4f))
                    }
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.install_approval), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (state.installRequests.isEmpty()) {
                    Text(stringResource(R.string.no_install_requests_yet_when_the_child_reques), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
                for (req in state.installRequests) {
                    GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(req.appName, style = MaterialTheme.typography.titleMedium)
                        Text(req.packageName, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                        Text(stringResource(R.string.status_0, req.status), style = MaterialTheme.typography.bodyMedium)
                        if (req.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GradientButton(text = stringResource(R.string.approve), onClick = { viewModel.approveInstallRequest(req.id) }, modifier = Modifier.weight(1f))
                                OutlineButton(text = stringResource(R.string.reject), onClick = { viewModel.rejectInstallRequest(req.id) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.note_the_installed_apps_list_is_read_with_pac), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    }
}

/** Button 4, Location (PRD FR-29 to FR-31). No hardcoded zones. */
@Composable
fun LocationScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var zoneName by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("200") }
    LaunchedEffect(Unit) {
        viewModel.loadLocationHistory()
    }
    val lastPoint = state.locationHistory.lastOrNull()
    val trackingOn = PermissionActions.isGranted(context, PermissionKey.LOCATION)
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.location))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            GlassCard {
                Text(stringResource(R.string.live_location), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.location_updates_run_in_the_background_while), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (lastPoint != null) {
                        stringResource(R.string.last_known_location_0_1_at, lastPoint.latitude, lastPoint.longitude) +
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(lastPoint.timestampMillis))
                    } else {
                        stringResource(R.string.last_known_location_not_available_yet)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                if (trackingOn) {
                    KidFortSecondaryButton(
                        text = stringResource(R.string.stop_location_tracking),
                        onClick = { kidfort.rarestudio.com.enforcement.LocationTrackingService.stop(context) }
                    )
                } else {
                    GradientButton(
                        text = stringResource(R.string.start_location_tracking),
                        onClick = {
                            PermissionActions.openSettings(context, PermissionKey.LOCATION)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.location_permission_is_not_granted_yet_grant),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.live_view), style = MaterialTheme.typography.titleMedium)
                Text(liveViewStatusText(state.liveViewStatus), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.live_view_needs_the_child_to_accept_the_scree_2), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                if (state.liveViewStatus == LiveViewStatus.NOT_REQUESTED) {
                    GradientButton(text = stringResource(R.string.request_live_view), onClick = { viewModel.requestLiveView() })
                } else {
                    OutlineButton(text = stringResource(R.string.cancel_live_view_request), onClick = { viewModel.cancelLiveView() })
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.safe_zones), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.create_a_zone_with_a_name_a_point_and_a_radiu), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = zoneName, onValueChange = { zoneName = it }, label = { Text(stringResource(R.string.zone_name_for_example_home)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = radius, onValueChange = { if (it.all { c -> c.isDigit() }) radius = it }, label = { Text(stringResource(R.string.radius_in_metres)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.add_safe_zone), onClick = {
                    if (zoneName.isNotBlank()) { viewModel.addZone(zoneName, radius.toFloatOrNull() ?: 200f); zoneName = "" }
                })
                if (state.zones.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.no_zones), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
                for (zone in state.zones) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.geofence_zone_radius, zone.name, zone.radiusMeters.toInt()), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineButton(text = stringResource(R.string.edit_300m), onClick = { viewModel.editZone(zone.id, zone.name, 300f, zone.latitude, zone.longitude) }, modifier = Modifier.fillMaxWidth(0.45f))
                            OutlineButton(text = stringResource(R.string.delete), onClick = { viewModel.deleteZone(zone.id) }, modifier = Modifier.fillMaxWidth(0.45f))
                        }
                    }
                }
                Text(stringResource(R.string.edit_changes_the_radius_to_300_m_in_this_scaf), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.location_history), style = MaterialTheme.typography.titleMedium)
                val trail = state.trailByDay
                if (trail.isEmpty()) {
                    Text(stringResource(R.string.no_location_points_stored_yet_points_are_stor), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
                for ((date, points) in trail) {
                    Text(date + " (" + points.size + stringResource(R.string.points), style = MaterialTheme.typography.titleMedium)
                    for (point in points.take(5)) {
                        Text("${point.latitude}, ${point.longitude}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (points.size > 5) Text(stringResource(R.string.and_0_more_points_that_day, points.size - 5), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.sos_history), style = MaterialTheme.typography.titleMedium)
                val sos = state.alerts.filter { it.type == "SOS" }
                if (sos.isEmpty()) Text(stringResource(R.string.no_sos_alerts_yet), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                sos.forEach { Text(it.title + ": " + it.message, style = MaterialTheme.typography.bodyMedium) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Button 5, Alerts (PRD FR-26, FR-38). Alerts from KidFort rules only. */
@Composable
fun AlertsScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            KidFortTopBar(title = stringResource(R.string.alerts))
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.one_feed_for_sos_safe_zone_blocked_web_tamper), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(16.dp))
                GlassCard {
                    Text(stringResource(R.string.live_view), style = MaterialTheme.typography.titleMedium)
                    Text(liveViewStatusText(state.liveViewStatus), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Spacer(Modifier.height(12.dp))
                    if (state.liveViewStatus == LiveViewStatus.NOT_REQUESTED) {
                        GradientButton(text = stringResource(R.string.request_live_view), onClick = { viewModel.requestLiveView() })
                    } else {
                        OutlineButton(text = stringResource(R.string.cancel_live_view_request), onClick = { viewModel.cancelLiveView() })
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (state.alerts.isEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    GlassCard { Text(stringResource(R.string.no_alerts), style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        items(state.alerts) { alert ->
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(alert.title, style = MaterialTheme.typography.titleMedium)
                        Text(alert.type, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    }
                    Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    GradientButton(text = if (alert.isRead) stringResource(R.string.read) else stringResource(R.string.mark_as_read), onClick = { viewModel.markAlertRead(alert.id) })
                }
            }
        }
    }
}
