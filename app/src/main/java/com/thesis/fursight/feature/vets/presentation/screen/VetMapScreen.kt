package com.thesis.fursight.feature.vets.presentation.screen

import androidx.compose.runtime.Composable

@Composable
fun VetMapScreen(initialRadiusMeters: Int = 5_000, allowExternalDirections: Boolean = true) {
    PremiumVetMapScreen(
        initialRadiusMeters = initialRadiusMeters,
        allowExternalDirections = allowExternalDirections
    )
}
