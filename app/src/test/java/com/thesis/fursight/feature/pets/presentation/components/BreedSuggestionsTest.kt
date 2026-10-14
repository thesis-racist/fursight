package com.thesis.fursight.feature.pets.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BreedSuggestionsTest {

    private val catBreeds = listOf(
        "Bengal",
        "Maine Coon",
        "Persian",
        "Scottish Fold",
        "Siamese",
        "Siberian",
        "Singapura",
        "Somali",
        "Sphynx"
    )

    @Test
    fun `should match breeds by prefix like the product examples`() {
        assertEquals(
            listOf(
                "Scottish Fold",
                "Siamese",
                "Siberian",
                "Singapura",
                "Somali",
                "Sphynx"
            ),
            breedSuggestions("S", catBreeds)
        )

        assertEquals(
            listOf("Siamese", "Siberian", "Singapura"),
            breedSuggestions("Si", catBreeds)
        )
    }

    @Test
    fun `should ignore case when matching prefixes`() {
        assertEquals(
            listOf("Siamese", "Siberian", "Singapura"),
            breedSuggestions("sI", catBreeds)
        )
    }

    @Test
    fun `should not match breeds that only contain the query`() {
        assertTrue(breedSuggestions("amese", catBreeds).isEmpty())
    }

    @Test
    fun `should show the first suggestions when the query is blank`() {
        assertEquals(catBreeds, breedSuggestions("", catBreeds))
        assertEquals(catBreeds, breedSuggestions("   ", catBreeds))
    }

    @Test
    fun `should cap the number of suggestions`() {
        val manyBreeds = (1..15).map { index -> "Breed $index" }

        assertEquals(10, breedSuggestions("Breed", manyBreeds).size)
    }
}