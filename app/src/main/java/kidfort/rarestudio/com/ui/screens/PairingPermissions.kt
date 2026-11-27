package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import kidfort.rarestudio.com.enforcement.PermissionActions
import kidfort.rarestudio.com.enforcement.PermissionKey
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortFilterChip
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.PairingCode
import kidfort.rarestudio.com.util.QrCode
import kotlinx.coroutines.delay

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
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Pair with a QR code", style = MaterialTheme.typography.titleMedium)
                Text("The parent phone can show a QR code for the same 6 digit code. Scan it with this phone's camera to read the code, then type it in the field above.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

data class PermissionItem(val title: String, val why: String, val granted: Boolean)

/**
 * Guided permission checklist (PRD Flow 2). Every row button now works:
 * it opens the exact Android settings screen for that permission through
 * PermissionActions, and "Check again" re-reads the real granted state
 * from the system. Before this the buttons called an empty lambda, so
 * tapping them did nothing. "Skip for now" goes to Parent Home, and
 * skipped permissions can be granted later from Settings, Permissions.
 */
@Composable
fun PermissionChecklistScreen(
    items: List<PermissionItem>,
    onOpenSettings: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit = {}
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    // When the caller passes items, show only those permissions, matched
    // by title. An empty list means the full checklist.
    val keys = remember(items) {
        if (items.isEmpty()) PermissionKey.entries
        else PermissionKey.entries.filter { key -> items.any { it.title == key.title } }
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Set up protection")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Protection does nothing when permissions are missing. Grant each item below. Each one opens the correct Android settings screen.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(16.dp))
            keys.forEach { key ->
                // Live status, re-read from the system on every
                // "Check again" tap. Never a stored flag.
                val granted = remember(key, refreshTick) { PermissionActions.isGranted(context, key) }
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(key.title, style = MaterialTheme.typography.titleMedium)
                    Text(key.why, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Spacer(Modifier.height(8.dp))
                    KidFortFilterChip(
                        label = if (granted) "Granted" else "Not granted yet",
                        selected = granted,
                        onClick = { refreshTick++ }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GradientButton(
                            text = "Open settings",
                            onClick = {
                                PermissionActions.openSettings(context, key)
                                onOpenSettings(key.title)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlineButton(
                            text = "Check again",
                            onClick = { refreshTick++ },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (key == PermissionKey.VPN && granted) {
                        Spacer(Modifier.height(8.dp))
                        Text("VPN consent is already granted on this phone.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GradientButton(text = "Continue", onClick = onContinue)
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = "Skip for now", onClick = onSkip)
            Spacer(Modifier.height(8.dp))
            Text(
                "Skipped permissions can be granted later in Settings, under Permissions. Protection stays off for the parts you skip.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Parent-side pairing code screen: shows BOTH the 6 digit code and
 * a scannable QR code for the same code, with an expiry countdown.
 * The child types the code in, or scans the QR code with a camera
 * to read it. The code is single-use and expires after 10 minutes.
 */
@Composable
fun PairingCodeScreen(viewModel: KidFortViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) {
        if (state.pairingCode == null || viewModel.pairingSecondsLeft() <= 0) {
            viewModel.generatePairingCode()
        }
    }
    var secondsLeft by remember { mutableStateOf(viewModel.pairingSecondsLeft()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            secondsLeft = viewModel.pairingSecondsLeft()
        }
    }
    val code = state.pairingCode ?: "------"
    val childName = state.selectedChild?.name ?: "your child"
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Pairing code", onBackClick = onBack)
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Pair $childName with this code, or let the child phone scan the QR code.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Text(
                code.chunked(3).joinToString(" "),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (secondsLeft > 0) "Expires in ${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}" else "Code expired. Generate a new one.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (secondsLeft > 0) LocalKidFortColors.current.textMuted else MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            if (secondsLeft > 0) {
                QrCodeImage(payload = "KIDFORT:$code", modifier = Modifier.fillMaxWidth(0.8f))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Scan this QR code on the child phone to read the code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(24.dp))
            GradientButton(text = "Generate a new code", onClick = { viewModel.generatePairingCode() })
            Spacer(Modifier.height(12.dp))
            OutlineButton(text = "Back", onClick = onBack)
            Spacer(Modifier.height(16.dp))
            Text(
                "The code works once and expires after 10 minutes. Cross-device verification needs the backend; until it is deployed, pairing is verified on this phone only.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Draws a real, scannable QR code for [payload], with a 4-module quiet zone. */
@Composable
fun QrCodeImage(payload: String, modifier: Modifier = Modifier) {
    val grid = remember(payload) { QrCode.encode(payload) }
    if (grid == null) {
        Text(
            "This code is too long for a QR code. Use the 6 digit code instead.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        return
    }
    val modules = grid.size
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        val cell = size.width / (modules + 8).toFloat()
        val offset = cell * 4f
        for (row in 0 until modules) {
            for (col in 0 until modules) {
                if (grid[row][col]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(offset + col * cell, offset + row * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}
