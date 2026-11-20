package com.thesis.fursight.core.model

import java.time.LocalDate
import java.time.LocalTime

data class LogDraft(
    val petId: String,
    val date: LocalDate,
    val type: LogType,
    val categoryCode: String? = null,
    val numericValue: Double? = null,
    val unit: String? = null,
    val note: String = "",
    val respondsToLogId: String? = null,
    val medicalRecordId: String? = null,
    val loggedAtTime: LocalTime? = null,
    val furiInterventionId: String? = null
) {
    init {
        require(petId.isNotBlank()) {
            "Pet identifier is required."
        }
        require(note.length <= MAX_NOTE_LENGTH) {
            "Log note is too long."
        }
        require(loggedAtTime == null || type == LogType.NOTES) {
            "Only notes can use a custom log time."
        }
        require(furiInterventionId == null || (
            furiInterventionId.isNotBlank() &&
                (type == LogType.APPETITE || type == LogType.STOOL || type == LogType.ENERGY)
            )) {
            "Only daily checks can be linked to a Furi intervention."
        }
        require(respondsToLogId == null || respondsToLogId.isNotBlank()) {
            "The reviewed log identifier is invalid."
        }
        require(medicalRecordId == null || medicalRecordId.isNotBlank()) {
            "The medical record identifier is invalid."
        }
        require(medicalRecordId == null || type == LogType.VACCINE || type == LogType.DEWORM) {
            "Only vaccine and deworming logs can reference medical records."
        }

        when (type) {
            LogType.APPETITE -> {
                val expectedScore =
                    categoryCode?.let(
                        APPETITE_SCORES::get
                    )
                require(expectedScore != null) {
                    "Invalid appetite category."
                }
                require(numericValue == expectedScore.toDouble()) {
                    "Appetite score does not match its category."
                }
                require(unit == null) {
                    "Appetite logs do not use a unit."
                }
            }

            LogType.ENERGY -> {
                require(
                    categoryCode != null &&
                        categoryCode in
                            ENERGY_CATEGORIES
                ) {
                    "Invalid energy category."
                }
                require(numericValue == null && unit == null) {
                    "Energy logs do not use numeric values or units."
                }
            }

            LogType.STOOL -> {
                require(
                    categoryCode != null &&
                        categoryCode in
                            STOOL_CATEGORIES
                ) {
                    "Invalid stool category."
                }
                require(numericValue == null && unit == null) {
                    "Stool logs do not use numeric values or units."
                }
            }

            LogType.WEIGHT -> {
                require(categoryCode == null) {
                    "Weight logs do not use a category."
                }
                require(
                    numericValue != null &&
                        numericValue.isFinite() &&
                        numericValue > 0.0
                ) {
                    "Weight must be a positive number."
                }
                require(unit == WEIGHT_UNIT) {
                    "Weight logs must use kilograms."
                }
            }

            LogType.VACCINE,
            LogType.DEWORM,
            LogType.NOTES -> {
                require(
                    categoryCode == null &&
                        numericValue == null &&
                        unit == null
                ) {
                    "${type.name} logs do not use structured values."
                }
            }
        }
    }

    companion object {
        const val MAX_NOTE_LENGTH = 2_000
        const val WEIGHT_UNIT = "kg"

        private val APPETITE_SCORES = mapOf(
            "VERY_POOR" to 1,
            "LOW" to 2,
            "NORMAL" to 3,
            "GOOD" to 4,
            "VERY_GOOD" to 5
        )

        private val ENERGY_CATEGORIES = setOf(
            "JOY",
            "FEAR",
            "ANGER",
            "ANXIETY",
            "LOVE",
            "ENERGETIC",
            "LETHARGIC"
        )

        private val STOOL_CATEGORIES = setOf(
            "NORMAL",
            "SOFT",
            "LOOSE",
            "DIARRHEA",
            "HARD",
            "BLOOD_PRESENT",
            "MUCUS_PRESENT"
        )
    }
}
