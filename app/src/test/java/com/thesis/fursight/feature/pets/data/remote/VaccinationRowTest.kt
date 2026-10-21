package com.thesis.fursight.feature.pets.data.remote

import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.ReproductiveStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VaccinationRowTest {
    @Test
    fun `record maps to vaccination medical row and back`() {
        val record = VaccinationRecord(
            id = "record-1", petId = "pet-1", vaccineName = "DAPP",
            dateGiven = LocalDate.of(2026, 9, 24), providerName = "Dr. Santos",
            nextDueOn = LocalDate.of(2027, 10, 12), notes = "Card checked"
        )

        val row = record.toRow("owner-1")

        assertEquals("VACCINATION", row.recordType)
        assertEquals("owner-1", row.userId)
        assertEquals(record, row.toRecord())
    }

    @Test
    fun `vet details and reproductive status round trip through the row`() {
        val record = VaccinationRecord(
            id = "record-2", petId = "pet-1", vaccineName = "Rabies",
            dateGiven = LocalDate.of(2026, 10, 1),
            reproductiveStatus = ReproductiveStatus.NEUTERED,
            administeringVeterinarian = "Dr. Cruz", prcNumber = "0012345",
            expiresOn = LocalDate.of(2028, 1, 18)
        )

        val row = record.toRow("owner-1")

        assertEquals("NEUTERED", row.reproductiveStatus)
        assertEquals("Dr. Cruz", row.administeringVeterinarian)
        assertEquals("0012345", row.prcNumber)
        assertEquals("2028-01-18", row.expiresOn)
        assertEquals(record, row.toRecord())
    }

    @Test
    fun `row without the new columns maps to a record with unset details`() {
        val row = VaccinationRow(
            id = "old-1", userId = "owner-1", petId = "pet-1", recordType = "VACCINATION",
            title = "DAPP", occurredOn = "2026-09-24"
        )

        val record = row.toRecord()

        assertNull(record.reproductiveStatus)
        assertNull(record.administeringVeterinarian)
        assertNull(record.prcNumber)
        assertNull(record.expiresOn)
    }

    @Test
    fun `unknown reproductive status value is treated as not set`() {
        val row = VaccinationRow(
            id = "old-2", userId = "owner-1", petId = "pet-1", recordType = "DEWORMING",
            title = "Deworming", occurredOn = "2026-09-24", reproductiveStatus = "SOMETHING_NEW"
        )

        assertNull(row.toRecord().reproductiveStatus)
    }

    @Test
    fun `deworming uses its own medical record type`() {
        val record = VaccinationRecord(
            id = "deworm-1", petId = "pet-1", vaccineName = "Vet treatment",
            dateGiven = LocalDate.of(2026, 9, 29),
            recordType = PassportRecordType.DEWORMING
        )

        val row = record.toRow("owner-1")

        assertEquals("DEWORMING", row.recordType)
        assertEquals(record, row.toRecord())
    }
}
