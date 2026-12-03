package com.he.egress.core

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.random.Random

class MockLocationService : Service() {

    companion object {
        const val ACTION_START = "com.he.egress.LOC.START"
        const val ACTION_STOP  = "com.he.egress.LOC.STOP"
        const val EXTRA_LAT    = "lat"
        const val EXTRA_LON    = "lon"
        const val EXTRA_LABEL  = "label"
        private const val CHANNEL_ID = "egress.location"
        private const val NOTIF_ID = 0xE901
        private const val TICK_MS = 1000L
        private const val GPS_PROV     = LocationManager.GPS_PROVIDER
        private const val NET_PROV     = LocationManager.NETWORK_PROVIDER
        private const val PASSIVE_PROV = LocationManager.PASSIVE_PROVIDER
    }

    private lateinit var lm: LocationManager
    private var job: Job? = null
    private var targetLat = 0.0
    private var targetLon = 0.0
    private var currentLat = 0.0
    private var currentLon = 0.0
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                targetLat = intent.getDoubleExtra(EXTRA_LAT, 0.0)
                targetLon = intent.getDoubleExtra(EXTRA_LON, 0.0)
                currentLat = targetLat
                currentLon = targetLon
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "spoofed"
                startForeground(NOTIF_ID, buildNotification(label))
                if (setupProviders()) startTicking() else stopSelf()
            }
            ACTION_STOP -> {
                stopTicking()
                teardownProviders()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopTicking()
        teardownProviders()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun setupProviders(): Boolean {
        return try {
            register(GPS_PROV, fine = true)
            register(NET_PROV, fine = false)
            runCatching { register(PASSIVE_PROV, fine = true) }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun register(provider: String, fine: Boolean) {
        runCatching { lm.removeTestProvider(provider) }
        if (Build.VERSION.SDK_INT >= 31) {
            val props = ProviderProperties.Builder()
                .setHasAltitudeSupport(true)
                .setHasSpeedSupport(true)
                .setHasBearingSupport(true)
                .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                .setAccuracy(if (fine) ProviderProperties.ACCURACY_FINE else ProviderProperties.ACCURACY_COARSE)
                .build()
            lm.addTestProvider(provider, props)
        } else {
            @Suppress("DEPRECATION")
            lm.addTestProvider(
                provider,
                false, false, false, false,
                true, true, true,
                Criteria.POWER_LOW,
                if (fine) Criteria.ACCURACY_FINE else Criteria.ACCURACY_COARSE
            )
        }
        lm.setTestProviderEnabled(provider, true)
    }

    private fun teardownProviders() {
        for (p in listOf(GPS_PROV, NET_PROV, PASSIVE_PROV)) {
            runCatching { lm.setTestProviderEnabled(p, false) }
            runCatching { lm.removeTestProvider(p) }
        }
    }

    private fun startTicking() {
        job?.cancel()
        job = scope.launch {
            while (true) {
                drift()
                push(GPS_PROV, fine = true)
                push(NET_PROV, fine = false)
                runCatching { push(PASSIVE_PROV, fine = true) }
                delay(TICK_MS)
            }
        }
    }

    private fun stopTicking() {
        job?.cancel()
        job = null
    }

    private fun drift() {
        val stepM = 0.4
        val cosLat = cos(Math.toRadians(targetLat)).coerceAtLeast(0.01)
        currentLat += gauss(stepM) / 111_000.0
        currentLon += gauss(stepM) / (111_000.0 * cosLat)
        currentLat += (targetLat - currentLat) * 0.05
        currentLon += (targetLon - currentLon) * 0.05
    }

    private fun gauss(std: Double): Double =
        (Random.nextDouble() * 2.0 - 1.0) * std * 1.7

    private fun push(provider: String, fine: Boolean) {
        val loc = Location(provider).apply {
            latitude = currentLat
            longitude = currentLon
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            accuracy = if (fine) (3.0 + Random.nextDouble() * 4.0).toFloat()
                       else (20.0 + Random.nextDouble() * 40.0).toFloat()
            if (fine) {
                altitude = 20.0 + Random.nextDouble() * 30.0
                speed = 0f
                bearing = 0f
            }
        }
        runCatching { lm.setTestProviderLocation(provider, loc) }
    }

    private fun createChannel() {
        val cm = getSystemService(NotificationManager::class.java)
        if (cm.getNotificationChannel(CHANNEL_ID) == null) {
            cm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Location spoof", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(label: String): Notification {
        val stop = PendingIntent.getService(
            this, 0,
            Intent(this, MockLocationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("egress · location armed")
            .setContentText(label)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "stop",
                    stop
                ).build()
            )
            .build()
    }
}
