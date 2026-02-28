package com.ewelink.geofence.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DeviceAction(val label: String) {
    ON("Allumer"),
    OFF("Éteindre"),
    NONE("Ne rien faire")
}

@Entity(tableName = "geofence_rules")
data class GeofenceRule(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    /** Human-readable rule name */
    val name: String,

    /** Centre de la zone géographique */
    val latitude: Double,
    val longitude: Double,

    /** Rayon en mètres */
    val radiusMeters: Float = 200f,

    /** Identifiant eWeLink du dispositif */
    val deviceId: String,
    val deviceName: String,

    /** Action lors de l'entrée dans la zone */
    val onEnter: DeviceAction = DeviceAction.ON,

    /** Action lors de la sortie de la zone */
    val onExit: DeviceAction = DeviceAction.OFF,

    val isActive: Boolean = true
)
