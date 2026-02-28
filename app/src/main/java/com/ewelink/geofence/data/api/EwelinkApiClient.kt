package com.ewelink.geofence.data.api

import com.ewelink.geofence.data.models.DeviceControlRequest
import com.ewelink.geofence.data.models.DeviceControlResponse
import com.ewelink.geofence.data.models.DeviceListResponse
import com.ewelink.geofence.data.models.LoginRequest
import com.ewelink.geofence.data.models.LoginResponse
import com.ewelink.geofence.utils.CryptoUtils
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Low-level eWeLink REST API wrapper.
 *
 * Uses the community-documented v2 API:
 *   https://coolkit-technologies.github.io/eWeLink-API/
 *
 * App credentials are the standard community open-source credentials
 * (same as homebridge-ewelink, eWeLink-cube, etc.).
 */
class EwelinkApiClient(region: String = "eu") {

    companion object {
        private const val APP_ID     = "4s1FXKC9FaGfoqXhmXSJneb3qcm1gOak"
        private const val APP_SECRET = "oKvCM06gvwkRbfetd6qWRrbC3rFrbIpV"

        private val REGION_URLS = mapOf(
            "eu" to "https://eu-apia.coolkit.cc/",
            "us" to "https://us-apia.coolkit.cc/",
            "as" to "https://as-apia.coolkit.cc/",
            "cn" to "https://cn-apia.coolkit.cc/"
        )
    }

    private val gson = Gson()

    private val service: EwelinkApiService = buildRetrofit(region)

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private fun buildRetrofit(region: String): EwelinkApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(REGION_URLS[region] ?: REGION_URLS["eu"]!!)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EwelinkApiService::class.java)
    }

    private fun timestamp() = (System.currentTimeMillis() / 1000).toString()
    private fun nonce()     = CryptoUtils.randomNonce()

    /** Sign header for unauthenticated requests (login). */
    private fun signHeader(bodyJson: String): String {
        val sign = CryptoUtils.hmacSha256Base64(bodyJson, APP_SECRET)
        return "Sign $sign"
    }

    /** Bearer header for authenticated requests. */
    private fun bearerHeader(accessToken: String) = "Bearer $accessToken"

    // ─── Public API ──────────────────────────────────────────────────────────

    suspend fun login(
        email: String,
        password: String,
        countryCode: String
    ): Response<LoginResponse> {
        val body = LoginRequest(
            countryCode = countryCode,
            email       = email,
            password    = password
        )
        val bodyJson = gson.toJson(body)
        val ts    = timestamp()
        val nc    = nonce()
        return service.login(
            authorization = signHeader(bodyJson),
            appId         = APP_ID,
            nonce         = nc,
            timestamp     = ts,
            body          = body
        )
    }

    suspend fun getDevices(accessToken: String): Response<DeviceListResponse> {
        val ts = timestamp()
        val nc = nonce()
        return service.getDevices(
            authorization = bearerHeader(accessToken),
            appId         = APP_ID,
            nonce         = nc,
            timestamp     = ts
        )
    }

    suspend fun setSwitch(
        accessToken: String,
        deviceId: String,
        on: Boolean
    ): Response<DeviceControlResponse> {
        val ts   = timestamp()
        val nc   = nonce()
        val body = DeviceControlRequest(
            id     = deviceId,
            params = mapOf("switch" to if (on) "on" else "off")
        )
        return service.controlDevice(
            authorization = bearerHeader(accessToken),
            appId         = APP_ID,
            nonce         = nc,
            timestamp     = ts,
            body          = body
        )
    }
}
