package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.security.EmailPolicy


@Composable
internal fun ForgotPasswordEmailForm(
    onSubmit: (String) -> Unit,
    onBackToLogin: () -> Unit,
    authError: String? = null,
    authNotice: String? = null,
    resendSecondsRemaining: Int = 0
) {
    var email by remember { mutableStateOf("") }
    var isEmailFocused by remember { mutableStateOf(false) }
    var emailWasFocused by remember { mutableStateOf(false) }

    val emailError = EmailPolicy.validationError(email)
    val showEmailError =
        !isEmailFocused && emailWasFocused &&
            email.isNotBlank() && emailError != null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AuthTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            keyboardType = KeyboardType.Email,
            isError = showEmailError,
            supportingText = if (showEmailError) emailError else null,
            onFocusChanged = { focused ->
                isEmailFocused = focused
                if (focused) {
                    emailWasFocused = true
                }
            }
        )

        if (authNotice != null) {
            AuthNoticeBanner(message = authNotice)
        }

        if (authError != null) {
            AuthErrorBanner(message = authError)
        }

        Button(
            onClick = { onSubmit(email.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = email.isNotBlank() && emailError == null,
            colors = authButtonColors(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = if (resendSecondsRemaining > 0) {
                    "Send Reset Code (${resendSecondsRemaining}s)"
                } else {
                    "Send Reset Code"
                },
                fontWeight = FontWeight.ExtraBold
            )
        }

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}