package com.thesis.fursight.feature.pets.domain.model

import com.thesis.fursight.core.model.Species
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaccineCatalogTest {
    @Test
    fun `references enrich standard choices and keep other last without duplicates`() {
        val basic = VaccineCatalog.forSpecies(Species.DOG)
        val remote = basic.first().copy(protectsAgainst = "Updated reference description")
        val expanded = VaccineOption("Canine influenza", "Canine influenza virus", "spark", true)
        val result = VaccineCatalog.withReferences(Species.DOG, listOf(remote, expanded, remote, basic.last()))

        org.junit.Assert.assertEquals("Updated reference description", result.first().protectsAgainst)
        org.junit.Assert.assertEquals("Other vaccine", result.last().name)
        org.junit.Assert.assertEquals(result.size, result.map { it.name }.toSet().size)
        assertTrue(result.any { it.name == "DAPP" })
        assertTrue(result.any { it.name == "Canine influenza" })
    }

    @Test
    fun `an unavailable reference list preserves the species basic choices`() {
        Species.entries.forEach { species ->
            org.junit.Assert.assertEquals(VaccineCatalog.forSpecies(species), VaccineCatalog.withReferences(species, emptyList()))
        }
    }

    @Test
    fun `dog catalog contains dog options without cat options`() {
        val names = VaccineCatalog.forSpecies(Species.DOG).map { it.name }

        assertTrue("Rabies" in names)
        assertTrue("DAPP" in names)
        assertFalse("FVRCP" in names)
    }

    @Test
    fun `cat catalog contains cat options without dog options`() {
        val names = VaccineCatalog.forSpecies(Species.CAT).map { it.name }

        assertTrue("Rabies" in names)
        assertTrue("FVRCP" in names)
        assertFalse("DAPP" in names)
    }
}
