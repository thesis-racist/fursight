package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val AUTH_ERROR_COLOR = Color(0xFFFF6B6B)

internal val AUTH_NOTICE_COLOR = Color(0xFF14B8A6)

@Composable
internal fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF14B8A6),
    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White.copy(alpha = 0.75f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFF14B8A6),
    focusedContainerColor = Color.White.copy(alpha = 0.08f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
    errorBorderColor = AUTH_ERROR_COLOR,
    errorLabelColor = AUTH_ERROR_COLOR,
    errorTextColor = Color.White,
    errorContainerColor = AUTH_ERROR_COLOR.copy(alpha = 0.10f)
)