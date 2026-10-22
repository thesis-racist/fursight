package com.thesis.fursight.feature.users.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.security.PasswordStrengthPolicy
import com.thesis.fursight.feature.auth.presentation.components.PasswordStrengthMeter

@Composable
internal fun PasswordEditorDialog(
    hasPassword: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        currentPassword: String?,
        newPassword: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var currentPasswordVisible by remember { mutableStateOf(false) }

    val dialogTitle = if (hasPassword) {
        "Change Password"
    } else {
        "Add Password"
    }

    val dialogDescription = if (hasPassword) {
        "Enter your current password and a new password to change it."
    } else {
        "Add a password to enable email/password login alongside Google Sign-In."
    }

    val doPasswordsMatch =
        newPassword == confirmPassword && newPassword.isNotBlank()

    val meetsPolicy = PasswordStrengthPolicy.meetsPolicy(newPassword)

    val canSubmit = if (hasPassword) {
        currentPassword.isNotBlank() &&
            doPasswordsMatch &&
            meetsPolicy
    } else {
        doPasswordsMatch &&
            meetsPolicy
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(dialogTitle)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(dialogDescription)

                if (hasPassword) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation = if (currentPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    currentPasswordVisible = !currentPasswordVisible
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentPasswordVisible) {
                                        Icons.Rounded.Visibility
                                    } else {
                                        Icons.Rounded.VisibilityOff
                                    },
                                    contentDescription = if (currentPasswordVisible) {
                                        "Hide password"
                                    } else {
                                        "Show password"
                                    }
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
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                passwordVisible = !passwordVisible
                            }
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.Visibility
                                } else {
                                    Icons.Rounded.VisibilityOff
                                },
                                contentDescription = if (passwordVisible) {
                                    "Hide password"
                                } else {
                                    "Show password"
                                }
                            )
                        }
                    }
                )

                PasswordStrengthMeter(password = newPassword)

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password") },
                    singleLine = true,
                    visualTransformation = if (confirmPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                confirmPasswordVisible = !confirmPasswordVisible
                            }
                        ) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) {
                                    Icons.Rounded.Visibility
                                } else {
                                    Icons.Rounded.VisibilityOff
                                },
                                contentDescription = if (confirmPasswordVisible) {
                                    "Hide password"
                                } else {
                                    "Show password"
                                }
                            )
                        }
                    },
                    isError = confirmPassword.isNotBlank() && !doPasswordsMatch,
                    supportingText = {
                        if (confirmPassword.isNotBlank() && !doPasswordsMatch) {
                            Text(
                                text = "Passwords do not match",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        currentPassword.takeIf { hasPassword },
                        newPassword
                    ) {
                        onDismiss()
                    }
                },
                enabled = canSubmit
            ) {
                Text(
                    if (hasPassword) {
                        "Change Password"
                    } else {
                        "Add Password"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Test-friendly version of [PasswordEditorDialog] that renders the full form (fields,
 * strength meter, and both buttons) inside a plain [Column] rather than a Material 3
 * [AlertDialog]. Material 3's AlertDialog renders its content in a **separate window**
 * that compose-test semantics cannot inspect, so instrumentation tests must use this
 * Composable to exercise field input, strength-meter visibility, and button states.
 */
@Composable
internal fun PasswordEditorForm(
    hasPassword: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        currentPassword: String?,
        newPassword: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var currentPasswordVisible by remember { mutableStateOf(false) }

    val dialogTitle = if (hasPassword) "Change Password" else "Add Password"
    val dialogDescription = if (hasPassword) {
        "Enter your current password and a new password to change it."
    } else {
        "Add a password to enable email/password login alongside Google Sign-In."
    }

    val doPasswordsMatch =
        newPassword == confirmPassword && newPassword.isNotBlank()
    val meetsPolicy = PasswordStrengthPolicy.meetsPolicy(newPassword)
    val canSubmit = if (hasPassword) {
        currentPassword.isNotBlank() &&
            doPasswordsMatch &&
            meetsPolicy
    } else {
        doPasswordsMatch &&
            meetsPolicy
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(dialogTitle)
        Text(dialogDescription)

        if (hasPassword) {
            OutlinedTextField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = { Text("Current Password") },
                singleLine = true,
                visualTransformation = if (currentPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    VisibilityToggleIcon(
                        isVisible = currentPasswordVisible,
                        onToggle = { currentPasswordVisible = !currentPasswordVisible }
                    )
                }
            )
        }

        OutlinedTextField(
            value = newPassword,
            onValueChange = { newPassword = it },
            label = { Text("New Password") },
            singleLine = true,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                VisibilityToggleIcon(
                    isVisible = passwordVisible,
                    onToggle = { passwordVisible = !passwordVisible }
                )
            }
        )

        PasswordStrengthMeter(password = newPassword)

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = if (confirmPasswordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                VisibilityToggleIcon(
                    isVisible = confirmPasswordVisible,
                    onToggle = { confirmPasswordVisible = !confirmPasswordVisible }
                )
            },
            isError = confirmPassword.isNotBlank() && !doPasswordsMatch,
            supportingText = {
                if (confirmPassword.isNotBlank() && !doPasswordsMatch) {
                    Text(
                        text = "Passwords do not match",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        )

        Button(
            onClick = {
                onSubmit(
                    currentPassword.takeIf { hasPassword },
                    newPassword
                ) {
                    onDismiss()
                }
            },
            enabled = canSubmit
        ) {
            Text(dialogTitle)
        }
        TextButton(
            onClick = onDismiss
        ) {
            Text("Cancel")
        }
    }
}

@Composable
private fun VisibilityToggleIcon(
    isVisible: Boolean,
    onToggle: () -> Unit
) {
    IconButton(
        onClick = onToggle
    ) {
        Icon(
            imageVector = if (isVisible) {
                Icons.Rounded.Visibility
            } else {
                Icons.Rounded.VisibilityOff
            },
            contentDescription = if (isVisible) {
                "Hide password"
            } else {
                "Show password"
            }
        )
    }
}
