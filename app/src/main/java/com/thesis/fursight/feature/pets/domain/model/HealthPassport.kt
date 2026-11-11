package com.thesis.fursight.feature.pets.domain.model

import java.time.LocalDate

/**
 * A dated health event in the Care Passport history. [dbType] is the medical_records
 * record_type. Checkups use CHECKUP: VET_VISIT rows are scheduled Calendar appointments.
 */
enum class HealthRecordType(val dbType: String, val label: String) {
    ILLNESS("DIAGNOSIS", "Illness"),
    CHECKUP("CHECKUP", "Checkup"),
    MEDICATION("PRESCRIPTION", "Medication"),
    LAB_RESULT("LAB_RESULT", "Lab result"),
    SURGERY("SURGERY", "Surgery");

    /** Illnesses and medication courses run until they are marked resolved. */
    val hasStatus: Boolean get() = this == ILLNESS || this == MEDICATION

    companion object {
        fun fromDb(value: String): HealthRecordType? = entries.firstOrNull { it.dbType == value }
    }
}

enum class HealthStatus { ONGOING, RESOLVED }

data class HealthAttachment(
    val id: String,
    val recordId: String,
    val storagePath: String,
    val fileName: String,
    val mimeType: String
)

data class HealthRecord(
    val id: String,
    val petId: String,
    val type: HealthRecordType,
    /** What it was: the illness, the checkup reason, the medicine, the test or the operation. */
    val title: String,
    /** When it started or happened. */
    val date: LocalDate,
    val status: HealthStatus? = null,
    val resolvedOn: LocalDate? = null,
    val clinic: String? = null,
    val veterinarian: String? = null,
    /** Next checkup date; feeds Home reminders and the Calendar like vaccines do. */
    val nextDueOn: LocalDate? = null,
    /** Medication course end date. */
    val endsOn: LocalDate? = null,
    /** Findings, symptoms, results, or medication instructions as written by the vet. */
    val notes: String = "",
    val attachments: List<HealthAttachment> = emptyList()
)

enum class ConditionCategory(val label: String) {
    ALLERGY("Allergy"),
    CHRONIC("Chronic condition"),
    DIET("Diet need"),
    MOBILITY("Mobility"),
    BEHAVIOUR("Behaviour & handling"),
    OTHER("Other")
}

enum class ConditionSeverity(val label: String) { MILD("Mild"), MODERATE("Moderate"), SEVERE("Severe") }

/** An ongoing fact about a pet (allergy, chronic illness, diet need), not a dated event. */
data class PetCondition(
    val id: String,
    val petId: String,
    val category: ConditionCategory,
    val name: String,
    val severity: ConditionSeverity? = null,
    val sinceOn: LocalDate? = null,
    val isActive: Boolean = true,
    /** What to keep away from the pet, e.g. "chicken, beef". */
    val avoid: String = "",
    val notes: String = "",
    /** On by default (owner decision 2026-11-12): FurSight AI may read this condition. */
    val shareWithAi: Boolean = true
)

const val MAX_HEALTH_TITLE_LENGTH = 200
const val MAX_CONDITION_NAME_LENGTH = 120
const val MAX_CONDITION_AVOID_LENGTH = 500
const val MAX_CONDITION_NOTES_LENGTH = 2000
