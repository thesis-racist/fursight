package com.thesis.fursight.feature.vets.presentation.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.SystemClock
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
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import com.thesis.fursight.feature.vets.presentation.components.PremiumVetMapContent
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetClinicViewModel
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.compose.koinViewModel
import androidx.compose.runtime.rememberCoroutineScope

@SuppressLint("MissingPermission")
@Composable
internal fun PremiumVetMapScreen(viewModel: VetClinicViewModel = koinViewModel()) {
    val context = LocalContext.current
    val fused = remember(context) { LocationServices.getFusedLocationProviderClient(context) }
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
    var radiusMeters by remember { mutableIntStateOf(5_000) }
    var selectedClinicId by remember { mutableStateOf<String?>(null) }
    val fallback = remember { LatLng(12.8797, 121.7740) }
    val scope = rememberCoroutineScope()
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(fallback, 5.8f)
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

    DisposableEffect(viewModel) { onDispose { viewModel.clear() } }
    LaunchedEffect(hasPermission, locationRequest) {
        if (!hasPermission) {
            userLocation = null
            viewModel.clear()
            return@LaunchedEffect
        }
        isLocating = true
        val found = withTimeoutOrNull(10_000) { fused.awaitVetLocation() }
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
            hasPermission && !isLocating && userLocation == null ->
                "Your location is unavailable. Turn on device location and try again."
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
        onDirections = { clinic ->
            val uri = "https://www.google.com/maps/dir/?api=1".toUri()
                .buildUpon()
                .appendQueryParameter("destination", "${clinic.position.latitude},${clinic.position.longitude}")
                .build()
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                .onFailure {
                    Toast.makeText(context, "Could not open directions.", Toast.LENGTH_SHORT).show()
                }
        },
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

private fun android.content.Context.hasVetLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private suspend fun FusedLocationProviderClient.awaitVetLocation(): Location? {
    val cached = suspendCancellableCoroutine<Location?> { continuation ->
        lastLocation
            .addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
            .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
    }
    if (cached?.isRecent() == true) return cached
    val current = suspendCancellableCoroutine<Location?> { continuation ->
        val cancellation = CancellationTokenSource()
        getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
            .addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
            .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
        continuation.invokeOnCancellation { cancellation.cancel() }
    }
    return current?.takeIf(Location::isRecent)
}

private fun Location.isRecent(): Boolean =
    SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos in
        0L..TimeUnit.MINUTES.toNanos(5)
