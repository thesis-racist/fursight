package com.thesis.fursight.feature.pets.domain.model

import com.thesis.fursight.core.model.Species

data class BreedCatalog(
    val dogs: List<String>?,
    val cats: List<String>?
) {
    fun namesFor(species: Species): List<String> = when (species) {
        Species.DOG -> dogs
        Species.CAT -> cats
    }.orEmpty()
}
