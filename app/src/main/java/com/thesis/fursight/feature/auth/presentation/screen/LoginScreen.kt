package com.thesis.fursight.feature.auth.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesis.fursight.unrefactored.viewmodel.SessionViewModel
import com.thesis.fursight.feature.auth.presentation.components.AnimatedLoginBackground
import com.thesis.fursight.feature.auth.presentation.components.AuthTextField
import com.thesis.fursight.feature.auth.presentation.components.FloatingOrbs
import com.thesis.fursight.feature.auth.presentation.components.ForgotPasswordEmailForm
import com.thesis.fursight.feature.auth.presentation.components.ForgotPasswordResetForm
import com.thesis.fursight.feature.auth.presentation.components.GoogleButton
import com.thesis.fursight.feature.auth.presentation.components.LinkAccountPasswordDialog
import com.thesis.fursight.feature.auth.presentation.components.LoginForm
import com.thesis.fursight.feature.auth.presentation.components.OtpBox
import com.thesis.fursight.feature.auth.presentation.components.OtpVerifyForm
import com.thesis.fursight.feature.auth.presentation.components.RegisterForm

private enum class AuthMode {
    Login,
    Register,
    OtpVerify,
    ForgotPasswordEmail,   // Enter email for password reset
    ForgotPasswordOtp,     // Enter 6-digit OTP
    ForgotPasswordReset    // Enter new password
}

@Composable
fun LoginScreen(
    onLogin: (email: String, password: String, rememberMe: Boolean) -> Unit = { _, _, _ -> },
    onRegister: (email: String, password: String) -> Unit = { _, _ -> },
    onVerifyOtp: (email: String, otp: String) -> Unit = { _, _ -> },
    onResendOtp: (email: String) -> Unit = { _ -> },
    onGoogleSignIn: (rememberMe: Boolean) -> Unit = {},
    // Password reset callbacks
    onForgotPassword: (email: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onVerifyResetOtp: (otp: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onResetPassword: (newPassword: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onCancelPasswordReset: () -> Unit = { },
    emailAuthStep: SessionViewModel.EmailAuthStep = SessionViewModel.EmailAuthStep.None,
    pendingRegistrationEmail: String = "",
    isVerificationFromLogin: Boolean = false,
    showResendOtpButton: Boolean = false,
    onVerifyPasswordAndLink: ((email: String, password: String) -> Unit)? = null,
    pendingLinkingEmail: String? = null,
    onCancelLinking: () -> Unit = {},
    onBackToLoginFromOtp: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    pendingPasswordResetEmail: String = ""
) {
    var mode by remember { mutableStateOf(AuthMode.Login) }
    var sharedEmail by remember { mutableStateOf("") }
    var isLoginVerification by remember { mutableStateOf(false) }

    // Watch for emailAuthStep changes to automatically switch to OTP verify mode
    LaunchedEffect(emailAuthStep) {
        when (emailAuthStep) {
            SessionViewModel.EmailAuthStep.RegistrationOtp -> {
                if (pendingRegistrationEmail.isNotBlank()) {
                    sharedEmail = pendingRegistrationEmail
                    isLoginVerification = false
                    mode = AuthMode.OtpVerify
                }
            }
            SessionViewModel.EmailAuthStep.LoginNeedsVerification -> {
                if (pendingRegistrationEmail.isNotBlank()) {
                    sharedEmail = pendingRegistrationEmail
                    isLoginVerification = true
                    mode = AuthMode.OtpVerify
                }
            }
            else -> { /* No action needed for other states */ }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedLoginBackground()
        FloatingOrbs()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF08111F).copy(alpha = 0.52f),
                            Color(0xFF08111F).copy(alpha = 0.28f),
                            Color(0xFF08111F).copy(alpha = 0.58f)
                        )
                    )
                )
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.10f),
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(20.dp)
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = when (mode) {
                        AuthMode.Login -> "Welcome back"
                        AuthMode.Register -> "Create your account"
                        AuthMode.OtpVerify -> if (isLoginVerification) "Verify to continue" else "Verify your email"
                        AuthMode.ForgotPasswordEmail -> "Reset your password"
                        AuthMode.ForgotPasswordOtp -> "Verify reset code"
                        AuthMode.ForgotPasswordReset -> "Create new password"
                    },
                    color = Color.White.copy(alpha = 0.96f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = when (mode) {
                        AuthMode.Login -> "Login to continue to FurSight Dashboard"
                        AuthMode.Register -> "Register with your email to get started"
                        AuthMode.OtpVerify -> if (isLoginVerification) {
                            "Please verify your email before logging in. Enter the 6-digit code sent to your email."
                        } else {
                            "Enter the 6-digit code sent to your email"
                        }
                        AuthMode.ForgotPasswordEmail -> "Enter your email to receive a password reset code"
                        AuthMode.ForgotPasswordOtp -> "Enter the 6-digit code we sent to your email"
                        AuthMode.ForgotPasswordReset -> "Enter and confirm your new password"
                    },
                    color = Color.White.copy(alpha = 0.74f),
                    style = MaterialTheme.typography.bodyMedium
                )

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_mode"
                ) { m ->
                    when (m) {
                        AuthMode.Login -> LoginForm(
                            onLogin = { email, pass, rememberMe ->
                                onLogin(email, pass, rememberMe)
                            },
                            onGoogleSignIn = onGoogleSignIn,
                            onGoRegister = { mode = AuthMode.Register },
                            onForgotPassword = { mode = AuthMode.ForgotPasswordEmail }
                        )

                        AuthMode.Register -> RegisterForm(
                            onCreateAccount = { email, pass ->
                                sharedEmail = email
                                onRegister(email, pass)
                                // Note: Navigation to OTP screen is handled by emailAuthStep LaunchedEffect
                            },
                            onGoogleSignIn = onGoogleSignIn,
                            onBackToLogin = { mode = AuthMode.Login }
                        )

                        AuthMode.OtpVerify -> OtpVerifyForm(
                            email = sharedEmail,
                            isSixDigit = true,
                            title = "",
                            subtitle = "",
                            onVerify = { otp ->
                                onVerifyOtp(sharedEmail, otp)
                            },
                            onResend = { onResendOtp(sharedEmail) },
                            onChangeEmail = {
                                sharedEmail = ""
                                mode = AuthMode.Register
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onBackToLoginFromOtp()
                            }
                        )

                        AuthMode.ForgotPasswordEmail -> ForgotPasswordEmailForm(
                            onSubmit = { email ->
                                sharedEmail = email
                                onForgotPassword(email, { mode = AuthMode.ForgotPasswordOtp })
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            }
                        )

                        AuthMode.ForgotPasswordOtp -> OtpVerifyForm(
                            email = sharedEmail,
                            isSixDigit = true,
                            title = "Verify Reset Code",
                            subtitle = "Enter the 6-digit code sent to your email",
                            onVerify = { otp ->
                                onVerifyResetOtp(otp, { mode = AuthMode.ForgotPasswordReset })
                            },
                            onResend = {
                                onForgotPassword(sharedEmail, {})
                            },
                            onChangeEmail = {
                                mode = AuthMode.ForgotPasswordEmail
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            }
                        )

                        AuthMode.ForgotPasswordReset -> ForgotPasswordResetForm(
                            onSubmit = { newPassword ->
                                onResetPassword(newPassword) {
                                    mode = AuthMode.Login
                                }
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF14B8A6),
    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White.copy(alpha = 0.75f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFF14B8A6),
    focusedContainerColor = Color.White.copy(alpha = 0.08f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
)