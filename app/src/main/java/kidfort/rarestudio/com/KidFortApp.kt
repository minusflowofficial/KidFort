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
    }
}
