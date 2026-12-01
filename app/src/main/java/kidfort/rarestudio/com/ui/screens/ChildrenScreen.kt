package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import kidfort.rarestudio.com.ui.components.KidFortCard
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * Children screen: the one place children live.
 *
 * Children are NOT listed on Home any more. Home shows only the
 * selected child in its "Live now" summary, and a Children button
 * that opens this screen. Here the parent sees every child, picks
 * the child the rules apply to, and adds a new child. Many children
 * stay in this scrollable list instead of cluttering Home.
 *
 * Adding a child stores it in Room through ViewModel.addChild, so
 * it survives a relaunch. Selecting a child here is what the daily
 * limit, app rules, location and reels controls apply to.
 */
@Composable
fun ChildrenScreen(
    viewModel: KidFortViewModel,
    onBack: () -> Unit,
    onAddChild: () -> Unit = {},
    // Item 32: tapping a child opens its detail screen.
    onOpenChild: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var showAddChildForm by remember { mutableStateOf(false) }
    var newChildName by remember { mutableStateOf("") }
    var newChildAge by remember { mutableStateOf("10") }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.children), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Item 24 (showcase): one row per child, avatar, name,
            // "Age: 12" with a green Active dot or Offline, chevron.
            // Tapping a row selects that child. The selected row
            // gets the selected border. No sample children are ever
            // shipped: these rows are the real stored children.
            val nowMillis = System.currentTimeMillis()
            if (state.children.isEmpty()) {
                KidFortCard {
                    Text(stringResource(R.string.no_children_added_yet), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.add_your_first_child_below_the_child_is_store),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            for (child in state.children) {
                val selected = child.id == state.selectedChildId
                // Online means this child is the selected one and
                // real data was seen in the last 10 minutes. Other
                // children show Offline: KidFort only knows this
                // phone's data, it never invents a live status.
                val online = selected && state.lastSeenMillis != null &&
                    nowMillis - state.lastSeenMillis!! < 10 * 60 * 1000
                KidFortCard(
                    modifier = Modifier.padding(bottom = 12.dp),
                    onClick = {
                        viewModel.selectChild(child.id)
                        onOpenChild()
                    },
                    selected = selected
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                child.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                child.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(R.string.age_0, child.age),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "\u00b7",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LocalKidFortColors.current.textMuted
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = if (online) MaterialTheme.colorScheme.onSurface else LocalKidFortColors.current.textMuted,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (online) stringResource(R.string.active) else stringResource(R.string.offline),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (online) MaterialTheme.colorScheme.onSurface else LocalKidFortColors.current.textMuted
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = LocalKidFortColors.current.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            // Item 24 (showcase): monochrome outline "+ Add Child" pill.
            androidx.compose.material3.OutlinedButton(
                onClick = { showAddChildForm = true },
                enabled = state.canAddChildNow,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text(
                    "+ " + stringResource(R.string.add_child),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!state.canAddChildNow) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.your_plan_is_full_upgrade_the_plan_in_subscri),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(12.dp))
            // Item 24 (showcase): "Pair a Child Device" card. Tapping
            // it opens the pairing code and QR screen.
            KidFortCard(
                onClick = onAddChild,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.pair_a_child_device),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            stringResource(R.string.scan_the_code_on_your_child),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = LocalKidFortColors.current.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (showAddChildForm) {
                KidFortCard {
                    Text(stringResource(R.string.add_child), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.plan_allows_0_children_you_have_1, state.plan.childCap, state.children.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newChildName, onValueChange = { newChildName = it },
                        label = { Text(stringResource(R.string.child_name)) }, singleLine = true,
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newChildAge, onValueChange = { if (it.all { c -> c.isDigit() }) newChildAge = it },
                        label = { Text(stringResource(R.string.age)) }, singleLine = true,
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        text = stringResource(R.string.create_child_and_show_pairing_code),
                        onClick = {
                            if (newChildName.isNotBlank()) {
                                viewModel.addChild(newChildName.trim(), newChildAge.toIntOrNull() ?: 10)
                                newChildName = ""
                                showAddChildForm = false
                                onAddChild()
                            }
                        },
                        enabled = state.canAddChildNow
                    )
                    Spacer(Modifier.height(8.dp))
                    KidFortSecondaryButton(text = stringResource(R.string.cancel), onClick = { showAddChildForm = false })
                }
                Spacer(Modifier.height(24.dp))
            } else {
                Spacer(Modifier.height(24.dp))
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}