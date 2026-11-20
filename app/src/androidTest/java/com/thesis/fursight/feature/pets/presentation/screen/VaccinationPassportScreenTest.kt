package com.thesis.fursight.feature.pets.presentation.screen

import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.thesis.fursight.core.model.ReproductiveStatus
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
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
import org.junit.Assert.assertTrue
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
        composeRule.onNodeWithTag("vaccine_product").performScrollTo().performTextInput("Rabi")
        composeRule.onNodeWithText("Rabisin").performClick()
        selectRequiredVaccineDates()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { saved != null }

        composeRule.runOnIdle {
            assertEquals("Rabies", saved?.vaccineName)
            assertEquals("Rabisin", saved?.productName)
            assertEquals(1, repository.records.size)
        }
        composeRule.onNodeWithText("Latest record").assertExists()
    }

    @Test
    fun test_tapping_tabs_switches_between_vaccines_and_deworming() {
        val viewModel = VaccinationViewModel(MemoryVaccinationRepository())
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = {}, viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Add vaccine record").assertExists()
        composeRule.onNodeWithText("Deworming").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Add deworming record").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Deworming").assertIsSelected()
        composeRule.onNodeWithText("Vaccines").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Add vaccine record").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Vaccines").assertIsSelected()
    }

    @Test
    fun test_swiping_updates_the_selected_tab() {
        val viewModel = VaccinationViewModel(MemoryVaccinationRepository())
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = {}, viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Vaccines").assertIsSelected()
        composeRule.onNodeWithTag("care_passport_pages").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Deworming").assertIsSelected()
    }

    @Test
    fun test_saved_reproductive_status_shows_in_passport_and_unset_shows_nothing() {
        val viewModel = VaccinationViewModel(MemoryVaccinationRepository())
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet.copy(reproductiveStatus = ReproductiveStatus.INTACT),
                    onBack = {}, onRecordSaved = {}, viewModel = viewModel
                )
            }
        }
        composeRule.onNodeWithText("Intact").assertExists()
    }

    @Test
    fun test_passport_without_pet_status_does_not_invent_one() {
        val viewModel = VaccinationViewModel(MemoryVaccinationRepository())
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = {}, viewModel = viewModel)
            }
        }
        composeRule.onNodeWithText("Spayed").assertDoesNotExist()
        composeRule.onNodeWithText("Neutered").assertDoesNotExist()
        composeRule.onNodeWithText("Intact").assertDoesNotExist()
    }

    @Test
    fun test_vet_details_are_saved_and_shown_on_the_vaccine_detail() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = {}, viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Add vaccine record").performClick()
        composeRule.onNodeWithText("Select vaccine").performClick()
        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Administering veterinarian").performScrollTo()
        composeRule.onNodeWithText("Optional · name as stamped on the card").performTextInput("Dr. Cruz")
        composeRule.onNodeWithText("Optional · license number").performTextInput("0012345")
        selectRequiredVaccineDates()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { repository.records.size == 1 }

        composeRule.runOnIdle {
            val saved = repository.records.single()
            assertEquals("Dr. Cruz", saved.administeringVeterinarian)
            assertEquals("0012345", saved.prcNumber)
        }
        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Administering veterinarian").assertExists()
        composeRule.onAllNodesWithText("Dr. Cruz").onFirst().assertExists()
        composeRule.onNodeWithText("PRC No.").assertExists()
        composeRule.onNodeWithText("0012345").assertExists()
    }

    @Test
    fun test_existing_record_without_new_details_still_displays() {
        val repository = MemoryVaccinationRepository()
        repository.records += VaccinationRecord(
            id = "old", petId = pet.id, vaccineName = "Rabies", dateGiven = java.time.LocalDate.now().minusDays(3)
        )
        val viewModel = VaccinationViewModel(repository)
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = {}, viewModel = viewModel)
            }
        }

        composeRule.waitUntil(5_000) { viewModel.records.value.isNotEmpty() }
        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Latest record").assertExists()
        composeRule.onNodeWithText("PRC No.").assertDoesNotExist()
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
        selectRequiredVaccineDates()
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
        composeRule.onNodeWithText("Save record").assertIsNotEnabled()
        // The brand is mandatory: dates alone are not enough to save.
        selectRequiredVaccineDates()
        composeRule.onNodeWithText("Save record").assertIsNotEnabled()
        composeRule.onNodeWithTag("vaccine_product").performScrollTo().performTextInput("Drontal Plus")
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { saved != null }

        composeRule.runOnIdle {
            assertEquals(PassportRecordType.DEWORMING, saved?.recordType)
            assertEquals("Deworming", repository.records.single().vaccineName)
            assertEquals("Drontal Plus", repository.records.single().productName)
        }
        composeRule.onNodeWithText("Treatment history").assertExists()
        composeRule.onNodeWithTag("care_passport_pages").performTouchInput { swipeRight() }
        composeRule.onNodeWithText("Add vaccine record").assertExists()
    }

    @Test
    fun test_vaccine_record_can_be_edited_from_history() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        var updated: VaccinationRecord? = null

        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet,
                    onBack = {},
                    onRecordSaved = {},
                    onRecordUpdated = { updated = it },
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Add record").performClick()
        selectRequiredVaccineDates()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { repository.records.size == 1 }
        composeRule.onNodeWithContentDescription("Edit Rabies record").performClick()
        composeRule.onNodeWithText("Save changes").performClick()
        composeRule.waitUntil(5_000) { updated != null }

        composeRule.runOnIdle {
            assertEquals(repository.records.single(), updated)
            assertEquals(1, repository.records.size)
        }
    }

    @Test
    fun test_deworming_record_can_be_deleted_from_history() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        var deleted: VaccinationRecord? = null

        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(
                    pet = pet,
                    onBack = {},
                    onRecordSaved = {},
                    onRecordDeleted = { deleted = it },
                    viewModel = viewModel
                )
            }
        }

        composeRule.onNodeWithTag("care_passport_pages").performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("Add deworming record").performClick()
        composeRule.onNodeWithText("Save record").assertIsNotEnabled()
        composeRule.onNodeWithTag("vaccine_product").performScrollTo().performTextInput("Drontal Plus")
        selectRequiredVaccineDates()
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { repository.records.size == 1 }
        composeRule.onNodeWithContentDescription("Delete deworming record").performClick()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.waitUntil(5_000) { deleted != null }

        composeRule.runOnIdle {
            assertEquals(PassportRecordType.DEWORMING, deleted?.recordType)
            assertTrue(repository.records.isEmpty())
        }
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

    @Test
    fun test_vaccine_save_requires_given_and_expiry_dates() {
        val repository = MemoryVaccinationRepository()
        val viewModel = VaccinationViewModel(repository)
        composeRule.setContent {
            AppTheme {
                VaccinationPassportScreen(pet = pet, onBack = {}, onRecordSaved = {}, viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Rabies").performClick()
        composeRule.onNodeWithText("Add record").performClick()
        composeRule.onNodeWithText("Date given").assertExists()
        composeRule.onNodeWithText("Expiry date").assertExists()
        composeRule.onNodeWithContentDescription("Date given, mandatory").assertExists()
        composeRule.onNodeWithContentDescription("Expiry date, mandatory").assertExists()
        composeRule.onNodeWithText("Next date advised by vet").assertDoesNotExist()
        val screenshot = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val directory = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)
        File(directory, "vaccine-form-preview.png").outputStream().use {
            screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        composeRule.onNodeWithText("Save record").assertIsNotEnabled()

        composeRule.onNodeWithTag("date_given").performScrollTo().performClick()
        onView(withId(android.R.id.button1)).perform(click())
        composeRule.onNodeWithText("Save record").assertIsNotEnabled()

        composeRule.onNodeWithTag("expiry_date").performScrollTo().performClick()
        onView(withId(android.R.id.button1)).perform(click())
        composeRule.onNodeWithText("Save record").performClick()
        composeRule.waitUntil(5_000) { repository.records.size == 1 }
        composeRule.runOnIdle { assertTrue(repository.records.single().expiresOn != null) }
    }

    private fun selectRequiredVaccineDates() {
        composeRule.onNodeWithTag("date_given").performScrollTo().performClick()
        onView(withId(android.R.id.button1)).perform(click())
        composeRule.onNodeWithTag("expiry_date").performScrollTo().performClick()
        onView(withId(android.R.id.button1)).perform(click())
    }
}

private class MemoryVaccinationRepository : VaccinationRepository {
    override suspend fun getVaccineCatalog(species: com.thesis.fursight.core.model.Species) =
        Result.success(com.thesis.fursight.feature.pets.domain.model.VaccineCatalog.forSpecies(species))

    val records = mutableListOf<VaccinationRecord>()

    override suspend fun getRecords(petId: String): Result<List<VaccinationRecord>> =
        Result.success(records.filter { it.petId == petId })

    override suspend fun addRecord(record: VaccinationRecord): Result<Unit> {
        records += record
        return Result.success(Unit)
    }

    override suspend fun updateRecord(record: VaccinationRecord): Result<Unit> {
        val index = records.indexOfFirst { it.id == record.id }
        if (index >= 0) records[index] = record
        return Result.success(Unit)
    }

    override suspend fun deleteRecord(recordId: String, petId: String): Result<Unit> {
        records.removeAll { it.id == recordId && it.petId == petId }
        return Result.success(Unit)
    }
}
