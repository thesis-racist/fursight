package com.thesis.fursight.feature.pets.domain.model

import java.time.LocalDate

enum class PassportRecordType { VACCINATION, DEWORMING }

data class VaccinationRecord(
    val id: String,
    val petId: String,
    val vaccineName: String,
    val dateGiven: LocalDate,
    val providerName: String? = null,
    val nextDueOn: LocalDate? = null,
    val notes: String = "",
    val recordType: PassportRecordType = PassportRecordType.VACCINATION,
    val administeringVeterinarian: String? = null,
    val prcNumber: String? = null,
    val expiresOn: LocalDate? = null,
    val productName: String? = null
)

const val MAX_PRC_NUMBER_LENGTH = 40
