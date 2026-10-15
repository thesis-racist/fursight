package com.thesis.fursight.feature.calendar.presentation.screen

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import com.thesis.fursight.feature.calendar.presentation.viewmodel.CalendarCareViewModel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CalendarScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private val pet = Pet(id = "pet-1", species = Species.DOG, name = "Milo",
        breed = "Golden Retriever", sex = "Male", birthDateMillis = 1_700_000_000_000L)

    @Test
    fun calendar_displays_real_care_date_and_saves_note() {
        val repository = MemoryCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        var savedNote: LogDraft? = null
        composeRule.setContent {
            AppTheme {
                CalendarScreen(pets = listOf(pet), logs = emptyList(),
                    care = listOf(CalendarCareItem("care-1", pet.id, "Vaccine booster",
                        "VACCINATION", LocalDate.now())),
                    isNoteSaving = false, noteError = null,
                    onAddNote = { draft, onSaved -> savedNote = draft; onSaved() },
                    onCareSaved = {}, onGoManage = {},
                    careViewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Vaccine booster").assertExists()
        composeRule.onNodeWithContentDescription("Add care date or note").performClick()
        composeRule.onNodeWithTag("calendar_note_mode").performClick()
        composeRule.onNodeWithTag("calendar_details_input").performTextInput("Ask vet about diet")
        composeRule.onNodeWithText("Save note").performClick()
        composeRule.runOnIdle {
            assertEquals("Ask vet about diet", savedNote?.note)
            assertEquals(LocalDate.now(), savedNote?.date)
        }
    }

    @Test
    fun calendar_schedules_care_without_inventing_a_time() {
        val repository = MemoryCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        composeRule.setContent {
            AppTheme {
                CalendarScreen(pets = listOf(pet), logs = emptyList(), care = emptyList(),
                    isNoteSaving = false, noteError = null, onAddNote = { _, _ -> },
                    onCareSaved = {}, onGoManage = {},
                    careViewModel = viewModel)
            }
        }

        composeRule.onNodeWithContentDescription("Add care date or note").performClick()
        composeRule.onNodeWithTag("calendar_title_input").performTextInput("Vet follow-up")
        val saveButton = composeRule.onNode(hasText("Save care date") and hasClickAction())
        saveButton.assertIsEnabled()
        saveButton.performScrollTo()
        saveButton.performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            assertEquals(
                "saved=${repository.saved}, isSaving=${viewModel.isSaving.value}",
                "Vet follow-up", repository.saved?.title
            )
            assertEquals(pet.id, repository.saved?.petId)
            assertEquals(LocalDate.now(), repository.saved?.dueOn)
        }
    }
}

private class MemoryCalendarRepository : CalendarCareRepository {
    var saved: CalendarCareDraft? = null
    override suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit> {
        saved = draft
        return Result.success(Unit)
    }
}
