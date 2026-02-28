package com.ewelink.geofence.ui.viewmodels

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ewelink.geofence.data.local.AppDatabase
import com.ewelink.geofence.data.models.Device
import com.ewelink.geofence.data.models.DeviceAction
import com.ewelink.geofence.data.models.GeofenceRule
import com.ewelink.geofence.data.repository.EwelinkRepository
import com.ewelink.geofence.data.repository.GeofenceRepository
import com.ewelink.geofence.data.repository.Result
import com.ewelink.geofence.service.GeofenceMonitorService
import com.ewelink.geofence.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean    = false,
    val error: String?        = null,
    val isLoggedIn: Boolean   = false
)

data class HomeUiState(
    val serviceEnabled: Boolean       = false,
    val devices: List<Device>         = emptyList(),
    val isLoadingDevices: Boolean     = false,
    val deviceError: String?          = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext
    val prefs   = PreferencesManager(context)
    private val ewelinkRepo  = EwelinkRepository(prefs)
    private val geofenceRepo = GeofenceRepository(
        AppDatabase.getInstance(context).geofenceRuleDao()
    )

    // ─── Auth state ──────────────────────────────────────────────────────────

    private val _loginState = MutableStateFlow(LoginUiState(isLoggedIn = prefs.isLoggedIn()))
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    // ─── Home / service state ────────────────────────────────────────────────

    private val _homeState = MutableStateFlow(HomeUiState(serviceEnabled = prefs.serviceEnabled))
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    // ─── Geofence rules (from DB) ─────────────────────────────────────────────

    val rules: StateFlow<List<GeofenceRule>> = geofenceRepo.allRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ─── Login ────────────────────────────────────────────────────────────────

    fun login(email: String, password: String, countryCode: String, region: String) {
        viewModelScope.launch {
            _loginState.value = LoginUiState(isLoading = true)
            when (val result = ewelinkRepo.login(email, password, countryCode, region)) {
                is Result.Success -> _loginState.value = LoginUiState(isLoggedIn = true)
                is Result.Error   -> _loginState.value = LoginUiState(error = result.message)
            }
        }
    }

    fun logout() {
        stopService()
        prefs.clearAuth()
        _loginState.value = LoginUiState(isLoggedIn = false)
        _homeState.value  = HomeUiState()
    }

    // ─── Devices ─────────────────────────────────────────────────────────────

    fun fetchDevices() {
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(isLoadingDevices = true, deviceError = null)
            when (val result = ewelinkRepo.fetchDevices()) {
                is Result.Success -> _homeState.value = _homeState.value.copy(
                    devices = result.data, isLoadingDevices = false
                )
                is Result.Error   -> _homeState.value = _homeState.value.copy(
                    deviceError = result.message, isLoadingDevices = false
                )
            }
        }
    }

    // ─── Service ─────────────────────────────────────────────────────────────

    fun toggleService() {
        val enabled = !_homeState.value.serviceEnabled
        prefs.serviceEnabled = enabled
        _homeState.value = _homeState.value.copy(serviceEnabled = enabled)
        if (enabled) GeofenceMonitorService.start(context)
        else         GeofenceMonitorService.stop(context)
    }

    private fun stopService() {
        prefs.serviceEnabled = false
        GeofenceMonitorService.stop(context)
        _homeState.value = _homeState.value.copy(serviceEnabled = false)
    }

    // ─── Rules CRUD ───────────────────────────────────────────────────────────

    fun addRule(
        name: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Float,
        device: Device,
        onEnter: DeviceAction,
        onExit: DeviceAction
    ) {
        viewModelScope.launch {
            val rule = GeofenceRule(
                name         = name,
                latitude     = latitude,
                longitude    = longitude,
                radiusMeters = radiusMeters,
                deviceId     = device.deviceId,
                deviceName   = device.name,
                onEnter      = onEnter,
                onExit       = onExit
            )
            geofenceRepo.addRule(rule)
            // Re-register geofences if service is running
            if (prefs.serviceEnabled) {
                GeofenceMonitorService.stop(context)
                GeofenceMonitorService.start(context)
            }
        }
    }

    fun deleteRule(rule: GeofenceRule) {
        viewModelScope.launch {
            geofenceRepo.deleteRule(rule)
            if (prefs.serviceEnabled) {
                GeofenceMonitorService.stop(context)
                GeofenceMonitorService.start(context)
            }
        }
    }

    fun toggleRuleActive(rule: GeofenceRule) {
        viewModelScope.launch {
            geofenceRepo.setActive(rule.id, !rule.isActive)
            if (prefs.serviceEnabled) {
                GeofenceMonitorService.stop(context)
                GeofenceMonitorService.start(context)
            }
        }
    }
}
