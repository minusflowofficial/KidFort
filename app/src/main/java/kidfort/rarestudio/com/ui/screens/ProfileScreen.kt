package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.theme.KidFortRed
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * User Profile: the parent account on this phone. Name and email are
 * stored in DataStore, the photo is an initial avatar (no photo picker
 * in this build, so no image is stored). Verification status, plan,
 * children, PIN change, sign out and delete account are all here.
 * Delete is a confirmation dialog plus local deletion; backend
 * deletion is a separate request and is still pending.
 */
@Composable
fun ProfileScreen(
    viewModel: KidFortViewModel,
    onBack: () -> Unit,
    onOpenSubscription: () -> Unit = {},
    onChangePin: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onAddChild: () -> Unit = {},
    onSignedOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var name by remember(state.parentName) { mutableStateOf(state.parentName) }
    var email by remember(state.parentEmail) { mutableStateOf(state.parentEmail) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val initial = state.parentName.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    val plan = state.plan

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
            Column(horizontalAlignment = Alignment.Start) {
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
                    Text(stringResource(R.string.children_0_of_1, state.children.size, plan.childCap), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    if (state.children.isEmpty()) {
                        Text(stringResource(R.string.no_children_added_yet), style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
                    }
                    for (child in state.children) {
                        Text(
                            stringResource(R.string.child_name_age, child.name, child.age),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlineButton(text = stringResource(R.string.add_child), onClick = onAddChild)
                }
                Spacer(Modifier.height(16.dp))
                GlassCard {
                    Text(stringResource(R.string.plan_0, plan.name), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.up_to_0_1_purchase_is_ui_only_until_play_bill, plan.childCap, if (plan.childCap == 1) "child" else "children"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientButton(text = stringResource(R.string.open_subscription), onClick = onOpenSubscription)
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
}
