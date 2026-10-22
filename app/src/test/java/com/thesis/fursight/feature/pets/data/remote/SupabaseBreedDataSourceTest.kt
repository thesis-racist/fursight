package com.thesis.fursight.feature.pets.data.remote

import kotlinx.serialization.SerializationException
import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.core.model.Species
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SupabaseBreedDataSourceTest {

    @Test
    fun `should parse dog and cat breed catalogs`() {
        val catalog = parseBreedCatalog(
            """
            {"dogs":["Aspin","Beagle"],"cats":["Puspin","Siamese"],"dog_weight_ranges":{"Beagle":{"minimum_kg":9,"maximum_kg":14}},"cat_weight_ranges":{"Siamese":{"minimum_kg":2.5,"maximum_kg":6.5}}}
            """.trimIndent()
        )

        assertEquals(listOf("Aspin", "Beagle"), catalog.dogs)
        assertEquals(listOf("Puspin", "Siamese"), catalog.cats)
        assertEquals(BreedWeightRange(9.0, 14.0), catalog.weightRangeFor(Species.DOG, "beagle"))
        assertEquals(BreedWeightRange(2.5, 6.5), catalog.weightRangeFor(Species.CAT, "Siamese"))
    }

    @Test
    fun `should map missing species lists to null for fallback`() {
        val catalog = parseBreedCatalog(
            """
            {"dogs":null,"cats":["Siamese"]}
            """.trimIndent()
        )

        assertNull(catalog.dogs)
        assertEquals(listOf("Siamese"), catalog.cats)
    }

    @Test
    fun `should reject malformed payloads`() {
        assertThrows(SerializationException::class.java) {
            parseBreedCatalog("not-json")
        }
    }
}
