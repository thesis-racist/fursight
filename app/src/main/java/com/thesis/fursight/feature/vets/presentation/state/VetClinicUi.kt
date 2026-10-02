package com.thesis.fursight.feature.vets.presentation.state

import com.google.android.gms.maps.model.LatLng

internal data class VetClinicUi(
    val id: String,
    val name: String,
    val address: String,
    val distanceLabel: String,
<<<<<<< HEAD
    val position: LatLng
)
=======
    val position: LatLng,
    val mapsUri: String
)
>>>>>>> 379e2cda774e4cfc0ac91afa8b346230255f335f
