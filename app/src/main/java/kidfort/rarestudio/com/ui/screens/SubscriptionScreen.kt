package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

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
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var purchaseNote by remember { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.subscription))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            AnimatedCardEntrance(delayMillis = 0) {
                FrostedCard {
                    Text(stringResource(R.string.purchases_are_not_available_yet), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.you_can_look_at_the_plans_below_but_you_canno),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.current_plan_0_up_to_1_2, state.plan.name, state.plan.childCap, if (state.plan.childCap == 1) "child" else "children"),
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
                                    stringResource(R.string.most_popular_for_families),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(plan.name, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.up_to_0_1, plan.childCap, if (plan.childCap == 1) "child" else "children"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Text(
                            stringResource(R.string.includes_screen_time_app_control_location_sos),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.monthly_price_not_set_yet), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.yearly_price_not_set_yet), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.prices_are_set_in_google_play_console_not_in),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        if (state.planId == plan.id) {
                            // Round 10 item 70: the selected plan
                            // used to show only a plain white line
                            // of text, with no Subscribed state at
                            // all. Now it is unmistakable: a solid
                            // maroon banner with a white check, the
                            // SUBSCRIBED badge and the Current Plan
                            // and Active status, in premium maroon.
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(KidFortRed)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = KidFortRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            stringResource(R.string.subscribed_badge),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            stringResource(R.string.current_plan_badge) + " • " + stringResource(R.string.plan_status_active),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        } else {
                            GradientButton(
                                text = stringResource(R.string.select_plan_0, plan.name),
                                onClick = {
                                    purchaseNote = context.getString(R.string.play_billing_is_not_wired_yet_so_0_cannot_be, plan.name)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (purchaseNote != null) {
                FrostedCard {
                    Text(stringResource(R.string.not_available_yet), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        purchaseNote!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(text = stringResource(R.string.dismiss), onClick = { purchaseNote = null })
                }
                Spacer(Modifier.height(12.dp))
            }
            FrostedCard {
                Text(stringResource(R.string.restore_purchase), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.restore_does_nothing_until_play_billing_is_wi),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                OutlineButton(
                    text = stringResource(R.string.restore_purchase),
                    onClick = {
                        purchaseNote = context.getString(R.string.restore_is_not_available_yet_play_billing_is)
                    }
                )
                Spacer(Modifier.height(12.dp))
                OutlineButton(
                    text = stringResource(R.string.manage_subscription_in_google_play),
                    onClick = {
                        purchaseNote = context.getString(R.string.subscription_management_in_google_play_is_not)
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            FrostedCard {
                Text(stringResource(R.string.owner_api_settings), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.the_owner_api_is_the_source_of_truth_for_owne),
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
