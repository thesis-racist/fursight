package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class RegisterFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                RegisterForm(
                    onCreateAccount = { _, _ -> },
                    onGoogleSignIn = {},
                    onBackToLogin = {}
                )
            }
        }
    }

    @Test
    fun test_register_shows_no_hint_or_meter_when_password_empty() {
        setContent()

        composeRule
            .onNodeWithText("Password should have at least 8 characters.")
            .assertDoesNotExist()
        composeRule.onNodeWithText("Weak").assertDoesNotExist()
    }

    @Test
    fun test_register_shows_length_hint_below_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("abc")

        composeRule
            .onNodeWithText("Password should have at least 8 characters.")
            .assertExists()
        composeRule.onNodeWithText("Weak").assertDoesNotExist()
    }

    @Test
    fun test_register_starts_detection_at_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("fursight")

        composeRule
            .onNodeWithText("Password should have at least 8 characters.")
            .assertDoesNotExist()
        composeRule.onNodeWithText("Weak").assertExists()
    }

    @Test
    fun test_register_progresses_strength_labels() {
        setContent()
        val passwordField =
            composeRule.onNode(hasSetTextAction() and hasText("Password"))

        passwordField.performTextInput("fursight")
        composeRule.onNodeWithText("Weak").assertExists()

        passwordField.performTextInput("9")
        composeRule.onNodeWithText("Moderate").assertExists()
        composeRule.onNodeWithText("Weak").assertDoesNotExist()

        passwordField.performTextInput("!")
        composeRule.onNodeWithText("Strong").assertExists()
        composeRule.onNodeWithText("Moderate").assertDoesNotExist()
    }

    @Test
    fun test_register_still_shows_password_mismatch() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("fursight")
        composeRule
            .onNode(hasSetTextAction() and hasText("Confirm password"))
            .performTextInput("fursight99")

        composeRule.onNodeWithText("Passwords do not match").assertExists()
    }
}
