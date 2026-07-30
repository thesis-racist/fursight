package com.thesis.fursight.feature.pets.data.local

import com.thesis.fursight.test.testPet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetLocalCacheTest {
    @Test
    fun `should select newly added pet`() {
        val cache = PetLocalCache()
        val pet = testPet()

        cache.addPet(pet)

        assertEquals(listOf(pet), cache.pets.value)
        assertEquals(pet.id, cache.selectedPetId.value)
        assertEquals(pet.id, cache.lastActivePetId.value)
    }

    @Test
    fun `should preserve valid selection when replacing pet list`() {
        val cache = PetLocalCache()
        val first = testPet(id = "one")
        val second = testPet(id = "two")
        cache.setPets(listOf(first, second))
        cache.selectPet(second.id)

        cache.setPets(listOf(second, first))

        assertEquals(second.id, cache.selectedPetId.value)
        assertEquals(second.id, cache.lastActivePetId.value)
    }

    @Test
    fun `should fall back to first pet when selected pet is deleted`() {
        val cache = PetLocalCache()
        val first = testPet(id = "one")
        val second = testPet(id = "two")
        cache.setPets(listOf(first, second))
        cache.selectPet(second.id)

        cache.deletePet(second.id)

        assertEquals(listOf(first), cache.pets.value)
        assertEquals(first.id, cache.selectedPetId.value)
        assertEquals(first.id, cache.lastActivePetId.value)
    }

    @Test
    fun `should clear selection when final pet is deleted`() {
        val cache = PetLocalCache()
        val pet = testPet()
        cache.addPet(pet)

        cache.deletePet(pet.id)

        assertEquals(0, cache.pets.value.size)
        assertNull(cache.selectedPetId.value)
        assertNull(cache.lastActivePetId.value)
    }

    @Test
    fun `should clear pets and selections for logout`() {
        val cache = PetLocalCache()
        val pet = testPet()
        cache.addPet(pet)

        cache.clear()

        assertEquals(emptyList<com.thesis.fursight.core.model.Pet>(), cache.pets.value)
        assertNull(cache.selectedPetId.value)
        assertNull(cache.lastActivePetId.value)
    }
}
