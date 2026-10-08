package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginFormTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setContentWithRememberMe(
        initialRememberMe: Boolean,
        onLogin: (String, String, Boolean) -> Unit,
        onGoogleSignIn: (Boolean) -> Unit = {}
    ) {
        var rememberMe by mutableStateOf(initialRememberMe)
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = onLogin,
                    onGoogleSignIn = onGoogleSignIn,
                    onGoRegister = {},
                    onForgotPassword = {},
                    rememberMe = rememberMe,
                    onRememberMeChange = { rememberMe = it }
                )
            }
        }
    }

    private fun fillCredentials() {
        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("  user@example.com  ")
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("secret")
    }

    @Test
    fun test_login_remember_me_is_unchecked_by_default() {
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule.onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun test_login_submits_false_when_remember_me_left_untouched() {
        var submittedRememberMe = true
        setContentWithRememberMe(
            initialRememberMe = false,
            onLogin = { _, _, rememberMe -> submittedRememberMe = rememberMe }
        )

        fillCredentials()
        composeRule.onNodeWithText("Login").performClick()

        composeRule.runOnIdle { assertFalse(submittedRememberMe) }
    }

    @Test
    fun test_login_submits_trimmed_email_password_and_remember_me() {
        var submittedEmail = ""
        var submittedPassword = ""
        var submittedRememberMe = false

        setContentWithRememberMe(
            initialRememberMe = false,
            onLogin = { email, password, rememberMe ->
                submittedEmail = email
                submittedPassword = password
                submittedRememberMe = rememberMe
            }
        )

        fillCredentials()
        composeRule.onNode(isToggleable()).performClick()
        composeRule.onNodeWithText("Login").performClick()

        composeRule.runOnIdle {
            assertEquals("user@example.com", submittedEmail)
            assertEquals("secret", submittedPassword)
            assertTrue(submittedRememberMe)
        }
    }

    @Test
    fun test_login_google_button_remembers_session_by_default() {
        var googleRememberMe = false
        setContentWithRememberMe(
            initialRememberMe = false,
            onLogin = { _, _, _ -> },
            onGoogleSignIn = { rememberMe -> googleRememberMe = rememberMe }
        )

        composeRule.onNodeWithText("Continue with Google").performClick()

        composeRule.runOnIdle { assertTrue(googleRememberMe) }
    }

    @Test
    fun test_login_google_button_respects_remember_me_when_enabled() {
        var googleRememberMe = false
        setContentWithRememberMe(
            initialRememberMe = true,
            onLogin = { _, _, _ -> },
            onGoogleSignIn = { rememberMe -> googleRememberMe = rememberMe }
        )

        composeRule.onNodeWithText("Continue with Google").performClick()

        composeRule.runOnIdle { assertTrue(googleRememberMe) }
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

    @Test
    fun test_login_does_not_show_inline_error_while_typing() {
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("not-an-email")

        composeRule
            .onNodeWithText("Please enter a valid email address")
            .assertDoesNotExist()
    }

    @Test
    fun test_login_shows_inline_error_after_leaving_email_field() {
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("not-an-email")
        composeRule
            .onNodeWithText("Please enter a valid email address")
            .assertDoesNotExist()

        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performSemanticsAction(SemanticsActions.RequestFocus)

        composeRule
            .onNodeWithText("Please enter a valid email address")
            .assertExists()
    }

    @Test
    fun test_login_clears_inline_error_when_email_becomes_valid() {
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("not-an-email")
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule
            .onNodeWithText("Please enter a valid email address")
            .assertExists()

        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("@example.com")

        composeRule
            .onNodeWithText("Please enter a valid email address")
            .assertDoesNotExist()
    }

    @Test
    fun test_login_does_not_submit_invalid_email() {
        var submitted = false
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> submitted = true },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule
            .onNode(hasSetTextAction() and hasText("Email"))
            .performTextInput("not-an-email")
        composeRule
            .onNode(hasSetTextAction() and hasText("Password"))
            .performTextInput("secret")
        composeRule.onNodeWithText("Login").performClick()

        composeRule.runOnIdle { assertTrue(!submitted) }
    }

    @Test
    fun test_login_shows_rejected_credentials_error_inline() {
        val message = "Incorrect email or password. New here? Create an account."
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {},
                    authError = message
                )
            }
        }

        composeRule.onNodeWithText(message).assertExists()
    }

    @Test
    fun test_login_shows_no_error_banner_when_there_is_no_error() {
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }

        composeRule
            .onNodeWithText("Incorrect email or password. New here? Create an account.")
            .assertDoesNotExist()
    }

    @Test
    fun test_login_disables_submit_and_shows_progress_while_loading() {
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {},
                    isLoading = true
                )
            }
        }

        val submitButton = composeRule.onNodeWithText("Logging in…")
        submitButton.assertExists()
        submitButton.assertIsNotEnabled()
    }

    @Test
    fun test_login_shows_notice_separately_from_error() {
        val notice = "Password updated. Please sign in with your new password."
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {},
                    authNotice = notice
                )
            }
        }

        composeRule.onNodeWithText(notice).assertExists()
        composeRule.onNodeWithContentDescription("Notice").assertExists()
        composeRule.onNodeWithContentDescription("Error").assertDoesNotExist()
    }
}
