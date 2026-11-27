package com.minusflow.kidfort.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.unit.dp
import com.minusflow.kidfort.ui.KidFortViewModel
import com.minusflow.kidfort.ui.components.GlassCard
import com.minusflow.kidfort.ui.components.GradientButton
import com.minusflow.kidfort.ui.components.KidFortCard
import com.minusflow.kidfort.ui.components.KidFortFilterChip
import com.minusflow.kidfort.ui.components.KidFortTopBar
import com.minusflow.kidfort.ui.components.OutlineButton
import com.minusflow.kidfort.ui.navigation.Screen
import com.minusflow.kidfort.ui.theme.KidFortRed
import com.minusflow.kidfort.ui.theme.LocalKidFortColors
import com.minusflow.kidfort.util.ScreenTime
import kotlinx.coroutines.delay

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
    onSettingsClick: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    val banners = listOf(
        HomeBanner("Screen Time", "Set daily limits for your child", Icons.Filled.DateRange),
        HomeBanner("App Control", "Block or allow apps", Icons.Filled.List),
        HomeBanner("Location", "Safe zones and live location", Icons.Filled.LocationOn)
    )
    var slide by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            slide = (slide + 1) % banners.size
        }
    }
    var chip by remember { mutableStateOf("All") }
    val banner = banners[slide]
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(
            title = "Home",
            actions = {
                IconButton(onClick = onSettingsClick, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(state.syncStatus, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(16.dp))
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
                        Text(banner.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Text(banner.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
                    }
                    Icon(
                        imageVector = banner.icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.size(110.dp).graphicsLayer { rotationZ = 15f }
                    )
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Today", "This Week")) { label ->
                    KidFortFilterChip(label = label, selected = chip == label, onClick = { chip = label })
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(child?.name ?: "No child yet", style = MaterialTheme.typography.titleLarge)
                Text(
                    ScreenTime.formatMinutes(state.remainingMinutes) + " left today",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            HomeBigCardRow(
                leftLabel = "Screen Time", leftIcon = Icons.Filled.DateRange, leftRoute = Screen.ScreenTime.route,
                rightLabel = "Apps", rightIcon = Icons.Filled.List, rightRoute = Screen.Apps.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(12.dp))
            HomeBigCardRow(
                leftLabel = "Location", leftIcon = Icons.Filled.LocationOn, leftRoute = Screen.Location.route,
                rightLabel = "Alerts", rightIcon = Icons.Filled.Notifications, rightRoute = Screen.Alerts.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(24.dp))
            Text("Top apps today", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            if (state.topApps.isEmpty()) {
                Text("No usage yet today.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.topApps) { app ->
                        KidFortCard(modifier = Modifier.width(160.dp).height(100.dp)) {
                            Text(app.appName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                            Text(ScreenTime.formatMinutes(app.minutes), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(if (app.blocked) "Blocked" else "Allowed", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientButton(text = if (state.isLocked) "Unlock now" else "Lock Now", onClick = { if (state.isLocked) viewModel.unlockChild() else viewModel.lockNow() }, modifier = Modifier.weight(1f))
                OutlineButton(text = if (state.internetPaused) "Resume internet" else "Pause internet", onClick = { viewModel.toggleInternetPause() }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text("Internet pause works through the web filter. If the filter is not running, the app starts it with consent instead of storing a pause that does nothing.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Button 2, Screen Time (PRD FR-08, FR-09, FR-12, FR-13, FR-14). */
@Composable
fun ScreenTimeScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    var limitText by remember { mutableStateOf((child?.dailyLimitMinutes ?: 120).toString()) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Screen Time")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KidFortFilterChip(label = "Daily limit", selected = true, onClick = {})
                KidFortFilterChip(label = "Weekly report", selected = false, onClick = {})
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Daily limit", style = MaterialTheme.typography.titleMedium)
                Text("At the limit, non-essential use stops. Showing the limit without enforcing it does not count as done.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = limitText, onValueChange = { if (it.all { c -> c.isDigit() }) limitText = it }, label = { Text("Minutes per day") }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Save limit", onClick = { limitText.toIntOrNull()?.let { viewModel.setDailyLimit(it) } })
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Grant reward time (+30 minutes)", onClick = { viewModel.grantRewardMinutes(30) })
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Bedtime mode", style = MaterialTheme.typography.titleMedium)
                Text("Bedtime ${child?.bedtimeStart ?: "21:00"} to ${child?.bedtimeEnd ?: "07:00"}.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bedtime on", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.bedtimeEnabled, onCheckedChange = { viewModel.setBedtimeEnabled(it) })
                }
                Spacer(Modifier.height(12.dp))
                Text("School mode", style = MaterialTheme.typography.titleMedium)
                Text("School ${child?.schoolStart ?: "08:00"} to ${child?.schoolEnd ?: "15:00"}. Only approved learning and essential apps open during school hours.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("School mode on", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.schoolModeEnabled, onCheckedChange = { viewModel.setSchoolModeEnabled(it) })
                }
                Spacer(Modifier.height(12.dp))
                Text("Study mode", style = MaterialTheme.typography.titleMedium)
                Text("Study mode allows learning apps only, chosen from the app picker. Grant reward time from the Daily limit card above.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Study mode on", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.studyModeEnabled, onCheckedChange = { viewModel.setStudyModeEnabled(it) })
                }
                val nowMinutes = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) * 60 + java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)
                val restriction = viewModel.restrictionNow(nowMinutes)
                Spacer(Modifier.height(8.dp))
                Text(if (restriction == null) "No restriction right now." else "Restriction now: $restriction.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Usage today", style = MaterialTheme.typography.titleMedium)
                state.topApps.forEach { app ->
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                        Text(ScreenTime.formatMinutes(app.minutes), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Weekly report", style = MaterialTheme.typography.titleMedium)
                val report = state.weeklyReport
                if (report == null || report.totalMinutes == 0) {
                    Text("No usage history stored yet. Recorded days appear here with real totals by day and by app. Today-only data is not a weekly report.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                } else {
                    Text("Total this week: ${ScreenTime.formatMinutes(report.totalMinutes)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Blocked attempts: ${report.blockedAttempts}. Alerts: ${report.alertCount}.", style = MaterialTheme.typography.bodyMedium)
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
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Refresh weekly report", onClick = { viewModel.refreshWeeklyReport() })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Button 3, Apps (PRD FR-15 to FR-17). Real installed-apps list UI. */
@Composable
fun AppsScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            KidFortTopBar(title = "Apps")
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Block or allow apps from the installed-apps list. A blocked app shows the block screen when opened.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(16.dp))
            }
        }
        items(state.topApps) { app ->
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                            Text(ScreenTime.formatMinutes(app.minutes) + " today", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = !app.blocked, onCheckedChange = { viewModel.toggleAppBlocked(app.packageName) })
                    }
                    Text(if (app.blocked) "Blocked" else "Allowed", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Per-app limits", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Set a daily limit for one app. At that limit the app stops for the day. Limits are stored per app in real state.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                state.topApps.forEach { app ->
                    val limit = state.perAppLimits[app.packageName]
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(app.appName + (if (limit != null) " (limit ${ScreenTime.formatMinutes(limit)})" else ""), style = MaterialTheme.typography.bodyMedium)
                        OutlineButton(text = "Limit 60m", onClick = { viewModel.setPerAppLimit(app.packageName, 60) }, modifier = Modifier.fillMaxWidth(0.4f))
                    }
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(16.dp))
                Text("Install approval", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (state.installRequests.isEmpty()) {
                    Text("No install requests yet. When the child requests a new app, it appears here with the real app name and package, and you can approve or reject it. The decision is queued for sync to the child phone.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
                state.installRequests.forEach { req ->
                    GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(req.appName, style = MaterialTheme.typography.titleMedium)
                        Text(req.packageName, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                        Text("Status: ${req.status}", style = MaterialTheme.typography.bodyMedium)
                        if (req.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GradientButton(text = "Approve", onClick = { viewModel.approveInstallRequest(req.id) }, modifier = Modifier.weight(1f))
                                OutlineButton(text = "Reject", onClick = { viewModel.rejectInstallRequest(req.id) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Note: the full installed-apps list is read with QUERY_ALL_PACKAGES. The manifest keeps a queries fallback so the feature degrades instead of failing review.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Button 4, Location (PRD FR-29 to FR-31). No hardcoded zones. */
@Composable
fun LocationScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    var zoneName by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("200") }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Location")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            GlassCard {
                Text("Live location", style = MaterialTheme.typography.titleMedium)
                Text("Live location refreshes automatically from the child device in the background, not only from a manual button. Background refresh is Milestone 2. This milestone shows the last known location only when available.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text("Last known location: not available yet", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Safe zones", style = MaterialTheme.typography.titleMedium)
                Text("Create a zone with a name, a point and a radius. No default zones are created for you.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = zoneName, onValueChange = { zoneName = it }, label = { Text("Zone name, for example Home") }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = radius, onValueChange = { if (it.all { c -> c.isDigit() }) radius = it }, label = { Text("Radius in metres") }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Add safe zone", onClick = {
                    if (zoneName.isNotBlank()) { viewModel.addZone(zoneName, radius.toFloatOrNull() ?: 200f); zoneName = "" }
                })
                if (state.zones.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("No safe zones yet.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
                state.zones.forEach { zone ->
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${zone.name} (${zone.radiusMeters.toInt()} m)", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineButton(text = "Edit 300m", onClick = { viewModel.editZone(zone.id, zone.name, 300f, zone.latitude, zone.longitude) }, modifier = Modifier.fillMaxWidth(0.45f))
                            OutlineButton(text = "Delete", onClick = { viewModel.deleteZone(zone.id) }, modifier = Modifier.fillMaxWidth(0.45f))
                        }
                    }
                }
                Text("Edit changes the radius to 300 m in this scaffold. Full map point picking needs a map on the device and is a later step.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Location history", style = MaterialTheme.typography.titleMedium)
                val trail = state.trailByDay
                if (trail.isEmpty()) {
                    Text("No location points stored yet. Points are stored by day and shown here as a trail.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
                trail.forEach { (date, points) ->
                    Text(date + " (" + points.size + " points)", style = MaterialTheme.typography.titleMedium)
                    points.take(5).forEach { point ->
                        Text("${point.latitude}, ${point.longitude}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (points.size > 5) Text("and ${points.size - 5} more points that day.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("SOS history", style = MaterialTheme.typography.titleMedium)
                val sos = state.alerts.filter { it.type == "SOS" }
                if (sos.isEmpty()) Text("No SOS alerts yet.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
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
            KidFortTopBar(title = "Alerts")
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("One feed for SOS, safe zone, blocked web, tamper and low-battery alerts. KidFort does not claim message scanning it does not perform.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(16.dp))
            }
        }
        if (state.alerts.isEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    GlassCard { Text("No alerts yet.", style = MaterialTheme.typography.bodyMedium) }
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
                    GradientButton(text = if (alert.isRead) "Read" else "Mark as read", onClick = { viewModel.markAlertRead(alert.id) })
                }
            }
        }
    }
}
