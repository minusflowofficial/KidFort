package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.Subscription

/**
 * Subscription screen (PRD Section 10, FR-40).
 * UI-ONLY in this final scaffold: the plans, product IDs, restore
 * button and Play management link are shown, but no real purchase
 * flow is wired. Play Billing is not connected until the six
 * products below are created in Play Console with prices, and the
 * owner API settings are a placeholder until the backend is deployed.
 * A purchase flow that takes payment without applying the plan would
 * be a release-blocking defect, so this screen must not claim a
 * purchase works until it is verified on a real device.
 */
@Composable
fun SubscriptionScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Subscription")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Current plan: ${state.plan.name} (up to ${state.plan.childCap} children).", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            Spacer(Modifier.height(16.dp))
            Subscription.PLANS.forEach { plan ->
                GlassCard(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(plan.name, style = MaterialTheme.typography.titleLarge)
                    Text("Up to ${plan.childCap} children.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Text("Monthly: ${plan.monthlyProductId}", style = MaterialTheme.typography.bodyMedium)
                    Text("Yearly: ${plan.yearlyProductId}", style = MaterialTheme.typography.bodyMedium)
                    Text("Prices are set in Google Play Console, not in code.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    Spacer(Modifier.height(12.dp))
                    if (state.planId == plan.id) {
                        Text("This is your current plan.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        GradientButton(text = "Choose ${plan.name}", onClick = { viewModel.setPlan(plan.id) })
                    }
                }
            }
            GlassCard {
                Text("Restore purchase", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Restore is shown here. It does nothing until Play Billing is wired and the products exist in Play Console.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Restore purchase", onClick = { /* UI-only: Play Billing restore is wired after products exist. */ })
                Spacer(Modifier.height(12.dp))
                OutlineButton(text = "Manage subscription in Google Play", onClick = { /* UI-only: opens Play subscription management after billing is wired. */ })
            }
            Spacer(Modifier.height(16.dp))
            GlassCard {
                Text("Owner API settings", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("The owner API is the source of truth for owner grants, manual activation, expiry and upgrades. These settings are a placeholder until the backend is deployed. If the API is unreachable, the last known Play entitlement stands.", style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
