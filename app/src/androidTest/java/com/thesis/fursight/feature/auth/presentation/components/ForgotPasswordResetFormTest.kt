package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class ForgotPasswordResetFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                ForgotPasswordResetForm(
                    onSubmit = {},
                    onBackToLogin = {}
                )
            }
        }
    }

    @Test
    fun test_reset_shows_length_hint_below_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("New password"))
            .performTextInput("short")

        composeRule
            .onNodeWithText("Password should have at least 8 characters.")
            .assertExists()
        composeRule.onNodeWithText("Weak").assertDoesNotExist()
    }

    @Test
    fun test_reset_shows_strength_meter_at_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("New password"))
            .performTextInput("fursight")

        composeRule
            .onNodeWithText("Password should have at least 8 characters.")
            .assertDoesNotExist()
        composeRule.onNodeWithText("Weak").assertExists()
    }

    @Test
    fun test_reset_still_shows_password_mismatch() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("New password"))
            .performTextInput("fursight")
        composeRule
            .onNode(hasSetTextAction() and hasText("Confirm password"))
            .performTextInput("different")

        composeRule.onNodeWithText("Passwords do not match").assertExists()
    }
}
