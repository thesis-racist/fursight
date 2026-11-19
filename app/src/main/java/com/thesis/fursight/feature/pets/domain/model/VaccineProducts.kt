package com.thesis.fursight.feature.pets.domain.model

import com.thesis.fursight.core.model.Species

/**
 * Record-entry suggestions, not treatment recommendations or a complete local product registry.
 * Names checked against manufacturer catalogues on 2026-11-16:
 * https://www.boehringer-ingelheim.com/animal-health/products/rabisin-imrab
 * https://www.zoetis.co.za/_locale-assets/pdf/defensor.pdf
 * https://www.merck-animal-health-usa.com/products/
 * https://animalhealth.boehringer-ingelheim.com/pets/feline/products/vaccines/purevax
 * Deworming names: Drontal Plus, Milbemax and Profender were checked against retailer and
 * manufacturer listings on 2026-11-16; the rest are widely sold brands not yet checked against a
 * Philippine registry (see AGENTS.md). Species limits follow the product's labelled animal.
 * Users may always enter the exact name from their card.
 */
object VaccineProducts {
    /** The record-type key the form uses to ask for deworming product suggestions. */
    const val DEWORMING = "Deworming"

    private val dewormers = listOf(
        Dewormer("Drontal Plus", setOf(Species.DOG)),
        Dewormer("Drontal Cat", setOf(Species.CAT)),
        Dewormer("Milbemax", setOf(Species.DOG, Species.CAT)),
        Dewormer("Panacur", setOf(Species.DOG)),
        Dewormer("Nexgard Spectra", setOf(Species.DOG)),
        Dewormer("Simparica Trio", setOf(Species.DOG)),
        Dewormer("Revolution", setOf(Species.DOG, Species.CAT)),
        Dewormer("Profender", setOf(Species.CAT))
    )

    private class Dewormer(val name: String, val species: Set<Species>)

    private val products = mapOf(
        "Rabies" to listOf("Defensor", "Defensor 1", "Defensor 3", "Imrab", "Nobivac 1-Rabies", "Nobivac 3-Rabies", "Rabisin"),
        "DAPP" to listOf("Nobivac Edge DAPPv+L4", "Nobivac Canine 1-DAPPvL2+Cv"),
        "Leptospirosis" to listOf("Nobivac Edge DAPPv+L4", "Nobivac Canine 1-DAPPvL2+Cv"),
        "Bordetella" to listOf("Nobivac Intra-Trac 3 ADT"),
        "FVRCP" to listOf("Nobivac Feline 1-HCPCh+FeLV", "Purevax Feline 3 (RCP)"),
        "FeLV" to listOf("Nobivac Feline 1-HCPCh+FeLV", "Purevax Recombinant FeLV")
    )

    /** [species] only narrows deworming names; vaccines are listed by their type. */
    fun suggestions(vaccineType: String, query: String, species: Species? = null): List<String> {
        val names = if (vaccineType == DEWORMING) {
            dewormers.filter { species == null || species in it.species }.map { it.name }
        } else {
            products[vaccineType].orEmpty()
        }
        return names.filter { it.contains(query.trim(), ignoreCase = true) }.take(8)
    }
}
