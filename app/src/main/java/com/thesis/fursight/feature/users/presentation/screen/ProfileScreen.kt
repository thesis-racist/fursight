package com.thesis.fursight.feature.users.presentation.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.feature.users.presentation.components.PreferenceDivider
import com.thesis.fursight.feature.users.presentation.components.PreferenceToggleRow
import com.thesis.fursight.core.ui.theme.ThemePreference
import com.thesis.fursight.feature.users.domain.model.UserProfile

/**
 * Profile screen for managing user account settings and preferences.
 *
 * @param userProfile The current user's profile data
 * @param currentTheme The current theme preference
 * @param notificationsEnabled Whether notifications are enabled
 * @param remindersEnabled Whether reminder alerts are enabled
 * @param aiSuggestionsEnabled Whether AI quick suggestions are enabled
 * @param hasPassword Whether the user already has a password set
 * @param hasGoogleIdentity Whether the user has a Google identity (regardless of sign-in method)
 * @param onBack Callback when user navigates back
 * @param onSaveProfile Callback to save the display name
 * @param onUploadAvatar Callback to upload a new avatar image
 * @param onThemeChange Callback when theme preference changes
 * @param onNotificationsChange Callback when notification preference changes
 * @param onRemindersChange Callback when reminder preference changes
 * @param onAiSuggestionsChange Callback when AI suggestions preference changes
 * @param onSignOut Callback when user signs out
 * @param onAddPassword Callback to add password to Google-only account (for dual login)
 */
