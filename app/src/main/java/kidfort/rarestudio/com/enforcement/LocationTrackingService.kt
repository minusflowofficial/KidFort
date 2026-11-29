package kidfort.rarestudio.com.enforcement

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import kidfort.rarestudio.com.data.local.KidFortDatabase
import kidfort.rarestudio.com.data.local.LocationPoint
import kidfort.rarestudio.com.util.GeofenceLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kidfort.rarestudio.com.R

/**
 * Live location service (Milestone 2, PRD FR-29 to FR-31).
 *
 * Foreground location only: the service runs in the foreground with
 * a visible notification, requests GPS and network updates every
 * 60 seconds or 10 metres, stores every point in Room (so the
 * Location screen trail is real), and checks safe zones on every
 * point, posting an enter/leave alert plus a notification on a
 * transition. The last known location is also read at once on
 * start, so the screen is not empty before the first fix.
 *
 * Honest limits: this reports location on this phone only.
 * Cross-device live location still needs the backend, which does
 * not exist yet, so a parent on another phone cannot see these
 * points. Background location is not requested: it needs its own
 * Play declaration and is out of scope here.
 */
class LocationTrackingService : Service() {
    private var locationManager: LocationManager? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val insideZones = mutableMapOf<String, Boolean>()

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, getString(R.string.kidfort_location), NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.kidfort_location_is_on))
                .setContentText(getString(R.string.location_is_being_recorded_for_safe_zones_and))
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(getString(R.string.kidfort_location_is_on))
                .setContentText(getString(R.string.location_is_being_recorded_for_safe_zones_and))
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .build()
        }
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasLocationPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager = manager
        try {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?.let { handleLocation(it) }
                ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?.let { handleLocation(it) }
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, UPDATE_INTERVAL_MILLIS, UPDATE_MIN_DISTANCE_METERS,
                listener, Looper.getMainLooper()
            )
            manager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER, UPDATE_INTERVAL_MILLIS, UPDATE_MIN_DISTANCE_METERS,
                listener, Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            stopSelf()
            return START_NOT_STICKY
        } catch (e: IllegalArgumentException) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    private fun handleLocation(location: Location) {
        scope.launch {
            try {
                val db = KidFortDatabase.get(applicationContext)
                val child = db.childDao().observeChildren().first().firstOrNull() ?: return@launch
                db.locationDao().insert(
                    LocationPoint(
                        id = UUID.randomUUID().toString(), childId = child.id,
                        date = LocalDate.now().toString(),
                        latitude = location.latitude, longitude = location.longitude,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
                checkGeofences(db, child.id, location.latitude, location.longitude)
            } catch (e: Exception) { /* One bad point must not stop tracking. */ }
        }
    }

    private suspend fun checkGeofences(db: KidFortDatabase, childId: String, latitude: Double, longitude: Double) {
        val zones = try {
            db.zoneDao().observeZones(childId).first()
        } catch (e: Exception) { emptyList() }
        zones.forEach { zone ->
            val inside = GeofenceLogic.isInside(
                latitude, longitude, zone.latitude, zone.longitude, zone.radiusMeters
            )
            val event = GeofenceLogic.zoneEvent(insideZones[zone.id] ?: false, inside)
            insideZones[zone.id] = inside
            if (event == GeofenceLogic.ZoneEvent.NONE) return@forEach
            val entered = event == GeofenceLogic.ZoneEvent.ENTERED
            AlertNotifier.postAlert(
                applicationContext, childId, "GEOFENCE",
                if (entered) getString(R.string.entered_0, zone.name) else getString(R.string.left_0, zone.name),
                if (entered) getString(R.string.entered_safe_zone_0, zone.name) else getString(R.string.left_safe_zone_0, zone.name)
            )
        }
    }

    override fun onDestroy() {
        try { locationManager?.removeUpdates(listener) } catch (e: Exception) { /* Ignore. */ }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "kidfort_location"
        const val NOTIFICATION_ID = 3002
        const val UPDATE_INTERVAL_MILLIS = 60_000L
        const val UPDATE_MIN_DISTANCE_METERS = 10f

        fun start(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LocationTrackingService::class.java))
        }
    }
}
