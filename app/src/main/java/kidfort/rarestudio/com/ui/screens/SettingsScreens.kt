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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.data.local.DistributionTrack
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
                Text("Children", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Add a child to protect this phone with. Each child gets a pairing code and a QR code to pair the child phone.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                GradientButton(text = "Add Child", onClick = onAddChild)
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
                Text("Dark is the RareVid black look. Light is the bright canvas. System follows your phone. The change applies at once.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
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
