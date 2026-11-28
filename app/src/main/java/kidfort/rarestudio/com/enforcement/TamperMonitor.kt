package kidfort.rarestudio.com.enforcement

import android.content.Context
import android.provider.Settings

/**
 * Tamper detection (PRD FR-04): Device Admin disabled, a protection
 * permission revoked, repeated force-stop, or device clock changed.
 * SCAFFOLD in Milestone 1: the clock-change check is implemented as a
 * pure comparison; the alert queueing to Room and delivery to the parent
 * are Milestone 2 work and must not be claimed as done yet.
 */
object TamperMonitor {
    /** True when the clock moved backwards by more than 5 minutes. */
    fun clockMovedBackwards(previousMillis: Long, nowMillis: Long): Boolean =
        nowMillis < previousMillis - 5 * 60 * 1000L

    fun isUsageAccessGranted(context: Context): Boolean {
        return try {
            val manager = context.getSystemService(Context.USAGE_STATS_SERVICE)
                as android.app.usage.UsageStatsManager
            val now = System.currentTimeMillis()
            manager.queryUsageStats(
                android.app.usage.UsageStatsManager.INTERVAL_DAILY, now - 1000L, now
            ) != null
        } catch (e: Exception) { false }
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE)
                as android.app.admin.DevicePolicyManager
            dpm.isAdminActive(
                android.content.ComponentName(context, KidFortDeviceAdminReceiver::class.java)
            )
        } catch (e: Exception) { false }
    }
}
