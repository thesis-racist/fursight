package com.thesis.fursight.feature.pets.presentation.screen

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import com.thesis.fursight.feature.pets.presentation.viewmodel.VaccinationViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VaccinationPassportScreenTest {
    @get:Rule val composeRule = createComposeRule()

    private val pet = Pet(
        id = "pet-1", species = Species.DOG, name = "Milo", breed = "Golden Retriever",
        sex = "Male", birthDateMillis = 1_700_000_000_000L
    )

    @Test
    fun test_passport_opens_vaccine_and_saves_named_record() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        var saved: VaccinationRecord? = null

        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet,
                    onBack = {},
                    onRecordSaved = { saved = it },
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Merck Veterinary Manual ↗").assertDoesNotExist()
        composeRule.onNodeWithText("Add record").performClick()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { saved != null }

        composeRule.runOnIdle {
            assertEquals("Rabies", saved?.vaccineName)
            assertEquals(1, repository.records.size)
        }
        composeRule.onNodeWithText("Latest record").assertExists()
    }

    @Test
    fun test_review_filter_does_not_label_optional_vaccines_as_due() {
        val viewModel = VaccinationViewModel(MemoryVaccinationRepository())

        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet,
                    onBack = {},
                    onRecordSaved = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("To review").performClick()
        composeRule.onNodeWithText("Rabies").assertExists()
        composeRule.onNodeWithText("Leptospirosis").assertDoesNotExist()
    }

    @Test
    fun test_vaccine_can_be_added_from_overview() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        var saved: VaccinationRecord? = null
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = { saved = it },
                    viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Add vaccine record").performClick()
        composeRule.onNodeWithText("Select vaccine").performClick()
        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { saved != null }
        composeRule.runOnIdle {
            assertEquals("Rabies", saved?.vaccineName)
            assertEquals(PassportRecordType.VACCINATION, saved?.recordType)
        }
    }

    @Test
    fun test_deworming_record_is_saved_and_visible_in_same_passport() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        var saved: VaccinationRecord? = null

        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet,
                    onBack = {},
                    onRecordSaved = { saved = it },
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("care_passport_pages").performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("Add deworming record").performClick()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { saved != null }

        composeRule.runOnIdle {
            assertEquals(PassportRecordType.DEWORMING, saved?.recordType)
            assertEquals("Deworming", repository.records.single().vaccineName)
        }
        composeRule.onNodeWithText("Treatment history").assertExists()
        composeRule.onNodeWithTag("care_passport_pages").performTouchInput { swipeRight() }
        composeRule.onNodeWithText("Add vaccine record").assertExists()
    }

    @Test
    fun test_earlier_deworming_quick_log_is_visible_in_passport() {
        val viewModel = VaccinationViewModel(MemoryVaccinationRepository())
        val earlier = LogEntry(
            id = "quick-1", petId = pet.id, date = java.time.LocalDate.now().minusDays(8),
            type = LogType.DEWORM, note = "Dewormed at clinic", createdAtMillis = 1L
        )

        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet,
                    onBack = {},
                    onRecordSaved = {},
                    earlierDewormLogs = listOf(earlier),
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("care_passport_pages").performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("Dewormed at clinic").assertExists()
    }
}

private class MemoryVaccinationRepository : VaccinationRepository {
    val records = mutableListOf<VaccinationRecord>()

    override suspend fun getRecords(petId: String): Result<List<VaccinationRecord>> =
        Result.success(records.filter { it.petId == petId })

    override suspend fun addRecord(record: VaccinationRecord): Result<Unit> {
        records += record
        return Result.success(Unit)
    }
}
