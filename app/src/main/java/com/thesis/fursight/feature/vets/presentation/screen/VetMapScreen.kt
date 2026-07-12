package com.thesis.fursight.feature.vets.presentation.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import com.thesis.fursight.feature.vets.presentation.components.SafeVetMap
import com.thesis.fursight.feature.vets.presentation.components.VetClinicCard
import com.thesis.fursight.feature.vets.presentation.components.VetClinicDetailSheet
import com.thesis.fursight.feature.vets.presentation.components.VetMapContent
import com.thesis.fursight.feature.vets.presentation.components.VetMapLoadingState
import com.thesis.fursight.feature.vets.presentation.components.VetMapTopCard

private data class VetClinicUi(
    val id: String,
    val name: String,
    val address: String,
    val distanceLabel: String,
    val position: LatLng
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VetMapScreen() {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val fallbackLocation = remember { LatLng(14.5995, 120.9842) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var isLoadingLocation by remember { mutableStateOf(false) }
    var selectedClinic by remember { mutableStateOf<VetClinicUi?>(null) }

    val nearbyClinics = remember {
        listOf(
            VetClinicUi(
                id = "1",
                name = "Paws & Care Veterinary Clinic",
                address = "Quiapo, Manila",
                distanceLabel = "0.9 km away",
                position = LatLng(14.6020, 120.9878)
            ),
            VetClinicUi(
                id = "2",
                name = "Metro Pet Animal Care",
                address = "Sampaloc, Manila",
                distanceLabel = "1.7 km away",
                position = LatLng(14.6107, 120.9891)
            ),
            VetClinicUi(
                id = "3",
                name = "City Pet Wellness Center",
                address = "Ermita, Manila",
                distanceLabel = "2.4 km away",
                position = LatLng(14.5888, 120.9812)
            )
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(fallbackLocation, 13f)
    }

    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun moveCamera(target: LatLng, zoom: Float) {
        scope.launch {
            runCatching {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(target, zoom),
                    durationMs = 900
                )
            }
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (!hasLocationPermission) {
            isLoadingLocation = false
            userLocation = null
            return@LaunchedEffect
        }

        isLoadingLocation = true

        runCatching {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    userLocation = location?.let { LatLng(it.latitude, it.longitude) }
                    isLoadingLocation = false
                }
                .addOnFailureListener {
                    isLoadingLocation = false
                }
        }.onFailure {
            isLoadingLocation = false
        }
    }

    LaunchedEffect(userLocation, hasLocationPermission) {
        if (hasLocationPermission) {
            moveCamera(userLocation ?: fallbackLocation, 13.5f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        when {
            !hasLocationPermission -> {
                PermissionScreen(
                    requireLocationPermission = true,
                    requirePhotoPermission = false,
                    onPermissionsGranted = {
                        hasLocationPermission = true
                    }
                )
            }

            isLoadingLocation -> {
                VetMapLoadingState()
            }

            else -> {
                VetMapContent(
                    nearbyClinics = nearbyClinics,
                    userLocation = userLocation ?: fallbackLocation,
                    selectedClinic = selectedClinic,
                    cameraPositionState = cameraPositionState,
                    hasLocationPermission = hasLocationPermission,
                    onClinicSelected = { clinic ->
                        selectedClinic = clinic
                        moveCamera(clinic.position, 15f)
                    },
                    onRecenter = {
                        selectedClinic = null
                        moveCamera(userLocation ?: fallbackLocation, 13.5f)
                    }
                )
            }
        }

        if (selectedClinic != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedClinic = null },
                sheetState = bottomSheetState,
                containerColor = colors.surface
            ) {
                VetClinicDetailSheet(
                    clinic = selectedClinic!!,
                    onClose = { selectedClinic = null }
                )
            }
        }
    }
}