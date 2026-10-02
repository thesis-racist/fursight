package com.thesis.fursight.feature.vets.domain.model

data class VetClinic(
    val placeId: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
<<<<<<< HEAD
    val distanceMeters: Int
)
=======
    val distanceMeters: Int,
    val mapsUri: String,
    val businessStatus: String?
)
>>>>>>> 379e2cda774e4cfc0ac91afa8b346230255f335f
