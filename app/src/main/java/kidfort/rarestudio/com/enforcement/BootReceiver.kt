package kidfort.rarestudio.com.enforcement

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Restarts protection after reboot (PRD FR-08, FR-12, FR-13, Section 11).
 * A declared permission with no receiver does not meet the requirement,
 * so this receiver exists and is registered in the manifest.
 * UI-ONLY in Milestone 1 for the full enforcement chain: it enqueues the
 * periodic enforcement worker; the worker itself is a skeleton until
 * UsageStats and block-screen wiring are verified on a real device.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val request = PeriodicWorkRequestBuilder<EnforcementWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "kidfort-enforcement",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            // The VPN filter and location service are restarted from the
            // worker / MainActivity once the user has granted consent.
            // They are never started silently without consent.
            // Milestone 2: restart the watch service so app blocking
            // keeps working after a reboot, and location tracking when
            // its permission is already granted.
            try { ForegroundWatchService.start(context) } catch (e: Exception) { /* Watch unavailable. */ }
            try {
                if (PermissionActions.isGranted(context, PermissionKey.LOCATION)) {
                    LocationTrackingService.start(context)
                }
            } catch (e: Exception) { /* Location not granted yet. */ }
        }
    }
}
