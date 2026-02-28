package com.ewelink.geofence.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.ewelink.geofence.EwelinkGeofenceApp
import com.ewelink.geofence.MainActivity
import com.ewelink.geofence.data.api.EwelinkApiClient
import com.ewelink.geofence.data.local.AppDatabase
import com.ewelink.geofence.data.models.DeviceAction
import com.ewelink.geofence.utils.PreferencesManager
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives geofence enter / exit events from the Google Geofencing API
 * and controls the corresponding eWeLink device.
 */
class GeofenceTransitionsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "GeofenceReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return

        if (event.hasError()) {
            Log.e(TAG, "Geofencing error: ${event.errorCode}")
            return
        }

        val transitionType = event.geofenceTransition
        val triggeringIds  = event.triggeringGeofences?.map { it.requestId } ?: return

        Log.d(TAG, "Transition $transitionType for geofences: $triggeringIds")

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleTransitions(context, transitionType, triggeringIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleTransitions(
        context: Context,
        transitionType: Int,
        geofenceIds: List<String>
    ) {
        val prefs  = PreferencesManager(context)
        val token  = prefs.accessToken ?: return
        val api    = EwelinkApiClient(prefs.apiRegion)
        val dao    = AppDatabase.getInstance(context).geofenceRuleDao()

        for (geofenceId in geofenceIds) {
            val ruleId = geofenceId.removePrefix("rule_").toIntOrNull() ?: continue
            val rule   = dao.getRuleById(ruleId) ?: continue
            if (!rule.isActive) continue

            val action = when (transitionType) {
                Geofence.GEOFENCE_TRANSITION_ENTER -> rule.onEnter
                Geofence.GEOFENCE_TRANSITION_EXIT  -> rule.onExit
                else                               -> DeviceAction.NONE
            }

            if (action == DeviceAction.NONE) continue

            val on = action == DeviceAction.ON
            val result = api.setSwitch(token, rule.deviceId, on)

            val transitionLabel = if (transitionType == Geofence.GEOFENCE_TRANSITION_ENTER)
                "Entrée" else "Sortie"
            val actionLabel = if (on) "allumée" else "éteinte"

            if (result.isSuccessful && result.body()?.error == 0) {
                Log.d(TAG, "$transitionLabel zone '${rule.name}' → ${rule.deviceName} $actionLabel")
                sendEventNotification(context, rule.name, rule.deviceName, transitionLabel, actionLabel)
            } else {
                Log.e(TAG, "Failed to control device ${rule.deviceId}: ${result.body()?.msg}")
            }
        }
    }

    private fun sendEventNotification(
        context: Context,
        zoneName: String,
        deviceName: String,
        transition: String,
        action: String
    ) {
        val tapIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, EwelinkGeofenceApp.CHANNEL_ID_EVENTS)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("$transition : $zoneName")
            .setContentText("$deviceName $action automatiquement")
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(System.currentTimeMillis().toInt(), notification)
    }
}
