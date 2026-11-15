package com.thesis.fursight.feature.pets

import com.thesis.fursight.feature.pets.data.remote.AttachmentRow
import com.thesis.fursight.feature.pets.data.remote.ConditionRow
import com.thesis.fursight.feature.pets.data.remote.toCondition
import com.thesis.fursight.feature.pets.data.remote.toRecord
import com.thesis.fursight.feature.pets.data.remote.toRow
import com.thesis.fursight.feature.pets.domain.model.ConditionCategory
import com.thesis.fursight.feature.pets.domain.model.HealthRecord
import com.thesis.fursight.feature.pets.domain.model.HealthRecordType
import com.thesis.fursight.feature.pets.domain.model.HealthStatus
import com.thesis.fursight.feature.pets.domain.model.PetCondition
import com.thesis.fursight.feature.pets.domain.repository.HealthPassportRepository
import com.thesis.fursight.feature.pets.presentation.components.historyByYear
import com.thesis.fursight.feature.pets.presentation.components.ongoingRecords
import com.thesis.fursight.feature.pets.presentation.viewmodel.HealthPassportViewModel
import io.mockk.mockk
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class HealthPassportTest {
    private val today = LocalDate.of(2026, 11, 12)
    private val viewModel = HealthPassportViewModel(mockk<HealthPassportRepository>(relaxed = true)) { today }

    private fun record(
        id: String = "r1",
        type: HealthRecordType = HealthRecordType.ILLNESS,
        date: LocalDate = today.minusDays(10),
        status: HealthStatus? = HealthStatus.ONGOING,
        resolvedOn: LocalDate? = null
    ) = HealthRecord(id = id, petId = "pet", type = type, title = "Skin allergy", date = date,
        status = status, resolvedOn = resolvedOn)

    @Test
    fun `checkups use their own type so calendar appointments stay separate`() {
        assertEquals("CHECKUP", HealthRecordType.CHECKUP.dbType)
        assertEquals(HealthRecordType.ILLNESS, HealthRecordType.fromDb("DIAGNOSIS"))
        assertNull("Scheduled calendar visits are not history", HealthRecordType.fromDb("VET_VISIT"))
    }

    @Test
    fun `a record survives the trip to a row and back with its photos`() {
        val original = record(status = HealthStatus.RESOLVED, resolvedOn = today.minusDays(2))
        val row = original.toRow("user")
        val attachment = AttachmentRow("a1", "user", "pet", "r1", "user/pet/r1/a1.jpg", "illness-photo.jpg", "image/jpeg", 10)

        val back = row.toRecord(listOf(attachment))!!

        assertEquals("DIAGNOSIS", row.recordType)
        assertEquals("RESOLVED", row.status)
        assertEquals(original.copy(attachments = back.attachments), back)
        assertEquals("user/pet/r1/a1.jpg", back.attachments.single().storagePath)
    }

    @Test
    fun `fields that do not belong to a type are not stored`() {
        val checkup = record(type = HealthRecordType.CHECKUP, status = null)
            .copy(nextDueOn = today.plusMonths(6), endsOn = today)
        val row = checkup.toRow("user")

        assertNull("Checkups have no status", row.status)
        assertEquals(today.plusMonths(6).toString(), row.nextDueOn)
        assertNull("Only medication has an end date", row.expiresOn)
    }

    @Test
    fun `ongoing items are listed apart and history groups by year`() {
        val records = listOf(
            record("now"),
            record("old", date = LocalDate.of(2025, 3, 1), status = HealthStatus.RESOLVED),
            record("check", type = HealthRecordType.CHECKUP, date = LocalDate.of(2026, 1, 5), status = null)
        )

        assertEquals(listOf("now"), ongoingRecords(records).map { it.id })
        assertEquals(listOf(2026, 2025), historyByYear(records, null).map { it.first })
        assertEquals(listOf("check"), historyByYear(records, HealthRecordType.CHECKUP).single().second.map { it.id })
    }

    @Test
    fun `validation blocks future dates and a recovery before the start`() {
        assertEquals("The date can't be in the future.", viewModel.validationError(record(date = today.plusDays(1))))
        assertEquals("The recovery date can't be before it started.",
            viewModel.validationError(record(status = HealthStatus.RESOLVED, resolvedOn = today.minusDays(20))))
        assertNull(viewModel.validationError(record()))
        assertEquals("Add what it was, for example the illness or medicine name.",
            viewModel.validationError(record().copy(title = " ")))
    }

    @Test
    fun `conditions are shared with the AI by default and map both ways`() {
        val condition = PetCondition(id = "c1", petId = "pet", category = ConditionCategory.ALLERGY,
            name = "Chicken allergy", avoid = "chicken")

        val row = condition.toRow("user")

        assertEquals(true, condition.shareWithAi)
        assertEquals("ACTIVE", row.status)
        assertEquals(condition, row.toCondition())
        assertNull(ConditionRow("x", "u", "p", "UNKNOWN", "n").toCondition())
        assertFalse(condition.copy(isActive = false).toRow("user").status == "ACTIVE")
    }

    @Test
    fun `a condition needs a name`() {
        val condition = PetCondition(id = "c1", petId = "pet", category = ConditionCategory.DIET, name = "")

        assertEquals("Add the condition's name, for example \"Chicken allergy\".", viewModel.conditionError(condition))
    }
}