@Composable
internal fun ProfileScreen(
    userProfile: UserProfile?,
    currentTheme: ThemePreference,
    notificationsEnabled: Boolean,
    remindersEnabled: Boolean,
    aiSuggestionsEnabled: Boolean,
    hasPassword: Boolean = false,
    hasGoogleIdentity: Boolean = false,
    onBack: () -> Unit,
    onSaveProfile: (String) -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onAiSuggestionsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onAddPassword: (currentPassword: String?, newPassword: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
) {
    val colors = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    // Get display info from user profile or use defaults
    val displayName = userProfile?.getDisplayNameOrDefault() ?: "Pet Owner"
    val email = userProfile?.email ?: ""
    val avatarUrl = userProfile?.avatarUrl
    // Note: hasGoogleIdentity is passed as parameter, not derived from potentially null userProfile

    var editedName by remember(displayName) { mutableStateOf(displayName) }
    var showAddPasswordDialog by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var currentPasswordVisible by remember { mutableStateOf(false) }

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onUploadAvatar(it) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = colors.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "Profile Settings",
                        color = colors.onBackground,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Manage your account and preferences",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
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
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clickable { imagePickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape),
                            shape = CircleShape,
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                        ) {
                            if (avatarUrl.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "Profile photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        // Camera/Plus icon badge at bottom-right
                        Surface(
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = (-4).dp, y = (-4).dp),
                            shape = CircleShape,
                            color = colors.primary,
                            tonalElevation = 2.dp,
                            shadowElevation = 2.dp,
                            border = BorderStroke(2.dp, colors.surface)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Upload photo",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = editedName.ifBlank { "Pet Owner" },
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = email,
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Account",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Display Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Signed-in Account") },
                        enabled = false,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )

                    // Show "Change Password" button if user has a password (regardless of provider)
                    if (hasPassword) {
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { showAddPasswordDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f))
                        ) {
                            Text("Change Password")
                        }
                    }

                    // Show "Add Password" button only for Google users without a password
                    if (hasGoogleIdentity && !hasPassword) {
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { showAddPasswordDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f))
                        ) {
                            Text("Add Password for Email Login")
                        }
                    }
                }
            }

            // Add/Change Password Dialog
            if (showAddPasswordDialog) {
                val dialogTitle = if (hasPassword) "Change Password" else "Add Password"
                val dialogDescription = if (hasPassword) {
                    "Enter your current password and a new password to change it."
                } else {
                    "Add a password to enable email/password login alongside Google Sign-In."
                }
                val isPasswordValid = newPassword.length >= 6
                val doPasswordsMatch = newPassword == confirmPassword && newPassword.isNotBlank()
                val canSubmit = if (hasPassword) {
                    currentPassword.isNotBlank() && isPasswordValid && doPasswordsMatch
                } else {
                    isPasswordValid && doPasswordsMatch
                }

                AlertDialog(
                    onDismissRequest = {
                        showAddPasswordDialog = false
                        currentPassword = ""
                        newPassword = ""
                        confirmPassword = ""
                        passwordVisible = false
                        confirmPasswordVisible = false
                        currentPasswordVisible = false
                    },
                    title = { Text(dialogTitle) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(dialogDescription)

                            // Current password field (only for Change Password)
                            if (hasPassword) {
                                OutlinedTextField(
                                    value = currentPassword,
                                    onValueChange = { currentPassword = it },
                                    label = { Text("Current Password") },
                                    singleLine = true,
                                    visualTransformation = if (currentPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = {
                                        IconButton(onClick = { currentPasswordVisible = !currentPasswordVisible }) {
                                            Icon(
                                                imageVector = if (currentPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                                contentDescription = if (currentPasswordVisible) "Hide password" else "Show password"
                                            )
                                        }
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("New Password") },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                isError = newPassword.isNotBlank() && !isPasswordValid,
                                supportingText = {
                                    if (newPassword.isNotBlank() && !isPasswordValid) {
                                        Text("Password must be at least 6 characters", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            )

                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = { Text("Confirm Password") },
                                singleLine = true,
                                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                        Icon(
                                            imageVector = if (confirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                isError = confirmPassword.isNotBlank() && !doPasswordsMatch,
                                supportingText = {
                                    if (confirmPassword.isNotBlank() && !doPasswordsMatch) {
                                        Text("Passwords do not match", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (canSubmit) {
                                    onAddPassword(
                                        currentPassword.takeIf { hasPassword },
                                        newPassword
                                    ) {
                                        // Close dialog and clear fields on success
                                        showAddPasswordDialog = false
                                        currentPassword = ""
                                        newPassword = ""
                                        confirmPassword = ""
                                        passwordVisible = false
                                        confirmPasswordVisible = false
                                        currentPasswordVisible = false
                                    }
                                }
                            },
                            enabled = canSubmit
                        ) {
                            Text(if (hasPassword) "Change Password" else "Add Password")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showAddPasswordDialog = false
                            currentPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                            passwordVisible = false
                            confirmPasswordVisible = false
                            currentPasswordVisible = false
                        }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Appearance",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Choose how the app looks",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = currentTheme == ThemePreference.LIGHT,
                            onClick = { onThemeChange(ThemePreference.LIGHT) },
                            shape = SegmentedButtonDefaults.itemShape(0, 3)
                        ) {
                            Text("Light")
                        }

                        SegmentedButton(
                            selected = currentTheme == ThemePreference.DARK,
                            onClick = { onThemeChange(ThemePreference.DARK) },
                            shape = SegmentedButtonDefaults.itemShape(1, 3)
                        ) {
                            Text("Dark")
                        }

                        SegmentedButton(
                            selected = currentTheme == ThemePreference.SYSTEM,
                            onClick = { onThemeChange(ThemePreference.SYSTEM) },
                            shape = SegmentedButtonDefaults.itemShape(2, 3)
                        ) {
                            Text("System")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = when (currentTheme) {
                            ThemePreference.LIGHT -> "Light mode is currently active."
                            ThemePreference.DARK -> "Dark mode is currently active."
                            ThemePreference.SYSTEM -> "The app follows your device appearance."
                        },
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Preferences",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Control how the app behaves",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    PreferenceToggleRow(
                        title = "Notifications",
                        subtitle = "Receive reminders and updates",
                        checked = notificationsEnabled,
                        onCheckedChange = onNotificationsChange
                    )

                    PreferenceDivider()

                    PreferenceToggleRow(
                        title = "Reminder Alerts",
                        subtitle = "Show pet-care and vaccine reminders",
                        checked = remindersEnabled,
                        onCheckedChange = onRemindersChange
                    )

                    PreferenceDivider()

                    PreferenceToggleRow(
                        title = "AI Quick Suggestions",
                        subtitle = "Show suggested prompts in AI chat",
                        checked = aiSuggestionsEnabled,
                        onCheckedChange = onAiSuggestionsChange
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Actions",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { onSaveProfile(editedName.trim().ifBlank { displayName }) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Changes")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    HorizontalDivider(color = colors.outlineVariant)

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Text("Sign Out")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}