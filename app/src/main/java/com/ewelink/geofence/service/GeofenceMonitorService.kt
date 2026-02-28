package com.ewelink.geofence.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.ewelink.geofence.EwelinkGeofenceApp
import com.ewelink.geofence.MainActivity
import com.ewelink.geofence.data.local.AppDatabase
import com.ewelink.geofence.data.models.GeofenceRule
import com.ewelink.geofence.utils.PreferencesManager
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Foreground service that registers all active geofence rules
 * with Google's Geofencing API.
 *
 * The service keeps a persistent notification so Android does not
 * kill the location listener on Samsung's aggressive battery manager.
 */
class GeofenceMonitorService : Service() {

    companion object {
        private const val TAG            = "GeofenceMonitorService"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            context.startForegroundService(
                Intent(context, GeofenceMonitorService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GeofenceMonitorService::class.java))
        }
    }

    private val serviceJob = Job()
    private val scope       = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        registerGeofences()
        return START_STICKY
    }

    override fun onDestroy() {
        serviceJob.cancel()
        removeGeofences()
        super.onDestroy()
    }

    // ─── Geofence management ─────────────────────────────────────────────────

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(this, GeofenceTransitionsReceiver::class.java)
        return PendingIntent.getBroadcast(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    private fun registerGeofences() {
        scope.launch {
            val rules = AppDatabase.getInstance(applicationContext)
                .geofenceRuleDao()
                .getActiveRules()

            if (rules.isEmpty()) {
                Log.d(TAG, "No active rules — nothing to register")
                return@launch
            }

            val geofences = rules.map { rule -> buildGeofence(rule) }
            val request   = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(geofences)
                .build()

            LocationServices.getGeofencingClient(applicationContext)
                .addGeofences(request, geofencePendingIntent())
                .addOnSuccessListener {
                    Log.d(TAG, "Registered ${geofences.size} geofence(s)")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to register geofences: ${e.localizedMessage}")
                }
        }
    }

    private fun removeGeofences() {
        LocationServices.getGeofencingClient(applicationContext)
            .removeGeofences(geofencePendingIntent())
            .addOnSuccessListener  { Log.d(TAG, "Geofences removed") }
            .addOnFailureListener  { Log.e(TAG, "Failed to remove geofences: ${it.localizedMessage}") }
    }

    private fun buildGeofence(rule: GeofenceRule): Geofence =
        Geofence.Builder()
            .setRequestId("rule_${rule.id}")
            .setCircularRegion(rule.latitude, rule.longitude, rule.radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(
                Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT
            )
            .setLoiteringDelay(30_000)          // 30 s before DWELL triggers
            .build()

    // ─── Notification ─────────────────────────────────────────────────────────

    private fun buildNotification() =
        NotificationCompat.Builder(this, EwelinkGeofenceApp.CHANNEL_ID_GEOFENCE)
            .setContentTitle("eWeLink Géofence actif")
            .setContentText("Surveillance des zones en cours…")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()
}
