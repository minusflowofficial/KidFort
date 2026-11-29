package kidfort.rarestudio.com.ui.screens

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
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors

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
    onAddChild: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var showAddChildForm by remember { mutableStateOf(false) }
    var newChildName by remember { mutableStateOf("") }
    var newChildAge by remember { mutableStateOf("10") }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Children", onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            GlassCard {
                Text(
                    "Children (${state.children.size} of ${state.plan.childCap})",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap a child to select it. Screen time, app rules, location and reels all apply to the selected child.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            if (state.children.isEmpty()) {
                GlassCard {
                    Text("No children added yet.", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Add your first child below. The child is stored on this phone and stays after a relaunch.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            state.children.forEach { child ->
                val selected = child.id == state.selectedChildId
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(
                        child.name + if (selected) " (selected)" else "",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Age ${child.age}. Daily limit ${child.dailyLimitMinutes} minutes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    if (!selected) {
                        KidFortSecondaryButton(
                            text = "Select this child",
                            onClick = { viewModel.selectChild(child.id) }
                        )
                    }
                }
            }
            if (showAddChildForm) {
                GlassCard {
                    Text("Add Child", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Plan allows ${state.plan.childCap} children. You have ${state.children.size}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newChildName, onValueChange = { newChildName = it },
                        label = { Text("Child name") }, singleLine = true,
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newChildAge, onValueChange = { if (it.all { c -> c.isDigit() }) newChildAge = it },
                        label = { Text("Age") }, singleLine = true,
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        text = "Create child and show pairing code",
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
                    KidFortSecondaryButton(text = "Cancel", onClick = { showAddChildForm = false })
                    if (!state.canAddChildNow) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Your plan is full. Upgrade the plan in Subscription to add another child.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                GradientButton(
                    text = "Add Child",
                    onClick = { showAddChildForm = true },
                    enabled = state.canAddChildNow
                )
                if (!state.canAddChildNow) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Your plan is full. Upgrade the plan in Subscription to add another child.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
