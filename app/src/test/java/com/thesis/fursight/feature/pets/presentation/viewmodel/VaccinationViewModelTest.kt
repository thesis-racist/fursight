package com.thesis.fursight.feature.pets.presentation.viewmodel

import com.thesis.fursight.feature.pets.domain.model.MAX_PRC_NUMBER_LENGTH
import com.thesis.fursight.feature.pets.domain.model.ReproductiveStatus
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import com.thesis.fursight.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VaccinationViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<VaccinationRepository>()
    private val sample = VaccinationRecord(
        id = "record-1", petId = "pet-1", vaccineName = "Rabies",
        dateGiven = LocalDate.now().minusDays(1), nextDueOn = LocalDate.now().plusYears(1)
    )

    @Test
    fun `loads records for selected pet`() = runTest {
        coEvery { repository.getRecords("pet-1") } returns Result.success(listOf(sample))
        val viewModel = VaccinationViewModel(repository)

        viewModel.load("pet-1")
        advanceUntilIdle()

        assertEquals(listOf(sample), viewModel.records.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun `saved record appears in passport after remote success`() = runTest {
        coEvery { repository.addRecord(sample) } returns Result.success(Unit)
        val viewModel = VaccinationViewModel(repository)
        var saved: VaccinationRecord? = null

        viewModel.add(sample) { saved = it }
        advanceUntilIdle()

        assertEquals(sample, saved)
        assertEquals(listOf(sample), viewModel.records.value)
        assertFalse(viewModel.isSaving.value)
    }

    @Test
    fun `updated record replaces passport history after remote success`() = runTest {
        val updated = sample.copy(dateGiven = sample.dateGiven.minusDays(1), providerName = "Vet clinic")
        coEvery { repository.getRecords(sample.petId) } returns Result.success(listOf(sample))
        coEvery { repository.updateRecord(updated) } returns Result.success(Unit)
        val viewModel = VaccinationViewModel(repository)
        var saved: VaccinationRecord? = null

        viewModel.load(sample.petId)
        advanceUntilIdle()
        viewModel.update(updated) { saved = it }
        advanceUntilIdle()

        assertEquals(updated, saved)
        assertEquals(listOf(updated), viewModel.records.value)
        coVerify(exactly = 1) { repository.updateRecord(updated) }
    }

    @Test
    fun `deleted record is removed from passport history after remote success`() = runTest {
        coEvery { repository.getRecords(sample.petId) } returns Result.success(listOf(sample))
        coEvery { repository.deleteRecord(sample.id, sample.petId) } returns Result.success(Unit)
        val viewModel = VaccinationViewModel(repository)
        var deleted: VaccinationRecord? = null

        viewModel.load(sample.petId)
        advanceUntilIdle()
        viewModel.delete(sample) { deleted = it }
        advanceUntilIdle()

        assertEquals(sample, deleted)
        assertTrue(viewModel.records.value.isEmpty())
        coVerify(exactly = 1) { repository.deleteRecord(sample.id, sample.petId) }
    }

    @Test
    fun `future administered date is rejected before remote write`() = runTest {
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(sample.copy(dateGiven = LocalDate.now().plusDays(1))) { }
        advanceUntilIdle()

        assertTrue(viewModel.errorMessage.value != null)
        coVerify(exactly = 0) { repository.addRecord(any()) }
    }

    @Test
    fun `expiry before administered date is rejected before remote write`() = runTest {
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(sample.copy(expiresOn = sample.dateGiven.minusDays(1))) { }
        advanceUntilIdle()

        assertTrue(viewModel.errorMessage.value != null)
        coVerify(exactly = 0) { repository.addRecord(any()) }
    }

    @Test
    fun `overlong prc number is rejected before remote write`() = runTest {
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(sample.copy(prcNumber = "1".repeat(MAX_PRC_NUMBER_LENGTH + 1))) { }
        advanceUntilIdle()

        assertTrue(viewModel.errorMessage.value != null)
        coVerify(exactly = 0) { repository.addRecord(any()) }
    }

    @Test
    fun `record with vet details is saved unchanged`() = runTest {
        val detailed = sample.copy(
            reproductiveStatus = ReproductiveStatus.SPAYED, administeringVeterinarian = "Dr. Cruz",
            prcNumber = "0012345", expiresOn = sample.dateGiven.plusYears(2)
        )
        coEvery { repository.addRecord(detailed) } returns Result.success(Unit)
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(detailed) { }
        advanceUntilIdle()

        assertEquals(listOf(detailed), viewModel.records.value)
    }

    @Test
    fun `save failure leaves history unchanged`() = runTest {
        coEvery { repository.addRecord(sample) } returns Result.failure(IllegalStateException("offline"))
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(sample) { error("Should not report success") }
        advanceUntilIdle()

        assertTrue(viewModel.records.value.isEmpty())
        assertTrue(viewModel.errorMessage.value != null)
    }
}
