package com.thesis.fursight

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.thesis.fursight.core.ui.components.AppBottomBar
import com.thesis.fursight.core.ui.components.AppTopBar
import com.thesis.fursight.core.ui.components.NotificationPermissionBanner
import com.thesis.fursight.core.common.notifications.NotificationPromptState
import com.thesis.fursight.core.common.notifications.areAppNotificationsEnabled
import com.thesis.fursight.core.common.notifications.openNotificationSettings
import com.thesis.fursight.core.common.notifications.rememberNotificationPermissionUiState
import com.thesis.fursight.core.common.notifications.PushDeepLink
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.calendar.presentation.screen.CalendarScreen
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import com.thesis.fursight.feature.chatbot.presentation.screen.ChatbotScreen
import com.thesis.fursight.feature.dashboard.presentation.screen.HomeScreen
import com.thesis.fursight.feature.dashboard.presentation.components.AllPetCareScreen
import com.thesis.fursight.feature.dashboard.presentation.state.prioritizePetsForCare
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import com.thesis.fursight.feature.pets.presentation.screen.ManagePetsScreen
import com.thesis.fursight.feature.pets.presentation.screen.VaccinationPassportScreen
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.presentation.viewmodel.PetsViewModel
import com.thesis.fursight.feature.users.presentation.screen.ProfileScreen
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import com.thesis.fursight.feature.vets.presentation.screen.VetMapScreen
import java.time.LocalDate
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel

