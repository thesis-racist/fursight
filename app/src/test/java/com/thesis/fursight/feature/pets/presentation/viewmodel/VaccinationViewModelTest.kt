package com.thesis.fursight.feature.pets.presentation.viewmodel

import com.thesis.fursight.feature.pets.domain.model.MAX_PRC_NUMBER_LENGTH
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.VaccineCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runCurrent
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

    @Test
    fun `reference load augments catalog without changing dose history`() = runTest {
        coEvery { repository.getRecords("pet-1") } returns Result.success(listOf(sample))
        val reference = VaccineCatalog.forSpecies(Species.DOG).first().copy(protectsAgainst = "Reference description")
        coEvery { repository.getVaccineCatalog(Species.DOG) } returns Result.success(listOf(reference))
        val viewModel = VaccinationViewModel(repository)
        viewModel.load("pet-1")
        viewModel.loadVaccineCatalog(Species.DOG)
        advanceUntilIdle()

        assertEquals("Reference description", viewModel.vaccineCatalog.value.options.first().protectsAgainst)
        assertFalse(viewModel.vaccineCatalog.value.isLoading)
        assertFalse(viewModel.vaccineCatalog.value.isUnavailable)
        assertEquals(listOf(sample), viewModel.records.value)
    }

    @Test
    fun `reference network failure uses cat choices and allows retry`() = runTest {
        coEvery { repository.getVaccineCatalog(Species.CAT) } returns
            Result.failure(IllegalStateException("Offline")) andThen Result.success(VaccineCatalog.forSpecies(Species.CAT))
        val viewModel = VaccinationViewModel(repository)
        viewModel.loadVaccineCatalog(Species.CAT)
        advanceUntilIdle()

        assertEquals(VaccineCatalog.forSpecies(Species.CAT), viewModel.vaccineCatalog.value.options)
        assertTrue(viewModel.vaccineCatalog.value.isUnavailable)
        viewModel.loadVaccineCatalog(Species.CAT)
        advanceUntilIdle()
        assertFalse(viewModel.vaccineCatalog.value.isUnavailable)
    }

    @Test
    fun `empty catalog keeps the basic list with unavailable guidance`() = runTest {
        coEvery { repository.getVaccineCatalog(Species.DOG) } returns Result.success(emptyList())
        val viewModel = VaccinationViewModel(repository)
        viewModel.loadVaccineCatalog(Species.DOG)
        advanceUntilIdle()

        assertTrue(viewModel.vaccineCatalog.value.isUnavailable)
        assertEquals(VaccineCatalog.forSpecies(Species.DOG), viewModel.vaccineCatalog.value.options)
    }

    @Test
    fun `switching species cancels a pending reference request`() = runTest {
        coEvery { repository.getVaccineCatalog(Species.DOG) } coAnswers {
            delay(10_000)
            Result.success(VaccineCatalog.forSpecies(Species.DOG))
        }
        coEvery { repository.getVaccineCatalog(Species.CAT) } returns Result.success(VaccineCatalog.forSpecies(Species.CAT))
        val viewModel = VaccinationViewModel(repository)
        viewModel.loadVaccineCatalog(Species.DOG)
        runCurrent()
        viewModel.loadVaccineCatalog(Species.CAT)
        advanceUntilIdle()

        assertEquals(Species.CAT, viewModel.vaccineCatalog.value.species)
        assertFalse(viewModel.vaccineCatalog.value.options.any { it.name == "DAPP" })
    }

    @Test
    fun `clearing passport cancels reference loading and removes state`() = runTest {
        coEvery { repository.getVaccineCatalog(Species.DOG) } coAnswers {
            delay(10_000)
            Result.success(VaccineCatalog.forSpecies(Species.DOG))
        }
        val viewModel = VaccinationViewModel(repository)
        viewModel.loadVaccineCatalog(Species.DOG)
        runCurrent()
        viewModel.clear()
        advanceUntilIdle()

        assertTrue(viewModel.vaccineCatalog.value.options.isEmpty())
        assertFalse(viewModel.vaccineCatalog.value.isLoading)
    }
    private val sample = VaccinationRecord(
        id = "record-1", petId = "pet-1", vaccineName = "Rabies",
        dateGiven = LocalDate.now().minusDays(1), nextDueOn = LocalDate.now().plusYears(1),
        expiresOn = LocalDate.now().plusYears(1)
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
    fun `vaccine without expiry is rejected before add or update`() = runTest {
        val viewModel = VaccinationViewModel(repository)
        val missingExpiry = sample.copy(expiresOn = null)

        viewModel.add(missingExpiry) { error("Should not save") }
        viewModel.update(missingExpiry) { error("Should not update") }
        advanceUntilIdle()

        assertTrue(viewModel.errorMessage.value != null)
        coVerify(exactly = 0) { repository.addRecord(any()) }
        coVerify(exactly = 0) { repository.updateRecord(any()) }
    }

    @Test
    fun `deworming without expiry is rejected`() = runTest {
        val deworming = sample.copy(recordType = PassportRecordType.DEWORMING, expiresOn = null)
        coEvery { repository.addRecord(deworming) } returns Result.success(Unit)
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(deworming) { }
        advanceUntilIdle()

        assertTrue(viewModel.records.value.isEmpty())
        coVerify(exactly = 0) { repository.addRecord(any()) }
    }

    @Test
    fun `deworming without a brand is rejected but a vaccine without one is accepted`() = runTest {
        val noBrand = sample.copy(recordType = PassportRecordType.DEWORMING, productName = "  ")
        val withBrand = noBrand.copy(id = "record-2", productName = "Drontal Plus")
        coEvery { repository.addRecord(any()) } returns Result.success(Unit)
        val viewModel = VaccinationViewModel(repository)

        viewModel.add(noBrand) { error("Should not save") }
        viewModel.add(withBrand) { }
        viewModel.add(sample.copy(id = "record-3", productName = null)) { }
        advanceUntilIdle()

        coVerify(exactly = 0) { repository.addRecord(noBrand) }
        coVerify(exactly = 1) { repository.addRecord(withBrand) }
        coVerify(exactly = 2) { repository.addRecord(any()) }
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
            administeringVeterinarian = "Dr. Cruz",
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
