package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogDateWindow
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogMonth
import com.thesis.fursight.feature.dashboard.presentation.state.PetLogSection
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PetLogHistoryControlsTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun filter_control_sits_beside_search() {
        var filterRequests = 0
        composeRule.setContent {
            AppTheme {
                PetLogFilterBar(
                    section = PetLogSection.ALL,
                    query = "",
                    filtersActive = false,
                    onSectionChange = {},
                    onQueryChange = {},
                    onOpenFilters = { filterRequests++ }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Search logs").assertExists()
        composeRule.onNodeWithText("Filter").performClick()
        composeRule.runOnIdle { assertEquals(1, filterRequests) }
    }

    @Test
    fun show_earlier_requests_the_next_history_page() {
        var requests = 0
        composeRule.setContent {
            AppTheme {
                PetLogHistoryMore(remainingCount = 12, onClick = { requests++ })
            }
        }

        composeRule.onNodeWithText("12 older entries").assertExists()
        composeRule.onNodeWithText("Show earlier updates").performClick()
        composeRule.runOnIdle { assertEquals(1, requests) }
    }

    @Test
    fun history_filter_applies_an_older_month() {
        val olderMonth = YearMonth.of(2026, 8)
        var selected: YearMonth? = null
        composeRule.setContent {
            AppTheme {
                PetLogHistoryFilterSheet(
                    months = listOf(
                        PetLogMonth(YearMonth.of(2026, 10), 7),
                        PetLogMonth(olderMonth, 2)
                    ),
                    selectedMonth = null,
                    dateWindow = PetLogDateWindow.ANY,
                    type = null,
                    onApply = { month, _, _ -> selected = month },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText(olderMonth.format(
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        )).performClick()
        composeRule.onNodeWithText("Show updates").performClick()
        composeRule.runOnIdle { assertEquals(olderMonth, selected) }
    }

    @Test
    fun date_and_type_filters_live_in_history_sheet_not_the_tab_bar() {
        var selectedWindow = PetLogDateWindow.ANY
        var selectedType: LogType? = null
        composeRule.setContent {
            AppTheme {
                PetLogHistoryFilterSheet(
                    months = emptyList(),
                    selectedMonth = null,
                    dateWindow = PetLogDateWindow.ANY,
                    type = null,
                    onApply = { _, window, type ->
                        selectedWindow = window
                        selectedType = type
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Past 7 days").performClick()
        composeRule.onNodeWithText("Stool").performClick()
        composeRule.onNodeWithText("Show updates").performClick()
        composeRule.runOnIdle {
            assertEquals(PetLogDateWindow.WEEK, selectedWindow)
            assertEquals(LogType.STOOL, selectedType)
        }
    }
}
