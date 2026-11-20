package com.thesis.fursight.feature.vets.presentation.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.android.gms.maps.model.LatLng
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PremiumVetClinicCardTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun clinic_offers_directions_before_selection_without_phone_action() {
        val clinic = VetClinicUi("place-1", "Bayan Pet Clinic", "Manila", "1.2 km",
            LatLng(14.6, 121.0))
        var selections = 0
        var directions = 0
        composeRule.setContent {
            AppTheme {
                PremiumVetClinicCard(clinic, selected = false,
                    onClick = { selections++ }, onDirections = { directions++ })
            }
        }

        composeRule.onNodeWithText("Bayan Pet Clinic").performClick()
        composeRule.onNodeWithText("Get directions").performClick()
        composeRule.runOnIdle {
            assertEquals(1, selections)
            assertEquals(1, directions)
        }
        composeRule.onNodeWithText("Call").assertDoesNotExist()
    }
}
