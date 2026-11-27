package com.minusflow.kidfort.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.minusflow.kidfort.ui.KidFortViewModel
import com.minusflow.kidfort.ui.components.GlassCard
import com.minusflow.kidfort.ui.components.GradientButton
import com.minusflow.kidfort.ui.components.OutlineButton
import com.minusflow.kidfort.ui.theme.KidFortPink
import com.minusflow.kidfort.ui.theme.KidFortRed
import com.minusflow.kidfort.ui.theme.KidFortRedLight

/** Onboarding: plain language explanation, then mode choice per install. */
@Composable
fun OnboardingScreen(viewModel: KidFortViewModel, onParent: () -> Unit, onChild: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { visible = true }
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(KidFortPink, Color.White)))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { it / 2 }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("KidFort", style = MaterialTheme.typography.headlineLarge, color = KidFortRed)
                Spacer(Modifier.height(8.dp))
                Text(
                    "KidFort helps parents set screen time, app and web rules, and see location and safety alerts, all from the parent phone.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "On the child phone, KidFort shows a clear protected screen. The child always knows protection is on.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(24.dp))
                GlassCard {
                    Text("Choose how this phone will be used", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("This choice is per install. Only a parent can change it.", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(24.dp))
                GradientButton(text = "Parent Mode", onClick = { viewModel.setMode("parent"); onParent() })
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Child Mode", onClick = { viewModel.setMode("child"); onChild() })
                Spacer(Modifier.height(16.dp))
                Text(
                    "KidFort does not read messages, calls, or photos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/** Parent PIN setup: 4 digit PIN, stored as a salted hash, never plain text. */
@Composable
fun PinSetupScreen(viewModel: KidFortViewModel, onDone: () -> Unit, onBiometric: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Create your parent PIN", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Choose a 4 digit PIN. You will use it to open Parent Mode. Biometrics are a separate unlock action.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        androidx.compose.material3.OutlinedTextField(
            value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
            label = { Text("4 digit PIN") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) { Spacer(Modifier.height(8.dp)); Text(error!!, color = KidFortRed) }
        Spacer(Modifier.height(16.dp))
        GradientButton(text = "Save PIN and continue", onClick = {
            if (pin.length != 4) { error = "Enter a 4 digit PIN."; return@GradientButton }
            viewModel.setPinSet(); onDone()
        })
        Spacer(Modifier.height(12.dp))
        OutlineButton(text = "Use fingerprint or face instead", onClick = onBiometric)
        Spacer(Modifier.height(12.dp))
        Text("Forgot PIN: you can reset it after verifying your website account, once the backend is connected. Until then, keep your PIN safe.", style = MaterialTheme.typography.bodyMedium)
    }
}

/** Parent unlock: PIN first, biometrics as a separate action (PRD FR-05). */
@Composable
fun PinUnlockScreen(viewModel: KidFortViewModel, onUnlocked: () -> Unit, onBiometric: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Enter parent PIN", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Parent Mode opens only with your PIN or biometrics.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        androidx.compose.material3.OutlinedTextField(
            value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
            label = { Text("PIN") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        GradientButton(text = "Unlock", onClick = { if (pin.length == 4) { viewModel.unlock(); onUnlocked() } })
        Spacer(Modifier.height(12.dp))
        OutlineButton(text = "Unlock with fingerprint or face", onClick = onBiometric)
    }
}
