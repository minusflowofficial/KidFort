package kidfort.rarestudio.com.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.InstalledAppUi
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
import kidfort.rarestudio.com.ui.components.KidFortWordmark
import kidfort.rarestudio.com.ui.components.KidFortFilterChip
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.ShieldIcon
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.components.ProgressRing
import kidfort.rarestudio.com.ui.navigation.Screen
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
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
 * Item 24 (showcase): a Home tile. Red icon centred at the top,
 * label centred below it, on an opaque card. The showcase shows
 * the label under the icon, so item 24 wins over item 22 here.
 */
@Composable
private fun HomeBigCard(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Item 37: reference tiles are compact, about 110.dp tall with
    // a 28.dp icon and a 14.sp label, not the huge 148.dp cards
    // with 36.dp icons in the Run #59 screenshot. 16.dp corners,
    // like the reference.
    KidFortCard(
        modifier = modifier.height(112.dp),
        onClick = onClick,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KidFortRed,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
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
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = LocalKidFortColors.current.textMuted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KidFortRed.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KidFortRed,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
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

@Composable
private fun PremiumDrawerContent(
    parentName: String,
    parentEmail: String,
    planName: String,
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
        // Round 8 item 51: plain white header, no red gradient.
        // The wordmark sits directly on the white header, so the
        // black "Kid" and red "Fort" stay readable with no chip.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShieldIcon(sizeDp = 48)
                Spacer(Modifier.width(12.dp))
                Column {
                    KidFortWordmark(
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        kidColor = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.drawer_parent_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            }
        }
        // Profile card.
        KidFortCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
            onClick = { onCloseThen(onProfileClick) },
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(KidFortRed.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "P",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = KidFortRed
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = profileSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = LocalKidFortColors.current.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        DrawerSectionLabel(stringResource(R.string.drawer_manage))
        DrawerRow(
            icon = Icons.Filled.DateRange,
            label = stringResource(R.string.screen_time),
            onClick = { onCloseThen(onOpenScreenTime) }
        )
        DrawerRow(
            icon = Icons.Filled.GridView,
            label = stringResource(R.string.apps),
            onClick = { onCloseThen(onOpenApps) }
        )
        DrawerRow(
            icon = Icons.Filled.PlayCircle,
            label = stringResource(R.string.reels),
            onClick = { onCloseThen(onReelsClick) }
        )
        DrawerRow(
            icon = Icons.Filled.LocationOn,
            label = stringResource(R.string.location),
            onClick = { onCloseThen(onOpenLocation) }
        )
        DrawerSectionLabel(stringResource(R.string.drawer_family))
        DrawerRow(
            icon = Icons.Filled.People,
            label = stringResource(R.string.children),
            onClick = { onCloseThen(onChildrenClick) }
        )
        DrawerRow(
            icon = Icons.Filled.BarChart,
            label = stringResource(R.string.reports),
            onClick = { onCloseThen(onOpenReports) }
        )
        DrawerRow(
            icon = Icons.Filled.Notifications,
            label = stringResource(R.string.alerts),
            onClick = { onCloseThen(onAlertsClick) }
        )
        DrawerRow(
            icon = Icons.Filled.Tune,
            label = stringResource(R.string.controls),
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
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KidFortRed.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (effectiveDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = null,
                    tint = KidFortRed,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (effectiveDark) stringResource(R.string.switch_to_light_theme)
                else stringResource(R.string.switch_to_dark_theme),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = effectiveDark,
                onCheckedChange = {
                    onThemePreferenceChange(if (it) "dark" else "light")
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = KidFortRed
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
            text = stringResource(R.string.version_1_0_0),
            style = MaterialTheme.typography.bodySmall,
            color = LocalKidFortColors.current.textMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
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
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PremiumDrawerContent(
                parentName = state.parentName,
                parentEmail = state.parentEmail,
                planName = state.plan.name,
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
        // Item 37: showcase top bar, exactly like the reference.
        // Hamburger, small red shield, "KidFort" wordmark (Kid
        // black, Fort red), bell. NO red avatar circle: the
        // reference has none, and the Run #59 screenshot's red "A"
        // circle is one of the visible differences. Profile stays
        // reachable from the hamburger menu. No "Home" title text:
        // the greeting below says it.
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { drawerScope.launch { drawerState.open() } },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.menu),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            // Item 36: ShieldIcon now shows the clean white shield
            // with no black background. Item 38: the wordmark is
            // "Kid" black and "Fort" red, titleMedium size like the
            // reference, not one huge black headline.
            ShieldIcon(sizeDp = 28)
            Spacer(Modifier.width(8.dp))
            KidFortWordmark(
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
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
                                .background(KidFortRed, shape = CircleShape)
                        )
                    }
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(4.dp))
            // Item 37: greeting is headlineMedium (28.sp) with a
            // bodyMedium subtitle, like the reference, not the
            // oversized headlineLarge / titleMedium in the Run #59
            // screenshot.
            Text(
                stringResource(R.string.hello_parent),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.all_protections_are_active),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.height(16.dp))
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
                            .background(KidFortRed.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            childInitial,
                            style = MaterialTheme.typography.titleMedium,
                            color = KidFortRed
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
                                            color = if (isOnline) Color(0xFF22C55E) else Color(0xFFF59E0B),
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
            Spacer(Modifier.height(12.dp))
            HomeBigCardRow(
                leftLabel = stringResource(R.string.screen_time), leftIcon = Icons.Filled.DateRange, leftRoute = Screen.ScreenTime.route,
                rightLabel = stringResource(R.string.apps), rightIcon = Icons.Filled.GridView, rightRoute = Screen.Apps.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(10.dp))
            HomeBigCardRow(
                // Item 26, second UI kit: second row is Reels then
                // Location (the first kit had Location then Reels).
                leftLabel = stringResource(R.string.reels), leftIcon = Icons.Filled.PlayCircle, leftRoute = Screen.Reels.route,
                rightLabel = stringResource(R.string.location), rightIcon = Icons.Filled.LocationOn, rightRoute = Screen.Location.route,
                onNavigate = onNavigate
            )
            Spacer(Modifier.height(12.dp))
            // Red Protection card: shield, title, subtitle, and the
            // real master switch. White on red, like the showcase.
            // Item 37: compact, 14.dp padding, 28.dp shield and
            // titleMedium title, not the tall 20.dp card with a
            // 36.dp shield in the screenshot.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(KidFortRed, androidx.compose.ui.graphics.Color(0xFFB3121F))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (state.protectionEnabled) stringResource(R.string.protection_is_on)
                            else stringResource(R.string.protection_is_off),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            if (state.protectionEnabled) stringResource(R.string.monitoring_is_active)
                            else stringResource(R.string.protection_paused_rules_not_enforced),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Switch(
                        checked = state.protectionEnabled,
                        onCheckedChange = { viewModel.setProtectionEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            // Item 26, second UI kit: the Protection
                            // switch is green when ON, like the kit.
                            checkedTrackColor = Color(0xFF22C55E),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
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
                        centreText = ScreenTime.formatMinutes(state.usedMinutesToday),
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
                            tint = KidFortRed,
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
                                tint = KidFortRed,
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
                            tint = KidFortRed,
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
    // Round 8 item 50: the report shows each app with its real
    // icon, so the icons must be loaded. InstalledAppUi carries
    // the real PackageManager icon, the initial letter is only a
    // fallback when an icon cannot be loaded.
    val appIcons = state.installedApps.associateBy { it.packageName }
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
                        val installed = appIcons[app.packageName]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (installed?.icon != null) {
                                Image(
                                    bitmap = installed.icon,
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
                                            KidFortRed.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        app.appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KidFortRed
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
            OutlineButton(text = stringResource(R.string.refresh_weekly_report), onClick = { viewModel.refreshWeeklyReport() })
            Spacer(Modifier.height(24.dp))
        }
    }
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
        LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                                        KidFortRed.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    app.appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = KidFortRed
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
                        Spacer(Modifier.height(24.dp))
                    }
                }
            } else {
                item {
                    Spacer(Modifier.height(24.dp))
                }
            }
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
    }
    val lastPoint = state.locationHistory.lastOrNull()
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
                                .background(KidFortRed.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                child?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                style = MaterialTheme.typography.titleLarge,
                                color = KidFortRed
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = KidFortRed,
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
                                    .background(KidFortRed.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    child.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KidFortRed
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
                                            .background(Color(0xFF22C55E), shape = CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        updatedText,
                                        style = MaterialTheme.typography.bodyMedium,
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
                        tint = KidFortRed,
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
                        tint = KidFortRed,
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
                        tint = KidFortRed,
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
        drawRect(color = androidx.compose.ui.graphics.Color(0xFFE9EFE6))
        val road = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        val roadEdge = androidx.compose.ui.graphics.Color(0xFFD5DDD2)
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
    LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                    KidFortCard {
                        Text(
                            if (filter == null) stringResource(R.string.no_alerts)
                            else stringResource(R.string.no_alerts_of_this_type),
                            style = MaterialTheme.typography.bodyMedium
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
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        KidFortRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KidFortRed,
                    modifier = Modifier.size(24.dp)
                )
            }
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
                        .background(KidFortRed, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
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

