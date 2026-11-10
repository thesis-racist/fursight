package com.thesis.fursight.core.ui.logging.quicklog

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.thesis.fursight.R
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species

internal data class EmotionUiModel(
    val emotion: PetEmotion,
    val title: String,
    val description: String,
    val accent: Color
)

internal data class AppetiteUiModel(
    val level: AppetiteLevel,
    val title: String,
    val subtitle: String,
    @DrawableRes val iconRes: Int
)

internal data class StoolUiModel(
    val level: StoolLevel,
    val title: String,
    val subtitle: String,
    @DrawableRes val iconRes: Int
)

internal fun emotionUiModel(emotion: PetEmotion): EmotionUiModel = when (emotion) {
    PetEmotion.JOY -> EmotionUiModel(
        emotion = emotion,
        title = "Joy",
        description = "Playful, relaxed, and feeling good.",
        accent = Color(0xFFFFC857)
    )
    PetEmotion.FEAR -> EmotionUiModel(
        emotion = emotion,
        title = "Sad",
        description = "Down, uneasy, or needing comfort.",
        accent = Color(0xFF7AA2F7)
    )
    PetEmotion.ENERGETIC -> EmotionUiModel(
        emotion = emotion,
        title = "Energetic",
        description = "Zoomies, bouncy, and ready to play.",
        accent = Color(0xFF6FCF97)
    )
    PetEmotion.ANGER -> EmotionUiModel(
        emotion = emotion,
        title = "Anger",
        description = "Irritated, defensive, or tense.",
        accent = Color(0xFFE57373)
    )
    PetEmotion.ANXIETY -> EmotionUiModel(
        emotion = emotion,
        title = "Anxiety",
        description = "Restless, worried, or stressed.",
        accent = Color(0xFF9FA8DA)
    )
    PetEmotion.LETHARGIC -> EmotionUiModel(
        emotion = emotion,
        title = "Tired",
        description = "Sluggish, sleepy, or low on energy.",
        accent = Color(0xFF8C9BB8)
    )
    PetEmotion.LOVE -> EmotionUiModel(
        emotion = emotion,
        title = "Love",
        description = "Clingy, sweet, and seeking comfort.",
        accent = Color(0xFFF48FB1)
    )
}

internal fun appetiteUiModel(level: AppetiteLevel): AppetiteUiModel = when (level) {
    AppetiteLevel.VERY_POOR -> AppetiteUiModel(
        level = level,
        title = "Very poor",
        subtitle = "Barely ate or refused food",
        iconRes = R.drawable.ic_appetite_very_poor
    )
    AppetiteLevel.LOW -> AppetiteUiModel(
        level = level,
        title = "Low",
        subtitle = "Ate only a small amount",
        iconRes = R.drawable.ic_appetite_low
    )
    AppetiteLevel.NORMAL -> AppetiteUiModel(
        level = level,
        title = "Normal",
        subtitle = "Usual appetite today",
        iconRes = R.drawable.ic_appetite_normal
    )
    AppetiteLevel.GOOD -> AppetiteUiModel(
        level = level,
        title = "Good",
        subtitle = "Ate well without concern",
        iconRes = R.drawable.ic_appetite_good
    )
    AppetiteLevel.VERY_GOOD -> AppetiteUiModel(
        level = level,
        title = "Very good",
        subtitle = "Strong appetite today",
        iconRes = R.drawable.ic_appetite_very_good
    )
}

internal fun stoolUiModel(level: StoolLevel): StoolUiModel = when (level) {
    StoolLevel.NORMAL -> StoolUiModel(
        level = level,
        title = "Normal",
        subtitle = "Healthy and expected",
        iconRes = R.drawable.ic_stool_normal
    )
    StoolLevel.SOFT -> StoolUiModel(
        level = level,
        title = "Soft",
        subtitle = "Softer than usual",
        iconRes = R.drawable.ic_stool_soft
    )
    StoolLevel.LOOSE -> StoolUiModel(
        level = level,
        title = "Loose",
        subtitle = "Less formed than normal",
        iconRes = R.drawable.ic_stool_loose
    )
    StoolLevel.DIARRHEA -> StoolUiModel(
        level = level,
        title = "Diarrhea",
        subtitle = "Watery or frequent stool",
        iconRes = R.drawable.ic_stool_diarrhea
    )
    StoolLevel.HARD -> StoolUiModel(
        level = level,
        title = "Hard",
        subtitle = "Dry or difficult to pass",
        iconRes = R.drawable.ic_stool_hard
    )
    StoolLevel.BLOOD_PRESENT -> StoolUiModel(
        level = level,
        title = "Blood present",
        subtitle = "Visible blood noticed",
        iconRes = R.drawable.ic_stool_blood
    )
    StoolLevel.MUCUS_PRESENT -> StoolUiModel(
        level = level,
        title = "Mucus present",
        subtitle = "Visible mucus noticed",
        iconRes = R.drawable.ic_stool_mucus
    )
}

internal fun emotionImageRes(
    pet: Pet,
    emotion: PetEmotion
): Int = emotionImageRes(pet.species, emotion)

internal fun emotionImageRes(
    species: Species,
    emotion: PetEmotion
): Int {
    return when (species) {
        Species.CAT -> when (emotion) {
            PetEmotion.JOY -> R.drawable.cat_joy
            PetEmotion.LOVE -> R.drawable.cat_love
            PetEmotion.FEAR -> R.drawable.cat_sad
            PetEmotion.ANXIETY -> R.drawable.cat_anxiety
            PetEmotion.ENERGETIC -> R.drawable.cat_energetic
            PetEmotion.ANGER -> R.drawable.cat_anger
            PetEmotion.LETHARGIC -> R.drawable.cat_tired
        }

        Species.DOG -> when (emotion) {
            PetEmotion.JOY -> R.drawable.dog_joy
            PetEmotion.LOVE -> R.drawable.dog_love
            PetEmotion.FEAR -> R.drawable.dog_sad
            PetEmotion.ANXIETY -> R.drawable.dog_anxiety
            PetEmotion.ENERGETIC -> R.drawable.dog_energetic
            PetEmotion.ANGER -> R.drawable.dog_anger
            PetEmotion.LETHARGIC -> R.drawable.dog_tired
        }
    }
}

internal fun energyIconResForSpecies(species: Species): Int = when (species) {
    Species.DOG -> R.drawable.ic_energy_dog
    Species.CAT -> R.drawable.ic_energy_cat
}