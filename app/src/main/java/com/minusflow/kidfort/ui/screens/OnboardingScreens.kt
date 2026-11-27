package com.minusflow.kidfort.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minusflow.kidfort.ui.KidFortViewModel
import com.minusflow.kidfort.ui.components.GlassCard
import com.minusflow.kidfort.ui.components.GradientButton
import com.minusflow.kidfort.ui.components.KidFortCard
import com.minusflow.kidfort.ui.components.OutlineButton
import com.minusflow.kidfort.ui.theme.KidFortRed
import com.minusflow.kidfort.ui.theme.LocalKidFortColors

// Starting screens, cloned from RareVid's Splash and SignIn style:
// canvas background, centred logo mark, headlineMedium name, muted
// subtitle, 16.dp cards with a 1.dp hairline border, 54.dp pill
// primary button. No gradients, no drop shadows, no pink wash.
// KidFort red is the primary; RareVid branding and video features
// are not copied.
private fun fadeEnter(delay: Int) =
    fadeIn(animationSpec = tween(400, delayMillis = delay))

/** Shield mark: white shield on a flat KidFort red circle, no shadow. */
@Composable
private fun HeroBadge(size: Int = 96, iconSize: Int = 48) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(KidFortRed),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = "KidFort protection",
            tint = Color.White,
            modifier = Modifier.size(iconSize.dp)
        )
    }
}

@Composable
private fun FeatureItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    visible: Boolean,
    delay: Int
) {
    AnimatedVisibility(visible = visible, enter = fadeEnter(delay)) {
        KidFortCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(
    left: Triple<ImageVector, String, String>,
    right: Triple<ImageVector, String, String>,
    visible: Boolean,
    delay: Int
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f)) {
            FeatureItem(left.first, left.second, left.third, visible, delay)
        }
        Box(Modifier.weight(1f)) {
            FeatureItem(right.first, right.second, right.third, visible, delay)
        }
    }
}

/** Onboarding: RareVid splash layout, KidFort hero, then mode choice. */
@Composable
fun OnboardingScreen(viewModel: KidFortViewModel, onParent: () -> Unit, onChild: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HeroBadge()
                Spacer(Modifier.height(24.dp))
                Text(
                    "KidFort",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Keep your kids safe, every day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Screen time, app control, location and SOS, all in one place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        FeatureRow(
            left = Triple(Icons.Filled.DateRange, "Screen Time", "Set daily limits"),
            right = Triple(Icons.Filled.List, "App Control", "Block or allow apps"),
            visible = visible,
            delay = 150
        )
        Spacer(Modifier.height(12.dp))
        FeatureRow(
            left = Triple(Icons.Filled.LocationOn, "Location", "Safe zones and live location"),
            right = Triple(Icons.Filled.Notifications, "Safety Alerts", "SOS and alerts"),
            visible = visible,
            delay = 250
        )
        Spacer(Modifier.height(24.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(350)) {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Choose how this phone will be used", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "This choice is per install. Only a parent can change it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(16.dp))
                GradientButton(text = "Parent Mode", onClick = { viewModel.setMode("parent"); onParent() })
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Child Mode", onClick = { viewModel.setMode("child"); onChild() })
            }
        }
        Spacer(Modifier.height(20.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(450)) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = LocalKidFortColors.current.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "KidFort does not read messages, calls, or photos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Large PIN dots: filled for each digit entered, empty for the rest. */
@Composable
private fun PinDots(pin: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0 until 4) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (i < pin.length) KidFortRed
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
            )
        }
    }
}

/** Parent PIN setup: 4 digit PIN, stored as a salted hash, never plain text. */
@Composable
fun PinSetupScreen(viewModel: KidFortViewModel, onDone: () -> Unit, onBiometric: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HeroBadge(size = 72, iconSize = 36)
                Spacer(Modifier.height(16.dp))
                Text("Create your parent PIN", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Choose a 4 digit PIN. You will use it to open Parent Mode. Biometrics are a separate unlock action.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PinDots(pin)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text("4 digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                GradientButton(text = "Save PIN and continue", onClick = {
                    if (pin.length != 4) { error = "Enter a 4 digit PIN."; return@GradientButton }
                    viewModel.setPinSet(); onDone()
                })
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Use fingerprint or face instead", onClick = onBiometric)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Forgot PIN: you can reset it after verifying your website account, once the backend is connected. Until then, keep your PIN safe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Parent unlock: PIN first, biometrics as a separate action (PRD FR-05). */
@Composable
fun PinUnlockScreen(viewModel: KidFortViewModel, onUnlocked: () -> Unit, onBiometric: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(visible = visible, enter = fadeEnter(0)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HeroBadge(size = 72, iconSize = 36)
                Spacer(Modifier.height(16.dp))
                Text("Welcome back, parent", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Parent Mode opens only with your PIN or biometrics.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        AnimatedVisibility(visible = visible, enter = fadeEnter(150)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PinDots(pin)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = pin, onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                GradientButton(text = "Unlock", onClick = { if (pin.length == 4) { viewModel.unlock(); onUnlocked() } })
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Unlock with fingerprint or face", onClick = onBiometric)
            }
        }
    }
}
