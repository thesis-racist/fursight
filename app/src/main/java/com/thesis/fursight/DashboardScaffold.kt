package com.thesis.fursight

import androidx.lifecycle.compose.LifecycleResumeEffect
import com.thesis.fursight.core.common.permission.permissionBlocked
import com.thesis.fursight.core.common.permission.openNotificationSettings
import com.thesis.fursight.core.common.permission.notificationsAllowed
import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.components.AppBottomBar
import com.thesis.fursight.core.ui.components.AppTopBar
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.BreedWeightRange
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.calendar.presentation.screen.CalendarScreen
import com.thesis.fursight.feature.calendar.presentation.state.CalendarCareItem
import com.thesis.fursight.feature.calendar.presentation.viewmodel.CalendarCareViewModel
import com.thesis.fursight.feature.chatbot.presentation.screen.ChatbotScreen
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetClinic
import com.thesis.fursight.feature.chatbot.presentation.state.NearbyVetLookupResult
import com.thesis.fursight.feature.dashboard.presentation.screen.HomeScreen
import com.thesis.fursight.feature.dashboard.presentation.components.AllPetCareScreen
import com.thesis.fursight.feature.dashboard.presentation.state.prioritizePetsForCare
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentInput
import com.thesis.fursight.feature.dashboard.presentation.state.FuriAssessmentState
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.FuriAssessmentViewModel
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.FuriInterventionViewModel
import com.thesis.fursight.feature.dashboard.domain.model.FuriIntervention
import com.thesis.fursight.feature.users.presentation.screen.TermsPrivacyScreen
import com.thesis.fursight.feature.users.presentation.viewmodel.AccountAgreementState
import com.thesis.fursight.feature.dashboard.presentation.state.CarePriority
import com.thesis.fursight.feature.dashboard.presentation.state.careStreak
import com.thesis.fursight.feature.dashboard.presentation.state.dailyChecksLogged
import com.thesis.fursight.feature.dashboard.presentation.state.STREAK_MIN_CHECKS
import com.thesis.fursight.feature.notifications.domain.model.NotificationKind
import com.thesis.fursight.feature.notifications.presentation.state.InboxStreak
import com.thesis.fursight.feature.dashboard.presentation.state.shouldShowPetsSkeleton
import com.thesis.fursight.feature.dashboard.presentation.viewmodel.HomeCareViewModel
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import com.thesis.fursight.feature.notifications.presentation.screen.NotificationsScreen
import com.thesis.fursight.feature.notifications.presentation.viewmodel.NotificationsViewModel
import com.thesis.fursight.feature.pets.presentation.screen.ManagePetsScreen
import com.thesis.fursight.feature.pets.presentation.screen.VaccinationPassportScreen
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.presentation.viewmodel.PetsViewModel
import com.thesis.fursight.feature.users.presentation.screen.ProfileScreen
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import com.thesis.fursight.feature.vets.presentation.location.hasVetLocationPermission
import com.thesis.fursight.feature.vets.presentation.location.locateForVetSearch
import com.thesis.fursight.feature.vets.presentation.screen.VetMapScreen
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetClinicViewModel
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/** Caps how long the dashboard may keep showing its skeleton before falling back to real UI. */
private const val DASHBOARD_LOAD_TIMEOUT_MS = 10_000L
private const val CHAT_VET_RADIUS_METERS = 20_000
private const val CHAT_VET_LIMIT = 3
private const val CHAT_SCREEN_STATE = "fursight_chat"

private suspend fun lookupNearbyVets(context: Context, clinics: VetClinicViewModel): NearbyVetLookupResult {
    if (!context.hasVetLocationPermission()) return NearbyVetLookupResult.PermissionRequired
    val location = context.locateForVetSearch(allowOlderCachedLocation = false)
        ?: return NearbyVetLookupResult.LocationUnavailable
    return clinics.findNearby(location.latitude, location.longitude, CHAT_VET_RADIUS_METERS).fold(
        onSuccess = { matches ->
            NearbyVetLookupResult.Success(
                clinics = matches.take(CHAT_VET_LIMIT).map { NearbyVetClinic(it.name, it.distanceMeters) },
                radiusMeters = CHAT_VET_RADIUS_METERS
            )
        },
        onFailure = { NearbyVetLookupResult.LookupFailed }
    )
}

