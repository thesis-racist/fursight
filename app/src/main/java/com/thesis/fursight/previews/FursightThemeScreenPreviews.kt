package com.thesis.fursight.previews

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.core.ui.theme.ThemePreference
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.feature.calendar.presentation.screen.CalendarScreen
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import com.thesis.fursight.feature.calendar.presentation.viewmodel.CalendarCareViewModel
import com.thesis.fursight.feature.dashboard.domain.model.CareFollowUpUpdate
import com.thesis.fursight.feature.dashboard.domain.model.UpcomingCare
import com.thesis.fursight.feature.dashboard.presentation.components.FullScreenPetProfile
import com.thesis.fursight.feature.dashboard.presentation.components.HomeContent
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestKind
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestStage
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import com.thesis.fursight.feature.pets.presentation.screen.ManagePetsScreen
import com.thesis.fursight.feature.pets.presentation.screen.VaccinationPassportScreen
import com.thesis.fursight.feature.pets.presentation.viewmodel.VaccinationViewModel
import java.time.LocalDate
import java.time.LocalTime

private val previewPet = Pet(
    id = "preview-pet",
    species = Species.CAT,
    name = "Mittens",
    breed = "Domestic Shorthair",
    sex = "Female",
    birthDateMillis = 1718582400000L,
    weightKg = 3.2,
    vaccinated = true
)

private val previewCareCard = PetCareCardState(
    pet = previewPet,
    priority = CarePriority.ON_TRACK,
    headline = "Daily care is looking good",
    detail = "Keep up the regular check-ins and logs.",
    sortScore = 0
)

@Preview(name = "Home · Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun HomeLightPreview() = PreviewHome(ThemePreference.LIGHT)

@Preview(name = "Home · Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() = PreviewHome(ThemePreference.DARK)

@Composable
private fun PreviewHome(theme: ThemePreference) {
    AppTheme(theme) {
        HomeContent(
            cards = listOf(previewCareCard),
            quests = listOf(
                CareQuest(
                    id = "preview-care",
                    petId = previewPet.id,
                    petName = previewPet.name,
                    title = "Vaccination follow-up",
                    detail = "Annual check-in with your vet",
                    stage = CareQuestStage.UPCOMING,
                    kind = CareQuestKind.CARE_DATE,
                    priority = 47,
                    dueOn = LocalDate.now().plusDays(3),
                    dueTime = LocalTime.of(10, 30)
                )
            ),
            today = LocalDate.now(),
            isCareLoading = false,
            hasCareError = false,
            onGoManage = {},
            onOpenAi = {},
            onViewAll = {},
            onPetSelected = {}
        )
    }
}

@Preview(name = "Calendar · Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CalendarLightPreview() = PreviewCalendar(ThemePreference.LIGHT)

@Preview(name = "Calendar · Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CalendarDarkPreview() = PreviewCalendar(ThemePreference.DARK)

@Composable
private fun PreviewCalendar(theme: ThemePreference) {
    val viewModel = remember {
        CalendarCareViewModel(object : CalendarCareRepository {
            override suspend fun scheduleCare(draft: com.thesis.fursight.feature.calendar.domain.model.CalendarCareDraft) =
                Result.success(Unit)
            override suspend fun updateCareDate(edit: com.thesis.fursight.feature.calendar.domain.model.CalendarCareEdit) =
                Result.success(Unit)
            override suspend fun removeCareDate(careId: String, recordType: String) = Result.success(Unit)
        })
    }
    AppTheme(theme) {
        CalendarScreen(
            pets = listOf(previewPet),
            logs = emptyList(),
            care = listOf(
                CalendarCareItem(
                    id = "preview-care",
                    petId = previewPet.id,
                    title = "Vet appointment",
                    recordType = "VET_VISIT",
                    dueOn = LocalDate.now(),
                    dueTime = LocalTime.of(10, 30)
                )
            ),
            isNoteSaving = false,
            noteError = null,
            onAddNote = { _, saved -> saved() },
            onCareSaved = {},
            onGoManage = {},
            careViewModel = viewModel
        )
    }
}

@Preview(name = "Pets · Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PetsLightPreview() = PreviewPets(ThemePreference.LIGHT)

@Preview(name = "Pets · Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PetsDarkPreview() = PreviewPets(ThemePreference.DARK)

@Composable
private fun PreviewPets(theme: ThemePreference) {
    AppTheme(theme) {
        ManagePetsScreen(
            pets = listOf(previewPet),
            selectedPetId = previewPet.id,
            careStatusByPetId = mapOf(previewPet.id to "On track"),
            onSelectPet = {},
            onDeletePet = {},
            onUpsertPet = { _, _, _, saved -> saved(true) },
            onOpenVaccinations = {}
        )
    }
}

@Preview(name = "Pet detail · Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PetDetailLightPreview() = PreviewPetDetail(ThemePreference.LIGHT)

@Preview(name = "Pet detail · Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PetDetailDarkPreview() = PreviewPetDetail(ThemePreference.DARK)

@Composable
private fun PreviewPetDetail(theme: ThemePreference) {
    AppTheme(theme) {
        FullScreenPetProfile(
            pet = previewPet,
            pets = listOf(previewPet),
            logs = emptyList(),
            upcomingCare = listOf(
                UpcomingCare(
                    id = "preview-care",
                    petId = previewPet.id,
                    title = "Vet visit",
                    recordType = "VET_VISIT",
                    dueOn = LocalDate.now().plusDays(5),
                    dueTime = LocalTime.of(10, 30)
                )
            ),
            careCard = previewCareCard,
            today = LocalDate.now(),
            savedMessage = null,
            isSavingFollowUp = false,
            followUpError = null,
            onSavedMessageShown = {},
            onClose = {},
            onAskAi = {},
            onOpenVaccinations = {},
            onEditLog = {},
            onReviewLog = {},
            onLogClick = {},
            onOpenFollowUp = {},
            onSaveFollowUp = { _: CareFollowUpUpdate, saved -> saved() },
            onDeleteLog = {}
        )
    }
}

@Preview(name = "Care passport · Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CarePassportLightPreview() = PreviewCarePassport(ThemePreference.LIGHT)

@Preview(name = "Care passport · Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CarePassportDarkPreview() = PreviewCarePassport(ThemePreference.DARK)

@Composable
private fun PreviewCarePassport(theme: ThemePreference) {
    val viewModel = remember {
        VaccinationViewModel(object : VaccinationRepository {
            override suspend fun getRecords(petId: String) = Result.success(emptyList<VaccinationRecord>())
            override suspend fun addRecord(record: VaccinationRecord) = Result.success(Unit)
            override suspend fun updateRecord(record: VaccinationRecord) = Result.success(Unit)
            override suspend fun deleteRecord(recordId: String, petId: String) = Result.success(Unit)
        })
    }
    AppTheme(theme) {
        VaccinationPassportScreen(
            pet = previewPet,
            onBack = {},
            onRecordSaved = {},
            viewModel = viewModel
        )
    }
}
