package com.thesis.fursight.feature.pets.data.remote

import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import java.time.LocalDate
import org.junit.Assert.assertEquals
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
