package com.ewelink.geofence.data.repository

import com.ewelink.geofence.data.api.EwelinkApiClient
import com.ewelink.geofence.data.models.Device
import com.ewelink.geofence.utils.PreferencesManager

sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
}

class EwelinkRepository(private val prefs: PreferencesManager) {

    // ─── Authentication ───────────────────────────────────────────────────────

    suspend fun login(
        email: String,
        password: String,
        countryCode: String,
        region: String
    ): Result<String> {
        prefs.apiRegion = region
        return try {
            val response = EwelinkApiClient(region).login(email, password, countryCode)
            val body = response.body()
            when {
                !response.isSuccessful || body == null ->
                    Result.Error("Erreur réseau : ${response.code()}")
                body.error != 0 ->
                    Result.Error(body.msg)
                body.data == null ->
                    Result.Error("Données de connexion manquantes")
                else -> {
                    prefs.accessToken  = body.data.accessToken
                    prefs.refreshToken = body.data.refreshToken
                    prefs.userEmail    = email
                    Result.Success(body.data.user.nickName ?: email)
                }
            }
        } catch (e: Exception) {
            Result.Error("Connexion impossible : ${e.localizedMessage}")
        }
    }

    // ─── Devices ──────────────────────────────────────────────────────────────

    suspend fun fetchDevices(): Result<List<Device>> {
        val token = prefs.accessToken
            ?: return Result.Error("Non authentifié")
        return try {
            val response = EwelinkApiClient(prefs.apiRegion).getDevices(token)
            val body = response.body()
            when {
                !response.isSuccessful || body == null ->
                    Result.Error("Erreur réseau : ${response.code()}")
                body.error != 0 ->
                    Result.Error(body.msg)
                else -> {
                    val devices = body.data?.thingList
                        ?.mapNotNull { Device.fromThingItem(it) }
                        ?: emptyList()
                    Result.Success(devices)
                }
            }
        } catch (e: Exception) {
            Result.Error("Impossible de récupérer les appareils : ${e.localizedMessage}")
        }
    }

    // ─── Control ─────────────────────────────────────────────────────────────

    suspend fun setSwitch(deviceId: String, on: Boolean): Result<Unit> {
        val token = prefs.accessToken
            ?: return Result.Error("Non authentifié")
        return try {
            val response = EwelinkApiClient(prefs.apiRegion).setSwitch(token, deviceId, on)
            val body = response.body()
            when {
                !response.isSuccessful || body == null ->
                    Result.Error("Erreur réseau : ${response.code()}")
                body.error != 0 ->
                    Result.Error(body.msg)
                else -> Result.Success(Unit)
            }
        } catch (e: Exception) {
            Result.Error("Commande échouée : ${e.localizedMessage}")
        }
    }
}
