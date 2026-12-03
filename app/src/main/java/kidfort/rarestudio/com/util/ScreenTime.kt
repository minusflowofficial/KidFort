package kidfort.rarestudio.com.util

/**
 * Pure screen-time logic, unit tested in ScreenTimeTest.
 * A limit is enforced, not only displayed: at the limit, non-essential
 * use stops (PRD FR-08). This class only computes the numbers; the
 * enforcer in the enforcement package acts on the result.
 */
object ScreenTime {
    /** Minutes remaining, never below zero. Reward minutes add to the day. */
    fun minutesRemaining(limitMinutes: Int, usedMinutes: Int, rewardMinutes: Int = 0): Int =
        (limitMinutes + rewardMinutes - usedMinutes).coerceAtLeast(0)

    /** True when the child has reached the daily limit. A limit of
     * 0 means no limit was ever set, so it is never reached: without
     * this guard, used >= 0 is always true and a phone with no
     * limit set would be blocked from the first minute of the day.
     * Round 7 item 44: the self-mode daily limit defaults to 0
     * (unset) and only enforces once the parent actually sets it. */
    fun isAtLimit(limitMinutes: Int, usedMinutes: Int, rewardMinutes: Int = 0): Boolean =
        limitMinutes > 0 && usedMinutes >= limitMinutes + rewardMinutes

    /** Progress 0.0 to 1.0 for the dashboard ring. Matches the numbers exactly. */
    fun progressFraction(limitMinutes: Int, usedMinutes: Int, rewardMinutes: Int = 0): Float {
        val total = (limitMinutes + rewardMinutes).coerceAtLeast(1)
        return (usedMinutes.toFloat() / total).coerceIn(0f, 1f)
    }

    /** True when [nowMinutes] is inside the bedtime window, handling overnight windows. */
    fun isBedtime(nowMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean =
        if (startMinutes <= endMinutes) nowMinutes in startMinutes until endMinutes
        else nowMinutes >= startMinutes || nowMinutes < endMinutes

    fun parseTimeToMinutes(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return 0
        val h = parts[0].toIntOrNull() ?: 0
        val m = parts[1].toIntOrNull() ?: 0
        return (h * 60 + m).coerceIn(0, 1439)
    }

    fun formatMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    /**
     * Round 18 item 113: exact foreground time from seconds,
     * "1h 20m 32s", "4m 32s" or "45s". The old display only had
     * whole minutes, so every app showed up to 59 seconds short
     * and an app used for under a minute showed nothing at all.
     */
    fun formatSeconds(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return when {
            h > 0 -> "${h}h ${m}m ${s}s"
            m > 0 -> "${m}m ${s}s"
            else -> "${s}s"
        }
    }
}
