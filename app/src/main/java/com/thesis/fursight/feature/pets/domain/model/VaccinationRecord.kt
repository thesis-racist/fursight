package com.thesis.fursight.feature.pets.domain.model

import java.time.LocalDate

enum class PassportRecordType { VACCINATION, DEWORMING }

enum class ReproductiveStatus(val label: String) {
    SPAYED("Spayed"),
    NEUTERED("Neutered"),
    INTACT("Intact")
}

data class VaccinationRecord(
    val id: String,
    val petId: String,
    val vaccineName: String,
    val dateGiven: LocalDate,
    val providerName: String? = null,
    val nextDueOn: LocalDate? = null,
    val notes: String = "",
    val recordType: PassportRecordType = PassportRecordType.VACCINATION,
    val reproductiveStatus: ReproductiveStatus? = null,
    val administeringVeterinarian: String? = null,
    val prcNumber: String? = null,
    val expiresOn: LocalDate? = null
)

const val MAX_PRC_NUMBER_LENGTH = 40
