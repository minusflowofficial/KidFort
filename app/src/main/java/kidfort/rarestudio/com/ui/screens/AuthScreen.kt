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
    LaunchedEffect(Unit) { visible = true }

    fun validEmail(): Boolean {
        return email.trim().contains("@") && email.trim().contains(".")
    }

    fun submitEmail() {
        if (!validEmail()) {
            error = "Enter a valid email address."
            return
        }
        if (password.length < 6) {
            error = "Password must be at least 6 characters."
            return
        }
        if (isSignUp && password != confirmPassword) {
            error = "Passwords do not match."
            return
        }
        error = null
        info = null
        loading = true
        val done: (Boolean, String?) -> Unit = { ok, message ->
            loading = false
            if (ok) onSignedIn() else error = message ?: "Something went wrong. Try again."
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
                    if (isSignUp) "Create your parent account" else "Sign in to KidFort",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isSignUp) {
                        "Create a parent account with your email. You will use it to sign in on this phone, then set your parent PIN."
                    } else {
                        "Sign in with your parent account. After sign in you will unlock Parent Mode with your PIN."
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
                    label = { Text("Email") },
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
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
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
                        label = { Text("Confirm password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { confirmVisible = !confirmVisible }) {
                                Icon(
                                    imageVector = if (confirmVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (confirmVisible) "Hide password" else "Show password"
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
                    text = if (isSignUp) "Create account" else "Sign in",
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
                    text = "Continue with Google",
                    onClick = {
                        val act = activity
                        if (act == null) {
                            error = "Google sign in is not available here. Try again."
                            return@KidFortSecondaryButton
                        }
                        if (loading) return@KidFortSecondaryButton
                        error = null
                        info = null
                        loading = true
                        viewModel.signInWithGoogle(act) { ok, message ->
                            loading = false
                            if (ok) onSignedIn() else error = message ?: "Something went wrong. Try again."
                        }
                    },
                    heightDp = 56
                )
                Spacer(Modifier.height(14.dp))
                if (!isSignUp) {
                    TextButton(
                        onClick = {
                            if (!validEmail()) {
                                error = "Enter your email above first, then tap Forgot password."
                                return@TextButton
                            }
                            error = null
                            loading = true
                            viewModel.sendPasswordReset(email.trim()) { ok, message ->
                                loading = false
                                if (ok) info = "Password reset email sent. Check your inbox."
                                else error = message ?: "Could not send the reset email."
                            }
                        }
                    ) {
                        Text("Forgot password?")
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
                        if (isSignUp) "Already have an account? Sign in"
                        else "No account yet? Create one"
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your account is for the parent only. Children never sign in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                if (onBack != null) {
                    TextButton(onClick = onBack) { Text("Back") }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
