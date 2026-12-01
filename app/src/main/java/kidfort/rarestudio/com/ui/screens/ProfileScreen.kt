package kidfort.rarestudio.com.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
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
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortFilterChip
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.components.OutlineButton
import kidfort.rarestudio.com.ui.components.ThreeDIconChip
import kidfort.rarestudio.com.ui.components.ParentPhotoAvatar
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
 * Round 10 item 76: the photo is picked here and saved to
 * Firebase Storage under the parent account, so it survives a
 * restart, a phone change and a reinstall. Delete is a
 * confirmation dialog plus local deletion; backend deletion is a
 * separate request and is still pending.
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
    val plan = state.plan
    // Round 10 item 76: pick a profile photo and save it to the
    // parent account. The status line says plainly whether the
    // save worked, so the parent is never left guessing.
    var photoMessage by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.setProfilePhoto(uri) { ok ->
            photoMessage = if (ok) context.getString(R.string.photo_saved)
            else context.getString(R.string.photo_upload_failed)
        }
    }

    var showEditForm by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.profile), onBackClick = onBack)
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Item 24 (showcase): centred avatar with a small red
            // edit badge, name, email, and "Plan: Basic". Tapping
            // the badge opens the photo picker.
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                ParentPhotoAvatar(
                    displayName = state.parentDisplayName,
                    localPath = state.parentPhotoLocalPath,
                    sizeDp = 96
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(KidFortRed)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .clickable { photoPicker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.edit_profile),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlineButton(
                text = stringResource(R.string.change_photo),
                onClick = { photoPicker.launch("image/*") }
            )
            if (photoMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    photoMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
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
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.plan_0, plan.name),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            // Item 24 (showcase): the five rows. My Plan, Account,
            // Privacy Policy, Terms and Conditions, Request Data
            // Deletion. Each row opens its real screen or dialog.
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                KidFortCard {
                    ProfileRow(
                        icon = Icons.Filled.Star,
                        label = stringResource(R.string.my_plan),
                        subtitle = plan.name + " - " + stringResource(R.string.manage_subscription),
                        onClick = onOpenSubscription
                    )
                    ProfileRow(
                        icon = Icons.Filled.Person,
                        label = stringResource(R.string.account),
                        subtitle = stringResource(R.string.update_profile_and_security),
                        onClick = { showEditForm = true }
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
                        icon = Icons.Filled.Delete,
                        label = stringResource(R.string.request_data_deletion),
                        onClick = { showDeleteDialog = true },
                        showDivider = false
                    )
                }
                Spacer(Modifier.height(16.dp))
                // Change PIN and Sign out stay below the showcase
                // rows: the showcase has no row for them, but the
                // parent must still be able to change the PIN and
                // sign out from Profile.
                KidFortCard {
                    ProfileRow(
                        icon = Icons.Filled.Lock,
                        label = stringResource(R.string.change_pin),
                        onClick = onChangePin
                    )
                    ProfileRow(
                        icon = Icons.Filled.Logout,
                        label = stringResource(R.string.sign_out),
                        onClick = {
                            viewModel.signOut()
                            onSignedOut()
                        },
                        showDivider = false
                    )
                }
                if (showEditForm) {
                    Spacer(Modifier.height(16.dp))
                    KidFortCard {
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
                                showEditForm = false
                            }
                        )
                        if (savedMessage != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(savedMessage!!, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        Spacer(Modifier.height(96.dp))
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

/** One icon row in the Profile list: icon, label, optional subtitle, chevron, hairline divider. Round 12 item 88: the row icon is now a flat maroon chip with a white icon, like every other row icon in the app. No old flat black icon remains. Item 89: flat, no 3D, no gloss. */
@Composable
private fun ProfileRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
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
            ThreeDIconChip(icon = icon, sizeDp = 48, iconSizeDp = 24, cornerDp = 14)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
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
        if (showDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}
