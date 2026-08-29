package com.thesis.fursight.feature.vets.domain.model

data class VetClinic(
    val placeId: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int,
    val googleMapsUri: String,
    val businessStatus: String?
)