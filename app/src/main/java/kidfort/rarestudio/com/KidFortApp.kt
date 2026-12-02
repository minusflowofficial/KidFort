package kidfort.rarestudio.com

import android.app.Application
import android.net.VpnService
import androidx.work.Configuration
import androidx.work.WorkManager
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.enforcement.ForegroundWatchService
import kidfort.rarestudio.com.enforcement.KidFortVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application entry point.
 * Initialises WorkManager for offline-first enforcement workers.
 * No backend URL and no API key is stored here.
 */
class KidFortApp : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        // WorkManager is initialised on demand by the provider above.
        // Enforcement workers are enqueued from MainActivity / BootReceiver.
        WorkManager.getInstance(this)
        // Milestone 2: the periodic enforcement worker runs every
        // 15 minutes even when the app has not been opened since
        // boot, so limits keep being checked between launches.
        try {
            val request = androidx.work.PeriodicWorkRequestBuilder<
                kidfort.rarestudio.com.enforcement.EnforcementWorker
                >(15, java.util.concurrent.TimeUnit.MINUTES).build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "kidfort-enforcement",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (e: Exception) { /* Worker enqueue failed: BootReceiver retries on the next boot. */ }
        // Round 7 item 43: restart the foreground watch here, not
        // only when MainActivity opens. The old code only enqueued
        // the 15 minute worker at app start, so after the process
        // died enforcement was at best a check every 15 minutes
        // until the parent opened KidFort again. The watch only
        // starts when protection is on; the service itself reads
        // the same flag and enforces nothing when it is off.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (KidFortPreferences(applicationContext).protectionEnabled.first()) {
                    ForegroundWatchService.start(applicationContext)
                }
            } catch (e: Exception) { /* Watch starts from MainActivity on the next launch. */ }
        }
        // Restore a persisted internet pause. The VPN service dies
        // with the app process, but the paused flag survives in
        // DataStore. Without this, reopening the app showed
        // "paused" while the internet worked again. Only restarts
        // when VPN consent was already granted (prepare returns
        // null); consent itself is never granted silently here.
        // Round 17 item 106: the Web Filter is restored the same
        // way. The old code only restored the pause, so a filter
        // that was on silently stayed off after a restart.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = KidFortPreferences(applicationContext)
                if (prefs.internetPaused.first()) {
                    if (VpnService.prepare(applicationContext) == null) {
                        KidFortVpnService.start(applicationContext, paused = true)
                    }
                } else if (prefs.webFilterEnabled.first()) {
                    if (VpnService.prepare(applicationContext) == null) {
                        KidFortVpnService.start(applicationContext, paused = false)
                    }
                }
            } catch (e: Exception) { /* Pause stays off until the parent taps it again. */ }
        }
    }
}
