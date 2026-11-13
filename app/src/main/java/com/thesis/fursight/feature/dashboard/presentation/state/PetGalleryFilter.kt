package com.thesis.fursight.feature.dashboard.presentation.state

import com.thesis.fursight.core.model.Species

internal enum class PetGalleryFilter(val label: String) {
    ALL("All"),
    NEEDS_CARE("Needs care"),
    DOGS("Dogs"),
    CATS("Cats")
}

internal fun filterPetGallery(
    cards: List<PetCareCardState>,
    query: String,
    filter: PetGalleryFilter,
    state: PetHealthState? = null
): List<PetCareCardState> {
    val normalizedQuery = query.trim()
    return cards.filter { card ->
        val matchesQuery = normalizedQuery.isEmpty() ||
            card.pet.name.contains(normalizedQuery, ignoreCase = true) ||
            card.pet.breed.contains(normalizedQuery, ignoreCase = true)
        val matchesFilter = when (filter) {
            PetGalleryFilter.ALL -> true
            PetGalleryFilter.NEEDS_CARE ->
                card.priority == CarePriority.ATTENTION || card.priority == CarePriority.FOLLOW_UP
            PetGalleryFilter.DOGS -> card.pet.species == Species.DOG
            PetGalleryFilter.CATS -> card.pet.species == Species.CAT
        }
        matchesQuery && matchesFilter && (state == null || card.health?.state == state)
    }.let(::orderCardsByHealthState)
}
