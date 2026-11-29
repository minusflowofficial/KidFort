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
    onAddChild: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var showAddChildForm by remember { mutableStateOf(false) }
    var newChildName by remember { mutableStateOf("") }
    var newChildAge by remember { mutableStateOf("10") }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.children), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            GlassCard {
                Text(
                    stringResource(R.string.children_0_of_1, state.children.size, state.plan.childCap),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.tap_a_child_to_select_it_screen_time_app_rule),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            if (state.children.isEmpty()) {
                GlassCard {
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
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(
                        child.name + if (selected) stringResource(R.string.selected) else "",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.age_0_daily_limit_1_minutes, child.age, child.dailyLimitMinutes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    if (!selected) {
                        KidFortSecondaryButton(
                            text = stringResource(R.string.select_this_child),
                            onClick = { viewModel.selectChild(child.id) }
                        )
                    }
                }
            }
            if (showAddChildForm) {
                GlassCard {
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
                    if (!state.canAddChildNow) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.your_plan_is_full_upgrade_the_plan_in_subscri),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                GradientButton(
                    text = stringResource(R.string.add_child),
                    onClick = { showAddChildForm = true },
                    enabled = state.canAddChildNow
                )
                if (!state.canAddChildNow) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.your_plan_is_full_upgrade_the_plan_in_subscri),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
