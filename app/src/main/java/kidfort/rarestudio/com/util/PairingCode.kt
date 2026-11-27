package kidfort.rarestudio.com.util

/**
 * Pairing-code rules (PRD FR-34). Format-only checking does not meet the
 * requirement: a code must have been issued by the backend, be unused, and
 * not be expired. This object holds the pure format and expiry logic, which
 * is unit tested. The backend verification step is a placeholder in
 * PairingRepository until the backend is deployed (see docs/BUILD.md).
 */
object PairingCode {
    const val CODE_LENGTH = 6
    const val EXPIRY_MILLIS = 10 * 60 * 1000L // 10 minutes

    sealed interface Validation {
        data object ValidFormat : Validation
        data object WrongLength : Validation
        data object NotNumeric : Validation
    }

    fun validateFormat(code: String): Validation = when {
        code.length != CODE_LENGTH -> Validation.WrongLength
        !code.all { it.isDigit() } -> Validation.NotNumeric
        else -> Validation.ValidFormat
    }

    fun isExpired(createdMillis: Long, nowMillis: Long): Boolean =
        nowMillis - createdMillis > EXPIRY_MILLIS

    fun expiresAt(createdMillis: Long): Long = createdMillis + EXPIRY_MILLIS
}
