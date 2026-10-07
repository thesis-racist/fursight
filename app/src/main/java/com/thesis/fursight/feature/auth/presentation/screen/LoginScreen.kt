package com.thesis.fursight.feature.auth.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.auth.presentation.components.AnimatedLoginBackground
import com.thesis.fursight.feature.auth.presentation.components.ForgotPasswordEmailForm
import com.thesis.fursight.feature.auth.presentation.components.ForgotPasswordResetForm
import com.thesis.fursight.feature.auth.presentation.components.LinkAccountPasswordDialog
import com.thesis.fursight.feature.auth.presentation.components.LoginForm
import com.thesis.fursight.feature.auth.presentation.components.OtpVerifyForm
import com.thesis.fursight.feature.auth.presentation.components.RegisterForm
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep

private enum class AuthMode {
    Login,
    Register,
    OtpVerify,
    ForgotPasswordEmail,
    ForgotPasswordOtp,
    ForgotPasswordReset
}

private val AuthModeSaver = Saver<AuthMode, String>(
    save = { it.name },
    restore = { AuthMode.valueOf(it) }
)

@Composable
fun LoginScreen(
    onLogin: (email: String, password: String, rememberMe: Boolean) -> Unit = { _, _, _ -> },
    onRegister: (email: String, password: String, rememberMe: Boolean) -> Unit =
        { _, _, _ -> },
    onVerifyOtp: (email: String, otp: String) -> Unit = { _, _ -> },
    onResendOtp: (email: String) -> Unit = { _ -> },
    onGoogleSignIn: (rememberMe: Boolean) -> Unit = {},

    onForgotPassword: (email: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onVerifyResetOtp: (otp: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onResetPassword: (newPassword: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onCancelPasswordReset: () -> Unit = { },
    emailAuthStep: EmailAuthStep = EmailAuthStep.None,
    pendingRegistrationEmail: String = "",
    onVerifyPasswordAndLink: ((email: String, password: String) -> Unit)? = null,
    pendingLinkingEmail: String? = null,
    onCancelLinking: () -> Unit = {},
    onBackToLoginFromOtp: () -> Unit = {},
    authError: String? = null,
    isLoading: Boolean = false,
    onClearAuthError: () -> Unit = {},
    authNotice: String? = null,
    resendSecondsRemaining: Int = 0,
) {
    // Saved so a rotation does not throw the user back to the start of the flow.
    // Deliberately excludes anything sensitive: OTP digits and every password field
    // stay on plain `remember` and are never written to the saved-instance-state
    // bundle. `AuthMode` needs an explicit saver because it is not auto-savable.
    var mode by rememberSaveable(stateSaver = AuthModeSaver) {
        mutableStateOf(AuthMode.Login)
    }
    var sharedEmail by rememberSaveable { mutableStateOf("") }
    var isLoginVerification by rememberSaveable { mutableStateOf(false) }

    // Session persistence is opt-in, so this starts unchecked and is shared by the
    // login and register forms. `rememberSaveable` keeps the choice across activity
    // recreation rather than silently resetting it.
    var rememberMe by rememberSaveable { mutableStateOf(false) }


    LaunchedEffect(emailAuthStep) {
        when (emailAuthStep) {
            EmailAuthStep.RegistrationOtp -> {
                if (pendingRegistrationEmail.isNotBlank()) {
                    sharedEmail = pendingRegistrationEmail
                    isLoginVerification = false
                    mode = AuthMode.OtpVerify
                }
            }
            EmailAuthStep.LoginNeedsVerification -> {
                if (pendingRegistrationEmail.isNotBlank()) {
                    sharedEmail = pendingRegistrationEmail
                    isLoginVerification = true
                    mode = AuthMode.OtpVerify
                }
            }
            else -> {  }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedLoginBackground()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF08111F).copy(alpha = 0.28f),
                            Color(0xFF08111F).copy(alpha = 0.16f),
                            Color(0xFF08111F).copy(alpha = 0.38f)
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
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.985f))
                            .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.99f))
                    },
                    label = "auth_mode"
                ) { m ->
                    when (m) {
                        AuthMode.Login -> LoginForm(
                            onLogin = { email, pass, rememberMe ->
                                onLogin(email, pass, rememberMe)
                            },
                            onGoogleSignIn = onGoogleSignIn,
                            onGoRegister = {
                                onClearAuthError()
                                mode = AuthMode.Register
                            },
                            onForgotPassword = {
                                onClearAuthError()
                                mode = AuthMode.ForgotPasswordEmail
                            },
                            authError = authError,
                            authNotice = authNotice,
                            isLoading = isLoading,
                            rememberMe = rememberMe,
                            onRememberMeChange = { rememberMe = it }
                        )

                        AuthMode.Register -> RegisterForm(
                            onCreateAccount = { email, pass ->
                                sharedEmail = email
                                onRegister(email, pass, rememberMe)
                            },
                            onGoogleSignIn = { onGoogleSignIn(rememberMe) },
                            onBackToLogin = { mode = AuthMode.Login },
                            authError = authError,
                            authNotice = authNotice
                        )

                        AuthMode.OtpVerify -> OtpVerifyForm(
                            email = sharedEmail,
                            isSixDigit = true,
                            title = "",
                            subtitle = "",
                            showSignInHint = !isLoginVerification,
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
                            },
                            authError = authError,
                            authNotice = authNotice,
                            resendSecondsRemaining = resendSecondsRemaining
                        )

                        AuthMode.ForgotPasswordEmail -> ForgotPasswordEmailForm(
                            onSubmit = { email ->
                                sharedEmail = email
                                onForgotPassword(email, { mode = AuthMode.ForgotPasswordOtp })
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            },
                            authError = authError,
                            authNotice = authNotice,
                            resendSecondsRemaining = resendSecondsRemaining
                        )

                        AuthMode.ForgotPasswordOtp -> OtpVerifyForm(
                            email = sharedEmail,
                            isSixDigit = true,
                            title = "Verify Reset Code",
                            subtitle = "Enter the 6-digit code sent to your email",
                            onVerify = { otp ->
                                onVerifyResetOtp(otp, {
                                    mode = AuthMode.ForgotPasswordReset
                                })
                            },
                            onResend = {
                                onForgotPassword(sharedEmail, {})
                            },
                            onChangeEmail = {
                                onClearAuthError()
                                mode = AuthMode.ForgotPasswordEmail
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            },
                            authError = authError,
                            authNotice = authNotice,
                            resendSecondsRemaining = resendSecondsRemaining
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
                            },
                            authError = authError,
                            authNotice = authNotice
                        )
                    }
                }
            }
        }
    }

    val linkingEmail = pendingLinkingEmail
    val verifyPasswordAndLink = onVerifyPasswordAndLink

    if (
        linkingEmail != null &&
        verifyPasswordAndLink != null
    ) {
        LinkAccountPasswordDialog(
            email = linkingEmail,
            onConfirm = { password ->
                verifyPasswordAndLink(
                    linkingEmail,
                    password
                )
            },
            onDismiss = onCancelLinking
        )
    }
}
