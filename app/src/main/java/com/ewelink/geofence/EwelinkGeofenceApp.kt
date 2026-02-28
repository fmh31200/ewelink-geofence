package com.ewelink.geofence

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.preference.PreferenceManager
import org.osmdroid.config.Configuration

class EwelinkGeofenceApp : Application() {

    companion object {
        const val CHANNEL_ID_GEOFENCE = "geofence_service"
        const val CHANNEL_ID_EVENTS   = "geofence_events"
    }

    override fun onCreate() {
        super.onCreate()

        // Configure OSMDroid (no API key required)
        Configuration.getInstance().apply {
            userAgentValue = packageName
            load(this@EwelinkGeofenceApp, PreferenceManager.getDefaultSharedPreferences(this@EwelinkGeofenceApp))
        }

        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID_GEOFENCE,
                    "Service de géofencing",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Service de surveillance de position" }
            )

            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID_EVENTS,
                    "Événements géofence",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Notifications d'entrée/sortie de zone" }
            )
        }
    }
}
