package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsState
import com.thesis.fursight.feature.dashboard.domain.model.BottomTab
import com.thesis.fursight.feature.dashboard.domain.model.DashboardRoute
import com.thesis.fursight.feature.dashboard.domain.model.PetViewMode
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.AppViewModel
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.SessionViewModel
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.ThemeViewModel
import com.thesis.fursight.feature.profile.presentation.components.ProfileScreen
import com.thesis.fursight.feature.settings.presentation.components.SettingsScreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScaffold(
    vm: AppViewModel,
    sessionVm: SessionViewModel,
    themeVm: ThemeViewModel,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    val currentTheme = themeVm.themePreference.collectAsState().value
    val colors = MaterialTheme.colorScheme
    val userProfile by sessionVm.userProfile.collectAsState()
    val errorMessage by vm.errorMessage.collectAsState()

    // Show error toast when error message is set
    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            vm.clearErrorMessage()
        }
    }

    var homePetViewMode by rememberSaveable { mutableStateOf(PetViewMode.LIST) }
    var tab by rememberSaveable { mutableStateOf(BottomTab.Home) }
    var route by rememberSaveable { mutableStateOf(DashboardRoute.Main) }
    var showNotifications by remember { mutableStateOf(false) }

    var notificationsEnabled by rememberSaveable { mutableStateOf(true) }
    var remindersEnabled by rememberSaveable { mutableStateOf(true) }
    var aiSuggestionsEnabled by rememberSaveable { mutableStateOf(true) }

    val vaccinesDue = state.pets.count { !it.vaccinated }
    val attentionCount = vaccinesDue

    // Refresh user profile when entering profile screen
    LaunchedEffect(route) {
        if (route == DashboardRoute.Profile) {
            sessionVm.refreshUserProfile()
        }
    }

    when (route) {
        DashboardRoute.Profile -> {
            val hasPassword by sessionVm.hasPassword.collectAsState()
            val hasGoogleIdentity = sessionVm.isGoogleUser()

            // Refresh password status when entering profile screen
            LaunchedEffect(Unit) {
                sessionVm.refreshPasswordStatus()
            }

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
                    sessionVm.updateDisplayName(name) { success ->
                        if (success) {
                            // Show success feedback if needed
                        }
                    }
                },
                onUploadAvatar = { uri ->
                    sessionVm.uploadAvatar(uri) { url ->
                        // Avatar uploaded, profile will refresh automatically
                    }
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
                    sessionVm.addPasswordToGoogleAccount(
                        currentPassword = currentPassword,
                        newPassword = newPassword
                    ) { success, error ->
                        if (success) {
                            Toast.makeText(
                                context,
                                if (currentPassword != null) "Password changed successfully" else "Password added successfully",
                                Toast.LENGTH_SHORT
                            ).show()
                            onSuccess() // Close dialog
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
                vm = vm,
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
                        notificationCount = attentionCount,
                        showNotifications = showNotifications,
                        attentionCount = attentionCount,
                        vaccinesDue = vaccinesDue,
                        onNotificationsClick = { showNotifications = !showNotifications },
                        onDismissNotifications = { showNotifications = false },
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
                            vm = vm,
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
                            vm = vm,
                            onGoManage = { tab = BottomTab.Pets }
                        )

                        BottomTab.Pets -> ManagePetsScreen(vm = vm)

                        BottomTab.Vets -> VetMapScreen()
                    }
                }
            }
        }
    }
}