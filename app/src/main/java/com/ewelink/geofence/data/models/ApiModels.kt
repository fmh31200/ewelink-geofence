package com.ewelink.geofence.data.models

import com.google.gson.annotations.SerializedName

// ─── Auth ────────────────────────────────────────────────────────────────────

data class LoginRequest(
    val countryCode: String,
    val email: String,
    val password: String,
    val lang: String = "en"
)

data class LoginResponse(
    val error: Int,
    val msg: String,
    val data: LoginData?
)

data class LoginData(
    @SerializedName("at") val accessToken: String,
    @SerializedName("rt") val refreshToken: String,
    val user: UserInfo
)

data class UserInfo(
    val email: String?,
    val phoneNumber: String?,
    val nickName: String?
)

// ─── Device list ─────────────────────────────────────────────────────────────

data class DeviceListResponse(
    val error: Int,
    val msg: String,
    val data: DeviceListData?
)

data class DeviceListData(
    val thingList: List<ThingItem>?,
    val total: Int = 0
)

data class ThingItem(
    val itemType: Int,
    val itemData: ThingItemData
)

data class ThingItemData(
    @SerializedName("deviceid") val deviceId: String,
    val name: String,
    val online: Boolean = false,
    val params: ThingParams?
)

data class ThingParams(
    val switch: String? = null,
    val switches: List<SwitchItem>? = null
)

data class SwitchItem(
    val switch: String,
    val outlet: Int
)

// ─── Device control ───────────────────────────────────────────────────────────

data class DeviceControlRequest(
    val type: Int = 1,
    val id: String,
    val params: Map<String, Any>
)

data class DeviceControlResponse(
    val error: Int,
    val msg: String
)
