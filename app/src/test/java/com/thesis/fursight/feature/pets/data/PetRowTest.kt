package com.thesis.fursight.feature.pets.data

import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.ReproductiveStatus
import com.thesis.fursight.core.model.Species
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetRowTest {
    private val pet = Pet(
        id = "pet-1", species = Species.CAT, name = "Mochi", breed = "Puspin",
        sex = "Female", birthDateMillis = 1_700_000_000_000L
    )

    @Test
    fun `reproductive status round trips through the pet row`() {
        val saved = pet.copy(reproductiveStatus = ReproductiveStatus.SPAYED)

        val row = saved.toPetRow("owner-1")

        assertEquals("SPAYED", row.reproductiveStatus)
        assertEquals(saved, row.toPet())
    }

    @Test
    fun `existing pet row without a status maps to an unset status`() {
        val row = PetRow(
            id = "pet-2", userId = "owner-1", species = "DOG", name = "Milo", breed = "Aspin",
            sex = "Male", birthDateMillis = 1L
        )

        assertNull(row.toPet().reproductiveStatus)
        assertNull(pet.toPetRow("owner-1").reproductiveStatus)
    }

    @Test
    fun `unknown stored status is treated as not set`() {
        val row = pet.toPetRow("owner-1").copy(reproductiveStatus = "SOMETHING_NEW")

        assertNull(row.toPet().reproductiveStatus)
    }
}
