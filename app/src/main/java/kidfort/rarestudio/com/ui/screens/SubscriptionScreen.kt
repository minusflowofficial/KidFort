package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.AnimatedCardEntrance
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.KidFortRedDark
import kidfort.rarestudio.com.ui.theme.KidFortRedLight
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.Subscription

/**
 * Subscription screen (PRD Section 10, FR-40), in the app's
 * glassmorphism style: frosted translucent cards with a hairline
 * border, a red gradient header on the featured plan, and red
 * gradient pill buttons, the same language as the rest of the app.
 * The cards are staggered on entry, 100 ms apart.
 *
 * Honest and purchase free in this build: the plans are shown so the
 * parent can see them, but nothing here can buy a plan. Google Play
 * Billing is not wired, the six products do not exist in Play Console
 * yet, and no price is set anywhere. There is deliberately no local
 * plan setter any more: the old "Choose plan" button called
 * ViewModel.setPlan and granted the paid plan for free without any
 * payment, so that path was removed. Choosing a plan now only shows
 * a message that buying is not available yet, and the current plan
 * never changes from this screen. Restore and Play management do the
 * same: they explain they are not available yet instead of pretending
 * to work. A purchase flow must only be added with real Play Billing
 * and products that exist in Play Console, verified on a real device.
 */
@Composable
fun SubscriptionScreen(viewModel: KidFortViewModel) {
    val state by viewModel.state.collectAsState()
    var purchaseNote by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Subscription")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            AnimatedCardEntrance(delayMillis = 0) {
                FrostedCard {
                    Text("Purchases are not available yet", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "You can look at the plans below, but you cannot buy one in the app yet. " +
                            "Google Play Billing is not wired, the products do not exist in Play Console yet, " +
                            "and no price is set. No payment is taken here and your plan does not change.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Current plan: ${state.plan.name} (up to ${state.plan.childCap} ${if (state.plan.childCap == 1) "child" else "children"}).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Subscription.PLANS.forEachIndexed { index, plan ->
                AnimatedCardEntrance(delayMillis = 100 * (index + 1)) {
                    FrostedCard(featured = plan.id == "premium_family") {
                        if (plan.id == "premium_family") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(KidFortRed, KidFortRedDark)
                                        ),
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "Most popular for families",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(plan.name, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Up to ${plan.childCap} ${if (plan.childCap == 1) "child" else "children"}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Text(
                            "Includes screen time, app control, location, SOS and alerts for each child on the plan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Monthly: price not set yet", style = MaterialTheme.typography.bodyMedium)
                        Text("Yearly: price not set yet", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Prices are set in Google Play Console, not in code. No price is set yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        if (state.planId == plan.id) {
                            Text("This is your current plan.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            GradientButton(
                                text = "Choose ${plan.name}",
                                onClick = {
                                    purchaseNote = "Play Billing is not wired yet, so ${plan.name} cannot be bought here. " +
                                        "No payment was taken and your plan has not changed."
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (purchaseNote != null) {
                FrostedCard {
                    Text("Not available yet", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        purchaseNote!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(text = "Dismiss", onClick = { purchaseNote = null })
                }
                Spacer(Modifier.height(12.dp))
            }
            FrostedCard {
                Text("Restore purchase", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Restore does nothing until Play Billing is wired and the products exist in Play Console. " +
                        "There is no purchase to restore yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                OutlineButton(
                    text = "Restore purchase",
                    onClick = {
                        purchaseNote = "Restore is not available yet. Play Billing is not wired, so there is no purchase to restore."
                    }
                )
                Spacer(Modifier.height(12.dp))
                OutlineButton(
                    text = "Manage subscription in Google Play",
                    onClick = {
                        purchaseNote = "Subscription management in Google Play is not available yet. It opens once Play Billing is wired."
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            FrostedCard {
                Text("Owner API settings", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "The owner API is the source of truth for owner grants, manual activation, expiry and upgrades. " +
                        "These settings are a placeholder until the backend is deployed. If the API is unreachable, " +
                        "the last known Play entitlement stands.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Frosted glass card for pricing: a translucent surface over the
 * canvas, a 1dp hairline border, and a soft red tint on the featured
 * plan. No blur is available in Compose without a library, so the
 * frosted look comes from the translucent fill, not a backdrop blur.
 * The rest of the app uses the flat KidFortCard; pricing uses this
 * frosted card because the user asked for glassmorphism here.
 */
@Composable
private fun FrostedCard(
    featured: Boolean = false,
    content: @Composable () -> Unit
) {
    val fill = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    val borderColor = if (featured) KidFortRedLight.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = fill, shape = MaterialTheme.shapes.large)
            .border(width = 1.dp, color = borderColor, shape = MaterialTheme.shapes.large)
            .padding(16.dp)
    ) {
        Column { content() }
    }
}
