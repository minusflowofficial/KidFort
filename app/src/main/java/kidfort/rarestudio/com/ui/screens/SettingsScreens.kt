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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.AppUpdate
import kidfort.rarestudio.com.util.UpdateCheckResult
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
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
    var refreshTick by remember { mutableIntStateOf(0) }
    // Re-read the real granted state every time Settings comes
    // back to the foreground, for example after the parent grants
    // a permission in Android settings and returns. Without this
    // a granted permission kept showing "Not granted" until
    // "Check again" was tapped.
    val lifecycleOwner = LocalContext.current as? androidx.activity.ComponentActivity
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var displayName by remember { mutableStateOf("") }
    var consentGiven by remember { mutableStateOf(false) }
    var idStatus by remember { mutableStateOf(IdVerificationStatus.NOT_STARTED) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.settings))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Profile card at the top: avatar, name, email, plan.
            // Tapping opens the full Profile screen.
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            parentName.firstOrNull()?.uppercaseChar()?.toString() ?: "P",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(parentName.ifBlank { stringResource(R.string.parent) }, style = MaterialTheme.typography.titleLarge)
                        Text(
                            parentEmail.ifBlank { stringResource(R.string.no_email_set) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Text(
                            stringResource(R.string.plan_0, planName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.open_profile), onClick = onOpenProfile)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.parent_profile), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.add_your_name_and_a_profile_photo_the_photo_i), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(stringResource(R.string.parent_name)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = stringResource(R.string.choose_profile_photo), onClick = { message = context.getString(R.string.photo_picker_is_wired_in_milestone_2_the_phot) })
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.language), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LanguagePicker()
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.children), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.children_live_on_their_own_screen_add_a_child), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.open_children), onClick = onOpenChildren)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.reels), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.set_how_many_reels_the_selected_child_may_wat), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.open_reels), onClick = onOpenReels)
            }
            Spacer(Modifier.height(16.dp))
            AppUpdateSection()
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.privacy_and_terms), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.the_full_privacy_policy_and_terms_and_conditi), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.privacy_policy), onClick = onOpenPrivacyPolicy)
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = stringResource(R.string.terms), onClick = onOpenTerms)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.permissions), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.permissions_skipped_during_setup_can_be_grant),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                for (key in PermissionKey.entries) {
                    val granted = remember(key, refreshTick) {
                        PermissionActions.isGranted(context, key)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(key.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (granted) stringResource(R.string.granted) else stringResource(R.string.not_granted_yet),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlineButton(
                            text = stringResource(R.string.open),
                            onClick = {
                                PermissionActions.openSettings(context, key)
                                refreshTick++
                            },
                            modifier = Modifier.fillMaxWidth(0.35f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = stringResource(R.string.check_again), onClick = { refreshTick++ })
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.light_is_the_default_dark_is_the_rarevid_blac), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                ThemeOptionRow(
                    title = stringResource(R.string.dark),
                    description = stringResource(R.string.black_canvas_rarevid_style),
                    selected = themePreference == "dark",
                    onClick = { onThemePreferenceChange("dark") }
                )
                Spacer(Modifier.height(8.dp))
                ThemeOptionRow(
                    title = stringResource(R.string.light),
                    description = stringResource(R.string.bright_canvas_easy_to_read_in_daylight),
                    selected = themePreference == "light",
                    onClick = { onThemePreferenceChange("light") }
                )
                Spacer(Modifier.height(8.dp))
                ThemeOptionRow(
                    title = stringResource(R.string.system),
                    description = stringResource(R.string.follows_your_phone_setting),
                    selected = themePreference == "system",
                    onClick = { onThemePreferenceChange("system") }
                )
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.maintenance_mode_preview), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(R.string.show_the_under_maintenance_screen_copied_from),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = maintenanceMode,
                        onCheckedChange = { enabled ->
                            onMaintenanceModeChange(enabled)
                            if (enabled) onOpenMaintenance()
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.id_verification), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(ParentRegistrationPolicy.CONSENT_TEXT, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.status_0, idStatus), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.i_agree_start_id_verification), onClick = {
                    consentGiven = true
                    if (ParentRegistrationPolicy.canSubmitId(backendUrl.ifBlank { null }, true)) {
                        idStatus = IdVerificationStatus.PENDING
                        message = context.getString(R.string.id_submitted_for_backend_verification_you_wil)
                    } else {
                        message = context.getString(R.string.id_verification_needs_the_backend_add_the_bac)
                    }
                })
                if (!consentGiven) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.id_verification_is_optional_you_can_use_paren), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.visibility_on_the_child_phone), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.play_store_build_kidfort_is_always_visible_on), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.direct_apk_track_only_a_parent_controlled_vis), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.play_visible_now_0, VisibilityPolicy.isChildVisible(DistributionTrack.PLAY, false)), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.backend_and_sync), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.no_backend_url_is_built_into_the_app_set_it_h), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = backendUrl, onValueChange = onBackendUrlChange, label = { Text(stringResource(R.string.backend_url_for_example_https_api_example_com)) }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.subscription), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.plans_restore_and_play_subscription_managemen), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = stringResource(R.string.open_subscription), onClick = onOpenSubscription)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text(stringResource(R.string.delete_my_data), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.you_can_ask_for_your_profile_and_id_data_to_b), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = stringResource(R.string.request_deletion_of_my_data), onClick = onDeleteAccount)
            }
            if (message != null) {
                Spacer(Modifier.height(16.dp))
                Text(message!!, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(24.dp))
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
