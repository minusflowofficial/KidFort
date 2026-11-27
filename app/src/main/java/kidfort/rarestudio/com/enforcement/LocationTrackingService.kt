package kidfort.rarestudio.com.enforcement

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Location tracking service skeleton (PRD FR-29 to FR-31).
 * Foreground location only in v1. Background location needs its own
 * Play declaration and demo video and must not be added silently.
 * SKELETON in Milestone 1: the service and safe-zone UI exist, but live
 * background refresh is not yet implemented. The Location screen states
 * this honestly and shows the last known location only when available.
 */
class LocationTrackingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Milestone 2: request location updates, check geofences with
        // GeofenceLogic, and post enter and leave alerts to Room.
        return START_STICKY
    }
}
