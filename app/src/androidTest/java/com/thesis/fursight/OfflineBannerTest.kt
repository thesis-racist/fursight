package com.thesis.fursight

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thesis.fursight.core.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test

class OfflineBannerTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun banner_reports_no_internet_connection() {
        composeRule.setContent {
            AppTheme {
                OfflineBanner()
            }
        }

        composeRule.onNodeWithText("No internet connection").assertExists()
        composeRule.onNodeWithText(
            "Showing your last-known data until you're back online."
        ).assertExists()
    }
}
