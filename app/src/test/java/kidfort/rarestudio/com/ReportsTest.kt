package kidfort.rarestudio.com

import kidfort.rarestudio.com.data.local.AlertEntity
import kidfort.rarestudio.com.data.local.DailyUsage
import kidfort.rarestudio.com.util.Reports
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportsTest {
    private fun usage() = listOf(
        DailyUsage("u1", "c1", "2026-11-20", "com.example.game", 30),
        DailyUsage("u2", "c1", "2026-11-20", "com.example.video", 20),
        DailyUsage("u3", "c1", "2026-11-21", "com.example.game", 40),
        DailyUsage("u4", "c2", "2026-11-20", "com.example.game", 999)
    )

    @Test fun totalsByDayMatchRows() {
        val r = Reports.generateWeeklyReport("c1", usage(), emptyList(), 0)
        assertEquals(2, r.totalsByDay.size)
        assertEquals(50, r.totalsByDay.first { it.date == "2026-11-20" }.totalMinutes)
        assertEquals(40, r.totalsByDay.first { it.date == "2026-11-21" }.totalMinutes)
        assertEquals(90, r.totalMinutes)
    }

    @Test fun totalsByAppMatchRowsAndExcludeOtherChild() {
        val r = Reports.generateWeeklyReport("c1", usage(), emptyList(), 0)
        assertEquals(70, r.totalsByApp.first { it.packageName == "com.example.game" }.totalMinutes)
        assertEquals(20, r.totalsByApp.first { it.packageName == "com.example.video" }.totalMinutes)
    }

    @Test fun blockedAttemptsAndAlertsCounted() {
        val alerts = listOf(
            AlertEntity("a1", "c1", "SOS", "SOS", "SOS", 1L),
            AlertEntity("a2", "c1", "BLOCKED_WEB", "Blocked", "Blocked", 2L),
            AlertEntity("a3", "c2", "SOS", "SOS", "SOS", 3L)
        )
        val r = Reports.generateWeeklyReport("c1", usage(), alerts, 5)
        assertEquals(5, r.blockedAttempts)
        assertEquals(2, r.alertCount)
        assertEquals(1, r.alertsByType["SOS"])
        assertEquals(1, r.alertsByType["BLOCKED_WEB"])
    }

    @Test fun emptyUsageIsEmptyReportNotFakeSentence() {
        val r = Reports.generateWeeklyReport("c1", emptyList(), emptyList(), 0)
        assertEquals(0, r.totalMinutes)
        assertEquals(0, r.totalsByDay.size)
        assertEquals(0, r.totalsByApp.size)
    }

    @Test fun totalForDay() {
        assertEquals(50, Reports.totalForDay(usage(), "c1", "2026-11-20"))
        assertEquals(0, Reports.totalForDay(usage(), "c1", "2026-11-22"))
    }
}
