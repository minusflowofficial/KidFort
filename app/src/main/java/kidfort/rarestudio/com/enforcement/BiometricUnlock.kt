package kidfort.rarestudio.com.enforcement

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kidfort.rarestudio.com.R

/**
 * Parent unlock via Android system biometrics (PRD FR-05).
 * Uses BiometricPrompt with face or fingerprint through the Android
 * system prompt. No custom face-image storage and no face recognition
 * are built in the app. The PIN is checked first and biometrics are a
 * separate action. No biometric template ever leaves the device.
 *
 * Round 14 item 95: the old code only accepted BIOMETRIC_STRONG
 * and pre-checked it before even trying the prompt. On many phones
 * (Vivo included) the enrolled fingerprint is class 2 (WEAK), or
 * canAuthenticate(STRONG) returns an error such as NONE_ENROLLED
 * or SECURITY_UPDATE_REQUIRED even though a fingerprint is enrolled
 * and the system prompt would work. The button then only showed a
 * Toast and the prompt was never attempted, so biometrics looked
 * completely dead. Now STRONG or WEAK both count, the prompt
 * explicitly allows both, and callers must attempt the prompt and
 * report its real error instead of pre-gating on this check.
 */
object BiometricUnlock {
    fun canUseBiometrics(activity: FragmentActivity): Boolean {
        val manager = BiometricManager.from(activity)
        return manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /** Raw BiometricManager result, so the UI can tell "no fingerprint enrolled" from "unavailable". */
    fun biometricStatus(activity: FragmentActivity): Int {
        val manager = BiometricManager.from(activity)
        return manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
    }

    fun prompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
                override fun onAuthenticationFailed() {
                    onError(activity.getString(R.string.biometric_check_did_not_match_try_again_or_us))
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.unlock_parent_mode))
            .setSubtitle(activity.getString(R.string.use_fingerprint_or_face_to_open_parent_mode))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .setNegativeButtonText(activity.getString(R.string.use_pin_instead))
            .build()
        prompt.authenticate(info)
    }
}
