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
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft
import com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import com.thesis.fursight.feature.calendar.presentation.viewmodel.CalendarCareViewModel
import java.time.LocalDate
import java.time.LocalTime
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
                        "VACCINATION", LocalDate.now(), LocalTime.of(9, 0))),
                    isNoteSaving = false, noteError = null,
                    onAddNote = { draft, onSaved -> savedNote = draft; onSaved() },
                    onCareSaved = {}, onGoManage = {},
                    careViewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Vaccine booster").assertExists()
        composeRule.onNodeWithText("9:00", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("Add care date or note").performClick()
        composeRule.onNodeWithTag("calendar_note_mode").performClick()
        composeRule.onNodeWithTag("calendar_time_button").assertExists()
        composeRule.onNodeWithTag("calendar_details_input").performTextInput("Ask vet about diet")
        composeRule.onNodeWithText("Save note").performClick()
        composeRule.runOnIdle {
            assertEquals("Ask vet about diet", savedNote?.note)
            assertEquals(LocalDate.now(), savedNote?.date)
            assertEquals(LocalTime.of(9, 0), savedNote?.loggedAtTime)
        }
    }

    @Test
    fun calendar_schedules_care_with_default_time_and_expands_history_below_month() {
        val repository = MemoryCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        val logs = (1..4).map { index ->
            LogEntry(id = "note-$index", petId = pet.id, date = LocalDate.now(),
                type = LogType.NOTES, note = "History entry $index", createdAtMillis = index.toLong())
        }
        composeRule.setContent {
            AppTheme {
                CalendarScreen(pets = listOf(pet), logs = logs, care = emptyList(),
                    isNoteSaving = false, noteError = null, onAddNote = { _, _ -> },
                    onCareSaved = {}, onGoManage = {},
                    careViewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("History").assertExists()
        composeRule.onNodeWithText("History entry 1").assertDoesNotExist()
        composeRule.onNodeWithText("See more").performScrollTo().performClick()
        composeRule.onNodeWithText("History entry 1").assertExists()
        composeRule.onNodeWithText("See less").performScrollTo().performClick()
        composeRule.onNodeWithText("History entry 1").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Add care date or note").performClick()
        composeRule.onNodeWithTag("calendar_title_input").performTextInput("Vet follow-up")
        composeRule.onNodeWithTag("calendar_time_button").assertExists()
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
            assertEquals(LocalTime.of(9, 0), repository.saved?.dueTime)
        }
    }
}

class CalendarEmptyAccountTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun new_account_with_finished_load_shows_add_a_pet_first() {
        val viewModel = CalendarCareViewModel(MemoryCalendarRepository())
        composeRule.setContent {
            AppTheme {
                CalendarScreen(
                    pets = emptyList(), logs = emptyList(), care = emptyList(),
                    isNoteSaving = false, noteError = null,
                    onAddNote = { _, _ -> }, onCareSaved = {}, onGoManage = {},
                    isLoading = false,
                    careViewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Add a pet first").assertExists()
    }
}

class CalendarCareManagementTest {
    @get:Rule val composeRule = createComposeRule()
    private val milo = Pet(id = "milo", species = Species.DOG, name = "Milo",
        breed = "Aspin", sex = "Male", birthDateMillis = 1_700_000_000_000L)
    private val luna = Pet(id = "luna", species = Species.CAT, name = "Luna",
        breed = "Puspin", sex = "Female", birthDateMillis = 1_700_000_000_000L)
    private val care = listOf(
        CalendarCareItem("milo-care", milo.id, "Vet checkup", "VET_VISIT", LocalDate.now(), LocalTime.of(9, 0)),
        CalendarCareItem("luna-care", luna.id, "Grooming", "OTHER", LocalDate.now(), LocalTime.of(11, 0))
    )

    @Test
    fun pet_chips_filter_the_day_and_focus_opens_a_single_pet() {
        val viewModel = CalendarCareViewModel(MemoryCalendarRepository())
        composeRule.setContent {
            AppTheme {
                CalendarScreen(pets = listOf(milo, luna), logs = emptyList(), care = care,
                    isNoteSaving = false, noteError = null, onAddNote = { _, done -> done() },
                    onCareSaved = {}, onGoManage = {}, careViewModel = viewModel,
                    focusPetId = luna.id)
            }
        }

        composeRule.onNodeWithText("Grooming").assertExists()
        composeRule.onNodeWithText("Vet checkup").assertDoesNotExist()
        composeRule.onNodeWithText("All pets").performClick()
        composeRule.onNodeWithText("Vet checkup").assertExists()
    }

    @Test
    fun removing_a_care_date_asks_first_then_refreshes_the_shared_list() {
        val repository = MemoryCalendarRepository()
        val viewModel = CalendarCareViewModel(repository)
        var refreshed = 0
        composeRule.setContent {
            AppTheme {
                CalendarScreen(pets = listOf(milo, luna), logs = emptyList(), care = care,
                    isNoteSaving = false, noteError = null, onAddNote = { _, done -> done() },
                    onCareSaved = { refreshed++ }, onGoManage = {}, careViewModel = viewModel)
            }
        }

        composeRule.onNodeWithContentDescription("Remove Vet checkup").performClick()
        composeRule.onNodeWithText("Remove “Vet checkup”?").assertExists()
        composeRule.onNodeWithTag("calendar_remove_confirm").performClick()
        composeRule.waitForIdle()

        assertEquals("milo-care", repository.removedId)
        assertEquals(1, refreshed)
    }
}

private class MemoryCalendarRepository : CalendarCareRepository {
    var saved: CalendarCareDraft? = null
    var edited: CalendarCareEdit? = null
    var removedId: String? = null
    override suspend fun scheduleCare(draft: CalendarCareDraft): Result<Unit> {
        saved = draft
        return Result.success(Unit)
    }

    override suspend fun updateCareDate(edit: CalendarCareEdit): Result<Unit> {
        edited = edit
        return Result.success(Unit)
    }

    override suspend fun removeCareDate(careId: String, recordType: String): Result<Unit> {
        removedId = careId
        return Result.success(Unit)
    }
}
