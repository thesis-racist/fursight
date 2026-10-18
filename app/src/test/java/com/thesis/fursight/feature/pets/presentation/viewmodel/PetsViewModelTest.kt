package com.thesis.fursight.feature.pets.presentation.viewmodel

import com.thesis.fursight.feature.pets.domain.model.BreedCatalog
import com.thesis.fursight.feature.pets.domain.repository.BreedCatalogRepository
import com.thesis.fursight.feature.pets.domain.repository.PetRepository
import com.thesis.fursight.test.MainDispatcherRule
import com.thesis.fursight.test.testPet
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PetsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val pets = MutableStateFlow(emptyList<com.thesis.fursight.core.model.Pet>())
    private val selectedPetId = MutableStateFlow<String?>(null)
    private val lastActivePetId = MutableStateFlow<String?>(null)
    private val repository = mockk<PetRepository>().also { repository ->
        every { repository.pets } returns pets
        every { repository.selectedPetId } returns selectedPetId
        every { repository.lastActivePetId } returns lastActivePetId
    }
    private val breedCatalogRepository = mockk<BreedCatalogRepository>()

    @Test
    fun `should expose repository pet state`() = runTest {
        val pet = testPet()
        pets.value = listOf(pet)
        selectedPetId.value = pet.id
        lastActivePetId.value = pet.id

        val viewModel = PetsViewModel(repository, breedCatalogRepository)
        advanceUntilIdle()

        assertEquals(listOf(pet), viewModel.state.value.pets)
        assertEquals(pet.id, viewModel.state.value.selectedPetId)
    }

    @Test
    fun `should expose load error and clear it`() = runTest {
        coEvery { repository.getPetsForCurrentUser() } returns
            Result.failure(IllegalStateException("offline"))
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.loadPets()
        advanceUntilIdle()

        assertEquals(
            "Failed to load pets. Please check your internet connection.",
            viewModel.state.value.errorMessage
        )
        assertFalse(viewModel.state.value.isLoading)

        viewModel.clearErrorMessage()
        advanceUntilIdle()

        assertNull(viewModel.state.value.errorMessage)
    }

    @Test
    fun `should clear loading when pets load succeeds empty`() = runTest {
        coEvery { repository.getPetsForCurrentUser() } returns
            Result.success(emptyList())
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.loadPets()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.hasLoaded)
        assertTrue(viewModel.state.value.pets.isEmpty())
    }

    @Test
    fun `should latch loaded even when first load fails`() = runTest {
        coEvery { repository.getPetsForCurrentUser() } returns
            Result.failure(IllegalStateException("offline"))
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.loadPets()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.hasLoaded)
    }

    @Test
    fun `should expose initial loading before first load`() = runTest {
        val viewModel = PetsViewModel(repository, breedCatalogRepository)
        runCurrent()

        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `should not start a duplicate pet load while one is active`() = runTest {
        coEvery { repository.getPetsForCurrentUser() } coAnswers {
            delay(500)
            Result.success(emptyList())
        }
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.loadPets()
        viewModel.loadPets()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.getPetsForCurrentUser() }
    }


    @Test
    fun `should create pet when upsert id does not exist`() = runTest {
        val pet = testPet(id = "new")
        coEvery { repository.createPet(pet) } returns Result.success(pet)
        val viewModel = PetsViewModel(repository, breedCatalogRepository)
        advanceUntilIdle()

        var saved: Boolean? = null
        viewModel.upsertPet(pet, newImageUri = null, oldImageUrl = null) { saved = it }
        advanceUntilIdle()

        assertEquals(true, saved)
        coVerify(exactly = 1) { repository.createPet(pet) }
        coVerify(exactly = 0) { repository.updatePet(any()) }
    }

    @Test
    fun `should keep editor informed when save fails`() = runTest {
        val pet = testPet(id = "new")
        coEvery { repository.createPet(pet) } returns
            Result.failure(IllegalStateException("offline"))
        val viewModel = PetsViewModel(repository, breedCatalogRepository)
        advanceUntilIdle()

        var saved: Boolean? = null
        viewModel.upsertPet(pet, newImageUri = null, oldImageUrl = null) { saved = it }
        advanceUntilIdle()

        assertEquals(false, saved)
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.errorMessage != null)
    }

    @Test
    fun `should update pet when upsert id already exists`() = runTest {
        val pet = testPet(id = "existing")
        pets.value = listOf(pet)
        coEvery { repository.updatePet(pet) } returns Result.success(Unit)
        val viewModel = PetsViewModel(repository, breedCatalogRepository)
        advanceUntilIdle()

        viewModel.upsertPet(pet, newImageUri = null, oldImageUrl = null)
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.updatePet(pet) }
        coVerify(exactly = 0) { repository.createPet(any()) }
    }

    @Test
    fun `should delete pet with its photo`() = runTest {
        val pet = testPet().copy(imageUri = "https://example.test/pet.jpg")
        pets.value = listOf(pet)
        coEvery { repository.deletePetWithImage(pet.id, pet.imageUri) } returns Result.success(Unit)
        val viewModel = PetsViewModel(repository, breedCatalogRepository)
        advanceUntilIdle()

        viewModel.deletePet(pet.id)
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.deletePetWithImage(pet.id, pet.imageUri) }
    }

    @Test
    fun `should delegate pet selection`() {
        every { repository.selectPet("pet-1") } returns Unit
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.selectPet("pet-1")

        verify(exactly = 1) { repository.selectPet("pet-1") }
    }

    @Test
    fun `should clear pets for logout`() {
        every { repository.clearPets() } returns Unit
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.clearPets()

        verify(exactly = 1) { repository.clearPets() }
        assertNull(viewModel.state.value.errorMessage)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.hasLoaded)
    }

    @Test
    fun `should load breed catalog on demand`() = runTest {
        val catalog = BreedCatalog(dogs = listOf("Beagle"), cats = listOf("Siamese"))
        coEvery { breedCatalogRepository.getBreedCatalog() } returns Result.success(catalog)
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.ensureBreedCatalog()
        advanceUntilIdle()

        assertEquals(catalog, viewModel.breedCatalog.value)
        coVerify(exactly = 1) { breedCatalogRepository.getBreedCatalog() }
    }

    @Test
    fun `should keep fallback mode and retry after breed catalog failure`() = runTest {
        coEvery { breedCatalogRepository.getBreedCatalog() } returns
            Result.failure(IllegalStateException("offline"))
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.ensureBreedCatalog()
        advanceUntilIdle()

        assertNull(viewModel.breedCatalog.value)

        coEvery { breedCatalogRepository.getBreedCatalog() } returns
            Result.success(BreedCatalog(dogs = listOf("Beagle"), cats = null))
        viewModel.ensureBreedCatalog()
        advanceUntilIdle()

        assertEquals(
            BreedCatalog(dogs = listOf("Beagle"), cats = null),
            viewModel.breedCatalog.value
        )
    }

    @Test
    fun `should not reload breed catalog once loaded`() = runTest {
        val catalog = BreedCatalog(dogs = listOf("Beagle"), cats = listOf("Siamese"))
        coEvery { breedCatalogRepository.getBreedCatalog() } returns Result.success(catalog)
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.ensureBreedCatalog()
        advanceUntilIdle()
        viewModel.ensureBreedCatalog()
        advanceUntilIdle()

        coVerify(exactly = 1) { breedCatalogRepository.getBreedCatalog() }
    }

    @Test
    fun `should not start a duplicate breed catalog load while one is active`() = runTest {
        coEvery { breedCatalogRepository.getBreedCatalog() } coAnswers {
            delay(500)
            Result.success(BreedCatalog(dogs = listOf("Beagle"), cats = null))
        }
        val viewModel = PetsViewModel(repository, breedCatalogRepository)

        viewModel.ensureBreedCatalog()
        viewModel.ensureBreedCatalog()
        advanceUntilIdle()

        assertEquals(
            BreedCatalog(dogs = listOf("Beagle"), cats = null),
            viewModel.breedCatalog.value
        )
        coVerify(exactly = 1) { breedCatalogRepository.getBreedCatalog() }
    }
}
