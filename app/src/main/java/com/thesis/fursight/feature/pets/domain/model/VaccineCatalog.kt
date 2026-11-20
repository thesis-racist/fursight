package com.thesis.fursight.feature.pets.domain.model

import com.thesis.fursight.core.model.Species

data class VaccineOption(
    val name: String,
    val protectsAgainst: String,
    val icon: String,
    val discussWithVet: Boolean = false,
    val guidance: VaccineGuidance? = null
)

data class VaccineGuidance(
    val category: String,
    val summary: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val sourceVersion: String,
)

object VaccineCatalog {
    const val REFERENCE_URL = "https://www.merckvetmanual.com/management-and-nutrition/" +
        "preventative-health-care-and-husbandry-in-small-animals/preventative-health-care-for-small-animals"

    fun withReferences(species: Species, references: List<VaccineOption>): List<VaccineOption> {
        val basic = forSpecies(species)
        val referenceNames = references.map { it.name }.toSet()
        return (references.filter { it.name != "Other vaccine" } +
            basic.dropLast(1).filter { it.name !in referenceNames }).distinctBy { it.name } + basic.last()
    }

    fun forSpecies(species: Species): List<VaccineOption> = when (species) {
        Species.DOG -> listOf(
            VaccineOption("Rabies", "Rabies virus", "shield"),
            VaccineOption("DAPP", "Distemper, adenovirus, parainfluenza and parvovirus", "dots"),
            VaccineOption("Leptospirosis", "Leptospirosis", "drop", discussWithVet = true),
            VaccineOption("Bordetella", "Bordetella bronchiseptica", "spark", discussWithVet = true),
            VaccineOption("Other vaccine", "Use the name on your vet's record", "spark", discussWithVet = true)
        )
        Species.CAT -> listOf(
            VaccineOption("Rabies", "Rabies virus", "shield"),
            VaccineOption("FVRCP", "Panleukopenia, herpesvirus and calicivirus", "dots"),
            VaccineOption("FeLV", "Feline leukemia virus", "spark", discussWithVet = true),
            VaccineOption("Other vaccine", "Use the name on your vet's record", "spark", discussWithVet = true)
        )
    }
}
