package com.thesis.fursight.feature.auth.presentation.screen

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

/**
 * The remember-me choice and the current auth screen live in LoginScreen so a single
 * value is shared by the login and register forms, and so a rotation does not throw
 * the user back to the start of the flow. These assert both are backed by
 * `rememberSaveable`.
 */
class LoginScreenStateRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun remember_me_choice_survives_activity_recreation() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            AppTheme { LoginScreen() }
        }

        composeRule.onNode(isToggleable()).performClick()
        composeRule.onNode(isToggleable()).assertIsOn()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNode(isToggleable()).assertIsOn()
    }

    @Test
    fun unchecked_remember_me_stays_unchecked_after_recreation() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            AppTheme { LoginScreen() }
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun auth_screen_survives_activity_recreation() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            AppTheme { LoginScreen() }
        }

        composeRule.onNodeWithText("Forgot Password?").performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Send Reset Code").assertExists()
        composeRule.onNode(hasText("Welcome back")).assertDoesNotExist()
    }
}