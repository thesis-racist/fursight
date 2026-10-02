package com.thesis.fursight.feature.vets.presentation.screen

<<<<<<< HEAD
import androidx.compose.runtime.Composable
=======
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import com.thesis.fursight.core.common.permission.PermissionScreen
import com.thesis.fursight.feature.vets.presentation.components.VetClinicDetailSheet
import com.thesis.fursight.feature.vets.presentation.components.VetMapContent
import com.thesis.fursight.feature.vets.presentation.components.VetMapLoadingState
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetsUiState
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetsViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
>>>>>>> 379e2cda774e4cfc0ac91afa8b346230255f335f

@Composable
fun VetMapScreen() {
<<<<<<< HEAD
    PremiumVetMapScreen()
}
=======
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val viewModel: VetsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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

    fun openInMaps(uri: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
            setPackage("com.google.android.apps.maps")
        }
        // Fall back to any app that handles geo URIs if Google Maps is not installed
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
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
                    val resolved = location?.let { LatLng(it.latitude, it.longitude) }
                    userLocation = resolved
                    isLoadingLocation = false

                    val fetchLocation = resolved ?: fallbackLocation
                    viewModel.fetchNearbyClinics(fetchLocation.latitude, fetchLocation.longitude)
                }
                .addOnFailureListener {
                    isLoadingLocation = false
                    viewModel.fetchNearbyClinics(fallbackLocation.latitude, fallbackLocation.longitude)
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

    // Deselect a clinic if it is no longer in the results (e.g. after a refresh)
    LaunchedEffect(uiState) {
        if (uiState is VetsUiState.Success) {
            val currentIds = (uiState as VetsUiState.Success).clinics.map { it.id }.toSet()
            if (selectedClinic != null && selectedClinic!!.id !in currentIds) {
                selectedClinic = null
            }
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
                val clinics = when (val state = uiState) {
                    is VetsUiState.Success -> state.clinics
                    else -> emptyList()
                }

                VetMapContent(
                    nearbyClinics = clinics,
                    userLocation = userLocation ?: fallbackLocation,
                    selectedClinic = selectedClinic,
                    cameraPositionState = cameraPositionState,
                    hasLocationPermission = hasLocationPermission,
                    uiState = uiState,
                    onClinicSelected = { clinic ->
                        selectedClinic = clinic
                        moveCamera(clinic.position, 15f)
                    },
                    onRecenter = {
                        selectedClinic = null
                        moveCamera(userLocation ?: fallbackLocation, 13.5f)
                    },
                    onRetry = {
                        val fetchLocation = userLocation ?: fallbackLocation
                        viewModel.fetchNearbyClinics(fetchLocation.latitude, fetchLocation.longitude)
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
                    onClose = { selectedClinic = null },
                    onOpenInMaps = ::openInMaps
                )
            }
        }
    }
}
>>>>>>> 379e2cda774e4cfc0ac91afa8b346230255f335f
