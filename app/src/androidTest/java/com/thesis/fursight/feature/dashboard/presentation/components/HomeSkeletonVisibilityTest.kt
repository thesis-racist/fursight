package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class HomeSkeletonVisibilityTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun skeleton_is_exposed_with_a_loading_description() {
        composeRule.setContent {
            AppTheme {
                HomeSkeleton()
            }
        }

        composeRule.onNodeWithTag("home_skeleton").assertExists()
        composeRule.onNodeWithTag("home_skeleton")
            .assertContentDescriptionEquals("Loading your pets and reminders")
    }

    @Test
    fun skeleton_shows_carousel_and_quests_placeholders() {
        composeRule.setContent {
            AppTheme {
                HomeSkeleton()
            }
        }

        composeRule.onNodeWithTag("home_skeleton_carousel").assertExists()
        composeRule.onNodeWithTag("home_skeleton_quests").assertExists()
    }
}
