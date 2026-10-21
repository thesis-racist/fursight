package com.thesis.fursight.feature.pets.data

import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.ReproductiveStatus
import com.thesis.fursight.core.model.Species
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class PetRow(
    val id: String,
    @SerialName("user_id")
    val userId: String,
    val species: String,
    val name: String,
    val breed: String,
    @SerialName("sex")
    val sex: String,
    @SerialName("birth_date_millis")
    val birthDateMillis: Long,
    @SerialName("weight_kg")
    val weightKg: Double? = null,
    val vaccinated: Boolean = false,
    @SerialName("reproductive_status")
    val reproductiveStatus: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
)


fun Pet.toPetRow(userId: String): PetRow {
    return PetRow(
        id = this.id,
        userId = userId,
        species = this.species.name,
        name = this.name,
        breed = this.breed,
        sex = this.sex,
        birthDateMillis = this.birthDateMillis,
        weightKg = this.weightKg,
        vaccinated = this.vaccinated,
        imageUrl = this.imageUri,
        reproductiveStatus = this.reproductiveStatus?.name
    )
}


fun PetRow.toPet(): Pet {
    return Pet(
        id = this.id,
        species = Species.valueOf(this.species),
        name = this.name,
        breed = this.breed,
        sex = this.sex,
        birthDateMillis = this.birthDateMillis,
        weightKg = this.weightKg,
        vaccinated = this.vaccinated,
        imageUri = this.imageUrl,
        reproductiveStatus = ReproductiveStatus.fromName(this.reproductiveStatus)
    )
}
