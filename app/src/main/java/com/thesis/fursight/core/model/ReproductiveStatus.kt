package com.thesis.fursight.core.model

enum class ReproductiveStatus(val label: String) {
    SPAYED("Spayed"),
    NEUTERED("Neutered"),
    INTACT("Intact");

    /** Spayed is female-only and Neutered male-only; Intact fits both. Any status fits before a sex is chosen. */
    fun fitsSex(sex: String?): Boolean = when (this) {
        SPAYED -> sex != "Male"
        NEUTERED -> sex != "Female"
        INTACT -> true
    }

    companion object {
        fun fromName(name: String?): ReproductiveStatus? = entries.firstOrNull { it.name == name }
    }
}
