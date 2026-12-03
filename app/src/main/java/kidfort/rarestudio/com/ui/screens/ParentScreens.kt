package kidfort.rarestudio.com.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.InstalledAppUi
import kidfort.rarestudio.com.enforcement.BiometricUnlock
import kidfort.rarestudio.com.enforcement.LiveViewStatus
import kidfort.rarestudio.com.enforcement.LocationTrackingService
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
import kidfort.rarestudio.com.ui.components.ReferenceFeatureCard
import kidfort.rarestudio.com.ui.components.ScreenBottomSpacer
import kidfort.rarestudio.com.ui.components.ShieldIcon
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.components.ParentPhotoAvatar
import kidfort.rarestudio.com.ui.components.ThreeDIconChip
import kidfort.rarestudio.com.ui.components.ProgressRing
import kidfort.rarestudio.com.ui.navigation.Screen
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.AppNames
import kidfort.rarestudio.com.util.ScreenTime
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

private data class HomeBanner(val title: String, val subtitle: String, val icon: ImageVector)

/**
 * One of the 2x2 big cards, RareVid Home style: large, label only,
 * with a tilted stacked icon visual on the right. No subtitle.
 */
/**
 * Round 12 items 3 and 89: the Home tile is now the reference
 * app style. Text on the left, a tilted flat maroon icon visual
 * on the right, rounded 24.dp corners. Flat, clean, no 3D depth,
 * no gloss, no shadow. Delegates to ReferenceFeatureCard, the
 * one shared reference-style card.
 */
