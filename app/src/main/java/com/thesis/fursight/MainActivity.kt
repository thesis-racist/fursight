package com.thesis.fursight

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.core.ui.viewmodel.AppViewModel
import com.thesis.fursight.feature.auth.presentation.screen.LoginScreen
import com.thesis.fursight.feature.dashboard.presentation.screen.DashboardLoadingScreen
import com.thesis.fursight.unrefactored.viewmodel.SessionViewModel
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel

enum class BottomTab(
    val label: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
) {
    Home(
        label = "Home",
        icon = Icons.Filled.Home,
        title = "Home",
        subtitle = "Pet care at a glance"
    ),
    Calendar(
        label = "Calendar",
        icon = Icons.Filled.DateRange,
        title = "Calendar",
        subtitle = "Logs and care history"
    ),
    Pets(
        label = "Pets",
        icon = Icons.Filled.Pets,
        title = "Pets",
        subtitle = "Manage pet profiles"
    ),
    Vets(
        label = "Vets",
        icon = Icons.Filled.LocationOn,
        title = "Vets",
        subtitle = "Nearby clinics"
    );
}

private enum class LaunchState {
    SPLASH,     // Initial state while checking session
    LOGIN,
    LOADING,
    DASHBOARD
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppRoot()
        }
    }
}

@Composable
fun AppRoot(
    vm: AppViewModel = koinViewModel(),
    sessionVm: SessionViewModel = koinViewModel(),
    themeVm: ThemeViewModel = koinViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isLoggedIn = sessionVm.isLoggedIn.collectAsState().value
    val isSessionChecked = sessionVm.isSessionChecked.collectAsState().value
    val themePreference = themeVm.themePreference.collectAsState().value
    val authError = sessionVm.authError.collectAsState().value
    val isLoading = sessionVm.isLoading.collectAsState().value
    val emailAuthStep = sessionVm.emailAuthStep.collectAsState().value
    val pendingEmailForOtp = sessionVm.pendingEmailForOtp.collectAsState().value
    val pendingLinkingEmail = sessionVm.pendingLinkingEmail.collectAsState().value
    val showResendOtpButton = sessionVm.showResendOtpButton.collectAsState().value
    val pendingPasswordResetEmail = sessionVm.pendingPasswordResetEmail.collectAsState().value

    // Show Toast for authentication errors
    androidx.compose.runtime.LaunchedEffect(authError) {
        authError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            sessionVm.clearError()
        }
    }

    // Start with SPLASH state to wait for session check
    var launchState by remember { mutableStateOf(LaunchState.SPLASH) }
    val splashStartTime = remember { System.currentTimeMillis() }
    val minSplashDuration = 500L // minimum 500ms to prevent flickering

    // Watch for session check completion, then navigate based on isLoggedIn
    LaunchedEffect(isSessionChecked, isLoggedIn) {
        if (launchState == LaunchState.SPLASH && isSessionChecked) {
            // Calculate remaining time to meet minimum splash duration
            val elapsed = System.currentTimeMillis() - splashStartTime
            val remaining = (minSplashDuration - elapsed).coerceAtLeast(0)
            if (remaining > 0) {
                delay(remaining)
            }
            // Navigate based on login state
            launchState = if (isLoggedIn) LaunchState.LOADING else LaunchState.LOGIN
        }
    }

    // Watch for Email Auth step changes (for registration OTP and login verification)
    LaunchedEffect(emailAuthStep) {
        when (emailAuthStep) {
            SessionViewModel.EmailAuthStep.Complete -> {
                launchState = LaunchState.LOADING
            }
            SessionViewModel.EmailAuthStep.LoginNeedsVerification -> {
                // Show toast informing user that verification is needed
                Toast.makeText(
                    context,
                    "Please verify your email. A new code has been sent.",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> { }
        }
    }

    AppTheme(themePreference = themePreference) {
        when (launchState) {
            LaunchState.SPLASH -> {
                // Empty screen during session check - system launcher logo is already showing
                Box(modifier = Modifier.fillMaxSize())
            }

            LaunchState.LOGIN -> {
                LoginScreen(
                    onLogin = { email, password, rememberMe ->
                        if (!isLoading) {
                            sessionVm.signIn(
                                email = email,
                                password = password,
                                rememberMe = rememberMe,
                                onSuccess = {
                                    launchState = LaunchState.LOADING
                                },
                                onNeedsVerification = {}
                            )
                        }
                    },
                    onRegister = { email, password ->
                        if (!isLoading) {
                            sessionVm.signUp(email, password) {}
                        }
                    },
                    onVerifyOtp = { _, otp ->
                        if (!isLoading) {
                            sessionVm.verifyRegistrationOtp(otp) {
                                launchState = LaunchState.LOADING
                            }
                        }
                    },
                    onResendOtp = { _ ->
                        sessionVm.resendRegistrationOtp()
                    },
                    onGoogleSignIn = { rememberMe ->
                        if (!isLoading) {
                            val activityContext = context as? android.app.Activity
                            activityContext?.let {
                                sessionVm.signInWithGoogle(
                                    context = it,
                                    rememberMe = rememberMe,
                                    onSuccess = { launchState = LaunchState.LOADING },
                                    onLinkingRequired = null
                                )
                            }
                        }
                    },
                    onForgotPassword = { email, onSuccess ->
                        if (!isLoading) {
                            sessionVm.sendPasswordResetEmail(email, onSuccess)
                        }
                    },
                    onVerifyResetOtp = { otp, onSuccess ->
                        if (!isLoading) {
                            sessionVm.verifyPasswordResetOtp(otp, onSuccess)
                        }
                    },
                    onResetPassword = { newPassword, onSuccess ->
                        if (!isLoading) {
                            sessionVm.updatePasswordAfterReset(newPassword) {
                                Toast.makeText(
                                    context,
                                    "Password updated. Please sign in with your new password.",
                                    Toast.LENGTH_LONG
                                ).show()
                                onSuccess()
                            }
                        }
                    },
                    onCancelPasswordReset = { sessionVm.cancelPasswordReset() },
                    emailAuthStep = emailAuthStep,
                    pendingRegistrationEmail = pendingEmailForOtp ?: "",
                    isVerificationFromLogin = emailAuthStep == SessionViewModel.EmailAuthStep.LoginNeedsVerification,
                    showResendOtpButton = showResendOtpButton,
                    onVerifyPasswordAndLink = { email, password ->
                        sessionVm.verifyPasswordAndLinkGoogle(email, password) { success, _ ->
                            if (success) launchState = LaunchState.LOADING
                        }
                    },
                    pendingLinkingEmail = pendingLinkingEmail,
                    onCancelLinking = { sessionVm.cancelAccountLinking() },
                    onBackToLoginFromOtp = { sessionVm.resetEmailAuth() },
                    onAuthSuccess = {},
                    pendingPasswordResetEmail = pendingPasswordResetEmail ?: ""
                )
            }

            LaunchState.LOADING -> {
                // Show dashboard loading screen after successful authentication
                DashboardLoadingScreen(
                    onFinished = {
                        launchState = LaunchState.DASHBOARD
                    }
                )
            }

            LaunchState.DASHBOARD -> {
                // Load pets from Supabase when entering dashboard
                LaunchedEffect(Unit) {
                    vm.loadPets()
                }

                DashboardScaffold(
                    vm = vm,
                    sessionVm = sessionVm,
                    themeVm = themeVm,
                    onRequireLogin = {
                        sessionVm.logout()
                        launchState = LaunchState.LOGIN
                    }
                )
            }
        }
    }
}