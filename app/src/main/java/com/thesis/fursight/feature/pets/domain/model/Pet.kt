package com.thesis.fursight.feature.pets.domain.model

/**
 * Domain model representing a pet.
 * Pure Kotlin — no Android dependencies.
 *
 * @property id The unique pet identifier
 * @property species The pet species (DOG or CAT)
 * @property name The pet's display name
 * @property breed The pet's breed
 * @property sex The pet's sex (e.g., "Male", "Female", "Unknown")
 * @property birthDateMillis Birth date in milliseconds since epoch
 * @property weightKg Optional weight in kilograms
 * @property vaccinated Whether the pet has been vaccinated
 * @property imageUri Optional URL to the pet's photo
 */
data class Pet(
    val id: String,
    val species: Species,
    val name: String,
    val breed: String,
    val sex: String,
    val birthDateMillis: Long,
    val weightKg: Double? = null,
    val vaccinated: Boolean = false,
    val imageUri: String? = null
)