package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class DeleteAccountDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var confirmedCount = 0

    private fun setContent(isDeleting: Boolean = false) {
        confirmedCount = 0
        composeRule.setContent {
            AppTheme {
                DeleteAccountDialog(
                    isDeleting = isDeleting,
                    onDismiss = { },
                    onConfirm = { confirmedCount++ }
                )
            }
        }
    }

    @Test
    fun test_delete_confirm_disabled_until_phrase_typed() {
        setContent()

        composeRule
            .onNodeWithText("Delete Permanently")
            .assertIsNotEnabled()

        composeRule
            .onNode(hasSetTextAction() and hasText("Type DELETE to confirm"))
            .performTextInput("DELETE")

        composeRule
            .onNodeWithText("Delete Permanently")
            .assertIsEnabled()
    }

    @Test
    fun test_delete_confirm_stays_disabled_for_wrong_phrase() {
        setContent()

        composeRule
            .onNode(hasSetTextAction() and hasText("Type DELETE to confirm"))
            .performTextInput("remove")

        composeRule
            .onNodeWithText("Delete Permanently")
            .assertIsNotEnabled()
        composeRule
            .onNodeWithText("Enter DELETE exactly")
            .assertExists()
    }

    @Test
    fun test_delete_confirm_runs_callback_when_phrase_typed() {
        setContent()

        composeRule
            .onNode(hasSetTextAction() and hasText("Type DELETE to confirm"))
            .performTextInput("DELETE")
        composeRule.onNodeWithText("Delete Permanently").performClick()

        composeRule.runOnIdle {
            assert(confirmedCount == 1) {
                "Expected one confirmation, got $confirmedCount"
            }
        }
    }

    @Test
    fun test_delete_confirm_disabled_while_deletion_in_progress() {
        setContent(isDeleting = true)

        composeRule
            .onNodeWithText("Deleting…")
            .assertIsNotEnabled()
    }
}