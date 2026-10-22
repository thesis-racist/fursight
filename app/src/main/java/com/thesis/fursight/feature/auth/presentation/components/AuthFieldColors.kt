package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** True when the active [MaterialTheme] colour scheme is a dark one. */
@Composable
internal fun authIsDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
internal fun authErrorColor(): Color = MaterialTheme.colorScheme.error

@Composable
internal fun authNoticeColor(): Color = MaterialTheme.colorScheme.primary

@Composable
internal fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error,
    errorTextColor = MaterialTheme.colorScheme.onSurface,
    errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
)

/**
 * Shared colours for every primary auth button. Applying one definition keeps a
 * disabled button from falling back to the Material default container, which made
 * "Send Reset Code" and "Reset Password" look washed out next to Login and Create
 * Account.
 */
@Composable
internal fun authButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f)
)
