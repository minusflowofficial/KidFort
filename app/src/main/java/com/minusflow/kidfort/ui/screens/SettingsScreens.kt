package com.minusflow.kidfort.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.minusflow.kidfort.data.local.DistributionTrack
import com.minusflow.kidfort.data.local.VisibilityPolicy
import com.minusflow.kidfort.data.repository.IdVerificationStatus
import com.minusflow.kidfort.data.repository.ParentRegistrationPolicy
import com.minusflow.kidfort.ui.components.GlassCard
import com.minusflow.kidfort.ui.components.GradientButton
import com.minusflow.kidfort.ui.components.KidFortTopBar
import com.minusflow.kidfort.ui.components.OutlineButton
import com.minusflow.kidfort.ui.theme.LocalKidFortColors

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
    themePreference: String = "dark",
    onThemePreferenceChange: (String) -> Unit = {}
) {
    var displayName by remember { mutableStateOf("") }
    var consentGiven by remember { mutableStateOf(false) }
    var idStatus by remember { mutableStateOf(IdVerificationStatus.NOT_STARTED) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Settings")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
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
