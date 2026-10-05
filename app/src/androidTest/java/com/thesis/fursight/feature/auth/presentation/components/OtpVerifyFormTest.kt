package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
}