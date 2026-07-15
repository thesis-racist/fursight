package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun test_login_submits_trimmed_email_password_and_remember_me() {
        var submittedEmail = ""
        var submittedPassword = ""
        var submittedRememberMe = false

        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { email, password, rememberMe ->
                        submittedEmail = email
                        submittedPassword = password
                        submittedRememberMe = rememberMe
                    },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("  user@example.com  ")
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("secret")
        composeRule.onNodeWithText("Login").performClick()

        composeRule.runOnIdle {
            assertEquals("user@example.com", submittedEmail)
            assertEquals("secret", submittedPassword)
            assertTrue(submittedRememberMe)
        }
    }

    @Test
    fun test_forgot_password_action_is_forwarded() {
        var clicked = false
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Forgot Password?").performClick()

        composeRule.runOnIdle { assertTrue(clicked) }
    }
}
