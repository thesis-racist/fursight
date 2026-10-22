package com.thesis.fursight.core.ui.logging

import com.thesis.fursight.R
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.quicklog.PetEmotion
import com.thesis.fursight.core.ui.logging.quicklog.emotionImageRes
import org.junit.Assert.assertEquals
import org.junit.Test

class LogDisplaySupportTest {

    @Test
    fun `should pick the mood icon from the stored category code`() {
        assertEquals(
            R.drawable.cat_energetic,
            energyEmotionIcon("ENERGETIC", "😸 Energetic (cat)", Species.CAT)
        )
        assertEquals(
            R.drawable.dog_sad,
            energyEmotionIcon("FEAR", "😢 Sad (dog)", Species.DOG)
        )
    }

    @Test
    fun `should prefer the category code over misleading note text`() {
        assertEquals(
            R.drawable.dog_love,
            energyEmotionIcon("LOVE", "Joyful zoomies after the walk", Species.DOG)
        )
    }

    @Test
    fun `should keep showing the right icon for logs saved with old labels`() {
        assertEquals(
            R.drawable.cat_sad,
            energyEmotionIcon(null, "😿 Fear (cat)", Species.CAT)
        )
        assertEquals(
            R.drawable.dog_love,
            energyEmotionIcon(null, "🥰 Affection (dog)", Species.DOG)
        )
    }

    @Test
    fun `should fall back to the energy tile when the mood is unknown`() {
        assertEquals(
            R.drawable.ic_energy_cat,
            energyEmotionIcon(null, "Slept most of the day", Species.CAT)
        )
        assertEquals(
            R.drawable.ic_energy_dog,
            energyEmotionIcon("UNKNOWN", "", null)
        )
    }

    @Test
    fun `should give every mood its own icon for each species`() {
        Species.entries.forEach { species ->
            val icons = PetEmotion.entries.map { emotionImageRes(species, it) }
            assertEquals(PetEmotion.entries.size, icons.toSet().size)
        }
    }
}
