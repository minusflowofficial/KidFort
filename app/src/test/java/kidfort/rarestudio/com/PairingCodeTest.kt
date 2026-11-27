package kidfort.rarestudio.com

import kidfort.rarestudio.com.util.PairingCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingCodeTest {
    @Test fun validSixDigitCodePassesFormat() {
        assertEquals(PairingCode.Validation.ValidFormat, PairingCode.validateFormat("123456"))
    }
    @Test fun shortCodeFailsFormat() {
        assertEquals(PairingCode.Validation.WrongLength, PairingCode.validateFormat("12345"))
        assertEquals(PairingCode.Validation.WrongLength, PairingCode.validateFormat("1234567"))
    }
    @Test fun lettersFailFormat() {
        assertEquals(PairingCode.Validation.NotNumeric, PairingCode.validateFormat("12345a"))
    }
    @Test fun codeExpiresAfterTenMinutes() {
        val created = 1_000_000L
        assertFalse(PairingCode.isExpired(created, created + 10 * 60 * 1000L))
        assertTrue(PairingCode.isExpired(created, created + 10 * 60 * 1000L + 1))
    }
    @Test fun expiresAtIsTenMinutesAfterCreation() {
        assertEquals(1_600_000L, PairingCode.expiresAt(1_000_000L))
    }
}
