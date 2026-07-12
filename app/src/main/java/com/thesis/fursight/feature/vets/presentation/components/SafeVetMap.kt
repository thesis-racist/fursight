package com.thesis.fursight.feature.vets.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.thesis.fursight.feature.vets.domain.model.VetClinicUi

@SuppressLint("MissingPermission")
@Composable
private fun SafeVetMap(
    userLocation: LatLng,
    nearbyClinics: List<VetClinicUi>,
    cameraPositionState: CameraPositionState,
    hasLocationPermission: Boolean,
    onClinicSelected: (VetClinicUi) -> Unit
) {
    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission
        )
    ) {
        Marker(
            state = MarkerState(position = userLocation),
            title = "You are here"
        )

        nearbyClinics.forEach { clinic ->
            Marker(
                state = MarkerState(position = clinic.position),
                title = clinic.name,
                snippet = clinic.address,
                onClick = {
                    onClinicSelected(clinic)
                    true
                }
            )
        }
    }
}