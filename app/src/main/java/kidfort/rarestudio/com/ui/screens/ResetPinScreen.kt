package kidfort.rarestudio.com.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kidfort.rarestudio.com.R
import kidfort.rarestudio.com.enforcement.BiometricUnlock
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortCard
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors

/**
 * Round 10 item 78: reset the parent PIN only after proving
 * identity. Two ways, no reset without one of them:
 *
 * 1. Biometrics on this phone. A pass opens PIN setup, where
 *    the parent sets a new PIN.
 * 2. ID card photo plus a selfie. Both are sent for review
 *    under the parent account, and the PIN is reset only after
 *    approval. The upload alone never resets anything: there is
 *    no automated face or ID matching on the phone, and the
 *    request waits for review.
 */
@Composable
fun ResetPinScreen(
    viewModel: KidFortViewModel,
    onBiometricVerified: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val state by viewModel.state.collectAsState()
    var message by remember { mutableStateOf<String?>(null) }
    var idUri by remember { mutableStateOf<Uri?>(null) }
    var selfieUri by remember { mutableStateOf<Uri?>(null) }
    val idPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            idUri = uri
            message = null
        }
    }
    val selfiePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selfieUri = uri
            message = null
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        KidFortTopBar(title = stringResource(R.string.reset_pin_title), onBackClick = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.reset_pin_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            KidFortCard {
                Text(
                    stringResource(R.string.reset_with_biometric),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.reset_biometric_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = stringResource(R.string.reset_with_biometric),
                    onClick = {
                        // Round 14 item 95: always attempt the
                        // system prompt. The old code pre-checked
                        // canUseBiometrics (BIOMETRIC_STRONG only)
                        // and refused to try at all, so on phones
                        // whose enrolled fingerprint is class 2 the
                        // reset-by-biometric path looked dead even
                        // though the prompt would have worked.
                        val act = activity
                        if (act == null) {
                            message = context.getString(R.string.reset_biometric_failed)
                            return@GradientButton
                        }
                        BiometricUnlock.prompt(
                            act,
                            onSuccess = { onBiometricVerified() },
                            onError = {
                                message = context.getString(R.string.reset_biometric_failed)
                            }
                        )
                    }
                )
            }
            KidFortCard {
                Text(
                    stringResource(R.string.reset_with_id_selfie),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.reset_id_selfie_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
                Spacer(Modifier.height(12.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.pick_id_card_photo),
                    onClick = { idPicker.launch("image/*") }
                )
                if (idUri != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.id_photo_added),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.pick_selfie_photo),
                    onClick = { selfiePicker.launch("image/*") }
                )
                if (selfieUri != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.selfie_added),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = stringResource(R.string.submit_for_review),
                    onClick = {
                        val id = idUri
                        val selfie = selfieUri
                        if (id == null || selfie == null) {
                            message = context.getString(R.string.verification_needs_both)
                            return@GradientButton
                        }
                        if (state.authEmail == null) {
                            message = context.getString(R.string.verification_needs_sign_in)
                            return@GradientButton
                        }
                        viewModel.submitVerification(id, selfie) { ok ->
                            message = if (ok) context.getString(R.string.verification_submitted)
                            else context.getString(R.string.verification_failed)
                        }
                    }
                )
            }
            if (message != null) {
                Text(
                    message!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
