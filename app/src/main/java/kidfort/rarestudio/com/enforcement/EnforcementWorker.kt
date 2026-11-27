package kidfort.rarestudio.com.enforcement

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.util.ScreenTime
import java.time.LocalDate

/**
 * Periodic enforcement worker.
 * SCAFFOLD in Milestone 1: it reads stored rules and usage from Room and
 * computes whether the daily limit or bedtime is reached. It does NOT yet
 * force-stop apps or show the block screen on its own; that wiring must be
 * verified on a real device (Vivo Y36, Android 13) before it is claimed
 * as done. See docs/BUILD.md for the honest status of each feature.
 */
class EnforcementWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = KidFortDatabase.get(applicationContext)
            val today = LocalDate.now().toString()
            // Read rules and usage; enforcement action is added in Milestone 2
            // after on-device verification. For now, compute and log only.
            val usage = db.usageDao().recentUsage("")
            val total = usage.filter { it.date == today }.sumOf { it.minutesUsed }
            val atLimit = ScreenTime.isAtLimit(120, total)
            // Placeholder for the real action: if atLimit, the block screen
            // and UsageStats foreground check take over in the service layer.
            @Suppress("UNUSED_VARIABLE") val limitReached = atLimit
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
