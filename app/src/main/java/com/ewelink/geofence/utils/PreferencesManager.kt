package com.ewelink.geofence.utils

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("ewelink_geofence_prefs", Context.MODE_PRIVATE)

    var accessToken: String?
        get()      = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_ACCESS_TOKEN, value).apply()

    var refreshToken: String?
        get()      = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply()

    var userEmail: String?
        get()      = prefs.getString(KEY_USER_EMAIL, null)
        set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    /** "eu" | "us" | "as" */
    var apiRegion: String
        get()      = prefs.getString(KEY_REGION, "eu") ?: "eu"
        set(value) = prefs.edit().putString(KEY_REGION, value).apply()

    var serviceEnabled: Boolean
        get()      = prefs.getBoolean(KEY_SERVICE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_ENABLED, value).apply()

    fun isLoggedIn(): Boolean = !accessToken.isNullOrBlank()

    fun clearAuth() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_EMAIL)
            .apply()
    }

    companion object {
        private const val KEY_ACCESS_TOKEN   = "access_token"
        private const val KEY_REFRESH_TOKEN  = "refresh_token"
        private const val KEY_USER_EMAIL     = "user_email"
        private const val KEY_REGION         = "api_region"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
    }
}
