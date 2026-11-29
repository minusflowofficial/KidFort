package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortFilterChip
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.ScreenTime

/**
 * User Profile, in the RareVid Profile style but with KidFort's own
 * data and destinations only: a big heading, avatar with name and
 * email, a three-stat card (Children, Screen time today, Blocked
 * attempts, all real numbers from this phone), a plan card, pill
 * tabs (Children / Activity / Account) and an icon-row list.
 * Every row and button does something real when tapped: it opens
 * its screen, selects the child, saves the profile, or shows an
 * honest message when the feature does not exist yet. No dead taps.
 * The photo is an initial avatar (no photo picker in this build,
 * so no image is stored). Delete is a confirmation dialog plus
 * local deletion; backend deletion is a separate request and is
 * still pending.
 */
@Composable
fun ProfileScreen(
    viewModel: KidFortViewModel,
    onBack: () -> Unit,
    onOpenSubscription: () -> Unit = {},
    onChangePin: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onAddChild: () -> Unit = {},
    onOpenChildren: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenAlerts: () -> Unit = {},
    onOpenReels: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onSignedOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var name by remember(state.parentName) { mutableStateOf(state.parentName) }
    var email by remember(state.parentEmail) { mutableStateOf(state.parentEmail) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val initial = state.parentName.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    val plan = state.plan
    val blockedAttempts = state.weeklyReport?.blockedAttempts ?: 0

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.profile), onBackClick = onBack)
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Initial avatar: a red circle with the first letter of the
            // parent name. No photo is stored in this build.
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(KidFortRed),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initial,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                state.parentName.ifBlank { stringResource(R.string.parent) },
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                // Signed-in Firebase account first: that is the
                // real login. A locally typed email is shown only
                // when no account is signed in.
                state.authEmail ?: state.parentEmail.ifBlank { stringResource(R.string.no_email_set) },
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            if (state.authSignedIn) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.signed_in_with_firebase),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.verification_not_started_id_verification_need),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            // Three real stats, each tappable to its screen.
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStat(
                        value = state.children.size.toString(),
                        label = stringResource(R.string.children),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenChildren
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(48.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    ProfileStat(
                        value = ScreenTime.formatMinutes(state.usedMinutesToday),
                        label = stringResource(R.string.screen_time_today),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenScreenTime
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(48.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    ProfileStat(
                        value = blockedAttempts.toString(),
                        label = stringResource(R.string.blocked_attempts),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAlerts
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            // Plan card, RareVid credits-card style: icon tile, big
            // plan name, children used of the plan cap, pill button
            // that opens the subscription screen.
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(KidFortRed.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = KidFortRed,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.my_plan),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                        Text(
                            plan.name,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            stringResource(R.string.children_0_of_1, state.children.size, plan.childCap),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    Surface(
                        onClick = onOpenSubscription,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(
                            stringResource(R.string.open_subscription),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Pill tabs: Children, Activity, Account. Each tab shows
            // its own real content below; the tabs are not decoration.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KidFortFilterChip(
                    label = stringResource(R.string.children),
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                KidFortFilterChip(
                    label = stringResource(R.string.activity),
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                KidFortFilterChip(
                    label = stringResource(R.string.account),
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }
            Spacer(Modifier.height(16.dp))

            Column(horizontalAlignment = Alignment.Start) {
                when (selectedTab) {
                    0 -> {
                        // Children tab: tap a child to select them
                        // for Home, Screen Time and the rules; the
                        // selected child is marked. Add Child opens
                        // the pairing screen.
                        GlassCard {
                            Text(stringResource(R.string.children), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            if (state.children.isEmpty()) {
                                Text(stringResource(R.string.no_children_added_yet), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                            }
                            for (child in state.children) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { viewModel.selectChild(child.id) }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(R.string.child_name_age, child.name, child.age),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (state.selectedChild?.id == child.id) {
                                        Text(
                                            stringResource(R.string.selected),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KidFortRed
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlineButton(text = stringResource(R.string.add_child), onClick = onAddChild)
                        }
                    }
                    1 -> {
                        // Activity tab: today's real usage, blocked
                        // attempts and alerts. Tapping a row opens
                        // the screen behind it.
                        GlassCard {
                            Text(stringResource(R.string.activity), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onOpenScreenTime() }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.screen_time_today), style = MaterialTheme.typography.bodyMedium)
                                Text(ScreenTime.formatMinutes(state.usedMinutesToday), style = MaterialTheme.typography.bodyMedium)
                            }
                            if (state.topApps.isEmpty()) {
                                Text(stringResource(R.string.no_usage_yet_today_grant_usage_access_in_setu), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                            } else {
                                for (app in state.topApps) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                                        Text(ScreenTime.formatMinutes(app.minutes), style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onOpenAlerts() }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.blocked_attempts), style = MaterialTheme.typography.bodyMedium)
                                Text(blockedAttempts.toString(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    else -> {
                        // Account tab: edit profile, verification,
                        // security, sign out and delete account.
                        GlassCard {
                            Text(stringResource(R.string.edit_profile), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = name, onValueChange = { name = it },
                                label = { Text(stringResource(R.string.parent_name)) }, singleLine = true,
                                shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = email, onValueChange = { email = it },
                                label = { Text(stringResource(R.string.email)) }, singleLine = true,
                                shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            GradientButton(
                                text = stringResource(R.string.save_profile),
                                onClick = {
                                    viewModel.setParentName(name.trim())
                                    viewModel.setParentEmail(email.trim())
                                    savedMessage = context.getString(R.string.profile_saved_on_this_phone)
                                }
                            )
                            if (savedMessage != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(savedMessage!!, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        GlassCard {
                            Text(stringResource(R.string.verification), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(R.string.parent_verification_is_not_complete_when_you),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlineButton(text = stringResource(R.string.open_id_verification_in_settings), onClick = onOpenSettings)
                        }
                        Spacer(Modifier.height(16.dp))
                        GlassCard {
                            Text(stringResource(R.string.security), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(R.string.change_the_parent_pin_you_will_set_a_new_4_di),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalKidFortColors.current.textMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlineButton(text = stringResource(R.string.change_pin), onClick = onChangePin)
                        }
                        Spacer(Modifier.height(16.dp))
                        OutlineButton(
                            text = stringResource(R.string.sign_out),
                            onClick = {
                                // Signs out of Firebase Auth too and locks
                                // Parent Mode. The PIN is kept for the
                                // next sign in.
                                viewModel.signOut()
                                onSignedOut()
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlineButton(
                            text = stringResource(R.string.delete_my_account),
                            onClick = { showDeleteDialog = true }
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.delete_removes_your_profile_pin_and_children),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Icon-row list, RareVid Profile style: every row
                // opens its real screen. Help & Support has no
                // backend yet, so it says so in a dialog instead of
                // doing nothing.
                GlassCard {
                    ProfileRow(
                        icon = Icons.Filled.Schedule,
                        label = stringResource(R.string.screen_time),
                        onClick = onOpenScreenTime
                    )
                    ProfileRow(
                        icon = Icons.Filled.Block,
                        label = stringResource(R.string.alerts),
                        onClick = onOpenAlerts
                    )
                    ProfileRow(
                        icon = Icons.Filled.PlayArrow,
                        label = stringResource(R.string.reels),
                        onClick = onOpenReels
                    )
                    ProfileRow(
                        icon = Icons.Filled.Star,
                        label = stringResource(R.string.my_plan),
                        onClick = onOpenSubscription
                    )
                    ProfileRow(
                        icon = Icons.Filled.Article,
                        label = stringResource(R.string.privacy_policy),
                        onClick = onOpenPrivacyPolicy
                    )
                    ProfileRow(
                        icon = Icons.Filled.Article,
                        label = stringResource(R.string.terms),
                        onClick = onOpenTerms
                    )
                    ProfileRow(
                        icon = Icons.Filled.Language,
                        label = stringResource(R.string.language),
                        onClick = onOpenSettings
                    )
                    ProfileRow(
                        icon = Icons.Filled.Settings,
                        label = stringResource(R.string.settings),
                        onClick = onOpenSettings
                    )
                    ProfileRow(
                        icon = Icons.Filled.HelpOutline,
                        label = stringResource(R.string.help_and_support),
                        onClick = { showHelpDialog = true },
                        showDivider = false
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_my_account_2)) },
            text = {
                Text(
                    stringResource(R.string.this_removes_your_profile_pin_and_all_childre)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteAccount()
                        onSignedOut()
                    }
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(stringResource(R.string.help_and_support)) },
            text = { Text(stringResource(R.string.help_support_not_set_up_yet)) },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text(stringResource(R.string.dismiss)) }
            }
        )
    }
}

/** One tappable stat in the Profile stats card: big value, muted label. */
@Composable
private fun ProfileStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted,
            textAlign = TextAlign.Center
        )
    }
}

/** One icon row in the Profile list: icon, label, chevron, hairline divider. */
@Composable
private fun ProfileRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onClick() }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = LocalKidFortColors.current.textMuted,
                modifier = Modifier.size(24.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}
