package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class PasswordEditorDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * The dialog title repeats the confirm button's label, so the button is matched by
     * role instead of by text to avoid selecting the title.
     */
    private fun confirmButton(label: String) =
        composeRule.onNode(
            hasText(label) and hasClickAction()
        )

    private fun setContent(hasPassword: Boolean = false) {
        composeRule.setContent {
            AppTheme {
                PasswordEditorDialog(
                    hasPassword = hasPassword,
                    onDismiss = {},
                    onSubmit = { _, _, _ -> }
                )
            }
        }
    }

    private fun fillNewPassword(password: String, confirm: String) {
        composeRule
            .onNode(hasSetTextAction() and hasText("New Password"))
            .performTextInput(password)
        composeRule
            .onNode(hasSetTextAction() and hasText("Confirm Password"))
            .performTextInput(confirm)
    }

    @Test
    fun test_dialog_shows_strength_meter_for_new_password() {
        setContent()
        fillNewPassword("fursight", "fursight")

        composeRule.onNodeWithText("Letters and a number").assertExists()
    }

    @Test
    fun test_add_password_disables_submit_below_eight_characters() {
        setContent(hasPassword = false)
        fillNewPassword("fursig", "fursig")

        confirmButton("Add Password").assertIsNotEnabled()
    }

    @Test
    fun test_add_password_enables_submit_for_eight_characters() {
        setContent(hasPassword = false)
        fillNewPassword("abcdefgh", "abcdefgh")

        confirmButton("Add Password").assertIsEnabled()
    }

    @Test
    fun test_add_password_stays_disabled_when_confirm_differs() {
        setContent(hasPassword = false)
        fillNewPassword("abcdefgh", "abcdefgi")

        confirmButton("Add Password").assertIsNotEnabled()
    }

    @Test
    fun test_change_password_requires_current_password_too() {
        setContent(hasPassword = true)
        fillNewPassword("abcdefgh", "abcdefgh")

        confirmButton("Change Password").assertIsNotEnabled()
    }

    @Test
    fun test_change_password_enables_submit_when_current_password_present() {
        setContent(hasPassword = true)
        composeRule
            .onNode(hasSetTextAction() and hasText("Current Password"))
            .performTextInput("oldsecret")
        fillNewPassword("abcdefgh", "abcdefgh")

        confirmButton("Change Password").assertIsEnabled()
    }

}