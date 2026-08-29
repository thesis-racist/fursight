package com.thesis.fursight.feature.vets.presentation.state

import com.google.android.gms.maps.model.LatLng

internal data class VetClinicUi(
    val id: String,
    val name: String,
    val address: String,
    val distanceLabel: String,
    val position: LatLng,
    val mapsUri: String
)