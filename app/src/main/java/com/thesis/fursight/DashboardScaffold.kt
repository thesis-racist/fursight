package com.thesis.fursight

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.thesis.fursight.core.ui.components.AppBottomBar
import com.thesis.fursight.core.ui.components.AppTopBar
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.calendar.presentation.screen.CalendarScreen
import com.thesis.fursight.feature.chatbot.presentation.screen.ChatbotScreen
import com.thesis.fursight.feature.dashboard.presentation.screen.HomeScreen
import com.thesis.fursight.feature.dashboard.presentation.state.PetViewMode
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import com.thesis.fursight.feature.pets.presentation.screen.ManagePetsScreen
import com.thesis.fursight.feature.pets.presentation.viewmodel.PetsViewModel
import com.thesis.fursight.feature.users.presentation.screen.ProfileScreen
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import com.thesis.fursight.feature.vets.presentation.screen.VetMapScreen

private enum class DashboardRoute {
    Main,
    Profile,
    Ai
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardScaffold(
    petsVm: PetsViewModel,
    logsVm: LogsViewModel,
    authVm: AuthViewModel,
    profileVm: ProfileViewModel,
    themeVm: ThemeViewModel,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val petsState by petsVm.state.collectAsState()
    val logs by logsVm.logs.collectAsState()
    val currentTheme = themeVm.themePreference.collectAsState().value
    val colors = MaterialTheme.colorScheme
    val profileState by profileVm.state.collectAsState()
    val userProfile = profileState.profile

    LaunchedEffect(petsState.errorMessage) {
        petsState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            petsVm.clearErrorMessage()
        }
    }

    var homePetViewMode by rememberSaveable {
        mutableStateOf(PetViewMode.LIST)
    }
    var tab by rememberSaveable { mutableStateOf(BottomTab.Home) }
    var route by rememberSaveable { mutableStateOf(DashboardRoute.Main) }
    var showNotifications by remember { mutableStateOf(false) }

    var notificationsEnabled by rememberSaveable { mutableStateOf(true) }
    var remindersEnabled by rememberSaveable { mutableStateOf(true) }
    var aiSuggestionsEnabled by rememberSaveable { mutableStateOf(true) }

    val vaccinesDue = petsState.pets.count { !it.vaccinated }

    LaunchedEffect(route) {
        if (route == DashboardRoute.Profile) {
            profileVm.refreshUserProfile()
            authVm.refreshPasswordStatus()
        }
    }

    when (route) {
        DashboardRoute.Profile -> {
            val hasPassword by authVm.hasPassword.collectAsState()
            val hasGoogleIdentity = authVm.isGoogleUser()

            ProfileScreen(
                userProfile = userProfile,
                currentTheme = currentTheme,
                notificationsEnabled = notificationsEnabled,
                remindersEnabled = remindersEnabled,
                aiSuggestionsEnabled = aiSuggestionsEnabled,
                hasPassword = hasPassword,
                hasGoogleIdentity = hasGoogleIdentity,
                onBack = { route = DashboardRoute.Main },
                onSaveProfile = { name ->
                    profileVm.updateDisplayName(name) { }
                },
                onUploadAvatar = { uri ->
                    profileVm.uploadAvatar(uri.toString()) { }
                },
                onThemeChange = { themeVm.setThemePreference(it) },
                onNotificationsChange = { notificationsEnabled = it },
                onRemindersChange = { remindersEnabled = it },
                onAiSuggestionsChange = { aiSuggestionsEnabled = it },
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
                onBack = { route = DashboardRoute.Main }
            )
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
                        subtitle = tab.subtitle,
                        notificationCount = vaccinesDue,
                        showNotifications = showNotifications,
                        attentionCount = vaccinesDue,
                        vaccinesDue = vaccinesDue,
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
                    when (tab) {
                        BottomTab.Home -> HomeScreen(
                            pets = petsState.pets,
                            logs = logs,
                            onSelectPet = petsVm::selectPet,
                            onUpdatePet = petsVm::updatePet,
                            onAddLog = { petId, date, type, note ->
                                logsVm.addLog(
                                    petId = petId,
                                    date = date,
                                    type = type,
                                    note = note
                                )
                            },
                            onUpdateLog = logsVm::updateLog,
                            onDeleteLog = logsVm::deleteLog,
                            onGoManage = { tab = BottomTab.Pets },
                            onOpenAi = {
                                showNotifications = false
                                route = DashboardRoute.Ai
                            },
                            onFindVet = { tab = BottomTab.Vets },
                            onOpenCalendar = { tab = BottomTab.Calendar },
                            viewMode = homePetViewMode,
                            onViewModeChange = { homePetViewMode = it }
                        )

                        BottomTab.Calendar -> CalendarScreen(
                            pets = petsState.pets,
                            logs = logs,
                            onGoManage = { tab = BottomTab.Pets }
                        )

                        BottomTab.Pets -> ManagePetsScreen(
                            pets = petsState.pets,
                            selectedPetId = petsState.selectedPetId,
                            onSelectPet = petsVm::selectPet,
                            onDeletePet = petsVm::deletePet,
                            onUpsertPet = petsVm::upsertPet
                        )

                        BottomTab.Vets -> VetMapScreen()
                    }
                }
            }
        }
    }
}