@Composable
private fun HomeBigCard(
    label: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ReferenceFeatureCard(
        label = label,
        subtitle = subtitle,
        icon = icon,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun HomeBigCardRow(
    leftLabel: String,
    leftSubtitle: String,
    leftIcon: ImageVector,
    leftRoute: String,
    rightLabel: String,
    rightSubtitle: String,
    rightIcon: ImageVector,
    rightRoute: String,
    onNavigate: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeBigCard(
            label = leftLabel,
            subtitle = leftSubtitle,
            icon = leftIcon,
            onClick = { onNavigate(leftRoute) },
            modifier = Modifier.weight(1f)
        )
        HomeBigCard(
            label = rightLabel,
            subtitle = rightSubtitle,
            icon = rightIcon,
            onClick = { onNavigate(rightRoute) },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Round 11 item 4: the same big tile row, but with plain click
 * actions instead of routes. The All features grid needs actions
 * that are already wired as callbacks on HomeScreen (tabs use
 * navigateToTab, detail screens use navigate), so a route alone
 * would open some of them the wrong way.
 */
@Composable
private fun HomeBigActionRow(
    leftLabel: String,
    leftSubtitle: String,
    leftIcon: ImageVector,
    leftOnClick: () -> Unit,
    rightLabel: String,
    rightSubtitle: String,
    rightIcon: ImageVector,
    rightOnClick: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeBigCard(
            label = leftLabel,
            subtitle = leftSubtitle,
            icon = leftIcon,
            onClick = leftOnClick,
            modifier = Modifier.weight(1f)
        )
        HomeBigCard(
            label = rightLabel,
            subtitle = rightSubtitle,
            icon = rightIcon,
            onClick = rightOnClick,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Item 24 (showcase): Home, exactly like the showcase.
 *
 * Top bar: hamburger menu on the left, the KidFort shield and name,
 * a bell on the right that opens Alerts (with a red dot while any
 * alert is unread). Then "Hello, Parent" and "All protections are
 * active.", the selected child chip (avatar, name, Age and Online
 * or Offline, chevron to the Children tab), a 2x2 grid of tiles
 * (Screen Time, Apps, Reels, Location), and the red "Protection is
 * ON" card with a real switch. The banner slides, filter chips, Top
 * apps row and the old Controls and Live cards are gone: the
 * showcase Home has none of them, and Controls and Live live on
 * their own screens reached from the hamburger menu. Item 27: the
 * hamburger menu also lists every screen (Screen Time, Apps,
 * Reels, Location, Children, Reports, Alerts, Profile, Settings),
 * so no screen is hidden from Home.
 *
 * The Protection switch is real: it is the master protection flag
 * in DataStore. When the parent turns it off, the watch service
 * enforces no rule until it is turned back on. It does not pause
 * the VPN by itself; Pause Internet stays on the Controls screen.
 */

/**
 * Item 39: premium navigation drawer. The old hamburger menu was
 * a plain drop-down menu: a flat white panel with plain black text
 * rows and no icons, which is what the screenshot showed. This
 * drawer matches the showcase instead: a clean white header with
 * the shield and the Kid black / Fort red wordmark, a profile card,
 * grouped sections with small labels, and every row with a red
 * icon in a tinted rounded square, a label and a chevron. Every
 * row still opens its screen; the drawer closes first.
 *
 * Round 8 item 51: no gradients in the sidebar. The old red
 * gradient header looked strange, so the header is plain white
 * now, the wordmark sits directly on it, and the subtitle is
 * muted grey. Only the sidebar changed, the rest of the app
 * keeps its design.
 */
@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = LocalKidFortColors.current.textMuted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 4.dp)
    )
}

/**
 * Round 9 item 52, new reference: a drawer row is a small plain
 * maroon line icon, a semibold label and a chevron, on white, with
 * no tinted icon square. [trailing] replaces the chevron when a
 * row shows something else, like the mini bar chart on Activity
 * Reports.
 */
@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = LocalKidFortColors.current.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Round 9 item 52: the tiny multi-colour bar chart on the Activity Reports drawer row, like the reference. */
@Composable
private fun MiniBarChart() {
    Row(
        modifier = Modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val heights = listOf(8.dp, 14.dp, 10.dp, 18.dp, 12.dp)
        val colors = listOf(
            MaterialTheme.colorScheme.onSurface,
            MaterialTheme.colorScheme.onSurfaceVariant,
            LocalKidFortColors.current.textMuted,
            MaterialTheme.colorScheme.onSurface,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        heights.forEachIndexed { index, height ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors[index])
            )
        }
    }
}

@Composable
private fun PremiumDrawerContent(
    parentName: String,
    parentEmail: String,
    parentPhotoLocalPath: String? = null,
    planName: String,
    appVersion: String,
    themePreference: String,
    onThemePreferenceChange: (String) -> Unit,
    onCloseThen: (() -> Unit) -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenApps: () -> Unit,
    onReelsClick: () -> Unit,
    onOpenLocation: () -> Unit,
    onChildrenClick: () -> Unit,
    onOpenReports: () -> Unit,
    onAlertsClick: () -> Unit,
    onControlsClick: () -> Unit,
    onLiveClick: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit
) {
    val effectiveDark = when (themePreference) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val displayName = parentName.ifBlank { stringResource(R.string.parent) }
    val profileSubtitle = parentEmail.ifBlank { planName }
    Column(
        modifier = Modifier
            .width(320.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
    ) {
        // Round 18 item 110: the sidebar top shows the KidFort
        // icon and name, above the Parent Account card. Round 16
        // removed the wide-logo header to match the mockup, but
        // the user wants the icon and name here, so they are back
        // as a compact header row, not a full logo banner.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShieldIcon(sizeDp = 40, monochrome = true)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "KidFort",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        // Round 9 item 52, new reference: Parent Account card.
        // Avatar, "Parent Account", email, pencil to edit, and a
        // "Manage profile" row below a divider.
        KidFortCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
            onClick = { onCloseThen(onProfileClick) },
            contentPadding = PaddingValues(12.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Round 10 item 76: the saved parent photo, or
                    // the initial-letter circle when no photo is set.
                    ParentPhotoAvatar(
                        displayName = displayName,
                        localPath = parentPhotoLocalPath,
                        sizeDp = 44
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.drawer_parent_account),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = profileSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    IconButton(
                        onClick = { onCloseThen(onProfileClick) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.drawer_manage_profile),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Round 9 item 52, new reference: MANAGE section with
        // Screen Time, App Limits, Media and Reels, Location
        // Tracking; FAMILY AND INSIGHTS with Children Profiles,
        // Activity Reports (mini bar chart), Smart Alerts and
        // System Controls. Same plain maroon line-icon rows.
        DrawerSectionLabel(stringResource(R.string.drawer_manage_caps))
        DrawerRow(
            icon = Icons.Filled.DateRange,
            label = stringResource(R.string.screen_time),
            onClick = { onCloseThen(onOpenScreenTime) }
        )
        DrawerRow(
            icon = Icons.Filled.GridView,
            label = stringResource(R.string.drawer_app_limits),
            onClick = { onCloseThen(onOpenApps) }
        )
        DrawerRow(
            icon = Icons.Filled.PlayCircle,
            label = stringResource(R.string.drawer_media_reels),
            onClick = { onCloseThen(onReelsClick) }
        )
        DrawerRow(
            icon = Icons.Filled.LocationOn,
            label = stringResource(R.string.drawer_location_tracking),
            onClick = { onCloseThen(onOpenLocation) }
        )
        DrawerSectionLabel(stringResource(R.string.drawer_family_insights))
        DrawerRow(
            icon = Icons.Filled.People,
            label = stringResource(R.string.drawer_children_profiles),
            onClick = { onCloseThen(onChildrenClick) }
        )
        DrawerRow(
            icon = Icons.Filled.BarChart,
            label = stringResource(R.string.drawer_activity_reports),
            onClick = { onCloseThen(onOpenReports) },
            trailing = { MiniBarChart() }
        )
        DrawerRow(
            icon = Icons.Filled.Notifications,
            label = stringResource(R.string.drawer_smart_alerts),
            onClick = { onCloseThen(onAlertsClick) }
        )
        DrawerRow(
            icon = Icons.Filled.Tune,
            label = stringResource(R.string.drawer_system_controls),
            onClick = { onCloseThen(onControlsClick) }
        )
        DrawerRow(
            icon = Icons.Filled.Videocam,
            label = stringResource(R.string.live_view),
            onClick = { onCloseThen(onLiveClick) }
        )
        DrawerSectionLabel(stringResource(R.string.drawer_account))
        DrawerRow(
            icon = Icons.Filled.Person,
            label = stringResource(R.string.profile),
            onClick = { onCloseThen(onProfileClick) }
        )
        DrawerRow(
            icon = Icons.Filled.CreditCard,
            label = stringResource(R.string.subscription),
            onClick = { onCloseThen(onOpenSubscription) }
        )
        DrawerRow(
            icon = Icons.Filled.Settings,
            label = stringResource(R.string.settings),
            onClick = { onCloseThen(onSettingsClick) }
        )
        DrawerSectionLabel(stringResource(R.string.drawer_appearance))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onThemePreferenceChange(if (effectiveDark) "light" else "dark")
                }
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (effectiveDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = if (effectiveDark) stringResource(R.string.switch_to_light_theme)
                else stringResource(R.string.switch_to_dark_theme),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = effectiveDark,
                onCheckedChange = {
                    onThemePreferenceChange(if (it) "dark" else "light")
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
        DrawerRow(
            icon = Icons.Filled.DarkMode,
            label = stringResource(R.string.theme_system),
            onClick = { onCloseThen { onThemePreferenceChange("system") } }
        )
        DrawerSectionLabel(stringResource(R.string.drawer_more))
        DrawerRow(
            icon = Icons.Filled.Description,
            label = stringResource(R.string.privacy_policy),
            onClick = { onCloseThen(onOpenPrivacyPolicy) }
        )
        DrawerRow(
            icon = Icons.Filled.Description,
            label = stringResource(R.string.terms_2),
            onClick = { onCloseThen(onOpenTerms) }
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.drawer_version_signed_in, appVersion),
            style = MaterialTheme.typography.bodySmall,
            color = LocalKidFortColors.current.textMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
fun HomeScreen(
    viewModel: KidFortViewModel,
    onNavigate: (String) -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onChildrenClick: () -> Unit = {},
    onReelsClick: () -> Unit = {},
    // Item 24: the bell in the Home top bar opens Alerts.
    onAlertsClick: () -> Unit = {},
    // Item 27: every screen is reachable from Home. The tiles cover
    // Screen Time, Apps, Reels and Location; the menu below covers
    // all of them plus Children, Reports, Alerts, Profile and
    // Settings, so no screen is hidden from Home.
    onOpenScreenTime: () -> Unit = {},
    onOpenApps: () -> Unit = {},
    onOpenLocation: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    // Item 17: Controls and Live open on their own screens.
    onControlsClick: () -> Unit = {},
    onLiveClick: () -> Unit = {},
    // Round 12 item 86: re-enable Device Admin after it was
    // removed in Android Settings.
    onOpenPermissions: () -> Unit = {},
    // Menu entries (item 23): the hamburger menu opens these.
    onOpenSubscription: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    themePreference: String = "dark",
    onThemePreferenceChange: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    // Item 39: the hamburger opens a premium navigation
    // drawer (PremiumDrawerContent below), not a plain
    // drop-down menu. The drawer closes before the chosen
    // screen opens, so the navigation never fires twice.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val closeDrawerThen: (() -> Unit) -> Unit = { action ->
        drawerScope.launch { drawerState.close() }
        action()
    }
    val unreadAlerts = state.alerts.count { !it.isRead }
    val isOnline = state.lastSeenMillis != null &&
        System.currentTimeMillis() - state.lastSeenMillis!! < 10 * 60 * 1000
    // Round 9 item 52, new reference: the drawer footer shows the
    // real installed version, like the reference "Version 1.2.0".
    val context = LocalContext.current
    val installedVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (e: Exception) { "1.0.0" }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PremiumDrawerContent(
                parentName = state.parentDisplayName,
                parentEmail = state.parentEmail,
                parentPhotoLocalPath = state.parentPhotoLocalPath,
                planName = state.plan.name,
                appVersion = installedVersion,
                themePreference = themePreference,
                onThemePreferenceChange = onThemePreferenceChange,
                onCloseThen = closeDrawerThen,
                onProfileClick = onProfileClick,
                onSettingsClick = onSettingsClick,
                onOpenScreenTime = onOpenScreenTime,
                onOpenApps = onOpenApps,
                onReelsClick = onReelsClick,
                onOpenLocation = onOpenLocation,
                onChildrenClick = onChildrenClick,
                onOpenReports = onOpenReports,
                onAlertsClick = onAlertsClick,
                onControlsClick = onControlsClick,
                onLiveClick = onLiveClick,
                onOpenSubscription = onOpenSubscription,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTerms = onOpenTerms
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Light-theme reference match: Home has no dark header.
        // The top row, greeting and cards all sit on the theme
        // background, dark text on white in the light theme, like
        // the Calm Monochrome Studio mockup. The shield is
        // greyscale here, like the mockup. Tapping the shield
        // and name opens the drawer, the bell opens Alerts.
        // Round 18 item 109: the top name and shield were far
        // too small. The shield is 44dp now and the name is a
        // 26sp SemiBold headline, so the header branding is
        // clearly visible, like the reference mockup.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.clickable { drawerScope.launch { drawerState.open() } },
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShieldIcon(sizeDp = 44, monochrome = true)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "KidFort",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onAlertsClick, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = stringResource(R.string.alerts),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    if (unreadAlerts > 0) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Round 10 item 76: the saved parent photo next
            // to the greeting, or the initial circle.
            ParentPhotoAvatar(
                displayName = state.parentDisplayName,
                localPath = state.parentPhotoLocalPath,
                sizeDp = 48
            )
            Spacer(Modifier.width(12.dp))
            // Round 18 item 108a: this Column had no weight, so
            // in the Row it was measured at the full Row width and
            // the subtitle was clipped by the avatar width at the
            // right edge ("1 connected devic..."). With weight it
            // takes only the space left after the avatar, and both
            // lines ellipsize cleanly instead of running off the
            // screen.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Round 10 item 69: greet by the account name,
                    // never a generic "Hello, Parent!".
                    stringResource(R.string.hello_name, state.parentDisplayName),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.home_protections_active_device),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(modifier = Modifier.padding(top = 16.dp).padding(horizontal = 16.dp)) {
            // Round 9 item 52, new reference: when no child is
            // added yet, the card says "No Child Added Yet" with a
            // plus box and a full-width "+ Add child profile"
            // button, like the reference. With a child, the chip
            // below shows that child.
            if (child == null) {
                KidFortCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onChildrenClick,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "+",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(R.string.no_child_added_yet),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.home_add_child_profile),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            } else {
            // Selected child chip, like the showcase: avatar, name,
            // Online and last active, chevron to the Children tab.
            // Item 37: compact, 12.dp padding, 40.dp avatar and
            // titleMedium name, not the tall card with a 48.dp "?"
            // circle and titleLarge text in the screenshot.
            KidFortCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onChildrenClick,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val childInitial = child?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            childInitial,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            child?.name ?: stringResource(R.string.no_child_added_yet),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (child != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = if (isOnline) MaterialTheme.colorScheme.onSurface else LocalKidFortColors.current.textMuted,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    // Item 26, second UI kit: the Home
                                    // child chip reads "Age: 12, Online"
                                    // (or Offline), like the kit.
                                    stringResource(R.string.age_0, child.age) + " \u2022 " +
                                        if (isOnline) stringResource(R.string.online)
                                        else stringResource(R.string.offline),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            }
            Spacer(Modifier.height(12.dp))
            // Round 12 item 86: Device Admin was removed in
            // Android Settings after being active. A warning
            // banner with a white pill button to turn protection
            // back on. It stays until the admin is granted again.
            // Round 16 item 99: a warning uses the guide error
            // red, the only colour allowed in the interface.
            if (state.adminRemovedWarning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.error)
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.admin_removed_warning),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onError
                        )
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { onOpenPermissions() }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.admin_removed_open_permissions),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.Black
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HomeBigCardRow(
                leftLabel = stringResource(R.string.screen_time), leftSubtitle = stringResource(R.string.home_screen_time_subtitle), leftIcon = Icons.Filled.DateRange, leftRoute = Screen.ScreenTime.route,
                rightLabel = stringResource(R.string.home_app_controls), rightSubtitle = stringResource(R.string.home_app_controls_subtitle), rightIcon = Icons.Filled.GridView, rightRoute = Screen.Apps.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(10.dp))
            HomeBigCardRow(
                // Item 26, second UI kit: second row is Reels then
                // Location (the first kit had Location then Reels).
                // Round 9 item 52, new reference: Reels and Video,
                // then Live Location, with subtitles.
                leftLabel = stringResource(R.string.home_reels_video), leftSubtitle = stringResource(R.string.home_reels_video_subtitle), leftIcon = Icons.Filled.PlayCircle, leftRoute = Screen.Reels.route,
                rightLabel = stringResource(R.string.home_live_location), rightSubtitle = stringResource(R.string.home_live_location_subtitle), rightIcon = Icons.Filled.LocationOn, rightRoute = Screen.Location.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(16.dp))
            // Round 11 item 4: every main feature on the front
            // line, not only the 4 tiles above. Each tile opens
            // its real screen; none is dead. SOS opens Alerts,
            // where SOS alerts live. Bedtime opens Screen Time,
            // where the Bedtime row lives. Study Time and Web
            // Filter open Controls, where they live.
            Text(
                text = stringResource(R.string.all_features),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            HomeBigActionRow(
                leftLabel = stringResource(R.string.children), leftSubtitle = stringResource(R.string.home_children_subtitle), leftIcon = Icons.Filled.People, leftOnClick = onChildrenClick,
                rightLabel = stringResource(R.string.reports), rightSubtitle = stringResource(R.string.home_reports_subtitle), rightIcon = Icons.Filled.BarChart, rightOnClick = onOpenReports
            )
            Spacer(Modifier.height(10.dp))
            HomeBigActionRow(
                leftLabel = stringResource(R.string.alerts), leftSubtitle = stringResource(R.string.home_alerts_subtitle), leftIcon = Icons.Filled.Notifications, leftOnClick = onAlertsClick,
                rightLabel = stringResource(R.string.settings), rightSubtitle = stringResource(R.string.home_settings_subtitle), rightIcon = Icons.Filled.Settings, rightOnClick = onSettingsClick
            )
            Spacer(Modifier.height(10.dp))
            HomeBigActionRow(
                leftLabel = stringResource(R.string.web_filter), leftSubtitle = stringResource(R.string.home_web_filter_subtitle), leftIcon = Icons.Filled.Shield, leftOnClick = onControlsClick,
                rightLabel = stringResource(R.string.live_view), rightSubtitle = stringResource(R.string.home_live_view_subtitle), rightIcon = Icons.Filled.Videocam, rightOnClick = onLiveClick
            )
            Spacer(Modifier.height(10.dp))
            HomeBigActionRow(
                leftLabel = stringResource(R.string.sos_title), leftSubtitle = stringResource(R.string.home_sos_subtitle), leftIcon = Icons.Filled.Sos, leftOnClick = onAlertsClick,
                rightLabel = stringResource(R.string.bedtime_mode), rightSubtitle = stringResource(R.string.home_bedtime_subtitle), rightIcon = Icons.Filled.Bedtime, rightOnClick = onOpenScreenTime
            )
            Spacer(Modifier.height(10.dp))
            HomeBigActionRow(
                leftLabel = stringResource(R.string.study_mode), leftSubtitle = stringResource(R.string.home_study_subtitle), leftIcon = Icons.Filled.Edit, leftOnClick = onControlsClick,
                rightLabel = stringResource(R.string.my_plan), rightSubtitle = stringResource(R.string.home_my_plan_subtitle), rightIcon = Icons.Filled.CreditCard, rightOnClick = onOpenSubscription
            )
            Spacer(Modifier.height(12.dp))
            // Light-theme reference match: the Active Security
            // card. White card, "Active Security" and "Rules,
            // blocking and monitoring", a grey "Open" pill and
            // the shield in a monochrome rounded square. Open
            // goes to System Controls, where the Protection
            // master switch now lives.
            KidFortCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onControlsClick
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.active_security),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.active_security_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.open),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    ThreeDIconChip(icon = Icons.Filled.Shield, sizeDp = 64, iconSizeDp = 32, cornerDp = 16)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.height(96.dp))
    }
    }
}

