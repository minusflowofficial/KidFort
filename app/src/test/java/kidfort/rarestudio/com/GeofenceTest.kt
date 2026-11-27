package kidfort.rarestudio.com

import kidfort.rarestudio.com.enforcement.TamperMonitor
import kidfort.rarestudio.com.util.GeofenceLogic
import kidfort.rarestudio.com.util.PinSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeofenceTest {
    @Test fun samePointIsZeroDistance() {
        assertEquals(0.0, GeofenceLogic.distanceMeters(31.5, 74.3, 31.5, 74.3), 0.001)
    }
    @Test fun insideRadiusIsInside() {
        assertTrue(GeofenceLogic.isInside(31.5, 74.3, 31.5, 74.3, 200f))
    }
    @Test fun farPointIsOutside() {
        assertFalse(GeofenceLogic.isInside(32.5, 74.3, 31.5, 74.3, 200f))
    }
    @Test fun enterAndLeaveEvents() {
        assertEquals(GeofenceLogic.ZoneEvent.ENTERED, GeofenceLogic.zoneEvent(false, true))
        assertEquals(GeofenceLogic.ZoneEvent.LEFT, GeofenceLogic.zoneEvent(true, false))
        assertEquals(GeofenceLogic.ZoneEvent.NONE, GeofenceLogic.zoneEvent(true, true))
        assertEquals(GeofenceLogic.ZoneEvent.NONE, GeofenceLogic.zoneEvent(false, false))
    }
    @Test fun clockMovedBackwardsIsTamper() {
        assertTrue(TamperMonitor.clockMovedBackwards(1_000_000L, 600_000L))
        assertFalse(TamperMonitor.clockMovedBackwards(1_000_000L, 1_100_000L))
    }
    @Test fun pinHashRoundTrip() {
        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin("1234", salt)
        assertTrue(PinSecurity.verifyPin("1234", salt, hash))
        assertFalse(PinSecurity.verifyPin("0000", salt, hash))
        assertTrue(PinSecurity.isValidPin("1234"))
        assertFalse(PinSecurity.isValidPin("123"))
        assertFalse(PinSecurity.isValidPin("abcd"))
    }
}
