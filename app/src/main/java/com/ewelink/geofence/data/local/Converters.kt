package com.ewelink.geofence.data.local

import androidx.room.TypeConverter
import com.ewelink.geofence.data.models.DeviceAction

class Converters {
    @TypeConverter
    fun fromDeviceAction(value: DeviceAction): String = value.name

    @TypeConverter
    fun toDeviceAction(value: String): DeviceAction = DeviceAction.valueOf(value)
}
