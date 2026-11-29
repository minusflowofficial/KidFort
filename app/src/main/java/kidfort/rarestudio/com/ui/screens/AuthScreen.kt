package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * Parent account sign in and sign up, in the same SignIn
 * layout as Onboarding: 28.dp horizontal padding, headlineLarge
 * Bold title, muted subtitle, 28.dp-radius fields, 14.dp gaps,
 * 56.dp pill buttons, an "or" divider. Firebase Auth, project
 * KidFort (kidfort-dac9d): email and password, plus real Google
 * sign in through Credential Manager. The Google button opens
 * the system Google account sheet; nothing about it is faked.
 * A signed-in parent stays signed in across restarts through
 * the Firebase session. The local parent PIN is still required
 * after this screen: this is login, the PIN is the unlock.
 */
@Composable
fun AuthScreen(
    viewModel: KidFortViewModel,
    onSignedIn: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? Activity
    val context = LocalContext.current
    LaunchedEffect(Unit) { visible = true }

    fun validEmail(): Boolean {
        return email.trim().contains("@") && email.trim().contains(".")
    }

    fun submitEmail() {
        if (!validEmail()) {
            error = context.getString(R.string.enter_a_valid_email_address)
            return
        }
        if (password.length < 6) {
            error = context.getString(R.string.password_must_be_at_least_6_characters)
            return
        }
        if (isSignUp && password != confirmPassword) {
            error = context.getString(R.string.passwords_do_not_match)
            return
        }
        error = null
        info = null
        loading = true
        val done: (Boolean, String?) -> Unit = { ok, message ->
            loading = false
            if (ok) onSignedIn() else error = message ?: context.getString(R.string.something_went_wrong_try_again)
        }
        if (isSignUp) viewModel.signUpWithEmail(email.trim(), password, done)
        else viewModel.signInWithEmail(email.trim(), password, done)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(Modifier.height(48.dp))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(250)) +
                slideInVertically(animationSpec = tween(250), initialOffsetY = { it / 4 })
        ) {
            Column {
                Text(
                    if (isSignUp) stringResource(R.string.create_your_parent_account) else stringResource(R.string.sign_in_to_kidfort),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isSignUp) {
                        stringResource(R.string.create_a_parent_account_with_your_email_you_w)
                    } else {
                        stringResource(R.string.sign_in_with_your_parent_account_after_sign_i)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(250, delayMillis = 150)) +
                slideInVertically(animationSpec = tween(250, delayMillis = 150), initialOffsetY = { it / 4 })
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; error = null },
                    label = { Text(stringResource(R.string.email)) },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text(stringResource(R.string.password)) },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (passwordVisible) stringResource(R.string.hide_password) else stringResource(R.string.show_password)
                            )
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isSignUp) {
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; error = null },
                        label = { Text(stringResource(R.string.confirm_password)) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { confirmVisible = !confirmVisible }) {
                                Icon(
                                    imageVector = if (confirmVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (confirmVisible) stringResource(R.string.hide_password) else stringResource(R.string.show_password)
                                )
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (info != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        info!!,
                        color = LocalKidFortColors.current.textMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(14.dp))
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(14.dp))
                }
                GradientButton(
                    text = if (isSignUp) stringResource(R.string.create_account) else stringResource(R.string.sign_in),
                    onClick = { if (!loading) submitEmail() },
                    heightDp = 56,
                    enabled = !loading
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        "or",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                }
                Spacer(Modifier.height(14.dp))
                KidFortSecondaryButton(
                    text = stringResource(R.string.continue_with_google),
                    onClick = {
                        val act = activity
                        if (act == null) {
                            error = context.getString(R.string.google_sign_in_is_not_available_here_try_agai)
                            return@KidFortSecondaryButton
                        }
                        if (loading) return@KidFortSecondaryButton
                        error = null
                        info = null
                        loading = true
                        viewModel.signInWithGoogle(act) { ok, message ->
                            loading = false
                            if (ok) onSignedIn() else error = message ?: context.getString(R.string.something_went_wrong_try_again)
                        }
                    },
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                if (!isSignUp) {
                    TextButton(
                        onClick = {
                            if (!validEmail()) {
                                error = context.getString(R.string.enter_your_email_above_first_then_tap_forgot)
                                return@TextButton
                            }
                            error = null
                            loading = true
                            viewModel.sendPasswordReset(email.trim()) { ok, message ->
                                loading = false
                                if (ok) info = context.getString(R.string.password_reset_email_sent_check_your_inbox)
                                else error = message ?: context.getString(R.string.could_not_send_the_reset_email)
                            }
                        }
                    ) {
                        Text(stringResource(R.string.forgot_password))
                    }
                }
                TextButton(
                    onClick = {
                        isSignUp = !isSignUp
                        error = null
                        info = null
                        confirmPassword = ""
                    }
                ) {
                    Text(
                        if (isSignUp) stringResource(R.string.already_have_an_account_sign_in)
                        else stringResource(R.string.no_account_yet_create_one)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.your_account_is_for_the_parent_only_children),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                if (onBack != null) {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
