package com.thesis.fursight.feature.users.presentation.screen

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.core.ui.theme.ThemePreference
import com.thesis.fursight.feature.users.domain.model.AuthProvider
import com.thesis.fursight.feature.users.domain.model.UserProfile
import org.junit.Rule
import org.junit.Test

class ProfileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val committedNames = mutableListOf<String>()

    private fun setContent(displayName: String = "Tristan") {
        committedNames.clear()
        composeRule.setContent {
            AppTheme {
                ProfileScreen(
                    userProfile = UserProfile(
                        id = "user-1",
                        displayName = displayName,
                        avatarUrl = null,
                        email = "user@example.com",
                        authProvider = AuthProvider.EMAIL
                    ),
                    currentTheme = ThemePreference.LIGHT,
                    notificationsEnabled = true,
                    remindersEnabled = true,
                    aiSuggestionsEnabled = true,
                    onBack = { },
                    onDisplayNameCommit = { committedNames += it },
                    onUploadAvatar = { },
                    onThemeChange = { },
                    onNotificationsChange = { },
                    onRemindersChange = { },
                    onAiSuggestionsChange = { },
                    onSignOut = { }
                )
            }
        }
    }

    @Test
    fun test_display_name_commits_when_focus_leaves_field() {
        setContent()

        composeRule
            .onNode(hasSetTextAction() and hasText("Display Name"))
            .performClick()
            .performTextInput(" Cruz")
        composeRule
            .onNode(hasSetTextAction() and hasText("Display Name"))
            .performImeAction()
        composeRule.waitForIdle()

        assert(committedNames.contains("Tristan Cruz")) {
            "Expected committed name but got $committedNames"
        }
    }

    @Test
    fun test_display_name_trims_surrounding_whitespace_on_commit() {
        setContent(displayName = "")

        composeRule
            .onNode(hasSetTextAction() and hasText("Display Name"))
            .performClick()
            .performTextInput("  Bella  ")
        composeRule
            .onNode(hasSetTextAction() and hasText("Display Name"))
            .performImeAction()
        composeRule.waitForIdle()

        assert(committedNames.contains("Bella")) {
            "Expected trimmed name but got $committedNames"
        }
    }

    @Test
    fun test_display_name_does_not_commit_while_field_keeps_focus() {
        setContent()

        composeRule
            .onNode(hasSetTextAction() and hasText("Display Name"))
            .performClick()
            .performTextInput(" Junior")
        composeRule.waitForIdle()

        assert(committedNames.isEmpty()) {
            "Expected no commit while focused but got $committedNames"
        }
    }

    @Test
    fun test_profile_screen_has_no_save_changes_button() {
        setContent()

        composeRule.onNodeWithText("Save Changes").assertDoesNotExist()
    }
}