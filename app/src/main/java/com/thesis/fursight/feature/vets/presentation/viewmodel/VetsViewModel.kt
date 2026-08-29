package com.thesis.fursight.feature.vets.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.thesis.fursight.feature.vets.domain.model.VetClinic
import com.thesis.fursight.feature.vets.domain.repository.VetRepository
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VetsViewModel(
    private val vetRepository: VetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<VetsUiState>(VetsUiState.Loading)
    val uiState: StateFlow<VetsUiState> = _uiState.asStateFlow()

    fun fetchNearbyClinics(latitude: Double, longitude: Double) {
        _uiState.value = VetsUiState.Loading
        viewModelScope.launch {
            vetRepository.fetchNearbyClinics(
                latitude = latitude,
                longitude = longitude,
                radiusMeters = DEFAULT_RADIUS_METERS
            ).fold(
                onSuccess = { clinics ->
                    _uiState.value = VetsUiState.Success(clinics.map { it.toUiModel() })
                },
                onFailure = { error ->
                    _uiState.value = VetsUiState.Error(
                        error.message ?: GENERIC_FAILURE_MESSAGE
                    )
                }
            )
        }
    }

    private fun VetClinic.toUiModel(): VetClinicUi = VetClinicUi(
        id = placeId,
        name = name,
        address = address,
        distanceLabel = formatDistance(distanceMeters),
        position = LatLng(latitude, longitude),
        googleMapsUri = googleMapsUri
    )

    private fun formatDistance(meters: Int): String {
        return if (meters < 1000) {
            "$meters m away"
        } else {
            val km = meters / 1000.0
            // Show one decimal place only when it matters (e.g. 1.4 km, not 2.0 km)
            if (km % 1.0 == 0.0) {
                "${km.toInt()} km away"
            } else {
                "%.1f km away".format(km)
            }
        }
    }

    private companion object {
        const val DEFAULT_RADIUS_METERS = 5_000
        const val GENERIC_FAILURE_MESSAGE =
            "Unable to load nearby clinics. Please try again."
    }
}