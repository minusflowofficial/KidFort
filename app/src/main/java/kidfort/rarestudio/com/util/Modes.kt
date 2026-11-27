package kidfort.rarestudio.com.util

/**
 * Mode logic (PRD FR-12, FR-13, FR-14, FR-09).
 * Pure, unit tested. A mode that only saves a setting is not done:
 * these functions decide, from the stored state and the current time,
 * whether a given app may open now.
 */
object Modes {
    /** True when nowMinutes is inside a window, handling overnight windows. */
    fun isInWindow(nowMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean =
        if (startMinutes <= endMinutes) nowMinutes in startMinutes until endMinutes
        else nowMinutes >= startMinutes || nowMinutes < endMinutes

    fun isBedtimeNow(nowMinutes: Int, start: String, end: String): Boolean =
        isInWindow(nowMinutes, ScreenTime.parseTimeToMinutes(start), ScreenTime.parseTimeToMinutes(end))

    fun isSchoolTimeNow(nowMinutes: Int, start: String, end: String): Boolean =
        isInWindow(nowMinutes, ScreenTime.parseTimeToMinutes(start), ScreenTime.parseTimeToMinutes(end))

    /** During school mode only learning and essential apps may open. */
    fun mayOpenDuringSchool(packageName: String, allowedPackages: Set<String>): Boolean =
        packageName in allowedPackages

    /** During study mode only the apps chosen in the real app picker may open. */
    fun mayOpenDuringStudy(packageName: String, studyPackages: Set<String>): Boolean =
        packageName in studyPackages

    /** Per-app limit: true when this app has reached its own daily limit. */
    fun isAppAtLimit(limitMinutes: Int?, usedMinutes: Int): Boolean =
        limitMinutes != null && usedMinutes >= limitMinutes

    /** Effective restriction right now: bedtime, school, study, or daily limit. */
    fun restrictionNow(
        nowMinutes: Int,
        bedtimeEnabled: Boolean, bedtimeStart: String, bedtimeEnd: String,
        schoolEnabled: Boolean, schoolStart: String, schoolEnd: String,
        studyEnabled: Boolean,
        dailyAtLimit: Boolean
    ): String? = when {
        dailyAtLimit -> "DAILY_LIMIT"
        bedtimeEnabled && isBedtimeNow(nowMinutes, bedtimeStart, bedtimeEnd) -> "BEDTIME"
        schoolEnabled && isSchoolTimeNow(nowMinutes, schoolStart, schoolEnd) -> "SCHOOL"
        studyEnabled -> "STUDY"
        else -> null
    }
}
