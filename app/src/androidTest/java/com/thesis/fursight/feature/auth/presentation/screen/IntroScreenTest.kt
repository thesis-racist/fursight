package com.thesis.fursight.feature.auth.presentation.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IntroScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var created = 0
    private var haveAccount = 0

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                IntroScreen(
                    onCreateAccount = { created++ },
                    onHaveAccount = { haveAccount++ }
                )
            }
        }
    }

    @Test
    fun steps_through_three_slides_before_offering_account_actions() {
        setContent()

        composeRule.onNodeWithText("Care that feels like home").assertIsDisplayed()
        composeRule.onNodeWithText("Create account").assertDoesNotExist()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTextCount("Stay on top of their health") == 1
        }
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTextCount("Find help close by") == 1
        }
        composeRule.onNodeWithText("Create account").performClick()
        composeRule.onNodeWithText("I already have an account").performClick()

        assertEquals(1, created)
        assertEquals(1, haveAccount)
    }
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(
    text: String
): Int = onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size
