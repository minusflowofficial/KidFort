package kidfort.rarestudio.com.data.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Firebase Auth for the parent account, project KidFort
 * (kidfort-dac9d). Email and password plus Google sign in.
 * Both providers are enabled in the Firebase Console.
 *
 * Google sign in uses Credential Manager with a Google ID
 * token, verified by Firebase with GoogleAuthProvider. The
 * web client ID comes from the google-services plugin, which
 * generates R.string.default_web_client_id from the web OAuth
 * client in google-services.json. That file must be the one
 * downloaded after Google sign in was enabled in the Console:
 * the earlier download has an empty oauth_client list and no
 * web client ID, so Google sign in reports a clear setup error
 * until the refreshed file is in app/google-services.json.
 *
 * Firebase Auth is the parent login. The local parent PIN
 * (salted hash, PinSecurity) stays the unlock after login and
 * is never replaced or weakened by this class.
 */
class FirebaseAuthRepository {

    /** Null when Firebase is not initialised (no google-services.json). */
    private val auth: FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (e: Exception) {
        null
    }

    /** True when Firebase Auth is available on this install. */
    val isAvailable: Boolean get() = auth != null

    /** Signed-in account email, null when signed out. */
    val currentEmail: String? get() = auth?.currentUser?.email

    /** True when a parent is signed in and the session survived a restart. */
    val isSignedIn: Boolean get() = auth?.currentUser != null

    /**
     * Listens for sign-in and sign-out, including a session
     * restored after a restart. Call once from the ViewModel.
     */
    fun addAuthStateListener(listener: FirebaseAuth.AuthStateListener) {
        auth?.addAuthStateListener(listener)
    }

    fun removeAuthStateListener(listener: FirebaseAuth.AuthStateListener) {
        auth?.removeAuthStateListener(listener)
    }

    fun currentUser(): FirebaseUser? = auth?.currentUser

    fun signIn(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val auth = auth
        if (auth == null) {
            onResult(false, "Account sign in is not available on this install.")
            return
        }
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) onResult(true, null)
                else onResult(false, friendlyError(task.exception))
            }
    }

    fun signUp(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        val auth = auth
        if (auth == null) {
            onResult(false, "Account sign up is not available on this install.")
            return
        }
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) onResult(true, null)
                else onResult(false, friendlyError(task.exception))
            }
    }

    fun sendPasswordReset(email: String, onResult: (Boolean, String?) -> Unit) {
        val auth = auth
        if (auth == null) {
            onResult(false, "Password reset is not available on this install.")
            return
        }
        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) onResult(true, null)
                else onResult(false, friendlyError(task.exception))
            }
    }

    /**
     * Full Google sign in: the system Google account sheet
     * opens, the returned Google ID token is verified by
     * Firebase, and the parent is signed in with that Google
     * account. Nothing is faked: cancelling the sheet or
     * picking no account signs nobody in.
     */
    fun signInWithGoogle(activity: Activity, onResult: (Boolean, String?) -> Unit) {
        val auth = auth
        if (auth == null) {
            onResult(false, "Google sign in is not available on this install.")
            return
        }
        val webClientId = webClientId(activity)
        if (webClientId.isNullOrBlank()) {
            onResult(
                false,
                "Google sign in is not set up yet. Download the latest google-services.json from the Firebase Console and rebuild."
            )
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val credentialManager = CredentialManager.create(activity)
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
                    auth.signInWithCredential(firebaseCredential)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) onResult(true, null)
                            else onResult(false, friendlyError(task.exception))
                        }
                } else {
                    onResult(false, "Google sign in did not return an account. Try again.")
                }
            } catch (e: GetCredentialCancellationException) {
                onResult(false, "Google sign in was cancelled.")
            } catch (e: NoCredentialException) {
                onResult(
                    false,
                    "No Google account is available on this phone. Add a Google account in Settings and try again."
                )
            } catch (e: Exception) {
                onResult(false, friendlyError(e))
            }
        }
    }

    /**
     * Web client ID generated by the google-services plugin
     * from the web OAuth client in google-services.json.
     * Looked up by name so the app still compiles when the
     * generated string is absent; the caller then gets a
     * clear setup error instead of a crash.
     */
    private fun webClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id", "string", context.packageName
        )
        if (resId == 0) return null
        return try {
            context.getString(resId)
        } catch (e: Exception) {
            null
        }
    }

    /** Signs out of Firebase Auth. The local PIN is not cleared by this call. */
    fun signOut() {
        try {
            auth?.signOut()
        } catch (e: Exception) {
            // Sign out is best effort: local state still locks Parent Mode.
        }
    }

    /**
     * Plain-language error for the screen. The raw Firebase
     * message is never shown: it leaks provider detail and
     * reads like a crash log. Unknown errors get one safe line.
     */
    fun friendlyError(e: Exception?): String {
        return when (e) {
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Use at least 6 characters."
            is FirebaseAuthUserCollisionException ->
                "An account already exists for this email. Sign in instead."
            is FirebaseAuthInvalidCredentialsException ->
                "Wrong email or password. Check both and try again."
            is FirebaseAuthInvalidUserException ->
                "No account exists for this email. Create an account first."
            is FirebaseException ->
                "Could not reach the account service. Check your connection and try again."
            null -> "Something went wrong. Try again."
            else -> "Something went wrong. Try again."
        }
    }

    companion object {
        /** Google sign in is enabled in the Firebase Console for KidFort. */
        const val GOOGLE_SIGN_IN_ENABLED = true
    }
}
