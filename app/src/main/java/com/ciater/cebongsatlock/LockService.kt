package com.ciater.cebongsatlock

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.*
import android.os.*

data class Sat(val system: Int, val id: Int, val cn0: Float, val used: Boolean)

class LockService : Service(), LocationListener {
    companion object {
        var running = false
        var location: Location? = null
        var sats = listOf<Sat>()
        fun fresh() = location?.takeIf {
            SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < 5_000_000_000L
        }
    }

    private lateinit var gps: LocationManager
    private var wake: PowerManager.WakeLock? = null

    private val callback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(s: GnssStatus) {
            sats = List(s.satelliteCount) {
                Sat(s.getConstellationType(it), s.getSvid(it), s.getCn0DbHz(it), s.usedInFix(it))
            }
            getSystemService(NotificationManager::class.java).notify(1, notice())
        }
    }

    private fun notice(): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val acc = fresh()?.let { "±%.1f m".format(it.accuracy) } ?: "mencari fix"
        return Notification.Builder(this, "lock")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Cebong GPS Lock: $acc")
            .setContentText("Dipakai ${sats.count { it.used }} dari ${sats.size} sinyal")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).build()
    }

    @Suppress("MissingPermission")
    override fun onCreate() {
        super.onCreate()
        gps = getSystemService(LocationManager::class.java)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("lock", "GPS Lock", NotificationManager.IMPORTANCE_LOW))
        try {
            startForeground(1, notice(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
            gps.registerGnssStatusCallback(mainExecutor, callback)
            wake = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "cebong:gps").apply { acquire() }
            running = true
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int) = START_NOT_STICKY
    override fun onLocationChanged(l: Location) { location = l }
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) { location = null; sats = emptyList() }
    override fun onBind(i: Intent?): IBinder? = null

    override fun onDestroy() {
        gps.removeUpdates(this)
        gps.unregisterGnssStatusCallback(callback)
        wake?.let { if (it.isHeld) it.release() }
        running = false
        location = null
        sats = emptyList()
        super.onDestroy()
    }
}
