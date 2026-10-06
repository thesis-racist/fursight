package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
    fun test_reset_shows_only_length_rule_below_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("New password"))
            .performTextInput("short")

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
    fun test_reset_shows_strength_meter_at_eight_characters() {
        setContent()
        composeRule
            .onNode(hasSetTextAction() and hasText("New password"))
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

    private fun fillPasswordFields(password: String, confirm: String) {
        composeRule
            .onNode(hasSetTextAction() and hasText("New password"))
            .performTextInput(password)
        composeRule
            .onNode(hasSetTextAction() and hasText("Confirm password"))
            .performTextInput(confirm)
    }

    @Test
    fun test_reset_disables_submit_below_eight_characters() {
        setContent()
        fillPasswordFields("fursig", "fursig")

        composeRule.onNodeWithText("Reset Password").assertIsNotEnabled()
    }

    @Test
    fun test_reset_enables_submit_for_digit_only_eight_characters() {
        setContent()
        fillPasswordFields("12345678", "12345678")

        composeRule.onNodeWithText("Reset Password").assertIsEnabled()
    }

    @Test
    fun test_reset_stays_disabled_when_confirm_password_differs() {
        setContent()
        fillPasswordFields("12345678", "12345679")

        composeRule.onNodeWithText("Reset Password").assertIsNotEnabled()
    }


    @Test
    fun test_reset_shows_rejected_password_error_inline() {
        val message = "Couldn't update password. Please try again."
        composeRule.setContent {
            AppTheme {
                ForgotPasswordResetForm(
                    onSubmit = {},
                    onBackToLogin = {},
                    authError = message
                )
            }
        }

        composeRule.onNodeWithText(message).assertExists()
    }

    @Test
    fun test_reset_shows_no_banner_when_there_is_no_message() {
        setContent()

        composeRule
            .onNodeWithText("Couldn't update password. Please try again.")
            .assertDoesNotExist()
        composeRule
            .onNodeWithText(
                "If an account exists for this email, " +
                    "password reset instructions have been sent."
            )
            .assertDoesNotExist()
    }

    @Test
    fun test_reset_shows_neutral_notice_without_error_treatment() {
        val notice =
            "If an account exists for this email, " +
                "password reset instructions have been sent."
        composeRule.setContent {
            AppTheme {
                ForgotPasswordResetForm(
                    onSubmit = {},
                    onBackToLogin = {},
                    authNotice = notice
                )
            }
        }

        composeRule.onNodeWithText(notice).assertExists()
    }
}
