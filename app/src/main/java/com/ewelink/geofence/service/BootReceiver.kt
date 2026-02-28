package com.ewelink.geofence.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ewelink.geofence.utils.PreferencesManager

/**
 * Restarts the geofence monitor service after a device reboot
 * (if the user had it enabled before the reboot).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val prefs = PreferencesManager(context)
        if (prefs.serviceEnabled && prefs.isLoggedIn()) {
            GeofenceMonitorService.start(context)
        }
    }
}
