package com.thesis.fursight.feature.pets

import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.VaccineProducts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaccineProductsTest {
    @Test fun rabiesOffersMultipleManufacturers() {
        val names = VaccineProducts.suggestions("Rabies", "")
        assertTrue(names.containsAll(listOf("Rabisin", "Defensor", "Nobivac 1-Rabies")))
    }

    @Test fun queryMatchesWithinNamesIgnoringCaseAndWhitespace() {
        assertEquals(listOf("Nobivac 1-Rabies", "Nobivac 3-Rabies"),
            VaccineProducts.suggestions("Rabies", " NOBI "))
        assertEquals(listOf("Rabisin"), VaccineProducts.suggestions("Rabies", "bis"))
    }

    @Test fun dewormingOffersProductsNarrowedToThePetsSpecies() {
        val dog = VaccineProducts.suggestions(VaccineProducts.DEWORMING, "", Species.DOG)
        val cat = VaccineProducts.suggestions(VaccineProducts.DEWORMING, "", Species.CAT)
        assertTrue(dog.containsAll(listOf("Drontal Plus", "Milbemax")))
        assertTrue("Profender" !in dog && "Drontal Cat" !in dog)
        assertTrue(cat.containsAll(listOf("Profender", "Drontal Cat", "Milbemax")))
        assertTrue("Drontal Plus" !in cat)
    }

    @Test fun dewormingQueryMatchesWithinNamesAndNeverReturnsVaccines() {
        assertEquals(listOf("Drontal Plus"),
            VaccineProducts.suggestions(VaccineProducts.DEWORMING, " plus ", Species.DOG))
        assertTrue(VaccineProducts.suggestions(VaccineProducts.DEWORMING, "Rabisin", Species.DOG).isEmpty())
        assertTrue(VaccineProducts.suggestions("Rabies", "Drontal").isEmpty())
    }

    @Test fun productsAreScopedToVaccineType() {
        assertTrue(VaccineProducts.suggestions("DAPP", "Rabisin").isEmpty())
        assertTrue(VaccineProducts.suggestions("Other vaccine", "").isEmpty())
        assertTrue(VaccineProducts.suggestions("Rabies", "custom clinic product").isEmpty())
    }
}
