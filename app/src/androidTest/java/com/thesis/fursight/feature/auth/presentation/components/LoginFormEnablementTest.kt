package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LoginFormEnablementTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var logins = 0

    private fun setContent() {
        logins = 0
        composeRule.setContent {
            AppTheme {
                LoginForm(
                    onLogin = { _, _, _ -> logins++ },
                    onGoogleSignIn = {},
                    onGoRegister = {},
                    onForgotPassword = {}
                )
            }
        }
    }

    private fun typeEmail(value: String) {
        composeRule
            .onNode(hasSetTextAction() and hasText("Email", substring = true))
            .performTextInput(value)
    }

    private fun typePassword(value: String) {
        composeRule
            .onNode(hasSetTextAction() and hasText("Password", substring = true))
            .performTextInput(value)
    }

    @Test
    fun login_stays_disabled_with_only_an_email() {
        setContent()
        typeEmail("owner@example.com")

        composeRule.onNodeWithText("Login").assertIsNotEnabled()
    }

    @Test
    fun login_stays_disabled_with_only_a_password() {
        setContent()
        typePassword("hunter2hunter2")

        composeRule.onNodeWithText("Login").assertIsNotEnabled()
    }

    @Test
    fun login_stays_disabled_when_password_is_only_whitespace() {
        setContent()
        typeEmail("owner@example.com")
        typePassword("    ")

        composeRule.onNodeWithText("Login").assertIsNotEnabled()
    }

    @Test
    fun login_enables_once_email_and_password_are_present() {
        setContent()
        typeEmail("owner@example.com")
        typePassword("hunter2hunter2")

        composeRule.onNodeWithText("Login").assertIsEnabled()
    }

    @Test
    fun login_disables_again_when_password_is_cleared() {
        setContent()
        typeEmail("owner@example.com")
        typePassword("hunter2hunter2")
        composeRule.onNodeWithText("Login").assertIsEnabled()

        composeRule
            .onNode(hasSetTextAction() and hasText("Password", substring = true))
            .performTextClearance()

        composeRule.onNodeWithText("Login").assertIsNotEnabled()
    }

    @Test
    fun disabled_login_does_not_submit() {
        setContent()
        typeEmail("owner@example.com")

        composeRule.onNodeWithText("Login").performClick()

        composeRule.runOnIdle { assertEquals(0, logins) }
    }
}