private enum class DashboardRoute {
    Main,
    Profile,
    Ai,
    AllPets,
    Vaccinations
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardScaffold(
    petsVm: PetsViewModel,
    logsVm: LogsViewModel,
    authVm: AuthViewModel,
    profileVm: ProfileViewModel,
    themeVm: ThemeViewModel,
    pendingPushLink: PushDeepLink? = null,
    onPushLinkConsumed: (PushDeepLink) -> Unit = {},
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val petsState by petsVm.state.collectAsState()
    val logs by logsVm.logs.collectAsState()
    val isLogSaving by logsVm.isLoading.collectAsState()
    val careVm: HomeCareViewModel = koinViewModel()
    val upcomingCare by careVm.items.collectAsState()
    val logsError by logsVm.errorMessage.collectAsState()
    val currentTheme = themeVm.themePreference.collectAsState().value
    val colors = MaterialTheme.colorScheme
    val profileState by profileVm.state.collectAsState()
    val userProfile = profileState.profile
    val savedDashboardPreferences by profileVm.preferences.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var awaitingNotificationSettingsResult by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionUi = rememberNotificationPermissionUiState(
        notificationsEnabled = savedDashboardPreferences.notificationsEnabled
    )

    fun openSystemNotificationSettings() {
        awaitingNotificationSettingsResult = true
        openNotificationSettings(context)
    }

    DisposableEffect(
        lifecycleOwner,
        awaitingNotificationSettingsResult,
        savedDashboardPreferences
    ) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_RESUME || !awaitingNotificationSettingsResult) {
                return@LifecycleEventObserver
            }
            awaitingNotificationSettingsResult = false
            val notificationsEnabled = areAppNotificationsEnabled(context)
            profileVm.updatePreferences(
                savedDashboardPreferences.copy(
                    notificationsEnabled = notificationsEnabled
                )
            )
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(petsState.errorMessage) {
        petsState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            petsVm.clearErrorMessage()
        }
    }

    LaunchedEffect(logsError) {
        logsError?.let { message ->
            Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
            ).show()
            logsVm.clearErrorMessage()
        }
    }

    var tab by rememberSaveable { mutableStateOf(BottomTab.Home) }
    var openAddPetOnPetsTab by rememberSaveable { mutableStateOf(false) }
    var route by rememberSaveable { mutableStateOf(DashboardRoute.Main) }
    var aiPetId by rememberSaveable { mutableStateOf<String?>(null) }
    var petToOpenFromGallery by rememberSaveable { mutableStateOf<String?>(null) }
    var vaccinationPetId by rememberSaveable { mutableStateOf<String?>(null) }
    var vaccinationPendingPet by remember { mutableStateOf<Pet?>(null) }
    var vaccinationInitialNote by rememberSaveable { mutableStateOf("") }
    var vaccinationRespondsToId by rememberSaveable { mutableStateOf<String?>(null) }
    var passportLogType by rememberSaveable { mutableStateOf(LogType.VACCINE) }
    var showNotifications by remember { mutableStateOf(false) }

    val today by produceState(initialValue = LocalDate.now()) {
        while (true) {
            delay(60_000L)
            value = LocalDate.now()
        }
    }
    val careCards = remember(petsState.pets, logs, upcomingCare, today) {
        prioritizePetsForCare(petsState.pets, logs, today, upcomingCare)
    }
    val calendarCare = remember(upcomingCare) {
        upcomingCare.map { item ->
            CalendarCareItem(item.id, item.petId, item.title, item.recordType, item.dueOn)
        }
    }
    LaunchedEffect(tab) {
        if (tab == BottomTab.Calendar) careVm.refresh()
    }
    LaunchedEffect(route) {
        if (route == DashboardRoute.Profile) {
            profileVm.refreshUserProfile()
            authVm.refreshPasswordStatus()
        }
    }

    // Push tap landing: land on Home (the actionable care surface) with fresh
    // upcoming-care data, then consume the link so rotation cannot re-trigger it.
    LaunchedEffect(pendingPushLink) {
        pendingPushLink?.let { link ->
            route = DashboardRoute.Main
            tab = BottomTab.Home
            careVm.refresh()
            onPushLinkConsumed(link)
        }
    }

    when (route) {
        DashboardRoute.Profile -> {
            val hasPassword by authVm.hasPassword.collectAsState()
            val hasGoogleIdentity = authVm.isGoogleUser()
            val savedPreferences by profileVm.preferences.collectAsState()

            ProfileScreen(
                userProfile = userProfile,
                currentTheme = currentTheme,
                notificationsEnabled = savedPreferences.notificationsEnabled,
                remindersEnabled = savedPreferences.remindersEnabled,
                aiSuggestionsEnabled = savedPreferences.aiSuggestionsEnabled,
                errorMessage = profileState.errorMessage,
                hasPassword = hasPassword,
                hasGoogleIdentity = hasGoogleIdentity,
                onBack = { route = DashboardRoute.Main },
                onDisplayNameCommit = { name ->
                    profileVm.updateDisplayName(name) { }
                },
                onUploadAvatar = { uri ->
                    profileVm.uploadAvatar(uri.toString()) { }
                },
                onThemeChange = { themeVm.setThemePreference(it) },
                onNotificationsChange = { enabled ->
                    profileVm.updatePreferences(
                        savedPreferences.copy(
                            notificationsEnabled = enabled
                        )
                    )
                    if (enabled) {
                        if (notificationPermissionUi.prompt == NotificationPromptState.PermanentlyDenied) {
                            openSystemNotificationSettings()
                        } else {
                            notificationPermissionUi.requestPermission()
                        }
                    } else {
                        openSystemNotificationSettings()
                    }
                },
                onRemindersChange = { enabled ->
                    profileVm.updatePreferences(
                        savedPreferences.copy(remindersEnabled = enabled)
                    )
                },
                onAiSuggestionsChange = { enabled ->
                    profileVm.updatePreferences(
                        savedPreferences.copy(aiSuggestionsEnabled = enabled)
                    )
                },
                onDeleteAccount = {
                    profileVm.deleteAccount { success ->
                        if (success) {
                            petsVm.clearPets()
                            logsVm.clearLogs()
                            profileVm.clearUserProfile()
                            authVm.logout {
                                onRequireLogin()
                            }
                        }
                    }
                },
                isDeletingAccount = profileState.isLoading,
                onSignOut = {
                    route = DashboardRoute.Main
                    onRequireLogin()
                },
                onAddPassword = { currentPassword, newPassword, onSuccess ->
                    authVm.addPasswordToGoogleAccount(
                        currentPassword = currentPassword,
                        newPassword = newPassword
                    ) { success, error ->
                        if (success) {
                            Toast.makeText(
                                context,
                                if (currentPassword != null) {
                                    "Password changed successfully"
                                } else {
                                    "Password added successfully"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                            onSuccess()
                        } else {
                            Toast.makeText(
                                context,
                                error ?: "Failed to update password",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            )
        }

        DashboardRoute.Ai -> {
            ChatbotScreen(
                initialPetId = aiPetId,
                onBack = {
                    aiPetId = null
                    route = DashboardRoute.Main
                }
            )
        }

        DashboardRoute.AllPets -> {
            AllPetCareScreen(
                cards = careCards,
                onBack = { route = DashboardRoute.Main },
                onPetSelected = { card ->
                    petsVm.selectPet(card.pet.id)
                    petToOpenFromGallery = card.pet.id
                    route = DashboardRoute.Main
                },
                onAddPet = {
                    tab = BottomTab.Pets
                    route = DashboardRoute.Main
                },
                onTabSelected = { selectedTab ->
                    tab = selectedTab
                    route = DashboardRoute.Main
                }
            )
        }

        DashboardRoute.Vaccinations -> {
            val pet = petsState.pets.firstOrNull { it.id == vaccinationPetId }
                ?: vaccinationPendingPet?.takeIf { it.id == vaccinationPetId }
            if (pet == null) {
                LaunchedEffect(vaccinationPetId) { route = DashboardRoute.Main }
            } else {
                VaccinationPassportScreen(
                    pet = pet,
                    earlierDewormLogs = logs.filter { it.petId == pet.id && it.type == LogType.DEWORM },
                    initialNote = vaccinationInitialNote,
                    startOnDeworming = passportLogType == LogType.DEWORM,
                    onBack = {
                        if (tab == BottomTab.Home) petToOpenFromGallery = pet.id
                        vaccinationPetId = null
                        vaccinationPendingPet = null
                        vaccinationInitialNote = ""
                        vaccinationRespondsToId = null
                        passportLogType = LogType.VACCINE
                        route = DashboardRoute.Main
                    },
                    onRecordSaved = { record ->
                        val savedLogType = if (record.recordType == PassportRecordType.DEWORMING)
                            LogType.DEWORM else LogType.VACCINE
                        logsVm.addLog(
                            LogDraft(
                                petId = pet.id,
                                date = record.dateGiven,
                                type = savedLogType,
                                note = if (record.recordType == PassportRecordType.DEWORMING)
                                    "Deworming recorded${if (record.vaccineName == "Deworming") "" else ": ${record.vaccineName}"}"
                                    else "${record.vaccineName} given",
                                respondsToLogId = vaccinationRespondsToId.takeIf { passportLogType == savedLogType }
                            )
                        ) { }
                        vaccinationRespondsToId = null
                        careVm.refresh()
                    }
                )
            }
        }

        DashboardRoute.Main -> {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
                containerColor = colors.background,
                topBar = {
                    AppTopBar(
                        title = tab.title,
                        subtitle = if (tab == BottomTab.Home || tab == BottomTab.Calendar ||
                            tab == BottomTab.Vets) "" else tab.subtitle,
                        showNotificationsIcon = tab != BottomTab.Vets,
                        notificationCount = 0,
                        showNotifications = showNotifications,
                        attentionCount = 0,
                        vaccinesDue = 0,
                        onNotificationsClick = {
                            showNotifications = !showNotifications
                        },
                        onDismissNotifications = {
                            showNotifications = false
                        },
                        onProfileClick = {
                            showNotifications = false
                            route = DashboardRoute.Profile
                        }
                    )
                },
                bottomBar = {
                    AppBottomBar(
                        selected = tab,
                        onSelect = { tab = it }
                    )
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        NotificationPermissionBanner(
                            state = notificationPermissionUi.prompt,
                            onRequestPermission = notificationPermissionUi.requestPermission,
                            onOpenSettings = ::openSystemNotificationSettings,
                            onDismiss = notificationPermissionUi.dismiss
                        )
                        Box(modifier = Modifier.weight(1f, fill = true)) {
                            when (tab) {
                        BottomTab.Home -> HomeScreen(
                            pets = petsState.pets,
                            logs = logs,
                            onSelectPet = petsVm::selectPet,
                            onUpdatePet = petsVm::updatePet,
                            onAddLog = logsVm::addLog,
                            onUpdateLog = logsVm::updateLog,
                            onDeleteLog = logsVm::deleteLog,
                            onGoManage = {
                                openAddPetOnPetsTab = true
                                tab = BottomTab.Pets
                            },
                            onOpenAi = { petId ->
                                showNotifications = false
                                aiPetId = petId
                                route = DashboardRoute.Ai
                            },
                            onOpenVaccination = { pet, note, respondsToId, logType ->
                                vaccinationPetId = pet.id
                                vaccinationPendingPet = pet
                                vaccinationInitialNote = note
                                vaccinationRespondsToId = respondsToId
                                passportLogType = logType
                                route = DashboardRoute.Vaccinations
                            },
                            onViewAll = { route = DashboardRoute.AllPets },
                            initialPetId = petToOpenFromGallery,
                            onInitialPetOpened = { petToOpenFromGallery = null },
                            today = today,
                            careVm = careVm
                        )

                        BottomTab.Calendar -> CalendarScreen(
                            pets = petsState.pets,
                            logs = logs,
                            care = calendarCare,
                            isNoteSaving = isLogSaving,
                            noteError = logsError,
                            onAddNote = logsVm::addLog,
                            onCareSaved = careVm::refresh,
                            onGoManage = { tab = BottomTab.Pets }
                        )

                        BottomTab.Pets -> ManagePetsScreen(
                            pets = petsState.pets,
                            selectedPetId = petsState.selectedPetId,
                            careStatusByPetId = careCards.associate { card ->
                                card.pet.id to when (card.priority) {
                                    CarePriority.ATTENTION -> "Care review"
                                    CarePriority.FOLLOW_UP -> "Follow-up"
                                    CarePriority.CHECK_IN -> "Check-in"
                                    CarePriority.ON_TRACK -> "On track"
                                }
                            },
                            onSelectPet = petsVm::selectPet,
                            onDeletePet = petsVm::deletePet,
                            onUpsertPet = { pet, imageUri, oldImageUrl, onResult ->
                                petsVm.upsertPet(pet, imageUri, oldImageUrl, onResult)
                            },
                            onOpenVaccinations = { pet ->
                                vaccinationPetId = pet.id
                                vaccinationPendingPet = pet
                                vaccinationInitialNote = ""
                                vaccinationRespondsToId = null
                                passportLogType = LogType.VACCINE
                                route = DashboardRoute.Vaccinations
                            },
                            openAddPet = openAddPetOnPetsTab,
                            onAddPetOpened = { openAddPetOnPetsTab = false }
                        )

                        BottomTab.Vets -> VetMapScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
