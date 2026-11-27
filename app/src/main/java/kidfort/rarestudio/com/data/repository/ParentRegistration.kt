package kidfort.rarestudio.com.data.repository

/**
 * Parent registration: profile with photo, and ID verification.
 *
 * PLAY-SAFE DESIGN, READ THIS FIRST:
 * - The parent profile photo is a display photo chosen by the parent.
 *   It is NOT a face-recognition template and it is NOT used to unlock
 *   the app. Unlock is PIN (salted hash) plus Android BiometricPrompt.
 * - ID verification is a backend-gated step. The app does NOT store
 *   raw government ID images or facial images in plain form on the
 *   device, and it does NOT store them in Room or DataStore.
 * - If the backend is configured, the ID document is sent encrypted
 *   to the backend for verification only, and the app keeps only the
 *   verification status (pending, verified, rejected) and a reference
 *   id. If no backend is configured, ID verification stays pending
 *   and the UI says so honestly.
 * - Consent text is shown before any ID is captured, and the parent
 *   can request deletion of their profile and ID data from Settings.
 *   Deletion is a backend request plus local deletion of the status.
 * - In Milestone 1 this is a UI and data-model scaffold: the status
 *   flow is wired to local state, and the backend call is a clearly
 *   marked placeholder until the backend is deployed.
 */
enum class IdVerificationStatus { NOT_STARTED, PENDING, VERIFIED, REJECTED }

data class ParentProfile(
    val displayName: String = "",
    val photoUri: String? = null, // local content URI of a display photo, not a biometric template
    val idVerificationStatus: IdVerificationStatus = IdVerificationStatus.NOT_STARTED,
    val idVerificationReference: String? = null, // backend reference only, never the document itself
    val consentGiven: Boolean = false,
    val consentTextVersion: String = "v1"
)

object ParentRegistrationPolicy {
    const val CONSENT_TEXT =
        "ID verification is optional and is used only to verify the parent account. " +
        "Your ID document is sent encrypted to our server for verification only. " +
        "It is not stored in plain form in the app, it is not used for face recognition, " +
        "and you can ask for your profile and ID data to be deleted at any time from Settings."

    /** True only when a backend URL is configured and consent was given. */
    fun canSubmitId(backendUrl: String?, consentGiven: Boolean): Boolean =
        !backendUrl.isNullOrBlank() && consentGiven
}
