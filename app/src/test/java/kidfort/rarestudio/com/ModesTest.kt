package kidfort.rarestudio.com

import kidfort.rarestudio.com.util.Modes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModesTest {
    @Test fun overnightWindow() {
        assertTrue(Modes.isInWindow(22 * 60, 21 * 60, 7 * 60))
        assertTrue(Modes.isInWindow(6 * 60, 21 * 60, 7 * 60))
        assertFalse(Modes.isInWindow(12 * 60, 21 * 60, 7 * 60))
    }

    @Test fun daytimeWindow() {
        assertTrue(Modes.isInWindow(10 * 60, 8 * 60, 15 * 60))
        assertFalse(Modes.isInWindow(16 * 60, 8 * 60, 15 * 60))
    }

    @Test fun schoolOnlyAllowsLearningApps() {
        assertTrue(Modes.mayOpenDuringSchool("com.example.learn", setOf("com.example.learn")))
        assertFalse(Modes.mayOpenDuringSchool("com.example.game", setOf("com.example.learn")))
    }

    @Test fun studyOnlyAllowsChosenApps() {
        assertTrue(Modes.mayOpenDuringStudy("com.example.learn", setOf("com.example.learn")))
        assertFalse(Modes.mayOpenDuringStudy("com.example.video", setOf("com.example.learn")))
    }

    @Test fun perAppLimit() {
        assertTrue(Modes.isAppAtLimit(60, 60))
        assertFalse(Modes.isAppAtLimit(60, 59))
        assertFalse(Modes.isAppAtLimit(null, 999))
    }

    @Test fun restrictionNowBedtimeBeatsNoRestriction() {
        val r = Modes.restrictionNow(22 * 60, true, "21:00", "07:00", false, "08:00", "15:00", false, false)
        assertEquals("BEDTIME", r)
    }

    @Test fun restrictionNowDailyLimitFirst() {
        val r = Modes.restrictionNow(12 * 60, false, "21:00", "07:00", false, "08:00", "15:00", false, true)
        assertEquals("DAILY_LIMIT", r)
    }

    @Test fun restrictionNowNullWhenFree() {
        val r = Modes.restrictionNow(12 * 60, false, "21:00", "07:00", false, "08:00", "15:00", false, false)
        assertNull(r)
    }
}
