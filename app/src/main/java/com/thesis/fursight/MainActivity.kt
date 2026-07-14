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
import com.thesis.fursight.feature.auth.presentation.screen.LoginScreen
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.dashboard.presentation.screen.DashboardLoadingScreen
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import com.thesis.fursight.feature.pets.presentation.viewmodel.PetsViewModel
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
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
    petsVm: PetsViewModel = koinViewModel(),
    logsVm: LogsViewModel = koinViewModel(),
    authVm: AuthViewModel = koinViewModel(),
    profileVm: ProfileViewModel = koinViewModel(),
    themeVm: ThemeViewModel = koinViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isLoggedIn = authVm.isLoggedIn.collectAsState().value
    val isSessionChecked =
        authVm.isSessionChecked.collectAsState().value
    val themePreference =
        themeVm.themePreference.collectAsState().value
    val authError = authVm.authError.collectAsState().value
    val profileError =
        profileVm.state.collectAsState().value.errorMessage
    val isLoading = authVm.isLoading.collectAsState().value
    val emailAuthStep =
        authVm.emailAuthStep.collectAsState().value
    val pendingEmailForOtp =
        authVm.pendingEmailForOtp.collectAsState().value
    val pendingLinkingEmail =
        authVm.pendingLinkingEmail.collectAsState().value

    // Show Toast for authentication errors
    androidx.compose.runtime.LaunchedEffect(authError) {
        authError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            authVm.clearError()
        }
    }

    LaunchedEffect(profileError) {
        profileError?.let { message ->
            Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
            ).show()
            profileVm.clearError()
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
            EmailAuthStep.Complete -> {
                launchState = LaunchState.LOADING
            }
            EmailAuthStep.LoginNeedsVerification -> {
                // Show toast informing user that verification is needed
                Toast.makeText(
                    context,
                    "Please verify your email. A new code has been sent.",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> Unit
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
                            authVm.signIn(
                                email = email,
                                password = password,
                                rememberMe = rememberMe,
                                onSuccess = {
                                    profileVm.refreshUserProfile {
                                        launchState =
                                            LaunchState.LOADING
                                    }
                                },
                                onNeedsVerification = {}
                            )
                        }
                    },
                    onRegister = { email, password ->
                        if (!isLoading) {
                            authVm.signUp(email, password) {}
                        }
                    },
                    onVerifyOtp = { _, otp ->
                        if (!isLoading) {
                            authVm.verifyRegistrationOtp(otp) {
                                profileVm.refreshUserProfile {
                                    launchState =
                                        LaunchState.LOADING
                                }
                            }
                        }
                    },
                    onResendOtp = { _ ->
                        authVm.resendRegistrationOtp()
                    },
                    onGoogleSignIn = { rememberMe ->
                        if (!isLoading) {
                            authVm.signInWithGoogle(
                                rememberMe = rememberMe,
                                onSuccess = {
                                        displayName,
                                        avatarUrl ->
                                    profileVm.saveGoogleUserProfile(
                                        displayName = displayName,
                                        avatarUrl = avatarUrl
                                    ) {
                                        launchState = LaunchState.LOADING
                                    }
                                },
                                onLinkingRequired = null
                            )
                        }
                    },
                    onForgotPassword = { email, onSuccess ->
                        if (!isLoading) {
                            authVm.sendPasswordResetEmail(email, onSuccess)
                        }
                    },
                    onVerifyResetOtp = { otp, onSuccess ->
                        if (!isLoading) {
                            authVm.verifyPasswordResetOtp(otp, onSuccess)
                        }
                    },
                    onResetPassword = { newPassword, onSuccess ->
                        if (!isLoading) {
                            authVm.updatePasswordAfterReset(newPassword) {
                                Toast.makeText(
                                    context,
                                    "Password updated. Please sign in with your new password.",
                                    Toast.LENGTH_LONG
                                ).show()
                                onSuccess()
                            }
                        }
                    },
                    onCancelPasswordReset = { authVm.cancelPasswordReset() },
                    emailAuthStep = emailAuthStep,
                    pendingRegistrationEmail = pendingEmailForOtp ?: "",
                    onVerifyPasswordAndLink = { email, password ->
                        authVm.verifyPasswordAndLinkGoogle(email, password) { success, _ ->
                            if (success) launchState = LaunchState.LOADING
                        }
                    },
                    pendingLinkingEmail = pendingLinkingEmail,
                    onCancelLinking = { authVm.cancelAccountLinking() },
                    onBackToLoginFromOtp = { authVm.resetEmailAuth() }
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
                    petsVm.loadPets()
                }

                DashboardScaffold(
                    petsVm = petsVm,
                    logsVm = logsVm,
                    authVm = authVm,
                    profileVm = profileVm,
                    themeVm = themeVm,
                    onRequireLogin = {
                        authVm.logout()
                        profileVm.clearUserProfile()
                        launchState = LaunchState.LOGIN
                    }
                )
            }
        }
    }
}