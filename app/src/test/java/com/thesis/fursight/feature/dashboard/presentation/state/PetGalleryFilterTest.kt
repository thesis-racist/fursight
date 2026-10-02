package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.Species
import com.thesis.fursight.test.testPet
import org.junit.Assert.assertEquals
import org.junit.Test

class PetGalleryFilterTest {
    private val cards = listOf(
        PetCareCardState(testPet(id = "dog", name = "Bella"), CarePriority.ATTENTION,
            "Check in", "Recent change", 90),
        PetCareCardState(testPet(id = "cat", name = "Milo", species = Species.CAT),
            CarePriority.ON_TRACK, "On track", "Recent logs", 10)
    )

    @Test
    fun `search and species filters narrow the gallery together`() {
        val result = filterPetGallery(cards, "Mi", PetGalleryFilter.CATS)

        assertEquals(listOf("cat"), result.map { it.pet.id })
    }

    @Test
    fun `needs care excludes on track pets`() {
        val result = filterPetGallery(cards, "", PetGalleryFilter.NEEDS_CARE)

        assertEquals(listOf("dog"), result.map { it.pet.id })
    }
}
