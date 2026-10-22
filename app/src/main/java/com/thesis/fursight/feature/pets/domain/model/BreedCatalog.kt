package com.thesis.fursight.feature.pets.domain.model

import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.model.BreedWeightRange

data class BreedCatalog(
    val dogs: List<String>?,
    val cats: List<String>?,
    val dogWeightRanges: Map<String, BreedWeightRange> = emptyMap(),
    val catWeightRanges: Map<String, BreedWeightRange> = emptyMap()
) {
    fun namesFor(species: Species): List<String> = when (species) {
        Species.DOG -> dogs
        Species.CAT -> cats
    }.orEmpty()

    fun weightRangeFor(species: Species, breed: String): BreedWeightRange? {
        val ranges = when (species) {
            Species.DOG -> dogWeightRanges
            Species.CAT -> catWeightRanges
        }
        return ranges.entries.firstOrNull { it.key.equals(breed.trim(), ignoreCase = true) }?.value
    }
}
