package com.minusflow.kidfort.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.minusflow.kidfort.ui.components.GlassCard
import com.minusflow.kidfort.ui.components.GradientButton
import com.minusflow.kidfort.ui.components.KidFortFilterChip
import com.minusflow.kidfort.ui.components.KidFortTopBar
import com.minusflow.kidfort.ui.theme.LocalKidFortColors
import com.minusflow.kidfort.util.PairingCode

/** Child pairing: 6 digit code, verified by the backend in production. */
@Composable
fun PairingScreen(onPaired: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Enter pairing code")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Ask the parent for the 6 digit code from the parent phone. The code works once and expires after 10 minutes.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) code = it },
                label = { Text("6 digit code") }, singleLine = true, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
            )
            if (error != null) { Spacer(Modifier.height(8.dp)); Text(error!!, color = MaterialTheme.colorScheme.error) }
            if (notice != null) { Spacer(Modifier.height(8.dp)); Text(notice!!, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(16.dp))
            GradientButton(text = "Verify and pair", onClick = {
                when (PairingCode.validateFormat(code)) {
                    PairingCode.Validation.WrongLength -> error = "Enter all 6 digits."
                    PairingCode.Validation.NotNumeric -> error = "Use digits only."
                    PairingCode.Validation.ValidFormat -> {
                        notice = "Local-only mode: the backend is not connected yet, so this code cannot be verified across devices. Ask the owner to deploy the backend first."
                        error = null
                    }
                }
            })
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Local-only mode", style = MaterialTheme.typography.titleMedium)
                Text("Pairing, rule sync and alerts need the backend. Until it is deployed, this phone works with local rules only.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

data class PermissionItem(val title: String, val why: String, val granted: Boolean)

/** Guided permission checklist (PRD Flow 2). The dashboard stays in setup state until each item is granted. */
@Composable
fun PermissionChecklistScreen(items: List<PermissionItem>, onOpenSettings: (String) -> Unit, onContinue: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Set up protection")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Protection does nothing when permissions are missing. Grant each item below. Each one opens the correct Android settings screen.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(16.dp))
            val defaults = listOf(
                PermissionItem("Usage Access", "Needed for screen time totals and app blocking.", false),
                PermissionItem("Device Admin", "Needed for remote lock and uninstall protection. Force-lock only.", false),
                PermissionItem("VPN consent", "Needed for the web filter. Starts only after the system consent dialog.", false),
                PermissionItem("Location", "Needed for live location, safe zones and SOS.", false),
                PermissionItem("Notifications", "Needed so the parent sees alerts.", false)
            )
            (if (items.isEmpty()) defaults else items).forEach { item ->
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text(item.why, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Spacer(Modifier.height(8.dp))
                    KidFortFilterChip(
                        label = if (item.granted) "Granted" else "Not granted yet",
                        selected = item.granted,
                        onClick = {}
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientButton(text = "Open settings", onClick = { onOpenSettings(item.title) })
                }
            }
            Spacer(Modifier.height(8.dp))
            GradientButton(text = "Continue", onClick = onContinue)
            Spacer(Modifier.height(24.dp))
        }
    }
}
