package com.thesis.fursight.feature.pets.presentation.state

import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.VaccineCatalog
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaccinationPassportStateTest {
    private val today = LocalDate.of(2026, 9, 29)
    private val options = VaccineCatalog.forSpecies(Species.DOG)

    @Test
    fun `missing record is labeled unknown instead of unvaccinated`() {
        val rabies = options.first { it.name == "Rabies" }

        assertEquals(VaccineRecordStatus.NO_RECORD, statusFor(rabies, null, today))
    }

    @Test
    fun `only vet entered due date triggers review status`() {
        val rabies = options.first { it.name == "Rabies" }
        val record = VaccinationRecord("record", "pet", "Rabies", today.minusYears(1))

        assertEquals(VaccineRecordStatus.RECORDED, statusFor(rabies, record, today))
        assertEquals(VaccineRecordStatus.DUE_REVIEW,
            statusFor(rabies, record.copy(nextDueOn = today), today))
    }

    @Test
    fun `custom vaccine remains visible after recording`() {
        val custom = VaccinationRecord("record", "pet", "Clinic vaccine", today)

        val recorded = passportOptions(options, listOf(custom), PassportFilter.RECORDED, today)

        assertEquals(listOf("Clinic vaccine"), recorded.map { it.name })
        assertTrue(passportOptions(options, listOf(custom), PassportFilter.ALL, today)
            .any { it.name == "Other vaccine" })
    }

    @Test
    fun `deworming treatments do not appear as vaccines`() {
        val treatment = VaccinationRecord("deworm", "pet", "Deworming", today,
            recordType = PassportRecordType.DEWORMING)

        val visible = passportOptions(options, listOf(treatment), PassportFilter.ALL, today)

        assertTrue(visible.none { it.name == "Deworming" })
        assertEquals(null, latestRecordFor(options.first { it.name == "Rabies" }, listOf(treatment)))
    }

    @Test
    fun `earlier deworming quick logs remain visible without duplicating passport saves`() {
        val treatment = VaccinationRecord("medical", "pet", "Deworming", today,
            recordType = PassportRecordType.DEWORMING)
        val mirrored = LogEntry("mirrored", "pet", today, LogType.DEWORM,
            note = "Deworming recorded · Provider: Vet clinic", createdAtMillis = 2L,
            medicalRecordId = treatment.id)
        val earlier = LogEntry("earlier", "pet", today.minusMonths(2), LogType.DEWORM,
            note = "Dewormed at clinic", createdAtMillis = 1L)

        val history = dewormingHistory(listOf(treatment), listOf(earlier, mirrored))

        assertEquals(listOf("medical:medical", "quick:earlier"), history.map { it.key })
    }
}
