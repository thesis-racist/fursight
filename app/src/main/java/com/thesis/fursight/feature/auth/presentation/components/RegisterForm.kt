package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.security.EmailPolicy
import com.thesis.fursight.core.security.PasswordStrengthPolicy

@Composable
fun RegisterForm(
    onCreateAccount: (String, String) -> Unit,
    onGoogleSignIn: (Boolean) -> Unit,
    onBackToLogin: () -> Unit,
    authError: String? = null,
    authNotice: String? = null
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isEmailFocused by remember { mutableStateOf(false) }
    var emailWasFocused by remember { mutableStateOf(false) }

    val emailError = EmailPolicy.validationError(email)
    val showEmailError =
        !isEmailFocused && emailWasFocused &&
            email.isNotBlank() && emailError != null
    val canRegister =
        email.isNotBlank() &&
            emailError == null &&
            password.isNotBlank() &&
            password == confirm &&
            PasswordStrengthPolicy.meetsPolicy(password)
    val passwordsMismatch = confirm.isNotBlank() && password != confirm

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

        PasswordStrengthMeter(password = password)

        AuthTextField(
            value = confirm,
            onValueChange = { confirm = it },
            label = "Confirm password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showConfirm,
            onTogglePassword = { showConfirm = !showConfirm },
            isError = passwordsMismatch,
            supportingText = if (passwordsMismatch) "Passwords do not match" else null
        )

        if (authNotice != null) {
            AuthNoticeBanner(message = authNotice)
        }

        if (authError != null) {
            AuthErrorBanner(message = authError)
        }

        Button(
            onClick = { onCreateAccount(email.trim(), password) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canRegister,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF14B8A6),
                contentColor = Color.Black,
                disabledContainerColor = Color(0xFF14B8A6).copy(alpha = 0.22f),
                disabledContentColor = Color.White.copy(alpha = 0.70f)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Create account", fontWeight = FontWeight.ExtraBold)
        }

        GoogleButton(onClick = { onGoogleSignIn(true) })

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = Color.White)
        }
    }
}