package kidfort.rarestudio.com.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kidfort.rarestudio.com.data.local.DistributionTrack
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.data.local.VisibilityPolicy
import kidfort.rarestudio.com.data.repository.IdVerificationStatus
import kidfort.rarestudio.com.data.repository.ParentRegistrationPolicy
import kidfort.rarestudio.com.enforcement.PermissionActions
import kidfort.rarestudio.com.enforcement.PermissionKey
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.KidFortWordmark
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.AppUpdate
import kidfort.rarestudio.com.util.UpdateCheckResult
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import kidfort.rarestudio.com.R

/**
 * Settings and parent registration.
 * - Parent profile with photo (display photo only, not a biometric template).
 * - ID verification as a backend-gated step, with consent text and a
 *   deletion path. No raw ID image is stored in the app in plain form.
 * - Visibility: Play build is always visible. The visibility setting
 *   is NOT shown in the Play build. See VisibilityPolicy.
 * - Backend URL is set by the owner here and stored in DataStore.
 *   No backend URL or API key is hardcoded.
 */
@Composable
fun SettingsScreen(
    backendUrl: String,
    onBackendUrlChange: (String) -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenSubscription: () -> Unit = {},
    onAddChild: () -> Unit = {},
    onOpenChildren: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    // Item 24/26 showcase: the Language and Permissions rows open
    // their own screens.
    onOpenLanguage: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    parentName: String = "",
    parentEmail: String = "",
    planName: String = stringResource(R.string.basic),
    themePreference: String = "dark",
    onThemePreferenceChange: (String) -> Unit = {},
    maintenanceMode: Boolean = false,
    onMaintenanceModeChange: (Boolean) -> Unit = {},
    onOpenMaintenance: () -> Unit = {}
) {
    val context = LocalContext.current
    var backendExpanded by remember { mutableStateOf(false) }
    var updatesExpanded by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    // Installed version, read from the package at runtime, so the
    // About row always shows the real version, never a hardcoded one.
    val installedVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (e: Exception) { "1.0.0" }
    }
    // Current language, shown in English, like the showcase
    // ("Language / English").
    val currentLanguage = remember {
        java.util.Locale.getDefault().getDisplayLanguage(java.util.Locale.ENGLISH)
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.settings))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Item 24/26 showcase: Settings is exactly five rows.
            // Language and Permissions open their own screens.
            // Backend and Sync and App Updates expand inline below
            // the rows, because their fields live here. About shows
            // the real installed version. Profile, Children, Reels,
            // theme and the rest live on their own screens (Profile,
            // Home menu), not here.
            GlassCard {
                SettingsRow(
                    icon = Icons.Filled.Language,
                    title = stringResource(R.string.language),
                    subtitle = currentLanguage,
                    onClick = onOpenLanguage
                )
                SettingsRow(
                    icon = Icons.Filled.VerifiedUser,
                    title = stringResource(R.string.permissions),
                    subtitle = stringResource(R.string.manage_app_permissions),
                    onClick = onOpenPermissions
                )
                SettingsRow(
                    icon = Icons.Filled.Cloud,
                    title = stringResource(R.string.backend_and_sync),
                    subtitle = stringResource(R.string.connect_to_your_server),
                    onClick = { backendExpanded = !backendExpanded }
                )
                SettingsRow(
                    icon = Icons.Filled.Download,
                    title = stringResource(R.string.app_updates),
                    subtitle = stringResource(R.string.check_for_new_version),
                    onClick = { updatesExpanded = !updatesExpanded }
                )
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = stringResource(R.string.about),
                    subtitle = stringResource(R.string.version_0, installedVersion),
                    onClick = { showAbout = true },
                    showDivider = false
                )
            }
            if (backendExpanded) {
                Spacer(Modifier.height(16.dp))
                GlassCard {
                    Text(stringResource(R.string.backend_and_sync), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.no_backend_url_is_built_into_the_app_set_it_h), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = backendUrl, onValueChange = onBackendUrlChange, label = { Text(stringResource(R.string.backend_url_for_example_https_api_example_com)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                }
            }
            if (updatesExpanded) {
                Spacer(Modifier.height(16.dp))
                AppUpdateSection()
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { KidFortWordmark(style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Text(stringResource(R.string.version_0, installedVersion) + "\n" + context.packageName)
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text(stringResource(R.string.dismiss)) }
            }
        )
    }
}

/** One showcase Settings row: red-tinted icon square, title, subtitle, chevron. */
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(MaterialTheme.shapes.medium)
                    .background(KidFortRed.copy(alpha = 0.12f)),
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
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = LocalKidFortColors.current.textMuted
            )
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** App updates for the Direct APK track. KidFort is installed from
 * an APK, not from Play, so there is no Play in-app update. The
 * owner publishes an update.json file next to the APK and sets its
 * address here. The app shows the installed version, checks that
 * file when the parent asks, and when a newer version exists it
 * shows the new version and a Download button. Downloading opens
 * the link in the browser and Android's own installer shows the
 * install screen, so an update is never installed silently over the
 * old version without the parent seeing it. Until the owner sets
 * an update source, the check reports that no source is set. */
@Composable
private fun AppUpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { KidFortPreferences(context.applicationContext) }
    val updateUrl by prefs.updateUrl.collectAsState(initial = "")
    val installed = remember { AppUpdate.installedVersion(context.applicationContext) }
    var urlText by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(updateUrl) {
        if (!loaded) {
            urlText = updateUrl
            loaded = true
        }
    }
    GlassCard {
        Text(stringResource(R.string.app_updates), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.installed_version_0_code_1_kidfort_is_install, installed.versionName, installed.versionCode),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = urlText, onValueChange = { urlText = it },
            label = { Text(stringResource(R.string.update_source_url_set_by_the_owner)) }, singleLine = true,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = stringResource(R.string.save_update_source),
            onClick = {
                scope.launch {
                    prefs.setUpdateUrl(urlText.trim())
                    savedNote = context.getString(R.string.update_source_saved)
                }
            }
        )
        if (savedNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(savedNote!!, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        OutlineButton(
            text = if (checking) stringResource(R.string.checking_for_updates) else stringResource(R.string.check_for_updates),
            onClick = {
                if (checking) return@OutlineButton
                checking = true
                scope.launch {
                    result = AppUpdate.checkForUpdate(context.applicationContext, urlText.trim())
                    checking = false
                }
            }
        )
        when (val checked = result) {
            null -> Unit
            is UpdateCheckResult.NoSource -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.no_update_source_is_set_yet_ask_the_owner_to),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UpdateCheckResult.UpToDate -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.you_have_the_newest_version_0, checked.installedVersionName),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UpdateCheckResult.Available -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.a_new_version_is_available_0_you_have_1, checked.latest.versionName, checked.installedVersionName),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (checked.latest.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(checked.latest.notes, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = stringResource(R.string.download_version_0, checked.latest.versionName),
                    onClick = { AppUpdate.openDownload(context, checked.latest.downloadUrl) }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.the_download_opens_in_your_browser_android_sh),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            is UpdateCheckResult.Failed -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.update_check_failed_0_nothing_was_changed, checked.message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** One theme option row in Settings: a filled red dot when selected, title and description. */
@Composable
private fun ThemeOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(20.dp).clip(CircleShape).background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
        }
    }
}
