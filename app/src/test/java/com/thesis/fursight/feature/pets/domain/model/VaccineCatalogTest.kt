package com.thesis.fursight.feature.pets.domain.model

import com.thesis.fursight.core.model.Species
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaccineCatalogTest {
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
