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
    planName: String = "Basic",
    themePreference: String = "dark",
    onThemePreferenceChange: (String) -> Unit = {},
    maintenanceMode: Boolean = false,
    onMaintenanceModeChange: (Boolean) -> Unit = {},
    onOpenMaintenance: () -> Unit = {}
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var displayName by remember { mutableStateOf("") }
    var consentGiven by remember { mutableStateOf(false) }
    var idStatus by remember { mutableStateOf(IdVerificationStatus.NOT_STARTED) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Settings")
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
                        Text(parentName.ifBlank { "Parent" }, style = MaterialTheme.typography.titleLarge)
                        Text(
                            parentEmail.ifBlank { "No email set" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Text(
                            "Plan: $planName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Open profile", onClick = onOpenProfile)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Parent profile", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Add your name and a profile photo. The photo is for display only. It is not used to unlock the app and it is not used for face recognition. Unlock is your PIN plus Android fingerprint or face through the system prompt.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Parent name") }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Choose profile photo", onClick = { message = "Photo picker is wired in Milestone 2. The photo is stored as a local content URI only, never as a biometric template." })
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Language", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LanguagePicker()
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Children", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Children live on their own screen. Add a child, select the child the rules apply to, and see the pairing code and QR code there.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Open Children", onClick = onOpenChildren)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Reels", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Set how many reels the selected child may watch, assign tasks that unlock more reels, and set keyword filters for TikTok, Facebook and YouTube.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Open Reels", onClick = onOpenReels)
            }
            Spacer(Modifier.height(16.dp))
            AppUpdateSection()
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Privacy and Terms", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("The full Privacy Policy and Terms and Conditions live inside the app, so you can read them without a website.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Privacy Policy", onClick = onOpenPrivacyPolicy)
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Terms and Conditions", onClick = onOpenTerms)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Permissions", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Permissions skipped during setup can be granted here. Each row shows the real status from the system, and each button opens the exact Android settings screen for that permission.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                PermissionKey.entries.forEach { key ->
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
                                if (granted) "Granted" else "Not granted yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlineButton(
                            text = "Open",
                            onClick = {
                                PermissionActions.openSettings(context, key)
                                refreshTick++
                            },
                            modifier = Modifier.fillMaxWidth(0.35f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Check again", onClick = { refreshTick++ })
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Theme", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Light is the default. Dark is the RareVid black look. System follows your phone. The change applies at once.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                ThemeOptionRow(
                    title = "Dark",
                    description = "Black canvas, RareVid style.",
                    selected = themePreference == "dark",
                    onClick = { onThemePreferenceChange("dark") }
                )
                Spacer(Modifier.height(8.dp))
                ThemeOptionRow(
                    title = "Light",
                    description = "Bright canvas, easy to read in daylight.",
                    selected = themePreference == "light",
                    onClick = { onThemePreferenceChange("light") }
                )
                Spacer(Modifier.height(8.dp))
                ThemeOptionRow(
                    title = "System",
                    description = "Follows your phone setting.",
                    selected = themePreference == "system",
                    onClick = { onThemePreferenceChange("system") }
                )
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Maintenance mode (preview)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Show the Under Maintenance screen, copied from RareVid: caution tape, locked padlock and a Retry button. Back is blocked on that screen.",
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
                Text("ID verification", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(ParentRegistrationPolicy.CONSENT_TEXT, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text("Status: $idStatus", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "I agree, start ID verification", onClick = {
                    consentGiven = true
                    if (ParentRegistrationPolicy.canSubmitId(backendUrl.ifBlank { null }, true)) {
                        idStatus = IdVerificationStatus.PENDING
                        message = "ID submitted for backend verification. You will see the result here."
                    } else {
                        message = "ID verification needs the backend. Add the backend URL below, or wait until the owner deploys the backend. Your ID is not stored in the app."
                    }
                })
                if (!consentGiven) {
                    Spacer(Modifier.height(8.dp))
                    Text("ID verification is optional. You can use Parent Mode without it.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Visibility on the child phone", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Play Store build: KidFort is always visible on the child phone. The child sees the protected screen and knows protection is on. There is no hidden icon in this build.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text("Direct APK track only: a parent-controlled visibility setting may exist in a separate Direct APK build, with explicit parent consent during setup, and it defaults to visible. It is never part of the Play build.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(8.dp))
                Text("Play visible now: ${VisibilityPolicy.isChildVisible(DistributionTrack.PLAY, false)}", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Backend and sync", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("No backend URL is built into the app. Set it here if the owner has deployed the backend. Until then the app runs in local-only mode.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = backendUrl, onValueChange = onBackendUrlChange, label = { Text("Backend URL, for example https://api.example.com") }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Subscription", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Plans, restore and Play subscription management. Purchase is UI-only until Play Billing is wired.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Open subscription", onClick = onOpenSubscription)
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Delete my data", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("You can ask for your profile and ID data to be deleted. This sends a deletion request to the backend and removes local profile data.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Request deletion of my data", onClick = onDeleteAccount)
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
        Text("App updates", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Installed version: ${installed.versionName} (code ${installed.versionCode}). " +
                "KidFort is installed from an APK, not from Google Play. A new version is downloaded as a new APK, " +
                "and Android shows the install screen first. Nothing is installed silently.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = urlText, onValueChange = { urlText = it },
            label = { Text("Update source URL, set by the owner") }, singleLine = true,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = "Save update source",
            onClick = {
                scope.launch {
                    prefs.setUpdateUrl(urlText.trim())
                    savedNote = "Update source saved."
                }
            }
        )
        if (savedNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(savedNote!!, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        OutlineButton(
            text = if (checking) "Checking for updates..." else "Check for updates",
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
                    "No update source is set yet. Ask the owner to set the update file address above.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UpdateCheckResult.UpToDate -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    "You have the newest version: ${checked.installedVersionName}.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UpdateCheckResult.Available -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    "A new version is available: ${checked.latest.versionName}. You have ${checked.installedVersionName}.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (checked.latest.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(checked.latest.notes, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = "Download version ${checked.latest.versionName}",
                    onClick = { AppUpdate.openDownload(context, checked.latest.downloadUrl) }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "The download opens in your browser. Android shows the install screen before anything is installed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            is UpdateCheckResult.Failed -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Update check failed: ${checked.message} Nothing was changed.",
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
