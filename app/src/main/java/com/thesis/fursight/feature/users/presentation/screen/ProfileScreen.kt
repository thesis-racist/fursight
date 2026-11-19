package com.thesis.fursight.feature.users.presentation.screen

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.theme.ThemePreference
import com.thesis.fursight.feature.users.domain.model.UserProfile
import com.thesis.fursight.feature.users.presentation.components.DeleteAccountDialog
import com.thesis.fursight.feature.users.presentation.components.PasswordEditorDialog
import com.thesis.fursight.feature.users.presentation.components.ProfileAccountSection
import com.thesis.fursight.feature.users.presentation.components.ProfileActionsSection
import com.thesis.fursight.feature.users.presentation.components.ProfileAppearanceSection
import com.thesis.fursight.feature.users.presentation.components.ProfileAvatarCard
import com.thesis.fursight.feature.users.presentation.components.PhonePermissionsSection
import com.thesis.fursight.feature.users.presentation.components.ProfilePreferencesSection
import com.thesis.fursight.feature.users.presentation.components.ProfileTopBar


@Composable
internal fun ProfileScreen(
    userProfile: UserProfile?,
    currentTheme: ThemePreference,
    notificationsEnabled: Boolean,
    remindersEnabled: Boolean,
    aiSuggestionsEnabled: Boolean,
    errorMessage: String? = null,
    hasPassword: Boolean = false,
    hasGoogleIdentity: Boolean = false,
    onBack: () -> Unit,
    onDisplayNameCommit: (String) -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onAiSuggestionsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit = {},
    isDeletingAccount: Boolean = false,
    onAddPassword: (
        currentPassword: String?,
        newPassword: String,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _ -> },
    onOpenTermsPrivacy: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current

    val displayName =
        userProfile?.getDisplayNameOrDefault().orEmpty()
    val email = userProfile?.email ?: ""
    val avatarUrl = userProfile?.avatarUrl

    var editedName by remember(displayName) {
        mutableStateOf(displayName)
    }

    var committedName by remember(displayName) {
        mutableStateOf(displayName)
    }

    fun commitDisplayName() {
        val trimmed = editedName.trim()
        if (trimmed == committedName) {
            return
        }
        committedName = trimmed
        onDisplayNameCommit(trimmed)
    }

    fun handleDisplayNameFocusChange(focused: Boolean) {
        if (!focused) {
            commitDisplayName()
        }
    }

    var showPasswordDialog by remember {
        mutableStateOf(false)
    }

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let(onUploadAvatar)
    }

    BackHandler(enabled = editedName.trim() != committedName) {
        commitDisplayName()
        onBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            ProfileTopBar(
                onBack = onBack
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            ProfileAvatarCard(
                displayName = editedName,
                email = email,
                avatarUrl = avatarUrl,
                onAvatarClick = {
                    imagePickerLauncher.launch("image/*")
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            ProfileAccountSection(
                displayName = editedName,
                onDisplayNameChange = {
                    editedName = it
                },
                onDisplayNameFocusChange = ::handleDisplayNameFocusChange,
                onDisplayNameDone = {
                    commitDisplayName()
                    focusManager.clearFocus()
                },
                email = email,
                hasPassword = hasPassword,
                hasGoogleIdentity = hasGoogleIdentity,
                onOpenPasswordDialog = {
                    showPasswordDialog = true
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            ProfileAppearanceSection(
                currentTheme = currentTheme,
                onThemeChange = onThemeChange
            )

            Spacer(modifier = Modifier.height(20.dp))

            ProfilePreferencesSection(
                notificationsEnabled = notificationsEnabled,
                remindersEnabled = remindersEnabled,
                aiSuggestionsEnabled = aiSuggestionsEnabled,
                onNotificationsChange = onNotificationsChange,
                onRemindersChange = onRemindersChange,
                onAiSuggestionsChange = onAiSuggestionsChange,
                onOpenTermsPrivacy = onOpenTermsPrivacy
            )

            Spacer(modifier = Modifier.height(20.dp))

            PhonePermissionsSection()

            Spacer(modifier = Modifier.height(20.dp))

            ProfileActionsSection(
                onSignOut = onSignOut,
                onDeleteAccount = {
                    showDeleteDialog = true
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            isDeleting = isDeletingAccount,
            onDismiss = {
                showDeleteDialog = false
            },
            onConfirm = {
                showDeleteDialog = false
                onDeleteAccount()
            }
        )
    }

    if (showPasswordDialog) {
        PasswordEditorDialog(
            hasPassword = hasPassword,
            onDismiss = {
                showPasswordDialog = false
            },
            onSubmit = onAddPassword
        )
    }
}