private fun VaccinationRecord.toPetLogDraft(respondsToLogId: String? = null): LogDraft {
    val logType = if (recordType == PassportRecordType.DEWORMING) LogType.DEWORM else LogType.VACCINE
    val noteParts = buildList {
        add(
            if (recordType == PassportRecordType.DEWORMING) {
                "Deworming recorded${if (vaccineName == "Deworming") "" else ": $vaccineName"}"
            } else {
                "$vaccineName given"
            }
        )
        providerName?.let { add("Provider: $it") }
        nextDueOn?.let { add("Next date: $it") }
        notes.trim().takeIf { it.isNotEmpty() }?.let { add("Notes: ${it.take(1600)}") }
    }.joinToString(" · ").take(LogDraft.MAX_NOTE_LENGTH)
    return LogDraft(
        petId = petId,
        date = dateGiven,
        type = logType,
        note = noteParts,
        respondsToLogId = respondsToLogId,
        medicalRecordId = id
    )
}

private enum class DashboardRoute {
    Main,
    Profile,
    TermsPrivacy,
    Notifications,
    Ai,
    AiVets,
    AllPets,
    Vaccinations
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardScaffold(
    openNotificationsOnLaunch: Boolean,
    onNotificationsOpened: () -> Unit,
    petsVm: PetsViewModel,
    logsVm: LogsViewModel,
    authVm: AuthViewModel,
    profileVm: ProfileViewModel,
    themeVm: ThemeViewModel,
    agreementState: AccountAgreementState,
    onFuriChoice: (Boolean) -> Unit,
    onRequireLogin: () -> Unit,
    onAccountDeleted: () -> Unit = {}
) {

    val context = LocalContext.current

    // Live online/offline state. Drives the offline banner and the bounded load timeout so the
    // dashboard never leaves the user staring at a skeleton with no explanation.
    val isOffline by produceState(initialValue = false) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        if (manager == null) {
            value = false
            return@produceState
        }
        fun evaluate(): Boolean {
            val network = manager.activeNetwork ?: return true
            val capabilities = manager.getNetworkCapabilities(network) ?: return true
            return !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        value = evaluate()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                value = evaluate()
            }

            override fun onLost(network: Network) {
                value = evaluate()
            }

            override fun onUnavailable() {
                value = true
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            manager.registerNetworkCallback(request, callback)
        } catch (e: SecurityException) {
            // Missing ACCESS_NETWORK_STATE; stay optimistic rather than blocking the user.
        }
        awaitDispose {
            runCatching { manager.unregisterNetworkCallback(callback) }
        }
    }

