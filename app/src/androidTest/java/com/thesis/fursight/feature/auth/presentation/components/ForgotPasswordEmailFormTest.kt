package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class ForgotPasswordEmailFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent() {
        composeRule.setContent {
            AppTheme {
                ForgotPasswordEmailForm(
                    onSubmit = {},
                    onBackToLogin = {}
                )
            }
        }
    }

    @Test
    fun test_forgot_email_shows_send_failure_inline() {
        val message = "No internet connection. Check your connection and try again."
        composeRule.setContent {
            AppTheme {
                ForgotPasswordEmailForm(
                    onSubmit = {},
                    onBackToLogin = {},
                    authError = message
                )
            }
        }

        composeRule.onNodeWithText(message).assertExists()
        composeRule.onNodeWithContentDescription("Error").assertExists()
        composeRule.onNodeWithContentDescription("Notice").assertDoesNotExist()
    }

    @Test
    fun test_forgot_email_shows_neutral_notice_after_sending() {
        val notice =
            "If an account exists for this email, " +
                "password reset instructions have been sent."
        composeRule.setContent {
            AppTheme {
                ForgotPasswordEmailForm(
                    onSubmit = {},
                    onBackToLogin = {},
                    authNotice = notice
                )
            }
        }

        composeRule.onNodeWithText(notice).assertExists()
        composeRule.onNodeWithContentDescription("Notice").assertExists()
        composeRule.onNodeWithContentDescription("Error").assertDoesNotExist()
    }

    @Test
    fun test_forgot_email_shows_no_banner_when_there_is_no_message() {
        setContent()

        composeRule
            .onNodeWithText(
                "If an account exists for this email, " +
                    "password reset instructions have been sent."
            )
            .assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Error").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Notice").assertDoesNotExist()
    }

    @Test
    fun test_forgot_email_shows_countdown_and_blocks_resend() {
        composeRule.setContent {
            AppTheme {
                ForgotPasswordEmailForm(
                    onSubmit = {},
                    onBackToLogin = {},
                    resendSecondsRemaining = 42
                )
            }
        }

        composeRule.onNodeWithText("Send Reset Code (42s)").assertIsNotEnabled()
        composeRule.onNodeWithText("Send Reset Code").assertDoesNotExist()
    }

    @Test
    fun test_forgot_email_enables_send_when_no_cooldown() {
        setContent()

        composeRule.onNodeWithText("Send Reset Code").assertExists()
    }
}