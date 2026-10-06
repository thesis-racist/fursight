package com.thesis.fursight.feature.chatbot.presentation.state

import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestedPromptsTest {

    private fun pet(id: String, name: String, species: Species = Species.DOG) = Pet(
        id = id,
        species = species,
        name = name,
        breed = "Mixed",
        sex = "Male",
        birthDateMillis = 0L
    )

    @Test
    fun `single selected pet yields personalised prompts`() {
        val prompts = suggestedPromptsFor(listOf(pet("p1", "Bella")), setOf("p1"))

        assertTrue(prompts.any { it.contains("Bella") })
        assertTrue(prompts.any { it.contains("health logs") })
        assertTrue(prompts.any { it.contains("vaccines") })
        assertTrue(prompts.any { it.contains("appetite") })
    }

    @Test
    fun `dog gets an exercise prompt`() {
        val prompts = suggestedPromptsFor(listOf(pet("p1", "Rex", Species.DOG)), setOf("p1"))

        assertTrue(prompts.any { it.contains("exercise") })
    }

    @Test
    fun `cat gets a litter habit prompt`() {
        val prompts = suggestedPromptsFor(listOf(pet("p1", "Mia", Species.CAT)), setOf("p1"))

        assertTrue(prompts.any { it.contains("litter") })
        assertTrue(prompts.none { it.contains("exercise") })
    }

    @Test
    fun `no selection falls back to every pet and stays general`() {
        val prompts = suggestedPromptsFor(
            listOf(pet("p1", "Bella"), pet("p2", "Mia", Species.CAT)),
            emptySet()
        )

        assertTrue(prompts.all { it.contains("my pets") })
        assertTrue(prompts.none { it.contains("Bella") })
    }

    @Test
    fun `multiple selected pets stay general`() {
        val prompts = suggestedPromptsFor(
            listOf(pet("p1", "Bella"), pet("p2", "Rex")),
            setOf("p1", "p2")
        )

        assertTrue(prompts.all { it.contains("my pets") })
    }

    @Test
    fun `single pet present without selection is still personalised`() {
        val prompts = suggestedPromptsFor(listOf(pet("p1", "Bella")), emptySet())

        assertTrue(prompts.any { it.contains("Bella") })
    }

    @Test
    fun `unknown selection ids fall back to the only pet`() {
        val prompts = suggestedPromptsFor(listOf(pet("p1", "Bella")), setOf("missing"))

        assertTrue(prompts.any { it.contains("Bella") })
        assertTrue(prompts.none { it.contains("my pets") })
    }

    @Test
    fun `no pets at all still returns usable prompts`() {
        val prompts = suggestedPromptsFor(emptyList(), emptySet())

        assertEquals(4, prompts.size)
        assertTrue(prompts.all { it.contains("my pet") })
    }
}