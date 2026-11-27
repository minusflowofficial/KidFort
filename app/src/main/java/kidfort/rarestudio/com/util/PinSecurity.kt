package kidfort.rarestudio.com.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Parent PIN storage (PRD FR-05). The PIN is stored as a salted hash,
 * never in plain text. Unlock checks the PIN first; biometrics are a
 * separate action, handled in the UI layer.
 */
object PinSecurity {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean =
        hashPin(pin, salt) == expectedHash

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it.isDigit() }
}
