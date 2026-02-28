package com.ewelink.geofence.data.api

import com.ewelink.geofence.data.models.DeviceControlRequest
import com.ewelink.geofence.data.models.DeviceControlResponse
import com.ewelink.geofence.data.models.DeviceListResponse
import com.ewelink.geofence.data.models.LoginRequest
import com.ewelink.geofence.data.models.LoginResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface EwelinkApiService {

    @POST("v2/user/login")
    suspend fun login(
        @Header("Authorization")  authorization: String,
        @Header("X-CK-Appid")     appId: String,
        @Header("X-CK-Nonce")     nonce: String,
        @Header("X-CK-Ts")        timestamp: String,
        @Header("Content-Type")   contentType: String = "application/json",
        @Body                     body: LoginRequest
    ): Response<LoginResponse>

    @GET("v2/device/thing")
    suspend fun getDevices(
        @Header("Authorization")  authorization: String,
        @Header("X-CK-Appid")     appId: String,
        @Header("X-CK-Nonce")     nonce: String,
        @Header("X-CK-Ts")        timestamp: String,
        @Query("num")             num: Int = 0
    ): Response<DeviceListResponse>

    @POST("v2/device/thing/status")
    suspend fun controlDevice(
        @Header("Authorization")  authorization: String,
        @Header("X-CK-Appid")     appId: String,
        @Header("X-CK-Nonce")     nonce: String,
        @Header("X-CK-Ts")        timestamp: String,
        @Header("Content-Type")   contentType: String = "application/json",
        @Body                     body: DeviceControlRequest
    ): Response<DeviceControlResponse>
}