/** Item 26, second UI kit: "2 hours 30 minutes", "1 hour 5 minutes", "45 minutes". */
private fun formatMinutesLong(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    return when {
        hours > 0 && mins > 0 -> "$hours hour${if (hours > 1) "s" else ""} $mins minute${if (mins > 1) "s" else ""}"
        hours > 0 -> "$hours hour${if (hours > 1) "s" else ""}"
        else -> "$mins minute${if (mins != 1) "s" else ""}"
    }
}

/** Button 2, Screen Time (PRD FR-08, FR-09, FR-12, FR-13, FR-14).
 * Item 24 (showcase): two tabs, Daily Limit and Weekly Report.
 * Daily Limit shows the big red ring with used minutes of the
 * daily limit, then rows: Daily Limit (tap to edit the minutes),
 * Bedtime Mode with its time range and switch, Usage Today (tap
 * to see app-wise usage). Weekly Report shows the real stored
 * weekly report inline. School and study modes live on the
 * Controls screen, not here.
 *
 * The subject is the selected child, or "You" in self mode. The
 * daily limit follows the subject too.
 */
@Composable
fun ScreenTimeScreen(
    viewModel: KidFortViewModel,
    onWeeklyReportClick: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsState()
    val child = state.selectedChild
    val subjectName = child?.name ?: stringResource(R.string.yourself_name)
    val effectiveLimit = child?.dailyLimitMinutes ?: state.selfDailyLimitMinutes
    var limitText by remember(child?.id, effectiveLimit) { mutableStateOf(effectiveLimit.toString()) }
    var tab by remember { mutableIntStateOf(0) }
    var showLimitEditor by remember { mutableStateOf(false) }
    var showUsage by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
        viewModel.loadUsageToday()
        viewModel.refreshWeeklyReport()
    }
    // Round 18 item 113: re-read usage every 30 seconds while
    // the screen stays open. The old screen loaded once on
    // entry, so the numbers froze the moment the screen opened
    // and the parent watched a stale total while apps kept
    // running. UsageStats itself still lags the live second by
    // a couple of minutes on some phones: that is the system's
    // aggregation, not KidFort rounding, and the screen shows
    // the exact numbers the system has reported so far.
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            viewModel.loadUsageToday()
        }
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.screen_time), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                stringResource(R.string.screen_time_for_0, subjectName),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KidFortFilterChip(
                    label = stringResource(R.string.daily_limit),
                    selected = tab == 0,
                    onClick = { tab = 0 }
                )
                KidFortFilterChip(
                    label = stringResource(R.string.weekly_report),
                    selected = tab == 1,
                    onClick = { tab = 1 }
                )
            }
            Spacer(Modifier.height(16.dp))
            if (tab == 0) {
                // Red ring: used minutes of the daily limit, like
                // the showcase (1h 20m of 2h 30m).
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ProgressRing(
                        fraction = if (effectiveLimit > 0) state.usedMinutesToday.toFloat() / effectiveLimit else 0f,
                        // Round 18 item 113: the ring centre shows
                        // the exact seconds today, not truncated
                        // whole minutes.
                        centreText = ScreenTime.formatSeconds(state.usedSecondsToday),
                        label = stringResource(R.string.of_0, ScreenTime.formatMinutes(effectiveLimit))
                    )
                }
                Spacer(Modifier.height(16.dp))
                KidFortCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    // Daily Limit row: tap to edit the minutes.
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showLimitEditor = !showLimitEditor },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.daily_limit), style = MaterialTheme.typography.titleMedium)
                            Text(
                                // Item 26, second UI kit: the Daily
                                // Limit row reads "2 hours 30 minutes",
                                // not "2h 30m" like the ring.
                                formatMinutesLong(effectiveLimit),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = LocalKidFortColors.current.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (showLimitEditor) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = limitText,
                            onValueChange = { if (it.all { c -> c.isDigit() }) limitText = it },
                            label = { Text(stringResource(R.string.minutes_per_day)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = stringResource(R.string.save_limit),
                            onClick = {
                                limitText.toIntOrNull()?.let { viewModel.setDailyLimit(it) }
                                showLimitEditor = false
                            }
                        )
                        if (child != null) {
                            Spacer(Modifier.height(12.dp))
                            OutlineButton(
                                text = stringResource(R.string.grant_reward_time_30_minutes),
                                onClick = { viewModel.grantRewardMinutes(30) }
                            )
                        }
                    }
                }
                // Bedtime is a rule for a child, so this row only
                // shows when a child is selected. In self mode the
                // parent's own Screen Time is the daily limit and
                // the usage below.
                if (child != null) {
                    KidFortCard(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.bedtime_mode), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    formatTime12h(child.bedtimeStart) + " - " + formatTime12h(child.bedtimeEnd),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                            Switch(
                                checked = state.bedtimeEnabled,
                                onCheckedChange = { viewModel.setBedtimeEnabled(it) }
                            )
                        }
                    }
                }
                KidFortCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showUsage = !showUsage },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.usage_today), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.see_app_wise_usage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = LocalKidFortColors.current.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (showUsage) {
                        Spacer(Modifier.height(12.dp))
                        if (state.topApps.isEmpty()) {
                            Text(
                                stringResource(R.string.no_usage_yet_today_grant_usage_access_in_setu),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        } else {
                            Text(
                                // Round 18 item 113: the used total
                                // is exact seconds; the remaining
                                // minutes stay whole minutes.
                                stringResource(R.string.screen_time_today_0_used_1_left, ScreenTime.formatSeconds(state.usedSecondsToday), ScreenTime.formatMinutes(state.remainingMinutes)),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            state.topApps.forEach { app ->
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                                    // Round 18 item 113: exact
                                    // seconds per app, so a 45
                                    // second check shows "45s"
                                    // instead of vanishing.
                                    Text(ScreenTime.formatSeconds(app.seconds), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            } else {
                // Weekly Report tab: the real stored report, inline.
                // The full report screen (Reports tab) shows the
                // same data with a refresh button.
                KidFortCard(modifier = Modifier.clickable { onWeeklyReportClick() }) {
                    Text(stringResource(R.string.weekly_report), style = MaterialTheme.typography.titleMedium)
                    val report = state.weeklyReport
                    if (report == null || report.totalMinutes == 0) {
                        Text(
                            stringResource(R.string.no_usage_history_stored_yet_recorded_days_app),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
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
            }
            Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.height(96.dp))
    }
}

/** "21:00" to "9:00 PM", "07:00" to "7:00 AM", for the bedtime row. */
private fun formatTime12h(time24: String): String {
    val parts = time24.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return time24
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = if (hour >= 12) "PM" else "AM"
    val hour12 = when (hour % 12) { 0 -> 12 else -> hour % 12 }
    return "$hour12:${minute.toString().padStart(2, '0')} $suffix"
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
        viewModel.loadInstalledApps()
        viewModel.loadUsageToday()
        viewModel.refreshWeeklyReport()
    }
    // Round 17 item 105: icons for rows the Apps list does not
    // cover (the system launcher, Facebook Lite when it is not
    // installed) are loaded on demand into allAppIcons. The Apps
    // list only holds apps with a launch intent, and the system
    // launcher has a HOME activity, not a LAUNCHER one, so
    // getLaunchIntentForPackage returns null for it and it never
    // got an icon. Facebook Lite is a fixed platform row even when
    // it is not installed, so it has no icon to load at all.
    LaunchedEffect(state.topApps, state.homePackage) {
        val packages = state.topApps.map { it.packageName } +
            listOf(
                "com.zhiliaoapp.musically", "com.ss.android.ugc.aweme",
                "com.facebook.katana", "com.facebook.lite",
                "com.google.android.youtube"
            ) +
            listOfNotNull(state.homePackage)
        viewModel.ensureAppIcons(packages)
    }
    // Round 8 item 50: the report shows each app with its real
    // icon, so the icons must be loaded. InstalledAppUi carries
    // the real PackageManager icon, the initial letter is only a
    // fallback when an icon cannot be loaded. Round 17 item 105:
    // the on-demand icons are merged in, so rows for the system
    // launcher and uninstalled platform apps resolve too.
    val appIcons: Map<String, ImageBitmap> =
        state.installedApps.mapNotNull { app -> app.icon?.let { app.packageName to it } }.toMap() +
            state.allAppIcons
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
                    // Round 8 item 50: every app in the report
                    // shows its real icon, its real name and its
                    // usage time for the week, with the total above.
                    // The old report was plain text rows with no
                    // icons, and a package name when the app was
                    // not in the top list, which looked like a
                    // developer dump instead of a report.
                    Text(stringResource(R.string.apps), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    report.totalsByApp.forEach { app ->
                        // Round 17 item 105: the "System Home
                        // Screen" row has no launcher icon of its
                        // own (a launcher has a HOME activity, not
                        // a LAUNCHER one), so it falls back to the
                        // resolved home launcher package icon.
                        val icon = appIcons[app.packageName]
                            ?: if (app.appName == "System Home Screen") state.homePackage?.let { appIcons[it] } else null
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = app.appName,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(12.dp)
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
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                ScreenTime.formatMinutes(app.totalMinutes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // Round 10 item 81: reels by platform. One row per
            // platform with its real brand icon, reels count,
            // reels time and quota status, plus the total above.
            GlassCard {
                Text(stringResource(R.string.reels_by_platform), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.total_reels_today_0, state.weeklyReelsTotal),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.reels_reset_daily_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                if (state.weeklyReelsLimit > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (state.weeklyReelsTotal >= state.weeklyReelsLimit) {
                            stringResource(R.string.reels_quota_completed_title)
                        } else {
                            stringResource(R.string.reels_left_today_0, state.weeklyReelsLimit - state.weeklyReelsTotal)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                state.weeklyPlatformReels.forEach { platform ->
                    // Round 17 item 105: Facebook Lite is a fixed
                    // platform row even when it is not installed,
                    // so it has no icon to load. It falls back to
                    // the Facebook icon, the same brand mark.
                    val icon = appIcons[platform.packageName]
                        ?: if (platform.platformId == "tiktok") appIcons["com.ss.android.ugc.aweme"]
                        else if (platform.platformId == "facebook_lite") appIcons["com.facebook.katana"]
                        else null
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (icon != null) {
                            Image(
                                bitmap = icon,
                                contentDescription = platform.platformName,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    platform.platformName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            platform.platformName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            stringResource(R.string.platform_reels_0_1, platform.reelsWatched, platform.reelsMinutes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // Round 17 item 104: Refresh reloads the real usage
            // first, not just the stored report, so new minutes
            // and the reset reels count show up right away.
            OutlineButton(text = stringResource(R.string.refresh_weekly_report), onClick = { viewModel.loadUsageToday() })
            Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.height(96.dp))
    }
}

/**
 * Round 10 item 71: fires the Android system uninstall prompt for
 * one app. Only ever called after the parent PIN and the biometric
 * check in the Apps screen gate, never directly from a button.
 * Honest limit: on a normal install this cannot stop Android from
 * uninstalling once Device Admin is removed; Device Admin active
 * makes Android refuse the uninstall until the admin is removed,
 * and removing the admin posts a tamper alert.
 */
private fun fireAppUninstall(context: Context, packageName: String) {
    val intent = android.content.Intent(
        android.content.Intent.ACTION_DELETE,
        android.net.Uri.parse("package:$packageName")
    )
    context.startActivity(intent)
}

/** Button 3, Apps (PRD FR-15 to FR-17, FR-18, FR-19).
 * Item 30: 100 percent matching with the reference screens.
 * Red pill tabs All Apps and Blocked, a grey filled search
 * field, and one plain row per app: the real brand icon in a
 * rounded square, the app name, Allowed or Blocked, and a red
 * switch. No card around the rows, no count line, no extra
 * sections below the list: the reference screen shows only the
 * rows. Tapping a row opens its details: the per-app daily
 * limit and uninstall. Install approval only appears below the
 * list when a request is actually pending.
 *
 * The icons are the real installed-app icons from
 * PackageManager, loaded in the ViewModel. The initial letter
 * is only a fallback when an icon cannot be loaded.
 */
@Composable
fun AppsScreen(viewModel: KidFortViewModel, onBack: (() -> Unit)? = null) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
        viewModel.loadUsageToday()
    }
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var expandedPackage by remember { mutableStateOf<String?>(null) }
    // Per-app limit editor: the old "Limit 60m" button always
    // wrote 60 and never let the parent pick a value.
    var limitTarget by remember { mutableStateOf<InstalledAppUi?>(null) }
    var limitInput by remember { mutableStateOf("60") }
    // Round 10 item 71: uninstall is PIN gated, then biometric
    // gated. The old Uninstall button fired the Android system
    // uninstall prompt at once, so any app uninstalled directly.
    var uninstallTarget by remember { mutableStateOf<InstalledAppUi?>(null) }
    var uninstallPin by remember { mutableStateOf("") }
    var uninstallPinError by remember { mutableStateOf<String?>(null) }
    val uninstallActivity = context as? FragmentActivity
    val visibleApps = state.installedApps.filter { app ->
        (tab == 0 || app.blocked) &&
            (search.isBlank() || app.appName.contains(search, ignoreCase = true))
    }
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
        // Round 10 item 71: the uninstall PIN gate. PIN first,
        // then the system biometric prompt, and only then the
        // Android uninstall prompt. Without a parent PIN set,
        // nothing uninstalls from here at all.
        val uninstallApp = uninstallTarget
        if (uninstallApp != null) {
            AlertDialog(
                onDismissRequest = { uninstallTarget = null; uninstallPin = ""; uninstallPinError = null },
                title = { Text(stringResource(R.string.uninstall_pin_title)) },
                text = {
                    Column {
                        Text(stringResource(R.string.uninstall_pin_text, uninstallApp.appName))
                        Spacer(Modifier.height(12.dp))
                        if (!state.pinSet) {
                            Text(
                                stringResource(R.string.uninstall_no_pin),
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            OutlinedTextField(
                                value = uninstallPin,
                                onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) uninstallPin = it },
                                label = { Text(stringResource(R.string.four_digit_pin)) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (uninstallPinError != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(uninstallPinError!!, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                },
                confirmButton = {
                    GradientButton(text = stringResource(R.string.lock_unlock), onClick = {
                        if (!state.pinSet) return@GradientButton
                        viewModel.verifyPin(uninstallPin) { ok, message ->
                            if (!ok) {
                                uninstallPinError = message ?: context.getString(R.string.uninstall_pin_wrong)
                                uninstallPin = ""
                                return@verifyPin
                            }
                            val activity = uninstallActivity
                            if (activity != null && BiometricUnlock.canUseBiometrics(activity)) {
                                BiometricUnlock.prompt(
                                    activity,
                                    onSuccess = {
                                        fireAppUninstall(context, uninstallApp.packageName)
                                        uninstallTarget = null
                                        uninstallPin = ""
                                        uninstallPinError = null
                                    },
                                    onError = {
                                        uninstallPinError = context.getString(R.string.uninstall_biometric_failed)
                                    }
                                )
                            } else {
                                fireAppUninstall(context, uninstallApp.packageName)
                                uninstallTarget = null
                                uninstallPin = ""
                                uninstallPinError = null
                            }
                        }
                    })
                },
                dismissButton = {
                    OutlineButton(text = stringResource(R.string.cancel), onClick = { uninstallTarget = null; uninstallPin = ""; uninstallPinError = null })
                }
            )
        }
    // Round 12 item 4: 96.dp of bottom padding, so the last app
    // row is never cut off behind the bottom nav or system bar.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
            item {
                KidFortTopBar(title = stringResource(R.string.apps), onBackClick = onBack)
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KidFortFilterChip(
                            label = stringResource(R.string.all_apps),
                            selected = tab == 0,
                            onClick = { tab = 0 }
                        )
                        KidFortFilterChip(
                            label = stringResource(R.string.blocked),
                            selected = tab == 1,
                            onClick = { tab = 1 }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    // Item 30: grey filled search field, rounded
                    // 12.dp, no outline, exactly as the reference.
                    TextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(stringResource(R.string.search_apps)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = LocalKidFortColors.current.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
            items(visibleApps, key = { it.packageName }) { app ->
                // Item 30: plain rows, no card, exactly as the
                // reference: real brand icon, name, status, switch.
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            expandedPackage = if (expandedPackage == app.packageName) null else app.packageName
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.appName,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    app.appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    (if (app.blocked) stringResource(R.string.blocked) else stringResource(R.string.allowed)) +
                                        if (app.minutes > 0) " \u00b7 " + ScreenTime.formatMinutes(app.minutes) + stringResource(R.string.today_2) else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                            }
                            Switch(
                                checked = !app.blocked,
                                onCheckedChange = { viewModel.toggleInstalledAppBlocked(app.packageName) }
                            )
                        }
                        if (expandedPackage == app.packageName) {
                            Spacer(Modifier.height(12.dp))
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
                                        // Round 10 item 71: PIN, then
                                        // biometric, then uninstall.
                                        uninstallTarget = app
                                        uninstallPin = ""
                                        uninstallPinError = null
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
            // Item 30: nothing else below the list. The per-app
            // limit editor lives in the tapped row, and install
            // approval only appears when a request is pending, so
            // the screen matches the reference exactly when the
            // list is all there is.
            if (state.installRequests.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.install_approval), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        for (req in state.installRequests) {
                            KidFortCard(modifier = Modifier.padding(bottom = 12.dp)) {
                                // Round 10 item 75: the install
                                // request shows the real app name,
                                // never a raw package string. When
                                // the stored name is missing or is
                                // the package name itself, clean it.
                                val requestName = if (req.appName.isNotBlank() && req.appName != req.packageName) req.appName
                                    else AppNames.displayName(context, req.packageName)
                                Text(requestName, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.status_0, req.status), style = MaterialTheme.typography.bodyMedium)
                                if (req.status == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        GradientButton(text = stringResource(R.string.approve), onClick = { viewModel.approveInstallRequest(req.id) }, modifier = Modifier.weight(1f))
                                        OutlineButton(text = stringResource(R.string.reject), onClick = { viewModel.rejectInstallRequest(req.id) }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            } else {
                item {
                    Spacer(Modifier.height(24.dp))
                }
            }
            item { Spacer(Modifier.height(96.dp)) }
        }
    }
}


/** Button 4, Location (PRD FR-29 to FR-31). No hardcoded zones.
 * Item 24 (showcase): a map card with the child pin, a live
 * location card (name, updated time), then rows: Live Location
 * with a switch, Safe Zones (zone names, tap to manage), Location
 * History (tap to see visited places).
 *
 * The map is drawn in Compose (light streets and a red pin): the
 * app has no map SDK wired in, so this is a stylised map card
 * centred on the last known location, not a live Google map. The
 * pin and the times below it are real stored data.
 */
@Composable
fun LocationScreen(viewModel: KidFortViewModel, onBack: (() -> Unit)? = null) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val child = state.selectedChild
    var zoneName by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("200") }
    var showZones by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.loadLocationHistory()
        // Round 9 item 61: also listen to Firebase, so the parent
        // sees the child live location from far away, not only
        // the points stored on this phone.
        viewModel.startLocationSync()
    }
    // Round 9 item 61: a point synced from the child phone
    // through Firebase wins over the local trail, so the pin and
    // the updated time are live even from far away.
    val syncedPoint = state.syncedLocation?.let {
        kidfort.rarestudio.com.data.local.LocationPoint(
            id = "synced", childId = child?.id ?: "",
            date = "", latitude = it.latitude, longitude = it.longitude,
            timestampMillis = it.updatedAtMillis
        )
    }
    val lastPoint = syncedPoint ?: state.locationHistory.lastOrNull()
    val locationGranted = PermissionActions.isGranted(context, PermissionKey.LOCATION)
    // Live Location switch: on means the background tracking
    // service runs (only when the permission is granted). Off stops
    // it. Without the permission the switch opens settings instead.
    var trackingOn by remember { mutableStateOf(locationGranted) }
    val updatedText = if (lastPoint == null) {
        stringResource(R.string.last_known_location_not_available_yet)
    } else {
        val minutesAgo = ((System.currentTimeMillis() - lastPoint.timestampMillis) / 60000).toInt()
        if (minutesAgo <= 0) stringResource(R.string.updated_just_now)
        else stringResource(R.string.updated_0_min_ago, minutesAgo)
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.location), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Map card with the child pin.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                MapCanvas()
                if (lastPoint != null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                child?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                } else {
                    Text(
                        stringResource(R.string.last_known_location_not_available_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
                // Live location card over the bottom of the map.
                if (child != null && lastPoint != null) {
                    KidFortCard(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    child.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    child.name + " - " + stringResource(R.string.live_location),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(MaterialTheme.colorScheme.onSurface, shape = CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        updatedText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LocalKidFortColors.current.textMuted
                                    )
                                }
                                // Round 9 item 61: says plainly when
                                // this point came from the child phone
                                // through Firebase, from far away.
                                if (state.syncedLocation != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        stringResource(R.string.location_synced_from_firebase),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LocalKidFortColors.current.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            KidFortCard(modifier = Modifier.padding(bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.live_location), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (locationGranted) stringResource(R.string.location_updates_run_in_the_background_while)
                            else stringResource(R.string.location_permission_is_not_granted_yet_grant),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Switch(
                        checked = trackingOn && locationGranted,
                        onCheckedChange = { on ->
                            if (!locationGranted) {
                                PermissionActions.openSettings(context, PermissionKey.LOCATION)
                            } else {
                                trackingOn = on
                                if (on) LocationTrackingService.start(context)
                                else LocationTrackingService.stop(context)
                            }
                        }
                    )
                }
                if (lastPoint != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.last_known_location_0_1_at, lastPoint.latitude, lastPoint.longitude) +
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(lastPoint.timestampMillis)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            }
            KidFortCard(modifier = Modifier.padding(bottom = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showZones = !showZones },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.safe_zones), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (state.zones.isEmpty()) stringResource(R.string.no_safe_zones_yet)
                            else state.zones.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (showZones) {
                    Spacer(Modifier.height(12.dp))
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
            }
            KidFortCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showHistory = !showHistory },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.location_history), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.see_visited_places),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (showHistory) {
                    Spacer(Modifier.height(12.dp))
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
            }
            Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.height(96.dp))
    }
}

/**
 * Stylised map for the Location screen: a pale green-grey panel
 * with a few light streets drawn on a Canvas. It is a backdrop
 * for the child pin, not a live map SDK.
 */
@Composable
private fun MapCanvas() {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = androidx.compose.ui.graphics.Color(0xFFE4E4E9))
        val road = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        val roadEdge = androidx.compose.ui.graphics.Color(0xFFD4D4D8)
        // Horizontal streets.
        drawLine(color = road, start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.3f), end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.22f), strokeWidth = 26f)
        drawLine(color = road, start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.62f), end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.7f), strokeWidth = 20f)
        drawLine(color = roadEdge, start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.3f), end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.22f), strokeWidth = 30f)
        // Vertical streets.
        drawLine(color = road, start = androidx.compose.ui.geometry.Offset(size.width * 0.3f, 0f), end = androidx.compose.ui.geometry.Offset(size.width * 0.38f, size.height), strokeWidth = 22f)
        drawLine(color = road, start = androidx.compose.ui.geometry.Offset(size.width * 0.68f, 0f), end = androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height), strokeWidth = 18f)
        // A diagonal street.
        drawLine(color = road, start = androidx.compose.ui.geometry.Offset(0f, size.height), end = androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = 12f)
    }
}


/** Button 5, Alerts (PRD FR-26, FR-38). Alerts from KidFort rules only.
 * Item 24 (showcase): five group rows at the top, each with a red
 * icon, a title, a subtitle and a count. SOS Alerts carries a red
 * count badge. Tapping a row filters the feed below to that type;
 * tapping it again shows all alerts. Live View Requests opens the
 * Live screen. Below the rows is the full alert feed, newest first,
 * with mark-as-read on each alert.
 */
@Composable
fun AlertsScreen(
    viewModel: KidFortViewModel,
    onBack: (() -> Unit)? = null,
    onOpenLive: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var filter by remember { mutableStateOf<String?>(null) }
    val sosCount = state.alerts.count { it.type == "SOS" }
    val geofenceCount = state.alerts.count { it.type == "GEOFENCE" }
    val blockedCount = state.alerts.count { it.type == "BLOCKED_WEB" }
    val batteryCount = state.alerts.count { it.type == "LOW_BATTERY" }
    val shownAlerts = if (filter == null) state.alerts else state.alerts.filter { it.type == filter }
    // Round 11 items 2 and 85: clean background, no light grey
    // canvas, so the rows read like the reference. Round 12:
    // the background follows the theme (white by default, black
    // in dark mode), never a hardcoded white, and the list has
    // 96.dp of bottom padding so the last row is never cut off.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            KidFortTopBar(title = stringResource(R.string.alerts), onBackClick = onBack)
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    stringResource(R.string.tap_a_row_to_filter_alerts),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(16.dp))
                AlertGroupRow(
                    icon = Icons.Filled.Sos,
                    title = stringResource(R.string.sos_alerts),
                    subtitle = stringResource(R.string.emergency_alerts_from_child),
                    count = sosCount,
                    showBadge = true,
                    selected = filter == "SOS",
                    onClick = { filter = if (filter == "SOS") null else "SOS" }
                )
                AlertGroupRow(
                    icon = Icons.Filled.LocationOn,
                    title = stringResource(R.string.safe_zone_alerts),
                    subtitle = stringResource(R.string.enter_or_leave_a_safe_zone),
                    count = geofenceCount,
                    showBadge = false,
                    selected = filter == "GEOFENCE",
                    onClick = { filter = if (filter == "GEOFENCE") null else "GEOFENCE" }
                )
                AlertGroupRow(
                    icon = Icons.Filled.Block,
                    title = stringResource(R.string.blocked_attempts),
                    subtitle = stringResource(R.string.blocked_app_or_website_tries),
                    count = blockedCount,
                    showBadge = false,
                    selected = filter == "BLOCKED_WEB",
                    onClick = { filter = if (filter == "BLOCKED_WEB") null else "BLOCKED_WEB" }
                )
                AlertGroupRow(
                    icon = Icons.Filled.BatteryAlert,
                    title = stringResource(R.string.low_battery),
                    subtitle = stringResource(R.string.child_device_battery_alerts),
                    count = batteryCount,
                    showBadge = false,
                    selected = filter == "LOW_BATTERY",
                    onClick = { filter = if (filter == "LOW_BATTERY") null else "LOW_BATTERY" }
                )
                AlertGroupRow(
                    icon = Icons.Filled.Videocam,
                    title = stringResource(R.string.live_view_requests),
                    subtitle = stringResource(R.string.screen_share_requests),
                    count = if (state.liveViewStatus == LiveViewStatus.NOT_REQUESTED) 0 else 1,
                    showBadge = false,
                    selected = false,
                    onClick = onOpenLive
                )
                if (filter != null) {
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(
                        text = stringResource(R.string.show_all_alerts),
                        onClick = { filter = null }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (shownAlerts.isEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    // Round 16 item 99: the empty state is a solid
                    // primary pill with onPrimary text.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (filter == null) stringResource(R.string.no_alerts)
                            else stringResource(R.string.no_alerts_of_this_type),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
        items(shownAlerts) { alert ->
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                KidFortCard(modifier = Modifier.padding(bottom = 12.dp)) {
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
        item { Spacer(Modifier.height(24.dp)) }
        item { Spacer(Modifier.height(96.dp)) }
    }
}

/** One showcase group row on the Alerts screen. */
@Composable
private fun AlertGroupRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    count: Int,
    showBadge: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    KidFortCard(
        modifier = Modifier.padding(bottom = 12.dp),
        onClick = onClick,
        selected = selected
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Round 11 items 2 and 85: solid 3D maroon chip with a
            // white icon, never a light pink tint square.
            ThreeDIconChip(icon = icon, sizeDp = 48, iconSizeDp = 24, cornerDp = 12)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            if (showBadge && count > 0) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(8.dp))
            } else if (count > 0) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = LocalKidFortColors.current.textMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

