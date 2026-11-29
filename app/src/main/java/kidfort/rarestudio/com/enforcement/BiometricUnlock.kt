package kidfort.rarestudio.com.enforcement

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
 */
object BiometricUnlock {
    fun canUseBiometrics(activity: FragmentActivity): Boolean {
        val manager = androidx.biometric.BiometricManager.from(activity)
        return manager.canAuthenticate(
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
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
            .setNegativeButtonText(activity.getString(R.string.use_pin_instead))
            .build()
        prompt.authenticate(info)
    }
}
