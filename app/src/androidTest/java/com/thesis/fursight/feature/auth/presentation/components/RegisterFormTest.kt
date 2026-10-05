package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegisterFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                RegisterForm(
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onBackToLogin = {}
                )
            }
        }
    }

    @Test
    fun test_register_hides_checklist_when_password_empty() {
        setContent()

        composeRule
            .onNodeWithText("Password must be at least 8 characters")
            .assertDoesNotExist()
        composeRule
            .onNodeWithText("Letters and a number")
            .assertDoesNotExist()
        composeRule
            .onNodeWithText("An uppercase letter or a symbol")
            .assertDoesNotExist()
        composeRule.onNodeWithText("Weak").assertDoesNotExist()
    }

    @Test
    fun test_register_shows_only_length_rule_below_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("abc")

        composeRule
            .onNodeWithText("Password must be at least 8 characters")
            .assertExists()
        composeRule
            .onNodeWithText("Letters and a number")
            .assertDoesNotExist()
        composeRule
            .onNodeWithText("An uppercase letter or a symbol")
            .assertDoesNotExist()
        composeRule.onNodeWithText("Weak").assertDoesNotExist()
    }

    @Test
    fun test_register_starts_detection_at_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("fursight")

        composeRule
            .onNodeWithText("Password must be at least 8 characters")
            .assertExists()
        composeRule
            .onNodeWithText("Letters and a number")
            .assertExists()
        composeRule
            .onNodeWithText("An uppercase letter or a symbol")
            .assertExists()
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

    @Test
    fun test_register_shows_rejected_sign_up_error_inline() {
        val message = "Couldn't create the account. Please try again or sign in."
        composeRule.setContent {
            AppTheme {
                RegisterForm(
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onBackToLogin = {},
                    authError = message
                )
            }
        }

        composeRule.onNodeWithText(message).assertExists()
    }

    @Test
    fun test_register_shows_no_banner_when_there_is_no_message() {
        setContent()

        composeRule
            .onNodeWithText("Couldn't create the account. Please try again or sign in.")
            .assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Error").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Notice").assertDoesNotExist()
    }

    private fun fillEmail() {
        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("user@example.com")
    }

    private fun fillPasswordFields(password: String, confirm: String) {
        fillEmail()
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput(password)
        composeRule
            .onNode(hasSetTextAction() and hasText("Confirm password"))
            .performTextInput(confirm)
    }

    @Test
    fun test_register_disables_submit_below_eight_characters() {
        setContent()
        fillPasswordFields("fursig", "fursig")

        composeRule.onNodeWithText("Create account").assertIsNotEnabled()
    }

    @Test
    fun test_register_enables_submit_for_letter_only_eight_characters() {
        setContent()
        fillPasswordFields("abcdefgh", "abcdefgh")

        composeRule.onNodeWithText("Create account").assertIsEnabled()
    }

    @Test
    fun test_register_stays_disabled_when_confirm_password_differs() {
        setContent()
        fillPasswordFields("abcdefgh", "abcdefgi")

        composeRule.onNodeWithText("Create account").assertIsNotEnabled()
    }

    @Test
    fun test_register_remember_me_is_unchecked_by_default() {
        setContent()

        composeRule.onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun test_register_google_button_submits_false_by_default() {
        var googleRememberMe = true
        var rememberMe by mutableStateOf(false)
        composeRule.setContent {
            AppTheme {
                RegisterForm(
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = { value -> googleRememberMe = value },
                    onBackToLogin = {},
                    rememberMe = rememberMe,
                    onRememberMeChange = { rememberMe = it }
                )
            }
        }

        composeRule.onNodeWithText("Continue with Google").performClick()

        composeRule.runOnIdle { assertFalse(googleRememberMe) }
    }

    @Test
    fun test_register_google_button_respects_remember_me_when_enabled() {
        var googleRememberMe = false
        composeRule.setContent {
            AppTheme {
                RegisterForm(
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = { value -> googleRememberMe = value },
                    onBackToLogin = {},
                    rememberMe = true,
                    onRememberMeChange = {}
                )
            }
        }

        composeRule.onNodeWithText("Continue with Google").performClick()

        composeRule.runOnIdle { assertTrue(googleRememberMe) }
    }
}
