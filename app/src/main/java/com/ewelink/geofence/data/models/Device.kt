package com.ewelink.geofence.data.models

/**
 * UI representation of an eWeLink device (plug / switch).
 */
data class Device(
    val deviceId: String,
    val name: String,
    val isOnline: Boolean,
    /** "on" | "off" | null for multi-channel devices */
    val switchState: String?
) {
    val isOn: Boolean get() = switchState == "on"

    companion object {
        fun fromThingItem(item: ThingItem): Device? {
            if (item.itemType != 1) return null   // itemType 1 = regular device
            val data = item.itemData
            return Device(
                deviceId    = data.deviceId,
                name        = data.name,
                isOnline    = data.online,
                switchState = data.params?.switch
            )
        }
    }
}
