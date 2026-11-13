package com.thesis.fursight.core.ui.logging

import com.thesis.fursight.R
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.logging.quicklog.AppetiteLevel
import com.thesis.fursight.core.ui.logging.quicklog.StoolLevel
import com.thesis.fursight.core.ui.logging.quicklog.petEmotionForCode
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
            R.drawable.dog_anxiety,
            energyEmotionIcon("ANXIETY", "Joyful zoomies after the walk", Species.DOG)
        )
    }

    @Test
    fun `retired love logs show as happy`() {
        assertEquals(R.drawable.dog_joy, energyEmotionIcon("LOVE", "🥰 Love (dog)", Species.DOG))
        assertEquals(PetEmotion.JOY, petEmotionForCode("LOVE"))
        assertEquals("Happy", dailyCheckLabel(LogType.ENERGY, "LOVE"))
    }

    @Test
    fun `history uses the same describing words as the pickers`() {
        assertEquals("Anxious", dailyCheckLabel(LogType.ENERGY, "ANXIETY"))
        assertEquals("Angry", dailyCheckLabel(LogType.ENERGY, "ANGER"))
        assertEquals("Sad", dailyCheckLabel(LogType.ENERGY, "FEAR"))
        assertEquals("Tired", dailyCheckLabel(LogType.ENERGY, "LETHARGIC"))
        assertEquals("Very poor", dailyCheckLabel(LogType.APPETITE, "VERY_POOR"))
        assertEquals("Blood present", dailyCheckLabel(LogType.STOOL, "BLOOD_PRESENT"))
        assertEquals(null, dailyCheckLabel(LogType.WEIGHT, null))
    }

    @Test
    fun `appetite reads excellent and very good without changing stored codes`() {
        assertEquals("Excellent", dailyCheckLabel(LogType.APPETITE, "VERY_GOOD"))
        assertEquals("Very good", dailyCheckLabel(LogType.APPETITE, "GOOD"))
        assertEquals(5, AppetiteLevel.VERY_GOOD.score)
        assertEquals(4, AppetiteLevel.GOOD.score)
    }

    @Test
    fun `older appetite words count as the saved label, a real note does not`() {
        assertEquals(true, isSavedCheckLabel(LogType.APPETITE, "GOOD", "Good"))
        assertEquals(true, isSavedCheckLabel(LogType.APPETITE, "GOOD", "Very good"))
        assertEquals(true, isSavedCheckLabel(LogType.APPETITE, "VERY_GOOD", "Very good"))
        assertEquals(true, isSavedCheckLabel(LogType.APPETITE, "VERY_GOOD", "Excellent"))
        assertEquals(false, isSavedCheckLabel(LogType.APPETITE, "LOW", "Good"))
        assertEquals(false, isSavedCheckLabel(LogType.APPETITE, "GOOD", "Ate all of it"))
        assertEquals(true, isSavedCheckLabel(LogType.STOOL, "SOFT", "Soft"))
        assertEquals(false, isSavedCheckLabel(LogType.WEIGHT, null, "4.2 kg"))
    }

    @Test
    fun `notes saved with the new words still find their icon`() {
        assertEquals(R.drawable.cat_anxiety, energyEmotionIcon(null, "🙀 Anxious (cat)", Species.CAT))
        assertEquals(R.drawable.dog_anger, energyEmotionIcon(null, "😠 Angry (dog)", Species.DOG))
        assertEquals(R.drawable.dog_joy, energyEmotionIcon(null, "😄 Happy (dog)", Species.DOG))
    }

    @Test
    fun `pickers run in the owner's order and offer no love`() {
        assertEquals(
            listOf("VERY_GOOD", "GOOD", "NORMAL", "LOW", "VERY_POOR"),
            AppetiteLevel.entries.map { it.name }
        )
        assertEquals(
            listOf("Excellent", "Very good", "Normal", "Low", "Very poor"),
            AppetiteLevel.entries.map { it.label }
        )
        assertEquals(
            listOf("NORMAL", "SOFT", "HARD", "LOOSE", "MUCUS_PRESENT", "DIARRHEA", "BLOOD_PRESENT"),
            StoolLevel.entries.map { it.name }
        )
        assertEquals(
            listOf("Happy", "Energetic", "Anxious", "Sad", "Angry", "Tired"),
            PetEmotion.entries.map { it.label }
        )
    }

    @Test
    fun `should keep showing the right icon for logs saved with old labels`() {
        assertEquals(
            R.drawable.cat_sad,
            energyEmotionIcon(null, "😿 Fear (cat)", Species.CAT)
        )
        assertEquals(
            R.drawable.dog_joy,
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