    // Bounds how long the dashboard loads may stay pending before we abandon the skeleton and
    // show the real empty/error UI. Offline is handled immediately by the banner, so this only
    // guards a hung request on an apparently-online network.
    var hasLoadTimedOut by remember { mutableStateOf(false) }
    val petsState by petsVm.state.collectAsState()
    val breedCatalog by petsVm.breedCatalog.collectAsState()
    val logs by logsVm.logs.collectAsState()
    val isLogsListLoading by logsVm.isListLoading.collectAsState()
    val isLogSaving by logsVm.isSaving.collectAsState()
    val careVm: HomeCareViewModel = koinViewModel()
    val furiAssessmentVm: FuriAssessmentViewModel = koinViewModel()
    val interventionVm: FuriInterventionViewModel = koinViewModel()
    val trackedCare by interventionVm.state.collectAsState()
    val furiAssessments by furiAssessmentVm.assessments.collectAsState()
    var assessmentForeground by remember { mutableStateOf(false) }
    LifecycleResumeEffect(furiAssessmentVm) {
        assessmentForeground = true
        onPauseOrDispose {
            assessmentForeground = false
            furiAssessmentVm.updateAutomaticInputs(emptyList())
        }
    }
    DisposableEffect(furiAssessmentVm, interventionVm) {
        onDispose {
            furiAssessmentVm.clear()
            interventionVm.clear()
        }
    }
    val calendarCareVm: CalendarCareViewModel = koinViewModel()
    val isRemovingCare by calendarCareVm.isSaving.collectAsState()
    val removeCareError by calendarCareVm.errorMessage.collectAsState()
    val notificationsVm: NotificationsViewModel = koinViewModel()
    val notifications by notificationsVm.items.collectAsState()
    val notificationsLoading by notificationsVm.isLoading.collectAsState()
    val notificationsError by notificationsVm.error.collectAsState()
    val savedPreferences by profileVm.preferences.collectAsState()
    // What the phone itself allows; the Profile switch shows this together with the in-app
    // choice, so it can never say "on" while Android is blocking notifications.
    var phoneAllowsNotifications by remember { mutableStateOf(notificationsAllowed(context)) }
    var notificationsBlockedByPhone by remember { mutableStateOf(false) }
    LifecycleResumeEffect(savedPreferences.notificationsEnabled) {
        val allowedNow = notificationsAllowed(context)
        // Allowed while away (the first-launch prompt or the phone's settings): register now.
        if (allowedNow && !phoneAllowsNotifications && savedPreferences.notificationsEnabled) {
            notificationsVm.registerPushIfAllowed()
        }
        phoneAllowsNotifications = allowedNow
        onPauseOrDispose { }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        phoneAllowsNotifications = notificationsAllowed(context)
        if (granted && savedPreferences.notificationsEnabled) notificationsVm.registerPushIfAllowed()
        if (!granted && Build.VERSION.SDK_INT >= 33) {
            notificationsBlockedByPhone = permissionBlocked(context, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        hasLoadTimedOut = false
        // Register this phone for push on every start when notifications are allowed, so
        // reminders work without first tapping the bell (and on Android 12 and older too).
        launch {
            if (profileVm.loadPreferences().notificationsEnabled) notificationsVm.registerPushIfAllowed()
        }
        launch { petsVm.ensureBreedCatalog() }
    }

    // A resumed dashboard also needs check-ins saved on another device.
    LaunchedEffect(assessmentForeground, isOffline) {
        if (!assessmentForeground) return@LaunchedEffect
        if (!isOffline) {
            hasLoadTimedOut = false
            petsVm.loadPets()
            logsVm.loadLogs()
            careVm.refresh()
        }
        delay(DASHBOARD_LOAD_TIMEOUT_MS)
        hasLoadTimedOut = true
    }


    val upcomingCare by careVm.items.collectAsState()
    val isUpcomingCareLoading by careVm.isLoading.collectAsState()
    val logsError by logsVm.errorMessage.collectAsState()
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
    val chatScreenState = rememberSaveableStateHolder()
    var openPetLogsId by rememberSaveable { mutableStateOf<String?>(null) }
    var vaccinationPetId by rememberSaveable { mutableStateOf<String?>(null) }
    var vaccinationPendingPet by remember { mutableStateOf<Pet?>(null) }
    var vaccinationInitialNote by rememberSaveable { mutableStateOf("") }
    var vaccinationRespondsToId by rememberSaveable { mutableStateOf<String?>(null) }
    var passportLogType by rememberSaveable { mutableStateOf(LogType.VACCINE) }
    var calendarFocusPetId by rememberSaveable { mutableStateOf<String?>(null) }
    var calendarFocusDateText by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(openPetLogsId, assessmentForeground, isOffline) {
        if (assessmentForeground) interventionVm.load(openPetLogsId)
    }

    val today by produceState(initialValue = LocalDate.now()) {
        while (true) {
            delay(60_000L)
            value = LocalDate.now()
        }
    }
    val weightRangeForPet: (Pet) -> BreedWeightRange? = remember(breedCatalog) {
        { pet -> breedCatalog?.weightRangeFor(pet.species, pet.breed) }
    }
    val showPetsSkeleton = shouldShowPetsSkeleton(
        isPetsLoading = petsState.isLoading,
        hasPets = petsState.pets.isNotEmpty(),
        isLoadTimedOut = hasLoadTimedOut
    )
    val passportRevisions = remember { mutableStateMapOf<String, Int>() }
    val trackedPlans = remember { mutableStateMapOf<String, FuriIntervention?>() }
    LaunchedEffect(trackedCare) {
        val petId = trackedCare.petId
        if (petId != null && !trackedCare.isLoading && !trackedCare.isSaving && !trackedCare.loadFailed) {
            trackedPlans[petId] = trackedCare.intervention
        }
    }
    val currentTrackedPlans = trackedPlans.toMap()
    val currentPassportRevisions = passportRevisions.toMap()
    val assessmentInputs = remember(petsState.pets, logs, upcomingCare, today, currentPassportRevisions, currentTrackedPlans) {
        val firstDay = today.minusDays(13)
        val recentLogsByPet = logs.filter { it.date in firstDay..today }.groupBy { it.petId }
        val careByPet = upcomingCare.groupBy { it.petId }
        petsState.pets.associate { pet ->
            pet.id to FuriAssessmentInput(
                pet, today, recentLogsByPet[pet.id].orEmpty(), careByPet[pet.id].orEmpty(),
                currentPassportRevisions[pet.id] ?: 0,
                currentTrackedPlans[pet.id]
            )
        }
    }
    val runAutomaticFuri = agreementState.agreement?.allowsAutomaticFuri == true &&
        !agreementState.busy && assessmentForeground && !isOffline
    val readyForAssessments = !petsState.isLoading && !isLogsListLoading && !isLogSaving && !isUpcomingCareLoading
    LaunchedEffect(runAutomaticFuri, readyForAssessments, assessmentInputs, openPetLogsId) {
        if (!runAutomaticFuri || !readyForAssessments) {
            furiAssessmentVm.updateAutomaticInputs(emptyList())
        } else {
            val eligible = assessmentInputs.values.filter {
                it.pet.id == openPetLogsId || it.recentLogs.isNotEmpty() ||
                    it.upcomingCare.isNotEmpty() || it.passportRevision > 0
            }
            furiAssessmentVm.updateAutomaticInputs(eligible.sortedBy { it.pet.id != openPetLogsId })
        }
    }
    val currentAssessments = remember(assessmentInputs, furiAssessments) {
        assessmentInputs.mapNotNull { (petId, input) ->
            furiAssessments[petId]?.displayFor(input)?.let { petId to it }
        }.toMap()
    }
    val careCards = remember(petsState.pets, logs, upcomingCare, today, weightRangeForPet, currentAssessments) {
        prioritizePetsForCare(petsState.pets, logs, today, upcomingCare, weightRangeForPet).map { card ->
            val result = currentAssessments[card.pet.id] as? FuriAssessmentState.Ready
            card.copy(furiAssessment = result?.assessment)
        }
    }
    val careStreakDays = remember(petsState.pets, logs, today) { careStreak(petsState.pets, logs, today) }
    val inboxStreak = remember(petsState.pets, logs, today, careStreakDays) {
        val petsLeft = petsState.pets.filter { dailyChecksLogged(it.id, today, logs) < STREAK_MIN_CHECKS }
        if (petsState.pets.isEmpty()) null
        // careStreak already includes today once it counts; the card shows the streak before today otherwise.
        else InboxStreak(careStreakDays, petsLeft.map { it.name }, petsLeft.firstOrNull()?.id)
    }
    val calendarCare = remember(upcomingCare) {
        upcomingCare.map { item ->
            CalendarCareItem(item.id, item.petId, item.title, item.recordType, item.dueOn, item.dueTime)
        }
    }
    LaunchedEffect(tab) {
        if (tab == BottomTab.Calendar) careVm.refresh()
        notificationsVm.refresh()
    }
    LaunchedEffect(route) {
        if (route == DashboardRoute.Profile) {
            profileVm.refreshUserProfile()
            authVm.refreshPasswordStatus()
        }
    }
    LaunchedEffect(savedPreferences.notificationsEnabled, savedPreferences.remindersEnabled) {
        delay(300)
        notificationsVm.updateDeliveryPreferences(
            savedPreferences.notificationsEnabled,
            savedPreferences.remindersEnabled
        )
    }
    LaunchedEffect(openNotificationsOnLaunch) {
        if (openNotificationsOnLaunch) {
            notificationsVm.refresh()
            route = DashboardRoute.Notifications
            onNotificationsOpened()
        }
    }

    when (route) {
        DashboardRoute.Notifications -> NotificationsScreen(
            notifications = notifications,
            isLoading = notificationsLoading,
            error = notificationsError,
            streak = inboxStreak,
            pets = petsState.pets,
            onBack = { route = DashboardRoute.Main },
            onRefresh = notificationsVm::refresh,
            onOpen = { notification ->
                if (!notification.isRead) notificationsVm.markRead(notification.id)
                val petId = notification.petId?.takeIf { id -> petsState.pets.any { it.id == id } }
                when (notification.kind) {
                    NotificationKind.CARE_DATE -> {
                        calendarFocusPetId = petId
                        calendarFocusDateText = notification.dueOn?.toString()
                        openPetLogsId = null
                        tab = BottomTab.Calendar
                        route = DashboardRoute.Main
                    }
                    NotificationKind.STREAK, NotificationKind.DAILY_CHECK -> if (petId != null) {
                        petsVm.selectPet(petId)
                        openPetLogsId = petId
                        tab = BottomTab.Home
                        route = DashboardRoute.Main
                    }
                    NotificationKind.ACCOUNT, NotificationKind.OTHER -> Unit
                }
            },
            onDismiss = { ids -> notificationsVm.dismiss(ids) },
            onMarkRead = { ids -> notificationsVm.markRead(ids) },
            onReadAll = notificationsVm::markAllRead,
            onKeepStreak = { petId ->
                petsVm.selectPet(petId)
                openPetLogsId = petId
                tab = BottomTab.Home
                route = DashboardRoute.Main
            }
        )

        DashboardRoute.Profile -> {
            // The phone's Back returns to Home instead of closing the app. ProfileScreen's own
            // handler (unsaved name) is registered later, so it still wins while it is enabled.
            BackHandler { route = DashboardRoute.Main }
            val hasPassword by authVm.hasPassword.collectAsState()
            val hasGoogleIdentity = authVm.isGoogleUser()

            ProfileScreen(
                userProfile = userProfile,
                currentTheme = currentTheme,
                notificationsEnabled = savedPreferences.notificationsEnabled && phoneAllowsNotifications,
                remindersEnabled = savedPreferences.remindersEnabled,
                aiSuggestionsEnabled = savedPreferences.aiSuggestionsEnabled,
                onOpenTermsPrivacy = { route = DashboardRoute.TermsPrivacy },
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
                    if (enabled && !phoneAllowsNotifications) {
                        // Ask Android when it still can; once it is blocked (or on Android 12
                        // and older), the phone's settings are the only way to turn it on.
                        if (Build.VERSION.SDK_INT >= 33 && !notificationsBlockedByPhone) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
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
                            onAccountDeleted()
                            petsVm.clearPets()
                            logsVm.clearLogs()
                            careVm.clearUpcomingCare()
                            profileVm.clearUserProfile()
                            authVm.logout {
                                onRequireLogin()
                            }
                        }
                    }
                },
                isDeletingAccount = profileState.isLoading,
                onSignOut = {
                    notificationsVm.unregisterPush {
                        route = DashboardRoute.Main
                        petsVm.clearPets()
                        logsVm.clearLogs()
                        careVm.clearUpcomingCare()
                        onRequireLogin()
                    }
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

        DashboardRoute.TermsPrivacy -> {
            TermsPrivacyScreen(
                state = agreementState,
                onFuriChoice = onFuriChoice,
                onBack = { route = DashboardRoute.Profile }
            )
        }

        DashboardRoute.Ai -> {
            val vetClinics: VetClinicViewModel = koinViewModel()
            chatScreenState.SaveableStateProvider(CHAT_SCREEN_STATE) {
                ChatbotScreen(
                    initialPetId = aiPetId,
                    aiSuggestionsEnabled = savedPreferences.aiSuggestionsEnabled,
                    onFindNearbyVets = { route = DashboardRoute.AiVets },
                    nearbyVetLookup = { lookupNearbyVets(context.applicationContext, vetClinics) },
                    onBack = {
                        chatScreenState.removeState(CHAT_SCREEN_STATE)
                        aiPetId = null
                        route = DashboardRoute.Main
                    }
                )
            }
        }

        DashboardRoute.AiVets -> {
            BackHandler { route = DashboardRoute.Ai }
            Scaffold(topBar = {
                TopAppBar(
                    title = { Text("Nearby vets") },
                    navigationIcon = {
                        IconButton(onClick = { route = DashboardRoute.Ai }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to FurSight AI")
                        }
                    }
                )
            }) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    VetMapScreen(initialRadiusMeters = CHAT_VET_RADIUS_METERS)
                }
            }
        }

        DashboardRoute.AllPets -> {
            // The phone's Back returns to Home instead of closing the app.
            BackHandler { route = DashboardRoute.Main }
            AllPetCareScreen(
                cards = careCards,
                onBack = { route = DashboardRoute.Main },
                onPetSelected = { card ->
                    petsVm.selectPet(card.pet.id)
                    openPetLogsId = card.pet.id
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
                        vaccinationPetId = null
                        vaccinationPendingPet = null
                        vaccinationInitialNote = ""
                        vaccinationRespondsToId = null
                        passportLogType = LogType.VACCINE
                        route = DashboardRoute.Main
                    },
                    onRecordSaved = { record ->
                        passportRevisions[pet.id] = (passportRevisions[pet.id] ?: 0) + 1
                        val savedLogType = if (record.recordType == PassportRecordType.DEWORMING)
                            LogType.DEWORM else LogType.VACCINE
                        val respondsToLogId = vaccinationRespondsToId.takeIf {
                            passportLogType == savedLogType
                        }
                        vaccinationRespondsToId = null
                        logsVm.syncMedicalRecordLog(record.toPetLogDraft(respondsToLogId)) {
                            careVm.refresh()
                        }
                    },
                    onRecordUpdated = { record ->
                        passportRevisions[pet.id] = (passportRevisions[pet.id] ?: 0) + 1
                        logsVm.syncMedicalRecordLog(record.toPetLogDraft()) {
                            careVm.refresh()
                        }
                    },
                    onRecordDeleted = {
                        passportRevisions[pet.id] = (passportRevisions[pet.id] ?: 0) + 1
                        logsVm.loadLogs(forceRefresh = true)
                        careVm.refresh()
                    },
                    onHealthContextChanged = {
                        passportRevisions[pet.id] = (passportRevisions[pet.id] ?: 0) + 1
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
                        isHome = tab == BottomTab.Home,
                        displayName = userProfile?.getDisplayNameOrDefault(),
                        avatarUrl = userProfile?.avatarUrl,
                        notificationCount = notifications.count { !it.isRead },
                        onNotificationsClick = {
                            notificationsVm.refresh()
                            route = DashboardRoute.Notifications
                            if (Build.VERSION.SDK_INT >= 33 && savedPreferences.notificationsEnabled) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onProfileClick = {
                            route = DashboardRoute.Profile
                        },
                        streakDays = careStreakDays.takeIf { petsState.pets.isNotEmpty() }
                    )
                },
                bottomBar = {
                    AppBottomBar(
                        selected = tab,
                        onSelect = { tab = it }
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    AnimatedVisibility(
                        visible = isOffline,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                    ) {
                        OfflineBanner()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                    ) {
                        when (tab) {
                            BottomTab.Home -> HomeScreen(
                                pets = petsState.pets,
                                logs = logs,
                                interventionVm = interventionVm,
                                furiAssessments = currentAssessments,
                                onAssessPet = { petId ->
                                    assessmentInputs[petId]?.let(furiAssessmentVm::assess)
                                },
                                weightRangeForPet = weightRangeForPet,
                                isPetsLoading = petsState.isLoading,
                                isLogsLoading = isLogsListLoading,
                                isLoadTimedOut = hasLoadTimedOut,
                                onSelectPet = petsVm::selectPet,
                            onUpdatePet = petsVm::updatePet,
                            onAddLog = logsVm::addLog,
                            onAddLogs = logsVm::addLogs,
                            onUpdateLog = logsVm::updateLog,
                            onDeleteLog = logsVm::deleteLog,
                            onLogsRefresh = logsVm::loadLogs,
                            onGoManage = {
                                openAddPetOnPetsTab = true
                                tab = BottomTab.Pets
                            },
                            onOpenAi = { petId ->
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
                            openPetLogsId = openPetLogsId,
                            onOpenPetLogs = { openPetLogsId = it },
                            onClosePetLogs = { openPetLogsId = null },
                            today = today,
                            careVm = careVm,
                            onOpenCalendar = { petId, date ->
                                calendarFocusPetId = petId
                                calendarFocusDateText = date?.toString()
                                openPetLogsId = null
                                tab = BottomTab.Calendar
                            },
                            // The Calendar's remove rule (calendar-only entries are deleted,
                            // Passport records and records with photos only lose the date),
                            // then Home's care list refreshes so every screen agrees.
                            isRemovingCare = isRemovingCare,
                            removeCareError = removeCareError,
                            onClearRemoveCareError = calendarCareVm::clearError,
                            onRemoveScheduledCare = { care, onRemoved ->
                                calendarCareVm.remove(care.id, care.recordType) {
                                    careVm.refresh()
                                    onRemoved()
                                }
                            }
                        )

                        BottomTab.Calendar -> CalendarScreen(
                            pets = petsState.pets,
                            logs = logs,
                            care = calendarCare,
                            isNoteSaving = isLogSaving,
                            noteError = logsError,
                            onAddNote = logsVm::addLog,
                            onCareSaved = careVm::refresh,
                            onGoManage = { tab = BottomTab.Pets },
                            isLoading = showPetsSkeleton,
                            focusPetId = calendarFocusPetId,
                            focusDate = calendarFocusDateText?.let(LocalDate::parse),
                            onFocusConsumed = {
                                calendarFocusPetId = null
                                calendarFocusDateText = null
                            }
                        )

                        BottomTab.Pets -> ManagePetsScreen(
                            pets = petsState.pets,
                            selectedPetId = petsState.selectedPetId,
                            careStatusByPetId = careCards.associate { card ->
                                card.pet.id to when (card.priority) {
                                    CarePriority.ATTENTION -> "Care review"
                                    CarePriority.FOLLOW_UP -> "Follow-up"
                                    CarePriority.CHECK_IN -> "Care today"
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
                            onAddPetOpened = { openAddPetOnPetsTab = false },
                            breedCatalog = breedCatalog,
                            onEnsureBreedCatalog = petsVm::ensureBreedCatalog,
                            isLoading = showPetsSkeleton
                        )

                        BottomTab.Vets -> VetMapScreen()
                    }
                }
                }
            }
        }
    }
}

@Composable
internal fun OfflineBanner(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.errorContainer,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = colors.onErrorContainer,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "No internet connection",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onErrorContainer
                )
                Text(
                    text = "Showing your last-known data until you're back online.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onErrorContainer.copy(alpha = 0.9f)
                )
            }
        }
    }
}
