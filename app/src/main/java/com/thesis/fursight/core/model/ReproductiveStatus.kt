package com.thesis.fursight.core.model

enum class ReproductiveStatus(val label: String) {
    SPAYED("Spayed"),
    NEUTERED("Neutered"),
    INTACT("Intact");

    companion object {
        fun fromName(name: String?): ReproductiveStatus? = entries.firstOrNull { it.name == name }
    }
}
