package com.ewelink.geofence.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.ewelink.geofence.data.models.Device
import com.ewelink.geofence.data.models.DeviceAction
import com.ewelink.geofence.ui.viewmodels.MainViewModel
import com.google.android.gms.location.LocationServices
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRuleScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val context   = LocalContext.current
    val homeState by viewModel.homeState.collectAsState()
    val devices   = homeState.devices

    var ruleName        by remember { mutableStateOf("") }
    var latitude        by remember { mutableStateOf("") }
    var longitude       by remember { mutableStateOf("") }
    var radius          by remember { mutableFloatStateOf(200f) }
    var selectedDevice  by remember { mutableStateOf<Device?>(null) }
    var deviceExpanded  by remember { mutableStateOf(false) }
    var onEnter         by remember { mutableStateOf(DeviceAction.ON) }
    var onExit          by remember { mutableStateOf(DeviceAction.OFF) }
    var enterExpanded   by remember { mutableStateOf(false) }
    var exitExpanded    by remember { mutableStateOf(false) }
    var isSaving        by remember { mutableStateOf(false) }
    var locationError   by remember { mutableStateOf<String?>(null) }

    // OSMDroid marker reference
    val mapMarker = remember { mutableStateOf<Marker?>(null) }
    val mapView   = remember { mutableStateOf<org.osmdroid.views.MapView?>(null) }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            LocationServices.getFusedLocationProviderClient(context)
                .lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        latitude  = loc.latitude.toString()
                        longitude = loc.longitude.toString()
                        val gp = GeoPoint(loc.latitude, loc.longitude)
                        mapView.value?.controller?.animateTo(gp)
                        mapMarker.value?.position = gp
                        mapView.value?.invalidate()
                    }
                }
        }
    }

    fun centerMapOnCoords() {
        val lat = latitude.toDoubleOrNull() ?: return
        val lon = longitude.toDoubleOrNull() ?: return
        val gp  = GeoPoint(lat, lon)
        mapView.value?.controller?.animateTo(gp)
        mapMarker.value?.position = gp
        mapView.value?.invalidate()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nouvelle règle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            OutlinedTextField(
                value = ruleName,
                onValueChange = { ruleName = it },
                label = { Text("Nom de la règle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // ── Map ──────────────────────────────────────────────────────────
            Text("Sélectionnez la zone sur la carte :", style = MaterialTheme.typography.bodyMedium)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        org.osmdroid.views.MapView(ctx).also { mv ->
                            mv.setTileSource(TileSourceFactory.MAPNIK)
                            mv.setMultiTouchControls(true)
                            mv.controller.setZoom(14.0)

                            val defaultLat = latitude.toDoubleOrNull() ?: 48.8566
                            val defaultLon = longitude.toDoubleOrNull() ?: 2.3522
                            mv.controller.setCenter(GeoPoint(defaultLat, defaultLon))

                            val marker = Marker(mv).also { m ->
                                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                m.position = GeoPoint(defaultLat, defaultLon)
                                mv.overlays.add(m)
                            }
                            mapMarker.value = marker

                            mv.overlays.add(object : Overlay() {
                                override fun onSingleTapConfirmed(
                                    e: MotionEvent,
                                    mapView: org.osmdroid.views.MapView
                                ): Boolean {
                                    val gp = mapView.projection.fromPixels(
                                        e.x.toInt(), e.y.toInt()
                                    ) as GeoPoint
                                    latitude  = gp.latitude.toString()
                                    longitude = gp.longitude.toString()
                                    marker.position = gp
                                    mapView.invalidate()
                                    return true
                                }
                            })
                            mapView.value = mv
                            mv
                        }
                    },
                    update = {}
                )
            }

            DisposableEffect(Unit) {
                onDispose { mapView.value?.onDetach() }
            }

            // ── Coordinates ──────────────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it; centerMapOnCoords() },
                    label = { Text("Latitude") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it; centerMapOnCoords() },
                    label = { Text("Longitude") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            IconButton(
                onClick = {
                    if (ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        LocationServices.getFusedLocationProviderClient(context)
                            .lastLocation.addOnSuccessListener { loc ->
                                if (loc != null) {
                                    latitude  = loc.latitude.toString()
                                    longitude = loc.longitude.toString()
                                    val gp = GeoPoint(loc.latitude, loc.longitude)
                                    mapView.value?.controller?.animateTo(gp)
                                    mapMarker.value?.position = gp
                                    mapView.value?.invalidate()
                                }
                            }
                    } else {
                        locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                }
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Ma position")
            }

            // ── Radius ───────────────────────────────────────────────────────
            Text("Rayon : ${radius.toInt()} m", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = radius,
                onValueChange = { radius = it },
                valueRange = 50f..2000f,
                modifier = Modifier.fillMaxWidth()
            )

            // ── Device picker ─────────────────────────────────────────────────
            if (devices.isEmpty()) {
                Text("Aucun appareil trouvé. Revenez à l'accueil et rechargez.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            } else {
                ExposedDropdownMenuBox(expanded = deviceExpanded, onExpandedChange = { deviceExpanded = it }) {
                    OutlinedTextField(
                        value = selectedDevice?.name ?: "Choisir un appareil",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Appareil eWeLink") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(deviceExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = deviceExpanded, onDismissRequest = { deviceExpanded = false }) {
                        devices.forEach { device ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(device.name)
                                        Text(
                                            if (device.isOnline) "En ligne" else "Hors ligne",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (device.isOnline)
                                                MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.error
                                        )
                                    }
                                },
                                onClick = { selectedDevice = device; deviceExpanded = false }
                            )
                        }
                    }
                }
            }

            // ── Actions ───────────────────────────────────────────────────────
            ActionPicker(
                label    = "Action à l'entrée de la zone",
                selected = onEnter,
                expanded = enterExpanded,
                onExpandedChange = { enterExpanded = it },
                onSelected = { onEnter = it; enterExpanded = false }
            )

            ActionPicker(
                label    = "Action à la sortie de la zone",
                selected = onExit,
                expanded = exitExpanded,
                onExpandedChange = { exitExpanded = it },
                onSelected = { onExit = it; exitExpanded = false }
            )

            locationError?.let {
                Text(it, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(8.dp))

            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                Button(
                    onClick = {
                        val lat = latitude.toDoubleOrNull()
                        val lon = longitude.toDoubleOrNull()
                        val dev = selectedDevice
                        when {
                            ruleName.isBlank() ->
                                locationError = "Veuillez saisir un nom de règle"
                            lat == null || lon == null ->
                                locationError = "Coordonnées invalides"
                            dev == null ->
                                locationError = "Veuillez choisir un appareil"
                            else -> {
                                isSaving = true
                                locationError = null
                                viewModel.addRule(ruleName, lat, lon, radius, dev, onEnter, onExit)
                                onBack()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enregistrer la règle")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionPicker(
    label: String,
    selected: DeviceAction,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelected: (DeviceAction) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            DeviceAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = { onSelected(action) }
                )
            }
        }
    }
}
