package kidfort.rarestudio.com

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager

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
    }
}
