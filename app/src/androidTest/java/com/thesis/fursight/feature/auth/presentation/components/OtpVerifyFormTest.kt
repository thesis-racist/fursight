package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class OtpVerifyFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val hintText = "Didn't get a code? Try logging in."

    private fun setContent(showSignInHint: Boolean) {
        composeRule.setContent {
            AppTheme {
                OtpVerifyForm(
                    email = "owner@example.com",
                    isSixDigit = true,
                    onVerify = {},
                    onResend = {},
                    onChangeEmail = {},
                    onBackToLogin = {},
                    showSignInHint = showSignInHint
                )
            }
        }
    }

    private fun setContentWithCooldown(seconds: Int) {
        composeRule.setContent {
            AppTheme {
                OtpVerifyForm(
                    email = "owner@example.com",
                    isSixDigit = true,
                    onVerify = {},
                    onResend = {},
                    onChangeEmail = {},
                    onBackToLogin = {},
                    resendSecondsRemaining = seconds
                )
            }
        }
    }

    @Test
    fun test_otp_shows_sign_in_hint_when_registration_hint_enabled() {
        setContent(showSignInHint = true)

        composeRule.onNodeWithText(hintText).assertIsDisplayed()
    }

    @Test
    fun test_otp_hides_sign_in_hint_when_disabled() {
        setContent(showSignInHint = false)

        composeRule.onNodeWithText(hintText).assertDoesNotExist()
    }

    @Test
    fun test_otp_shows_rejected_code_error_inline() {
        val message = "That code is incorrect or has expired. Request a new one."
        composeRule.setContent {
            AppTheme {
                OtpVerifyForm(
                    email = "owner@example.com",
                    isSixDigit = true,
                    onVerify = {},
                    onResend = {},
                    onChangeEmail = {},
                    onBackToLogin = {},
                    authError = message
                )
            }
        }

        composeRule.onNodeWithText(message).assertExists()
    }

    @Test
    fun test_otp_shows_no_banner_when_there_is_no_message() {
        setContent(showSignInHint = false)

        composeRule
            .onNodeWithText("That code is incorrect or has expired. Request a new one.")
            .assertDoesNotExist()
    }

    @Test
    fun test_otp_renders_resend_notice_separately_from_errors() {
        val notice = "If an account exists for this email, " +
            "password reset instructions have been sent."
        composeRule.setContent {
            AppTheme {
                OtpVerifyForm(
                    email = "owner@example.com",
                    isSixDigit = true,
                    onVerify = {},
                    onResend = {},
                    onChangeEmail = {},
                    onBackToLogin = {},
                    authNotice = notice
                )
            }
        }

        composeRule.onNodeWithText(notice).assertExists()
        composeRule
            .onNodeWithContentDescription("Notice")
            .assertExists()
    }

    @Test
    fun test_otp_error_banner_is_not_labelled_as_a_notice() {
        composeRule.setContent {
            AppTheme {
                OtpVerifyForm(
                    email = "owner@example.com",
                    isSixDigit = true,
                    onVerify = {},
                    onResend = {},
                    onChangeEmail = {},
                    onBackToLogin = {},
                    authError = "That code is incorrect or has expired. Request a new one."
                )
            }
        }

        composeRule.onNodeWithContentDescription("Error").assertExists()
        composeRule.onNodeWithContentDescription("Notice").assertDoesNotExist()
    }

    @Test
    fun test_otp_resend_is_disabled_with_countdown() {
        setContentWithCooldown(42)

        composeRule.onNodeWithText("Resend in 42s").assertIsNotEnabled()
        composeRule.onNodeWithText("Resend code").assertDoesNotExist()
    }

    @Test
    fun test_otp_resend_is_enabled_without_cooldown() {
        setContentWithCooldown(0)

        composeRule.onNodeWithText("Resend code").assertIsEnabled()
        composeRule.onNodeWithText("Resend in 0s").assertDoesNotExist()
    }

    @Test
    fun test_otp_cooldown_does_not_block_changing_email() {
        setContentWithCooldown(30)

        composeRule.onNodeWithText("Change email").assertIsEnabled()
    }
}