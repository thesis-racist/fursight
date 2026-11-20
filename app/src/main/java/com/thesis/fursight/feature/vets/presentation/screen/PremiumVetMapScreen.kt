package com.thesis.fursight.feature.vets.presentation.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.net.toUri
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.thesis.fursight.feature.vets.presentation.components.PremiumVetMapContent
import com.thesis.fursight.feature.vets.presentation.location.hasVetLocationPermission
import com.thesis.fursight.feature.vets.presentation.location.isVetDeviceLocationEnabled
import com.thesis.fursight.feature.vets.presentation.location.locateForVetSearch
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetClinicViewModel
import java.util.Locale
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import androidx.compose.runtime.rememberCoroutineScope

@SuppressLint("MissingPermission")
@Composable
internal fun PremiumVetMapScreen(
    viewModel: VetClinicViewModel = koinViewModel(),
    initialRadiusMeters: Int = 5_000,
    allowExternalDirections: Boolean = true
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var hasPermission by remember {
        mutableStateOf(context.hasVetLocationPermission())
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasPermission = context.hasVetLocationPermission() }
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var locationRequest by remember { mutableIntStateOf(0) }
    var radiusMeters by remember(initialRadiusMeters) { mutableIntStateOf(initialRadiusMeters) }
    var selectedClinicId by remember { mutableStateOf<String?>(null) }
    val fallback = remember { LatLng(12.8797, 121.7740) }
    val scope = rememberCoroutineScope()
    val camera = remember {
        CameraPositionState(CameraPosition.fromLatLngZoom(fallback, 5.8f))
    }
    val clinics = remember(state.clinics) {
        state.clinics.map { clinic ->
            VetClinicUi(
                id = clinic.placeId,
                name = clinic.name,
                address = clinic.address,
                distanceLabel = if (clinic.distanceMeters < 1_000)
                    "${clinic.distanceMeters} m" else
                    String.format(Locale.getDefault(), "%.1f km", clinic.distanceMeters / 1_000.0),
                position = LatLng(clinic.latitude, clinic.longitude)
            )
        }
    }

    // The phone's own Location switch (quick settings), separate from FurSight's permission.
    var deviceLocationOn by remember { mutableStateOf(context.isVetDeviceLocationEnabled()) }
    // Permission or the Location switch may change in the phone's settings while the owner is
    // away; pick up the change on return so allowing it works without reopening the screen.
    LifecycleResumeEffect(Unit) {
        val permissionNow = context.hasVetLocationPermission()
        val locationOnNow = context.isVetDeviceLocationEnabled()
        if (permissionNow != hasPermission) hasPermission = permissionNow
        if (locationOnNow != deviceLocationOn) deviceLocationOn = locationOnNow
        onPauseOrDispose { }
    }

    DisposableEffect(viewModel) { onDispose { viewModel.clear() } }
    LaunchedEffect(hasPermission, deviceLocationOn, locationRequest) {
        if (!hasPermission || !deviceLocationOn) {
            userLocation = null
            isLocating = false
            viewModel.clear()
            return@LaunchedEffect
        }
        isLocating = true
        val found = context.locateForVetSearch()
        userLocation = found?.let { LatLng(it.latitude, it.longitude) }
        isLocating = false
    }
    LaunchedEffect(userLocation, radiusMeters) {
        userLocation?.let { viewModel.search(it.latitude, it.longitude, radiusMeters) }
    }
    LaunchedEffect(userLocation) {
        userLocation?.let {
            camera.animate(CameraUpdateFactory.newLatLngZoom(it, 13.5f), durationMs = 340)
        }
    }

    fun requestLocation() {
        permissionLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }

    PremiumVetMapContent(
        nearbyClinics = clinics,
        userLocation = userLocation ?: fallback,
        selectedClinicId = selectedClinicId,
        cameraPositionState = camera,
        hasLocationPermission = hasPermission,
        isLoading = isLocating || state.isLoading,
        errorMessage = when {
            hasPermission && !deviceLocationOn ->
                "Location is turned off on this phone. Turn it on in quick settings, then come back."
            hasPermission && !isLocating && userLocation == null ->
                "We couldn't find your location yet. Move near a window or try again."
            else -> state.errorMessage
        },
        radiusMeters = radiusMeters,
        onRadiusChange = { radiusMeters = it },
        onClinicSelected = { clinic ->
            selectedClinicId = clinic.id
            scope.launch {
                camera.animate(CameraUpdateFactory.newLatLngZoom(clinic.position, 15f), durationMs = 340)
            }
        },
        onDirections = if (allowExternalDirections) { clinic ->
            val uri = "https://www.google.com/maps/dir/?api=1".toUri()
                .buildUpon()
                .appendQueryParameter("destination", "${clinic.position.latitude},${clinic.position.longitude}")
                .build()
            runCatching {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps"))
                } catch (_: ActivityNotFoundException) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            }
                .onFailure {
                    Toast.makeText(context, "Could not open directions.", Toast.LENGTH_SHORT).show()
                }
        } else null,
        onRecenter = {
            selectedClinicId = null
            val location = userLocation
            if (!hasPermission) requestLocation()
            else if (location == null) locationRequest++
            else scope.launch {
                camera.animate(CameraUpdateFactory.newLatLngZoom(location, 13.5f), durationMs = 340)
            }
        },
        onRequestPermission = ::requestLocation,
        onRetry = {
            val location = userLocation
            if (location == null) locationRequest++
            else viewModel.search(location.latitude, location.longitude, radiusMeters)
        }
    )
}
