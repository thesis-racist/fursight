package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
fun LoginForm(
    onLogin: (String, String, Boolean) -> Unit,
    onGoogleSignIn: (Boolean) -> Unit,
    onGoRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    authError: String? = null,
    authNotice: String? = null,
    isLoading: Boolean = false,
    rememberMe: Boolean = false,
    onRememberMeChange: (Boolean) -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isEmailFocused by remember { mutableStateOf(false) }
    var emailWasFocused by remember { mutableStateOf(false) }

    val emailError = EmailPolicy.validationError(email)
    val showEmailError =
        !isEmailFocused && emailWasFocused &&
            email.isNotBlank() && emailError != null
    val canLogin =
        email.isNotBlank() &&
            emailError == null &&
            password.isNotBlank()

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

        AuthTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showPassword,
            onTogglePassword = { showPassword = !showPassword }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RememberMeCheckbox(
                checked = rememberMe,
                onCheckedChange = onRememberMeChange
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onForgotPassword) {
                Text("Forgot Password?", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }

        if (authNotice != null) {
            AuthNoticeBanner(message = authNotice)
        }

        if (authError != null) {
            AuthErrorBanner(message = authError)
        }

        Button(
            onClick = { onLogin(email.trim(), password, rememberMe) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canLogin && !isLoading,
            colors = authButtonColors(),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.size(10.dp))
                Text("Logging in…", fontWeight = FontWeight.ExtraBold)
            } else {
                Text("Login", fontWeight = FontWeight.ExtraBold)
            }
        }

        // Google sign-in always remembers the session; the email/password
        // checkbox is independent of this provider action.
        AuthOrDivider()

        GoogleButton(onClick = { onGoogleSignIn(true) })

        TextButton(
            onClick = onGoRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("No account? Register", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}
