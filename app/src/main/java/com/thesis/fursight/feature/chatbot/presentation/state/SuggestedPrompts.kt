package com.thesis.fursight.feature.chatbot.presentation.state

import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species

internal fun suggestedPromptsFor(
    pets: List<Pet>,
    selectedPetIds: Set<String>
): List<String> {
    val focus = pets.filter { it.id in selectedPetIds }.ifEmpty { pets }
    return when (focus.size) {
        1 -> singlePetPrompts(focus.first())
        else -> generalPrompts(subjectFor(focus))
    }
}

private fun singlePetPrompts(pet: Pet): List<String> {
    val name = pet.name
    return buildList {
        add("Summarise $name's recent health logs")
        add("Which vaccines or deworming does $name still need?")
        add("How has $name's appetite and energy been?")
        add(
            when (pet.species) {
                Species.DOG -> "How much exercise is right for $name?"
                Species.CAT -> "What should I watch for in $name's litter habits?"
            }
        )
        add("What warning signs should I watch for in $name?")
    }
}

private fun generalPrompts(subject: String): List<String> = listOf(
    "Summarise recent health logs for $subject",
    "Which vaccines or deworming does $subject still need?",
    "Appetite and energy trends for $subject",
    "What should I watch for in $subject?"
)

private fun subjectFor(focus: List<Pet>): String = when {
    focus.isEmpty() -> "my pet"
    else -> "my pets"
}