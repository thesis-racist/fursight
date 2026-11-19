package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.dashboard.domain.model.FuriAssessment
import com.thesis.fursight.feature.dashboard.domain.model.FuriPetStatus
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetHealthState
import com.thesis.fursight.feature.dashboard.presentation.state.PetTone
import com.thesis.fursight.feature.dashboard.presentation.state.ToneDirection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FuriAssessmentTest {
    @get:Rule val compose = createComposeRule()

    @Test fun assessmentOnlyStartsAfterSharingIsConfirmed() {
        var requested = 0
        compose.setContent {
            AppTheme {
                FuriAssessmentAction("Kobe", state = null, onAssess = { requested++ })
            }
        }
        compose.onNodeWithText("Get Furi assessment").performClick()
        compose.onNodeWithText("Ask Furi about Kobe?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(0, requested) }
        compose.onNodeWithText("Get Furi assessment").performClick()
        compose.onNodeWithText("Ask Furi").performClick()
        compose.runOnIdle { assertEquals(1, requested) }
    }

    @Test fun automaticReviewShowsProgressUntilTheAssessmentIsReady() {
        val assessment = FuriAssessment(FuriPetStatus.FOR_MONITORING, "Lower appetite.", "Log appetite.")
        val state = mutableStateOf<FuriAssessmentState>(FuriAssessmentState.Loading)
        compose.setContent {
            AppTheme {
                FuriAssessmentAction("Kobe", state = state.value, onAssess = {})
            }
        }
        compose.onNodeWithText("Furi is reviewing Kobe’s care").assertIsDisplayed()
        compose.onNodeWithText("Get Furi assessment").assertDoesNotExist()
        compose.runOnIdle { state.value = FuriAssessmentState.Ready(assessment) }
        compose.onNodeWithText("Refresh Furi assessment").assertIsDisplayed()
        compose.onNodeWithText("Furi is reviewing Kobe’s care").assertDoesNotExist()
    }

    @Test fun profileAndHomeShowTheSameAssessmentAndNextStep() {
        val card = PetCareCardState(
            pet = Pet("kobe", Species.DOG, "Kobe", "Beagle", "Male", 0),
            priority = CarePriority.ON_TRACK,
            headline = "",
            detail = "",
            sortScore = 0,
            health = PetTone(62, 1f, PetHealthState.RECOVERING, ToneDirection.RISING, null, 0, emptyList(), 1),
            furiAssessment = FuriAssessment(
                FuriPetStatus.FOR_MONITORING,
                "Kobe’s appetite was lower in the last check-in.",
                "Log appetite at the next meal.",
                "Normal appetite was logged after the earlier concern."
            )
        )
        var opened = false
        compose.setContent {
            AppTheme {
                Column {
                    PetCareStatusPanel(card, onAction = {})
                    FuriHomeRecommendation(card, onOpenProfile = { opened = true })
                }
            }
        }
        compose.onNodeWithText("Recovering").assertIsDisplayed()
        compose.onNodeWithText("Furi suggests").assertIsDisplayed()
        compose.onNodeWithText("Normal appetite was logged after the earlier concern.").assertIsDisplayed()
        compose.onNodeWithText("Kobe · Recovering").assertIsDisplayed()
        assertEquals(2, compose.onAllNodesWithText("Log appetite at the next meal.").fetchSemanticsNodes().size)
        compose.onNodeWithText("View on profile").performClick()
        compose.runOnIdle { assertEquals(true, opened) }
    }
}
