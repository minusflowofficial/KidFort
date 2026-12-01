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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import kidfort.rarestudio.com.ui.components.KidFortWideLogo
import kidfort.rarestudio.com.ui.components.OutlineButton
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
    // Round 9 item 52, new reference: Settings has a search bar
    // on top and grouped sections below it. The search filters
    // the rows live, so typing "language" shows only Language.
    var searchQuery by remember { mutableStateOf("") }
    val prefs = remember { KidFortPreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val pushEnabled by prefs.pushNotificationsEnabled.collectAsState(initial = true)
    val biometricEnabled by prefs.biometricUnlockEnabled.collectAsState(initial = false)
    fun matches(vararg texts: String): Boolean {
        if (searchQuery.isBlank()) return true
        val query = searchQuery.trim().lowercase()
        return texts.any { it.lowercase().contains(query) }
    }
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
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(top = 16.dp)) {
            // Round 9 item 52, new reference: big "Settings"
            // title, then the search bar, then grouped sections.
            Text(
                stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = LocalKidFortColors.current.textMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            if (matches(
                    stringResource(R.string.language),
                    stringResource(R.string.permissions),
                    stringResource(R.string.settings_sync_server)
                )
            ) {
                SettingsSectionLabel(stringResource(R.string.settings_preferences))
                Spacer(Modifier.height(8.dp))
                GlassCard {
                    if (matches(stringResource(R.string.language))) {
                        SettingsRow(
                            icon = Icons.Filled.Language,
                            title = stringResource(R.string.language),
                            subtitle = currentLanguage,
                            onClick = onOpenLanguage
                        )
                    }
                    if (matches(stringResource(R.string.permissions))) {
                        SettingsRow(
                            icon = Icons.Filled.VerifiedUser,
                            title = stringResource(R.string.permissions),
                            subtitle = stringResource(R.string.manage_app_permissions),
                            onClick = onOpenPermissions
                        )
                    }
                    if (matches(stringResource(R.string.settings_sync_server))) {
                        SettingsRow(
                            icon = Icons.Filled.Cloud,
                            title = stringResource(R.string.settings_sync_server),
                            subtitle = stringResource(R.string.settings_backend_cloud_sync),
                            onClick = { backendExpanded = !backendExpanded },
                            showDivider = false
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (matches(
                    stringResource(R.string.settings_software_updates),
                    stringResource(R.string.settings_about_kidfort)
                )
            ) {
                SettingsSectionLabel(stringResource(R.string.settings_maintenance))
                Spacer(Modifier.height(8.dp))
                GlassCard {
                    if (matches(stringResource(R.string.settings_software_updates))) {
                        SettingsRow(
                            icon = Icons.Filled.Download,
                            title = stringResource(R.string.settings_software_updates),
                            subtitle = stringResource(R.string.settings_up_to_date, installedVersion),
                            onClick = { updatesExpanded = !updatesExpanded }
                        )
                    }
                    if (matches(stringResource(R.string.settings_about_kidfort))) {
                        SettingsRow(
                            icon = Icons.Filled.Info,
                            title = stringResource(R.string.settings_about_kidfort),
                            subtitle = stringResource(R.string.settings_terms_privacy_info),
                            onClick = { showAbout = true },
                            showDivider = false
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (matches(
                    stringResource(R.string.settings_push_notifications),
                    stringResource(R.string.settings_biometric_lock)
                )
            ) {
                SettingsSectionLabel(stringResource(R.string.settings_system))
                Spacer(Modifier.height(8.dp))
                GlassCard {
                    if (matches(stringResource(R.string.settings_push_notifications))) {
                        SettingsRow(
                            icon = Icons.Filled.Notifications,
                            title = stringResource(R.string.settings_push_notifications),
                            subtitle = "",
                            onClick = { scope.launch { prefs.setPushNotificationsEnabled(!pushEnabled) } },
                            trailing = {
                                Switch(
                                    checked = pushEnabled,
                                    onCheckedChange = { scope.launch { prefs.setPushNotificationsEnabled(it) } },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        )
                    }
                    if (matches(stringResource(R.string.settings_biometric_lock))) {
                        SettingsRow(
                            icon = Icons.Filled.Lock,
                            title = stringResource(R.string.settings_biometric_lock),
                            subtitle = "",
                            onClick = { scope.launch { prefs.setBiometricUnlockEnabled(!biometricEnabled) } },
                            showDivider = false,
                            trailing = {
                                Switch(
                                    checked = biometricEnabled,
                                    onCheckedChange = { scope.launch { prefs.setBiometricUnlockEnabled(it) } },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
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
        Spacer(Modifier.height(96.dp))
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            // Round 16 item 100: the About dialog shows the
            // user's updated wide logo image, not a typed name.
            title = {
                KidFortWideLogo(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                )
            },
            text = {
                Text(stringResource(R.string.version_0, installedVersion) + "\n" + context.packageName)
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text(stringResource(R.string.dismiss)) }
            }
        )
    }
}

/** Round 9 item 52, new reference: a small grey caps section label, like PREFERENCES, MAINTENANCE, SYSTEM. Light-theme reference match: labelSmall, 11sp Medium, never Bold. */
@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = LocalKidFortColors.current.textMuted
    )
}

/**
 * Round 9 item 52, new reference: one Settings row. A small plain
 * maroon line icon, title and subtitle, and a chevron, or a switch
 * when [trailing] is given (Push Notifications, Biometric Lock).
 * No tinted icon square, like the reference.
 */
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = LocalKidFortColors.current.textMuted
                )
            }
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
