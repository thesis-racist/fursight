package com.thesis.fursight.feature.pets.data.remote

import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SupabaseBreedDataSourceTest {

    @Test
    fun `should parse dog and cat breed catalogs`() {
        val catalog = parseBreedCatalog(
            """
            {"dogs":["Aspin","Beagle"],"cats":["Puspin","Siamese"]}
            """.trimIndent()
        )

        assertEquals(listOf("Aspin", "Beagle"), catalog.dogs)
        assertEquals(listOf("Puspin", "Siamese"), catalog.cats)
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
