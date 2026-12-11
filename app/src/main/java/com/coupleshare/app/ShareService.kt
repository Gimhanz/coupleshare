package com.coupleshare.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.google.firebase.database.FirebaseDatabase

/**
 * Foreground service that shares location while sharing is ON.
 * It ALWAYS shows a visible, ongoing notification so the person
 * whose phone it runs on can see it is active and tap to stop it.
 */
class ShareService : Service() {

    private lateinit var fused: FusedLocationProviderClient
    private var callback: LocationCallback? = null

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
        startForeground(NOTIF_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startLocationUpdates()
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val channelId = "coupleshare_sharing"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId, "Sharing active", NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(ch)
        }
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Sharing with your partner is ON")
            .setContentText("Location / selected notifications are being shared. Tap to manage or stop.")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun startLocationUpdates() {
        if (callback != null) return
        val req = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 5_000L
        ).setMinUpdateIntervalMillis(3_000L).build()

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (!Prefs.shareLocation(this@ShareService)) return
                val loc = result.lastLocation ?: return
                pushLocation(loc)
            }
        }
        try {
            fused.requestLocationUpdates(req, callback!!, Looper.getMainLooper())
        } catch (e: SecurityException) {
            // Location permission not granted yet.
        }
    }

    private fun pushLocation(loc: Location) {
        val pair = Prefs.getPairCode(this) ?: return
        val dev = Prefs.deviceId(this)
        FirebaseDatabase.getInstance()
            .getReference("pairs").child(pair).child(dev).child("location")
            .setValue(
                mapOf(
                    "lat" to loc.latitude,
                    "lng" to loc.longitude,
                    "time" to System.currentTimeMillis()
                )
            )
    }

    override fun onDestroy() {
        callback?.let { fused.removeLocationUpdates(it) }
        callback = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIF_ID = 1001
        fun start(c: Context) {
            val i = Intent(c, ShareService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                c.startForegroundService(i) else c.startService(i)
        }
        fun stop(c: Context) {
            c.stopService(Intent(c, ShareService::class.java))
        }
    }
}
