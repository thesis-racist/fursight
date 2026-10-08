package com.thesis.fursight.core.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.common.notifications.NotificationPromptState
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Regression coverage for the S2 denied-path banner. The full DashboardScaffold
 * wiring (state collection + intent firing) is covered by the manual E2E
 * checklist; this test guards only the standalone component's copy and callbacks.
 */
class NotificationPermissionBannerTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun test_hidden_state_renders_nothing() {
        composeRule.setContent {
            AppTheme {
                NotificationPermissionBanner(
                    state = NotificationPromptState.Hidden,
                    onRequestPermission = {},
                    onOpenSettings = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Get care reminders").assertDoesNotExist()
    }

    @Test
    fun test_rationale_state_shows_allow_callback() {
        var requested = false
        composeRule.setContent {
            AppTheme {
                NotificationPermissionBanner(
                    state = NotificationPromptState.Rationale,
                    onRequestPermission = { requested = true },
                    onOpenSettings = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Allow notifications to get due-today and overdue care reminders.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Open settings").assertDoesNotExist()
        composeRule.onNodeWithText("Allow").performClick()
        composeRule.runOnIdle { assertEquals(true, requested) }
    }

    @Test
    fun test_permanently_denied_state_shows_settings_callback() {
        var openedSettings = false
        composeRule.setContent {
            AppTheme {
                NotificationPermissionBanner(
                    state = NotificationPromptState.PermanentlyDenied,
                    onRequestPermission = {},
                    onOpenSettings = { openedSettings = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText(
            "Notifications are turned off. Open settings to get due-today and overdue care reminders."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Allow").assertDoesNotExist()
        composeRule.onNodeWithText("Open settings").performClick()
        composeRule.runOnIdle { assertEquals(true, openedSettings) }
    }

    @Test
    fun test_not_now_dismisses_from_any_prompt_state() {
        var dismissed = false
        composeRule.setContent {
            AppTheme {
                NotificationPermissionBanner(
                    state = NotificationPromptState.Rationale,
                    onRequestPermission = {},
                    onOpenSettings = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithText("Not now").performClick()
        composeRule.runOnIdle { assertEquals(true, dismissed) }
    }
}