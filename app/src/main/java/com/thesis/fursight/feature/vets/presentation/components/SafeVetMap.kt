package com.thesis.fursight.feature.vets.presentation.components

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi

@SuppressLint("MissingPermission")
@Composable
internal fun SafeVetMap(
    userLocation: LatLng,
    nearbyClinics: List<VetClinicUi>,
    cameraPositionState: CameraPositionState,
    hasLocationPermission: Boolean,
    onClinicSelected: (VetClinicUi) -> Unit,
    selectedClinicId: String? = null
) {
    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission
        ),
        uiSettings = MapUiSettings(myLocationButtonEnabled = false,
            zoomControlsEnabled = false, compassEnabled = true)
    ) {
        nearbyClinics.forEach { clinic ->
            val selected = selectedClinicId == clinic.id
            val markerIcon = androidx.compose.runtime.remember(selected) {
                BitmapDescriptorFactory.defaultMarker(
                    if (selected) BitmapDescriptorFactory.HUE_CYAN
                    else BitmapDescriptorFactory.HUE_AZURE)
            }
            Marker(
                state = androidx.compose.runtime.remember(clinic.id) { MarkerState(position = clinic.position) },
                title = clinic.name,
                snippet = clinic.address,
                icon = markerIcon,
                onClick = {
                    onClinicSelected(clinic)
                    true
                }
            )
        }
    }
}
