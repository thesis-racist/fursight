package com.thesis.fursight.core.model

data class Pet(
    val id: String,
    val species: Species,
    val name: String,
    val breed: String,
    val sex: String,
    val birthDateMillis: Long,
    val weightKg: Double? = null,
    val vaccinated: Boolean = false,
    val imageUri: String? = null,
    val reproductiveStatus: ReproductiveStatus? = null
)
