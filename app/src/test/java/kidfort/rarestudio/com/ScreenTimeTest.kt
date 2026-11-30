package kidfort.rarestudio.com

import kidfort.rarestudio.com.util.ScreenTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimeTest {
    @Test fun remainingIsLimitMinusUsed() {
        assertEquals(35, ScreenTime.minutesRemaining(120, 85))
    }
    @Test fun remainingNeverGoesBelowZero() {
        assertEquals(0, ScreenTime.minutesRemaining(120, 200))
    }
    @Test fun rewardMinutesAddToDay() {
        assertEquals(65, ScreenTime.minutesRemaining(120, 85, 30))
    }
    @Test fun noLimitIsNeverReached() {
        assertFalse(ScreenTime.isAtLimit(0, 0))
        assertFalse(ScreenTime.isAtLimit(0, 500))
    }
    @Test fun atLimitWhenUsedReachesLimit() {
        assertTrue(ScreenTime.isAtLimit(120, 120))
        assertFalse(ScreenTime.isAtLimit(120, 119))
    }
    @Test fun rewardDelaysLimit() {
        assertFalse(ScreenTime.isAtLimit(120, 130, 30))
        assertTrue(ScreenTime.isAtLimit(120, 150, 30))
    }
    @Test fun progressMatchesNumbers() {
        assertEquals(0.5f, ScreenTime.progressFraction(120, 60), 0.001f)
        assertEquals(1.0f, ScreenTime.progressFraction(120, 200), 0.001f)
    }
    @Test fun bedtimeOvernightWindow() {
        // 21:00 to 07:00: 22:00 is bedtime, 12:00 is not.
        assertTrue(ScreenTime.isBedtime(22 * 60, 21 * 60, 7 * 60))
        assertFalse(ScreenTime.isBedtime(12 * 60, 21 * 60, 7 * 60))
        assertTrue(ScreenTime.isBedtime(6 * 60, 21 * 60, 7 * 60))
    }
    @Test fun formatMinutes() {
        assertEquals("2h 0m", ScreenTime.formatMinutes(120))
        assertEquals("35m", ScreenTime.formatMinutes(35))
    }
}
