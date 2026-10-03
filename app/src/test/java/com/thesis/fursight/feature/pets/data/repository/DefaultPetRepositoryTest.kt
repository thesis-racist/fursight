package com.thesis.fursight.feature.pets.data.repository

import android.content.Context
import com.thesis.fursight.feature.pets.data.local.PetLocalCache
import com.thesis.fursight.feature.pets.data.remote.SupabasePetDataSource
import com.thesis.fursight.test.testPet
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultPetRepositoryTest {
    private val remoteDataSource = mockk<SupabasePetDataSource>()
    private val localCache = PetLocalCache()
    private val repository = DefaultPetRepository(remoteDataSource, localCache, mockk<Context>())

    @Test
    fun `should cache pets after successful load`() = runTest {
        val pets = listOf(testPet(id = "one"), testPet(id = "two"))
        coEvery { remoteDataSource.getPetsForCurrentUser() } returns Result.success(pets)

        val result = repository.getPetsForCurrentUser()

        assertTrue(result.isSuccess)
        assertEquals(pets, repository.pets.value)
    }

    @Test
    fun `should not replace cache after failed load`() = runTest {
        val existing = testPet(id = "existing")
        localCache.setPets(listOf(existing))
        coEvery { remoteDataSource.getPetsForCurrentUser() } returns
            Result.failure(IllegalStateException("offline"))

        repository.getPetsForCurrentUser()

        assertEquals(listOf(existing), repository.pets.value)
    }

    @Test
    fun `should cache pet returned by successful create`() = runTest {
        val request = testPet(id = "temporary")
        val created = request.copy(id = "server-id")
        coEvery { remoteDataSource.createPet(request) } returns Result.success(created)

        repository.createPet(request)

        assertEquals(listOf(created), repository.pets.value)
        coVerify(exactly = 1) { remoteDataSource.createPet(request) }
    }

    @Test
    fun `should remove pet after successful delete`() = runTest {
        val pet = testPet()
        localCache.addPet(pet)
        coEvery { remoteDataSource.deletePet(pet.id) } returns Result.success(Unit)

        repository.deletePet(pet.id)

        assertTrue(repository.pets.value.isEmpty())
    }

    @Test
    fun `should remove old photo only after profile update succeeds`() = runTest {
        val original = testPet().copy(imageUri = "https://example.test/pet.jpg")
        localCache.addPet(original)
        val updated = original.copy(imageUri = null)
        coEvery { remoteDataSource.updatePet(updated) } returns Result.success(Unit)
        coEvery { remoteDataSource.deletePetImage(original.imageUri!!) } returns Result.success(Unit)

        val result = repository.updatePet(updated)

        assertTrue(result.isSuccess)
        assertEquals(updated, repository.pets.value.single())
        coVerify(exactly = 1) { remoteDataSource.deletePetImage(original.imageUri!!) }
    }

    @Test
    fun `should clear local pets without remote request`() {
        val pet = testPet()
        localCache.addPet(pet)

        repository.clearPets()

        assertTrue(repository.pets.value.isEmpty())
        assertEquals(null, repository.selectedPetId.value)
        assertEquals(null, repository.lastActivePetId.value)
    }
}
